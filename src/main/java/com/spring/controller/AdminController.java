package com.spring.controller;

import java.util.List;
import java.util.Map;
import java.time.LocalTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import jakarta.transaction.Transactional;

import com.spring.model.*;
import com.spring.repository.*;

@Controller
@RequestMapping("/admin") 
public class AdminController {

    @Autowired private UserRepository userRepository;
    @Autowired private AppointmentRepository appointmentRepo;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private SpecialistRepository specialistRepository;
    @Autowired private ScheduleRepository scheduleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Autowired 
    private PasswordEncoder passwordEncoder;

    @GetMapping("")
    public String dashboard(Model model) {
        model.addAttribute("totalPatients", userRepository.countByRole("ROLE_PATIENT"));
        model.addAttribute("doctorCount", doctorRepository.count()); 
        model.addAttribute("pendingCount", appointmentRepo.countByStatus("PENDING"));
        model.addAttribute("specialistCount", specialistRepository.count());
        model.addAttribute("userList", userRepository.getAllUsers());
        return "admin"; 
    }

    @GetMapping({"/appointments", "/appointment"})
    public String listAppointments(Model model) {
        model.addAttribute("appointments", appointmentRepo.getAllAppointments());
        return "admin_appointment_list"; 
    }

    @Transactional 
    @PostMapping("/appointment/approve")
    public String approveAppointment(@RequestParam("id") int id, HttpSession session) {
        try {
           
            AppointmentBean currentApp = appointmentRepo.findById(id);
            System.out.println("Approving Appointment ID: " + id);
            if (currentApp == null) return "redirect:/admin/appointments?error=notfound";

           
            appointmentRepo.updateStatus(id, "CONFIRMED");

           
            String lockSlotSql = "UPDATE time_slot SET status = 'BOOKED' WHERE time_slot_id = ?";
            jdbcTemplate.update(lockSlotSql, currentApp.getTimeSlotId());

           
            String findOthersSql = "SELECT appointment_id, user_id FROM appointment " +
                                   "WHERE time_slot_id = ? AND appointment_date = ? " +
                                   "AND status = 'PENDING' AND appointment_id <> ?";
            
            List<Map<String, Object>> others = jdbcTemplate.queryForList(findOthersSql, 
                                                    currentApp.getTimeSlotId(), 
                                                    currentApp.getAppointmentDate(), 
                                                    id);

           
            int adminId = getSessionUserId(session);
            String title = "Appointment Cancelled";
            String autoMessage = "Sorry, the time slot you booked for " + currentApp.getAppointmentDate() + " has been taken by another patient.";

            for (Map<String, Object> other : others) {
                int otherId = ((Number) other.get("appointment_id")).intValue();
                Long userId = ((Number) other.get("user_id")).longValue();

                appointmentRepo.updateStatus(otherId, "CANCELLED");

                String notiSql = "INSERT INTO notification (user_id, title, message, is_read, is_delete, create_by, create_at, modify_by, modify_at) " +
                                 "VALUES (?, ?, ?, 0, 0, ?, NOW(), ?, NOW())";
                jdbcTemplate.update(notiSql, userId, title, autoMessage, adminId, adminId);
            }

           
            String confirmTitle = "Appointment Confirmed";
            String confirmMessage = "Your appointment on " + currentApp.getAppointmentDate() + " has been confirmed.";
            String confirmNotiSql = "INSERT INTO notification (user_id, title, message, is_read, is_delete, create_by, create_at, modify_by, modify_at) " +
                                    "VALUES (?, ?, ?, 0, 0, ?, NOW(), ?, NOW())";
            jdbcTemplate.update(confirmNotiSql, currentApp.getUserId(), confirmTitle, confirmMessage, adminId, adminId);

        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/appointments?error=true";
        }
        return "redirect:/admin/appointments?status=approved";
    }
    @PostMapping("/appointment/cancel")
    public String cancelAppointment(@RequestParam("id") int id, HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            appointmentRepo.updateStatus(id, "CANCELLED"); 

            String resetSlotSql = "UPDATE time_slot SET status = 'AVAILABLE' WHERE time_slot_id = " +
                                 "(SELECT time_slot_id FROM appointment WHERE appointment_id = ?)";
            jdbcTemplate.update(resetSlotSql, id);

            String findInfoSql = "SELECT user_id, appointment_date FROM appointment WHERE appointment_id = ?";
            Map<String, Object> data = jdbcTemplate.queryForMap(findInfoSql, id);
            
            Long userId = ((Number) data.get("user_id")).longValue();
            int adminId = getSessionUserId(session);
            
            String title = "Appointment Cancelled";
            String cancelMessage = "Sorry, your appointment scheduled for " + data.get("appointment_date") + " has been CANCELLED.";
            
            String saveNotiSql = "INSERT INTO notification (user_id, title, message, is_read, is_delete, create_by, create_at, modify_by, modify_at) " +
                                 "VALUES (?, ?, ?, 0, 0, ?, NOW(), ?, NOW())";
            
            jdbcTemplate.update(saveNotiSql, userId, title, cancelMessage, adminId, adminId);

            redirectAttributes.addFlashAttribute("success", "Appointment cancelled and notification sent.");
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/appointments?error=true";
        }
        return "redirect:/admin/appointments?status=cancelled";
    }

    private int getSessionUserId(HttpSession session) {
        Object sessionUser = session.getAttribute("loginUser");
        if (sessionUser instanceof UserBean) {
            return ((UserBean) sessionUser).getUserId();
        } else if (sessionUser instanceof String) {
            try {
                return Integer.parseInt((String) sessionUser);
            } catch (Exception e) { return 1; }
        }
        return 1; 
    }

    @PostMapping("/schedule/save")
    public String saveSchedule(@ModelAttribute("schedule") ScheduleBean schedule, HttpSession session) {
        try {
            int currentUserId = getSessionUserId(session);

            String sqlSchedule = "INSERT INTO schedule (doctor_id, available_day, hospital_id, start_time, end_time, is_delete, create_by, create_at) " +
                                 "VALUES (?, ?, ?, ?, ?, 0, ?, NOW())";
            
            org.springframework.jdbc.support.GeneratedKeyHolder keyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
            final int finalAdminId = currentUserId;

            jdbcTemplate.update(connection -> {
                java.sql.PreparedStatement ps = connection.prepareStatement(sqlSchedule, new String[] { "schedule_id" });
                ps.setInt(1, schedule.getDoctorId());
                ps.setString(2, schedule.getAvailableDay());
                ps.setInt(3, schedule.getHospitalId());
                ps.setTime(4, java.sql.Time.valueOf(schedule.getStartTime()));
                ps.setTime(5, java.sql.Time.valueOf(schedule.getEndTime()));
                ps.setInt(6, finalAdminId); 
                return ps;
            }, keyHolder);

            int newScheduleId = keyHolder.getKey().intValue();
            LocalTime current = schedule.getStartTime();
            LocalTime end = schedule.getEndTime();

            while (current.isBefore(end)) {
                LocalTime slotEnd = current.plusMinutes(30);
                if (slotEnd.isAfter(end)) slotEnd = end;

                String sqlSlot = "INSERT INTO time_slot (schedule_id, start_time, end_time, status, is_delete, create_by, create_at) " +
                                 "VALUES (?, ?, ?, 'AVAILABLE', 0, ?, NOW())";
                jdbcTemplate.update(sqlSlot, newScheduleId, java.sql.Time.valueOf(current), java.sql.Time.valueOf(slotEnd), finalAdminId);
                current = slotEnd;
            }
            return "redirect:/admin/schedules?success=true";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/schedules?error=true";
        }
    }

    @GetMapping("/patients")
    public String showPatientsList(Model model) {
        List<UserBean> list = userRepository.getUsersByRole("ROLE_PATIENT");
        model.addAttribute("patientList", list);
        return "patient_list"; 
    }

    @PostMapping("/delete-patient/{id}")
    public String deletePatient(@PathVariable("id") int id) {
        userRepository.deleteById(id);
        return "redirect:/admin/patients?delete_success";
    }

    @GetMapping("/schedules")
    public String listSchedules(Model model) {
        model.addAttribute("schedules", scheduleRepository.getAllSchedules());
        return "schedule_list";
    }

    @GetMapping("/edit-patient/{id}")
    public String showEditPatientForm(@PathVariable("id") int id, Model model) {
        try {
            String sql = "SELECT * FROM user WHERE user_id = ? AND is_delete = 0";
            UserBean patient = jdbcTemplate.queryForObject(sql, 
                new org.springframework.jdbc.core.BeanPropertyRowMapper<>(UserBean.class), id);
            model.addAttribute("patient", patient);
            return "edit_patient_form";
        } catch (Exception e) {
            return "redirect:/admin/patients?error=notfound";
        }
    }

    @PostMapping("/update-patient")
    public String updatePatient(@ModelAttribute("patient") UserBean patient) {
        try {
            String sql = "UPDATE user SET user_name = ?, email = ?, role = ? WHERE user_id = ?";
            jdbcTemplate.update(sql, patient.getUserName(), patient.getEmail(), patient.getRole(), patient.getUserId());
            return "redirect:/admin/patients?update_success=true";
        } catch (Exception e) {
            return "redirect:/admin/patients?error=update_failed";
        }
    }

    @GetMapping("/hospitals/recycle-bin")
    public String showRecycleBin(Model model) {
       
        String sql = "SELECT * FROM hospital WHERE is_delete = 1 ORDER BY hospital_id DESC";
        
        List<Map<String, Object>> deletedHospitals = jdbcTemplate.queryForList(sql);
        model.addAttribute("deletedHospitals", deletedHospitals);
        
        return "hospital_restore"; 
    }

    @GetMapping("/hospitals/restore/{id}")
    public String restoreHospital(@PathVariable("id") int id, HttpSession session) {
        try {
            int adminId = getSessionUserId(session);
            
            String sql = "UPDATE hospital SET is_delete = 0, modify_by = ?, modify_at = NOW() WHERE hospital_id = ?";
            jdbcTemplate.update(sql, adminId, id);
            
            return "redirect:/admin/hospitals?restore_success=true";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/hospitals/recycle-bin?error=true";
        }
    }

    @GetMapping("/add_patient")
    public String showAddPatientForm(Model model) {
        model.addAttribute("user", new UserBean());
        return "add_patient"; 
    }
        
    @PostMapping("/save-patient")
    public String savePatient(@ModelAttribute("user") UserBean user, HttpSession session) {
        int adminId = getSessionUserId(session);
        
        user.setRole("ROLE_PATIENT");

        String sqlUser = "INSERT INTO user (user_name, email, password, phone, address, gender, date_of_birth, role, created_by, created_at, modify_by, modify_at, is_active, is_delete) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), 1, 0)";
        
        jdbcTemplate.update(sqlUser, 
            user.getUserName(), 
            user.getEmail(), 
            passwordEncoder.encode(user.getPassword()),
            user.getPhone(), 
            user.getAddress(), 
            user.getGender(), 
            user.getDateOfBirth(), 
            user.getRole(), 
            adminId, 
            adminId);

        Integer userId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);

        String sqlPatient = "INSERT INTO patient (user_id, patient_name, phone, date_of_birth, gender, address, is_delete, create_by, create_at, modify_by, modify_at) VALUES (?, ?, ?, ?, ?, ?, 0, ?, NOW(), ?, NOW())";
        
        jdbcTemplate.update(sqlPatient, 
            userId, 
            user.getUserName(), 
            user.getPhone(), 
            user.getDateOfBirth(), 
            user.getGender(), 
            user.getAddress(), 
            adminId, 
            adminId);
                
        return "redirect:/admin/patients?success=true";
    }
}