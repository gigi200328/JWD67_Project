package com.spring.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import com.spring.model.UserBean;
import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

    /**
     * Logout လုပ်ခြင်း - Session ကို ဖျက်ပြီး Login Page သို့ ပြန်လွှတ်မည်
     */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate(); // Session ထဲက data အားလုံးကို ဖျက်လိုက်ခြင်း
        return "redirect:/login";
    }

    /**
     * Admin မဟုတ်သူများ (PATIENT) အတွက် ကိုယ်ပိုင် Profile ပြန်ကြည့်ရန် 
     * 
     */
    @GetMapping("/profile")
    public String viewProfile(HttpSession session) {
        UserBean loginUser = (UserBean) session.getAttribute("loginUser");
        if (loginUser == null) {
            return "redirect:/login";
        }
        return "profile"; 
    }
}