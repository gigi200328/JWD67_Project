package com.spring.controller;



import com.spring.repository.TimeSlotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/admin/slots")
public class TimeSlotController {

    @Autowired
    private TimeSlotRepository timeSlotRepo;

    /**
     * ၁။ Schedule တစ်ခုရဲ့ မအားသော အချိန် (Booked/Pending) များကို ကြည့်ရန်
     */
    @GetMapping("/unavailable/{scheduleId}")
    @ResponseBody 
    public List<LocalTime> getUnavailableTimes(@PathVariable Integer scheduleId) {
        return timeSlotRepo.findUnavailableTimes(scheduleId);
    }

   
    @PostMapping("/update-status")
    public String updateStatus(@RequestParam("slotId") Integer slotId, 
                               @RequestParam("status") String status, 
                               @RequestParam("scheduleId") Integer scheduleId,
                               HttpSession session) {
        
     
        Integer loginUserId = (Integer) session.getAttribute("loginUserId");
        int adminId = (loginUserId != null) ? loginUserId : 1;

     
        timeSlotRepo.updateSlotStatus(slotId, status, adminId);

    
        return "redirect:/admin/slots/view/" + scheduleId;
    }

    
    @PostMapping("/save")
    public String saveSingleSlot(@RequestParam("scheduleId") Integer scheduleId,
                                 @RequestParam("start") String start,
                                 @RequestParam("end") String end,
                                 HttpSession session) {

        Integer loginUserId = (Integer) session.getAttribute("loginUserId");
        int adminId = (loginUserId != null) ? loginUserId : 1;

        LocalTime startTime = LocalTime.parse(start);
        LocalTime endTime = LocalTime.parse(end);

        timeSlotRepo.saveTimeSlot(scheduleId, startTime, endTime, adminId);

        return "redirect:/admin/schedule_list";
    }
}