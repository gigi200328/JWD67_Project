package com.spring.controller;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.spring.model.DoctorBean;
import com.spring.model.HospitalBean;
import com.spring.repository.HospitalRepository;
import com.spring.repository.PatientPortalRepository;
import com.spring.repository.SpecialistRepository;

@Controller
@RequestMapping("/portal")
public class PatientPortalController {

    @Autowired
    private PatientPortalRepository portalRepo;

    @Autowired
    private SpecialistRepository specialistRepo;

    @Autowired
    private HospitalRepository hospitalRepository;
    
    private final String uploadDir = System.getProperty("user.home") + File.separator + "Pictures" + File.separator;

    /**
     * ၁။ Portal Home Page
     */
    @GetMapping("/home")
    public String showPortal(@RequestParam(required = false) String name,
                             @RequestParam(required = false) Integer specialistId,
                             Model model) {
        
        List<DoctorBean> searchResult = portalRepo.searchDoctors(name, specialistId);
        model.addAttribute("doctors", searchResult);
        
        model.addAttribute("specialists", specialistRepo.getAllSpecialists());
        model.addAttribute("searchName", name);
        model.addAttribute("selectedSpecialist", specialistId);
        
        return "doctor_portal";
    }

    /**
     * ၂။ Doctor Detail Page
     */
    @GetMapping("/view/{id}")
    public String viewDoctorDetail(@PathVariable int id, Model model) {
        DoctorBean doctor = portalRepo.getDoctorDetail(id);
        if (doctor == null) {
            return "redirect:/portal/home";
        }
        model.addAttribute("doctor", doctor);
        return "doctor_detail";
    }

    /**
     * ၃။ Image Streaming Method
     * HTML: <img th:src="@{'/portal/image/' + ${d.doctorId}}">
     */
    @GetMapping("/image/{id}")
    @ResponseBody
    public ResponseEntity<byte[]> getPortalImage(@PathVariable("id") int id) {
        try {
            DoctorBean doctor = portalRepo.getDoctorDetail(id);
            
            // DB တွင် ပုံနာမည်ရှိမရှိစစ်ဆေးခြင်း
            String fileName = (doctor != null && doctor.getImages() != null && !doctor.getImages().isEmpty()) 
                              ? doctor.getImages() : "default.jpg";
            
            File file = new File(uploadDir + fileName);
            
            // ပုံအစစ်မရှိလျှင် default.jpg ကို သုံးမည်
            if (!file.exists()) {
                file = new File(uploadDir + "default.jpg");
            }

            if (file.exists()) {
                byte[] image = Files.readAllBytes(file.toPath());
                // File အမျိုးအစား (jpg, png) ကို အလိုအလျောက် စစ်ဆေးခြင်း
                String contentType = Files.probeContentType(file.toPath());
                
                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/jpeg"))
                        .body(image);
            }
        } catch (Exception e) {
            System.err.println("Error loading image: " + e.getMessage());
        }
        return ResponseEntity.notFound().build();
    }
    
   
}