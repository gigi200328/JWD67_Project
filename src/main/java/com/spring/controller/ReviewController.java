package com.spring.controller;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate; // ဖြည့်စွက်ရန်
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.spring.model.ReviewBean;
import com.spring.repository.DoctorRepository;
import com.spring.repository.ReviewRepository;

@Controller
@RequestMapping("/review")
public class ReviewController {

    @Autowired private ReviewRepository reviewRepo; 
    @Autowired private DoctorRepository doctorRepo;
    @Autowired private JdbcTemplate jdbcTemplate; // DB ကနေ ID ရှာရန် လိုအပ်သည်

    // --- Helper Method: Username ဖြင့် User ID ရှာရန် ---
    private Integer getUserIdByUsername(String username) {
        String sql = "SELECT user_id FROM user WHERE user_name = ? AND is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, Integer.class, username);
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping("/doctor/detail/{id}")
    public String showDoctorDetail(@PathVariable("id") int id, Model m) {
        var doctor = doctorRepo.getDoctorById(id);
        if (doctor == null) {
            return "redirect:/home?error=DoctorNotFound";
        }
        List<ReviewBean> reviewList = reviewRepo.getReviewsByDoctorId(id);
        m.addAttribute("doctor", doctor);
        m.addAttribute("reviews", (reviewList != null) ? reviewList : new ArrayList<>());
        return "doctor_detail"; 
    }

    @GetMapping({"/patient/write", "/add"}) 
    public String showReviewForm(
            @RequestParam(value = "doctorId", defaultValue = "0") int dId, 
            Principal principal, 
            Model m) {

        if (principal == null) {
            return "redirect:/login"; 
        }

        Integer userId = getUserIdByUsername(principal.getName());
        
        ReviewBean rb = new ReviewBean();
        rb.setDoctorId(dId);
        rb.setPatientId(userId); 
        rb.setUserId(userId); 

        if (dId > 0) {
           
            var doctor = doctorRepo.getDoctorById(dId);
            if (doctor != null) {
                m.addAttribute("doctor", doctor);
               
                rb.setHospitalId(doctor.getHospitalId());
            }
        }
        
        m.addAttribute("review", rb); 
        return "patient_review_form";
    }

    @PostMapping("/save")
    public String saveReview(@ModelAttribute("review") ReviewBean review, 
                            Principal principal, 
                            RedirectAttributes redirectAttributes) {
        
        if (principal == null) return "redirect:/login";

        Integer userId = getUserIdByUsername(principal.getName());

        review.setPatientId(userId);
        review.setUserId(userId);
        review.setCreateBy(userId);
        review.setModifyBy(userId); 

        int result = reviewRepo.saveReview(review);
        if(result > 0) {
            redirectAttributes.addFlashAttribute("message", "Thank you for your feedback!");
            // Doctor profile page သို့ ပြန်ညွှန်းပါ
            return "redirect:/doctors/view/" + review.getDoctorId(); 
        } else {
            return "redirect:/review/add?error=Failed&doctorId=" + review.getDoctorId();
        }
    }

    @GetMapping("/admin/all")
    public String viewAllReviews(Model m) {
        m.addAttribute("reviewList", reviewRepo.getAllReviews());
        return "admin_review_list";
    }

    @GetMapping("/admin/delete/{id}")
    public String deleteReview(@PathVariable("id") int id, Principal principal) {
        Integer adminId = (principal != null) ? getUserIdByUsername(principal.getName()) : null;
        reviewRepo.deleteReview(id, adminId);
        return "redirect:/review/admin/all";
    }
}