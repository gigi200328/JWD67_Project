package com.spring.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.spring.model.NotiBean;
import com.spring.repository.NotiRepository;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;

@Controller
public class AdminnotiController {

    @Autowired
    private NotiRepository notiRepo;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Admin ကနေ Notification ပို့ဖို့ Form ပြတဲ့အပိုင်း
    @GetMapping("/notification/send")
    public String showAdminForm(@RequestParam(required = false) String email, 
                               @RequestParam(required = false) String name, 
                               Model model) {
        
        List<NotiBean> patients = notiRepo.getAllPatients();
        model.addAttribute("patients", patients);
        model.addAttribute("email", email); 
        model.addAttribute("name", name);
        
        return "send_notification"; 
    }

    @PostMapping("/admin/save-notification")
    public String sendAndRedirect(@RequestParam String name,
                                  @RequestParam String email,
                                  @RequestParam String title, 
                                  @RequestParam String message,
                                  HttpSession session) {
        
        Long targetUserId = notiRepo.getUserIdByEmailAndName(email, name);
        
        if (targetUserId != null) {
            int adminId = 1; 
            Object loginUser = session.getAttribute("loginUser");
            if (loginUser instanceof com.spring.model.UserBean) {
                adminId = ((com.spring.model.UserBean) loginUser).getUserId();
            }

         
            String sql = "INSERT INTO notification (user_id, title, message, is_read, is_delete, " +
                         "create_by, create_at, modify_by, modify_at) " +
                         "VALUES (?, ?, ?, 0, 0, ?, NOW(), ?, NOW())";
            
           
            jdbcTemplate.update(sql, targetUserId, title, message, adminId, adminId);
            
            return "redirect:/admin/patients?send_success=true";
        } else {
            return "redirect:/notification/send?error=UserNotFound";
        }
    }

    // User ဘက်ကနေ သူ့ဆီလာတဲ့ Notification list ကို ကြည့်တဲ့အပိုင်း
    @GetMapping("/user-noti-list")
    public String showUserNotiList(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login"; 
        }

        try {
            String userName = principal.getName();
           
            String sql = "SELECT user_id FROM user WHERE user_name = ? AND is_delete = 0";
            Long loginUserId = jdbcTemplate.queryForObject(sql, Long.class, userName);

           
            List<NotiBean> myNotis = notiRepo.findByUserId(loginUserId);
            model.addAttribute("myNotis", myNotis);
            
        } catch (Exception e) {
            model.addAttribute("error", "Notification ဆွဲယူရာတွင် အမှားအယွင်းရှိပါသည်။");
        }
        
        return "user_noti_list"; 
    }

   
    @GetMapping("/admin/sent-notifications")
    public String showSentNotifications(Model model) {
        List<NotiBean> sentNotiList = notiRepo.getAllSentNotifications(); 
        model.addAttribute("sentNotiList", sentNotiList);
        return "admin_noti_list"; 
    }
}