package com.spring.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.spring.model.AppointmentBean;
import com.spring.model.DoctorBean;
import com.spring.model.PatientBean;
import com.spring.model.ScheduleBean;
import com.spring.model.TimeSlotBean;
import com.spring.model.UserBean;
import com.spring.repository.AppointmentRepository;
import com.spring.repository.DoctorRepository;
import com.spring.repository.PatientRepository;

@Controller
public class AppointmentController {

    @Autowired private AppointmentRepository appointmentRepo;
    @Autowired private DoctorRepository doctorRepo;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PatientRepository patientRepository;

    @GetMapping("/appointment")
    public String showUserAppointmentForm(
            @RequestParam(value = "doctorId", required = false) Integer doctorId, 
            @RequestParam(value = "date", required = false) String date,
            @RequestParam(value = "patientName", required = false) String patientName, 
            Principal principal, 
            Model model) {

        if (doctorId == null) {
            return "redirect:/portal/home"; 
        }

       
        UserBean currentUser = null;

        LocalDate today = LocalDate.now();
        String activeDate = (date == null || date.isEmpty()) ? today.toString() : date;

        List<Map<String, Object>> dateTabs = new ArrayList<>();
        for(int i = 0; i < 7; i++) {
            LocalDate d = today.plusDays(i);
            Map<String, Object> tab = new HashMap<>();
            tab.put("dateValue", d.toString()); 
            String label = d.getDayOfWeek().name().substring(0, 3) + ", " + 
                           d.getDayOfMonth() + " " + 
                           d.getMonth().name().substring(0, 3);
            tab.put("label", label);
            tab.put("isSelected", d.toString().equals(activeDate));
            dateTabs.add(tab);
        }
        model.addAttribute("dateTabs", dateTabs);
        model.addAttribute("selectedDate", activeDate);

        if (principal != null) {
            try {
                String sql = "SELECT * FROM user WHERE user_name = ? AND is_delete = 0";
                currentUser = jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                    UserBean user = new UserBean();
                    user.setUserId(rs.getInt("user_id"));
                    user.setUserName(rs.getString("user_name"));
                    user.setPhone(rs.getString("phone"));
                    user.setAddress(rs.getString("address"));
                    user.setGender(rs.getString("gender"));
                    java.sql.Date dbDate = rs.getDate("date_of_birth");
                    if (dbDate != null) {
                        user.setDateOfBirth(dbDate.toLocalDate());
                    }
                    return user;
                }, principal.getName());
                model.addAttribute("currentUser", currentUser);
            } catch (Exception e) {
                System.err.println("User fetch error: " + e.getMessage());
            }
        }

        DoctorBean doctor = doctorRepo.getDoctorById(doctorId);
        model.addAttribute("doctor", doctor);

        try {
            LocalDate localDate = LocalDate.parse(activeDate);
            String dayOfWeek = localDate.getDayOfWeek().name().toUpperCase();
          
            String scheduleSql = "SELECT s.*, h.hospital_name FROM schedule s " +
                                 "JOIN hospital h ON s.hospital_id = h.hospital_id " +
                                 "WHERE s.doctor_id = ? AND s.available_day = ? AND s.is_delete = 0";
            
            List<ScheduleBean> schedules = jdbcTemplate.query(scheduleSql, 
                    new BeanPropertyRowMapper<>(ScheduleBean.class), doctorId, dayOfWeek);

            if (!schedules.isEmpty()) {
                model.addAttribute("allSchedules", schedules);
                
                List<Integer> scheduleIds = schedules.stream().map(ScheduleBean::getScheduleId).collect(Collectors.toList());
                String inClause = scheduleIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                
                String slotSql = "SELECT * FROM time_slot WHERE schedule_id IN (" + inClause + ") AND is_delete = 0 ORDER BY start_time ASC";
                List<TimeSlotBean> allAvailableSlots = jdbcTemplate.query(slotSql, new BeanPropertyRowMapper<>(TimeSlotBean.class));

                Map<Integer, List<TimeSlotBean>> morningMap = allAvailableSlots.stream()
                        .filter(s -> s.getStartTime() != null && s.getStartTime().getHour() < 12)
                        .collect(Collectors.groupingBy(TimeSlotBean::getScheduleId));

                Map<Integer, List<TimeSlotBean>> eveningMap = allAvailableSlots.stream()
                        .filter(s -> s.getStartTime() != null && s.getStartTime().getHour() >= 12)
                        .collect(Collectors.groupingBy(TimeSlotBean::getScheduleId));

                model.addAttribute("morningMap", morningMap);
                model.addAttribute("eveningMap", eveningMap);
                model.addAttribute("scheduleId", schedules.get(0).getScheduleId());
            }

            if (currentUser != null) {
                List<PatientBean> savedPatients = patientRepository.getPatientsByUserId(currentUser.getUserId());
                model.addAttribute("savedPatients", savedPatients);
            }

        } catch (Exception e) {
            System.err.println("Error fetching schedules: " + e.getMessage());
        }
     
        if (patientName != null && !patientName.isEmpty()) {
            checkAndSetStatus(patientName, doctorId, model);
        }

        model.addAttribute("appointment", new AppointmentBean());
        model.addAttribute("patientName", patientName);
        return "appointment_form";
    }

    @PostMapping("/appointment/save")
    public String userSaveAppointment(@ModelAttribute("appointment") AppointmentBean appointment, 
                                      Principal principal, 
                                      RedirectAttributes redirectAttributes) {
        
        if (principal == null) return "redirect:/login"; 

        try {
            Integer loginUserId = getUserIdFromPrincipal(principal);
            if (loginUserId == null) return "redirect:/login"; 

          
            PatientBean existingPatient = patientRepository.findByName(appointment.getPatientName(), loginUserId);
            int patientId;

            if (existingPatient != null) {
                
                patientId = existingPatient.getPatientId();
            } else {
               
                patientId = appointmentRepo.savePatient(appointment, loginUserId);
            }

         
            String getHospitalSql = "SELECT s.hospital_id FROM time_slot ts JOIN schedule s ON ts.schedule_id = s.schedule_id WHERE ts.time_slot_id = ?";
            Integer hospitalId = jdbcTemplate.queryForObject(getHospitalSql, Integer.class, appointment.getTimeSlotId());

            appointmentRepo.saveAppointment(
                patientId, 
                appointment.getDoctorId(), 
                hospitalId, 
                appointment.getAppointmentDate(), 
                appointment.getTimeSlotId(),
                loginUserId, 
                appointment.getBloodType()
            );

            redirectAttributes.addFlashAttribute("pendingStatus", true);
            return "redirect:/appointment?doctorId=" + appointment.getDoctorId() + "&patientName=" + appointment.getPatientName(); 
                       
        } catch (Exception e) {
            e.printStackTrace(); 
            return "redirect:/appointment?doctorId=" + appointment.getDoctorId() + "&error=true";
        }
    }
    @PostMapping("/admin/edit_appointment") 
    public String updateAppointment(@ModelAttribute("appointment") AppointmentBean appointment) {
        
        String status = appointment.getStatus(); 
        String dbStatus = ""; 

        if ("CONFIRMED".equalsIgnoreCase(status) || "Confirm".equalsIgnoreCase(status)) {
            dbStatus = "CONFIRMED"; 
            
           
            String lockSlotSql = "UPDATE time_slot SET status = 'BOOKED' WHERE time_slot_id = ?";
            jdbcTemplate.update(lockSlotSql, appointment.getTimeSlotId());
            
            
           
            String rejectOthersSql = "UPDATE appointment SET status = 'CANCELLED' " +
                                     "WHERE time_slot_id = ? AND appointment_date = ? AND appointment_id != ?";
            jdbcTemplate.update(rejectOthersSql, 
                                appointment.getTimeSlotId(), 
                                appointment.getAppointmentDate(), 
                                appointment.getAppointmentId());
            
        } else if ("CANCELLED".equalsIgnoreCase(status) || "Cancel".equalsIgnoreCase(status)) {
            dbStatus = "CANCELLED";
            
           
            String unlockSlotSql = "UPDATE time_slot SET status = 'AVAILABLE' WHERE time_slot_id = ?";
            jdbcTemplate.update(unlockSlotSql, appointment.getTimeSlotId());
            
        } else {
            dbStatus = "PENDING";
        }

        String sql = "UPDATE `appointment` SET `appointment_date` = ?, `status` = ?, `modify_at` = NOW() WHERE `appointment_id` = ?";
        jdbcTemplate.update(sql, appointment.getAppointmentDate(), dbStatus, appointment.getAppointmentId());
        
        return "redirect:/admin/appointment"; 
    }
    
    private void checkAndSetStatus(String name, Integer dId, Model model) {
        String sql = "SELECT a.status FROM appointment a JOIN patient p ON a.patient_id = p.patient_id " +
                     "WHERE LOWER(TRIM(p.patient_name)) = LOWER(TRIM(?)) AND a.doctor_id = ? " +
                     "ORDER BY a.appointment_id DESC LIMIT 1";
        try {
            List<String> results = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("status"), name, dId);
            if (!results.isEmpty()) {
                String status = results.get(0).toUpperCase();
                if (status.contains("CONFIRM")) model.addAttribute("successStatus", true);
                else if (status.contains("CANCEL") || status.contains("REJECT")) model.addAttribute("cancelledStatus", true);
                else if (status.equals("PENDING")) model.addAttribute("pendingStatus", true);
            }
        } catch (Exception e) {
            System.err.println("Error checking status: " + e.getMessage());
        }
    }

 
    private Integer getUserIdFromPrincipal(Principal principal) {
        if (principal == null) return null;
        UserBean user = appointmentRepo.findUserByName(principal.getName());
        return (user != null) ? user.getUserId() : null;
    }

    @GetMapping("/appointment/history")
    public String getAppointmentHistory(Model model, Principal principal) {
        if (principal == null) return "redirect:/login";

        try {
            Integer userId = getUserIdFromPrincipal(principal);
           
            String historySql = "SELECT a.*, d.doctor_name AS doctorName, d.specialty AS specialty, " +
                                "h.hospital_name AS hospitalName, t.start_time AS startTime " +
                                "FROM appointment a " +
                                "JOIN doctor d ON a.doctor_id = d.doctor_id " +
                                "LEFT JOIN hospital h ON a.hospital_id = h.hospital_id " + 
                                "JOIN time_slot t ON a.time_slot_id = t.time_slot_id " +
                                "WHERE a.user_id = ? AND a.is_delete = 0 " + 
                                "ORDER BY a.appointment_date DESC";

            List<AppointmentBean> history = jdbcTemplate.query(historySql, 
                    new BeanPropertyRowMapper<>(AppointmentBean.class), userId);

            model.addAttribute("history", history);
        } catch (Exception e) {
            System.err.println("History Error: " + e.getMessage());
            model.addAttribute("history", new ArrayList<AppointmentBean>());
        }
        return "appointment-history";
    }
    
    
    @GetMapping("/admin/edit_appointment/{id}")
    public String showEditAppointmentForm(@PathVariable("id") int id, Model model) {
       
        AppointmentBean appointment = appointmentRepo.findById(id);
        
        if (appointment == null) {
           
            return "redirect:/appointment/history"; 
        }
        
        model.addAttribute("appointment", appointment);
        return "edit_appointment_form"; 
    }
    
    
    
}