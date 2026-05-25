package com.spring.controller;

import com.spring.model.PatientBean;
import com.spring.model.UserBean;
import com.spring.repository.UserRepository;

import jakarta.servlet.http.HttpSession;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model; 
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class LoginController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

  

    @Autowired
    private com.spring.repository.NotiRepository notiRepo; 
    @GetMapping("/home")
    public String home(Model model, java.security.Principal principal, HttpSession session) {
        if (principal != null) {
            String email = principal.getName();
            UserBean user = userRepository.findByEmail(email); 
            
            if (user != null) {
               
                session.setAttribute("user_id", (long) user.getUserId());
                
           
                session.setAttribute("loginUser", user);
            }

            List<com.spring.model.NotiBean> myNotis = notiRepo.findByEmail(email); 
            model.addAttribute("myNotis", myNotis);
        }
        return "home";
    }
    @GetMapping("/")
    public String index(Model model, java.security.Principal principal, HttpSession session) {
      
        return home(model, principal, session);
    }

    @GetMapping("/about")
    public String aboutPage() { return "about"; }

    @GetMapping("/login")
    public String loginPage() { return "login"; }

   

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("user", new PatientBean()); 
        return "register"; 
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute("user") PatientBean patient, Model model) {
        
    	if (userRepository.existsByUserName(patient.getUserName())) {
            model.addAttribute("error", "This Username is already taken!");
            return "register";
        }
        // ၁။ Email ရှိပြီးသားလား စစ်ဆေးခြင်း
        if (userRepository.existsByEmail(patient.getEmail())) {
            model.addAttribute("error", "Already used email!");
            return "register";
        }

        // ၂။ Phone ရှိပြီးသားလား စစ်ဆေးခြင်း
        if (userRepository.existsByPhone(patient.getPhone())) {
            model.addAttribute("error", "Already used phone number!");
            return "register";
        }

        try {
            // ၃။ Password ကို BCrypt ဖြင့် Hash ပြောင်းလဲခြင်း
            String encodedPassword = passwordEncoder.encode(patient.getPassword());
            patient.setPassword(encodedPassword);

            
            patient.setRole("ROLE_PATIENT");

            userRepository.save(patient); 
            return "redirect:/login?success=true";
        } catch (Exception e) {
            model.addAttribute("error", "Registration failed: " + e.getMessage());
            return "register";
        }
    }
}