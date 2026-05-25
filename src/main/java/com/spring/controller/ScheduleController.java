package com.spring.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import com.spring.model.ScheduleBean;
import com.spring.repository.DoctorRepository;
import com.spring.repository.HospitalRepository;
import com.spring.repository.ScheduleRepository;

import java.util.List;

@Controller
public class ScheduleController {

    @Autowired
    private ScheduleRepository scheduleRepo;
    
    @Autowired
    private DoctorRepository doctorRepo;
    
    @Autowired
    private HospitalRepository hospitalRepo;

    // 1. Show Form (Add & Edit )
    @GetMapping("/schedule")
    public String showScheduleForm(Model model) {
        if (!model.containsAttribute("schedule")) {
            model.addAttribute("schedule", new ScheduleBean());
        }
        model.addAttribute("doctors", doctorRepo.getAllDoctors()); 
        model.addAttribute("hospitals", hospitalRepo.findAll()); 
        return "schedule"; 
    }

    @PostMapping("/add-schedule")
    public String saveSchedule(@ModelAttribute("schedule") ScheduleBean schedule, 
                               HttpSession session, 
                               RedirectAttributes redirectAttributes) {
        try {
           
            Integer loginUserId = (Integer) session.getAttribute("loginUserId");
            int userId = (loginUserId != null) ? loginUserId : 1;

            schedule.setCreateBy(userId);
            schedule.setModifyBy(userId);

         
            List<ScheduleBean> existingSchedules = scheduleRepo.findSchedulesByDoctorAndDay(
                                                        schedule.getDoctorId(), 
                                                        schedule.getAvailableDay()
                                                   );

            for (ScheduleBean s : existingSchedules) {
             
                if (schedule.getScheduleId() != null && schedule.getScheduleId().equals(s.getScheduleId())) {
                    continue;
                }
                System.out.println("Checking: New(" + schedule.getStartTime() + " to " + schedule.getEndTime() + 
                        ") vs Exist(" + s.getStartTime() + " to " + s.getEndTime() + ")");
               
                if (schedule.getStartTime().isBefore(s.getEndTime()) && 
                    schedule.getEndTime().isAfter(s.getStartTime())) {
                    
                    redirectAttributes.addFlashAttribute("error", 
                        "This doctor is" + s.getStartTime() + " to " + s.getEndTime() + 
                        " on duty at another hospital");
                    return "redirect:/schedule";
                }
            }

          
            scheduleRepo.saveScheduleAndSlots(schedule);
            redirectAttributes.addFlashAttribute("success", true);
            return "redirect:/admin/schedule_list";

        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Error: " + e.getMessage());
            return "redirect:/schedule";
        }
    }

    // 3. Edit Schedule 
    @GetMapping("/admin/edit-schedule/{id}")
    public String editSchedule(@PathVariable("id") int scheduleId, Model model) {
        ScheduleBean schedule = scheduleRepo.getScheduleById(scheduleId);
        model.addAttribute("schedule", schedule); 
        model.addAttribute("doctors", doctorRepo.getAllDoctors());
        model.addAttribute("hospitals", hospitalRepo.findAll());
        return "schedule";
    }

    // 4. List View 
    @GetMapping("/admin/schedule_list") 
    public String listSchedules(Model model) {
        model.addAttribute("schedules", scheduleRepo.getAllSchedules());
        return "schedule_list"; 
    }

    // 5. Delete Schedule
    @PostMapping("/admin/schedule/delete")
    public String deleteSchedule(@RequestParam("id") int scheduleId, RedirectAttributes redirectAttributes) {
        scheduleRepo.deleteSchedule(scheduleId);
        redirectAttributes.addFlashAttribute("success", "Schedule deleted successfully!");
        return "redirect:/admin/schedule_list";
    }
}