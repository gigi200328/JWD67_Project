package com.spring.controller;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.spring.model.HospitalBean;
import com.spring.repository.HospitalRepository;

@Controller
@RequestMapping("/admin/hospitals")
public class HospitalController {

    @Autowired
    private HospitalRepository repo;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ဓာတ်ပုံသိမ်းမည့် Folder Path
    private final String uploadDir = System.getProperty("user.home") + File.separator + "Pictures" + File.separator + "doctor-images" + File.separator;

    // 1. List View
    @GetMapping("")
    public String list(Model model) {
        model.addAttribute("hospitals", repo.findAll());
        return "hospital_list";
    }

    // 2. Show Add Form
    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("hospital", new HospitalBean());
        return "hospital_form";
    }

    // 3. Save Hospital (Insert & Update)
    @PostMapping("/save")
    public String saveHospital(@ModelAttribute("hospital") HospitalBean hospital,
                               @RequestParam("file") MultipartFile file,
                               HttpSession session) {
        try {
           
            Object sessionAdminId = session.getAttribute("adminId");

            if (sessionAdminId == null) {
                return "redirect:/login?error=session_expired";
            }
            int adminId = (int) sessionAdminId;

          
            if (file != null && !file.isEmpty()) {
             
                File dir = new File(uploadDir);
                if (!dir.exists()) dir.mkdirs();

               
                String originalFileName = file.getOriginalFilename();
                String extension = originalFileName.substring(originalFileName.lastIndexOf("."));
                String newFileName = UUID.randomUUID().toString() + extension;

              
                Path path = Paths.get(uploadDir + newFileName);
                Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
                
                hospital.setImageName(newFileName);
            } else {
              
                if (hospital.getHospitalId() != 0) {
                    HospitalBean existingHospital = repo.findById(hospital.getHospitalId());
                    hospital.setImageName(existingHospital.getImageName());
                }
            }

          
            if (hospital.getHospitalId() == 0) {
                // INSERT
                String sql = "INSERT INTO hospital (hospital_name, website, address, phone, availability, image_name, create_by, create_at, is_delete) VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), 0)";
                jdbcTemplate.update(sql, hospital.getHospitalName(), hospital.getWebsite(), hospital.getAddress(), hospital.getPhone(), hospital.getAvailability(), hospital.getImageName(), adminId);
            } else {
                // UPDATE
                String sql = "UPDATE hospital SET hospital_name=?, website=?, address=?, phone=?, availability=?, image_name=?, modify_by=?, modify_at=NOW() WHERE hospital_id=?";
                jdbcTemplate.update(sql, hospital.getHospitalName(), hospital.getWebsite(), hospital.getAddress(), hospital.getPhone(), hospital.getAvailability(), hospital.getImageName(), adminId, hospital.getHospitalId());
            }

            return "redirect:/admin/hospitals?success=true";

        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/hospitals/add?error=upload_failed";
        }
    }

    // 4. Soft Delete
    @GetMapping("/delete/{id}")
    public String delete(@PathVariable int id) {
        repo.softDelete(id);
        return "redirect:/admin/hospitals";
    }

    // 5. Restore View
    @GetMapping("/restore-view")
    public String showRestoreView(Model model) {
        model.addAttribute("deletedHospitals", repo.findAllDeleted());
        return "hospital_restore";
    }

    // 6. Edit View
    @GetMapping("/edit/{id}")
    public String editHospital(@PathVariable("id") int id, Model model) {
        HospitalBean hospital = repo.findById(id);
        model.addAttribute("hospital", hospital);
        return "hospital_form";
    }

    @GetMapping("/{id}")
    public String viewHospital(@PathVariable("id") int id, Model model) {
        HospitalBean hospital = repo.findById(id);
        if (hospital != null) {
            model.addAttribute("hospital", hospital);
            return "detail_hospital"; 
        } else {
            return "redirect:/admin/hospitals?error=not_found";
        }
    }
}