package com.spring.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.spring.model.SpecialistBean;

import com.spring.repository.SpecialistRepository;

@Controller
@RequestMapping("/specialists")
public class SpecialistController {

    @Autowired
    private SpecialistRepository specialistRepo;

    @GetMapping
    public String listSpecialists(Model model){
        List<SpecialistBean> specialists = specialistRepo.getAllSpecialists();
        model.addAttribute("specialists", specialists);
        return "specialist/doctor_list";
    }

    @GetMapping("/create")
    public String createForm(){
        return "specialist/doctor_create";
    }

    @PostMapping("/save")
    public String saveSpecialist(@RequestParam String specialistName){
        SpecialistBean s = new SpecialistBean();
        s.setSpecialistName(specialistName);
        specialistRepo.saveSpecialist(s);
        return "redirect:/specialists";
    }
    
}