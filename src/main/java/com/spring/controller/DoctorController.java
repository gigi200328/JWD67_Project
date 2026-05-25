package com.spring.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.spring.model.DoctorBean;
import com.spring.model.ReviewBean;
import com.spring.model.SpecialistBean;
import com.spring.repository.DoctorRepository;
import com.spring.repository.HospitalRepository;
import com.spring.repository.ReviewRepository;
import com.spring.repository.SpecialistRepository;
import com.spring.repository.UserRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/doctors")
public class DoctorController {

    @Autowired
    private DoctorRepository doctorRepo;

    @Autowired
    private SpecialistRepository specialistRepo;
    
    @Autowired
    private ReviewRepository reviewRepo;
    
    @Autowired
    private HospitalRepository hospitalRepo;
    
    private final String uploadDir = System.getProperty("user.home") + File.separator + "Pictures" + File.separator + "doctor-images" + File.separator;

    @GetMapping("/doctor_list")
    public String listDoctors(Model model) {
        List<DoctorBean> doctors = doctorRepo.getAllDoctors();
        if (doctors != null) {
            for (DoctorBean doctor : doctors) {
                List<SpecialistBean> specialists = specialistRepo.getSpecialistsByDoctorId(doctor.getDoctorId());
                doctor.setSpecialists(specialists); 
            }
        }
        model.addAttribute("doctors", doctors);
        return "doctor_list";
    }
    
    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("specialists", specialistRepo.getAllSpecialists());
        model.addAttribute("hospitals", hospitalRepo.findAll()); 
        return "doctor_create"; 
    }

    @PostMapping("/save")
    public String saveDoctor(@ModelAttribute DoctorBean doctor,
                             @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                             @RequestParam(value = "specialistIds", required = false) List<Integer> specialistIds,
                             HttpSession session,
                             Model model) throws IOException { 

        // ၁။ Email နှင့် Phone စစ်ဆေးခြင်း
        if (doctorRepo.isEmailExists(doctor.getDoctorEmail())) {
            model.addAttribute("errorMessage", "Email is already registered!");
            return setupFormAttributes(model);
        }
        if (doctorRepo.isPhoneExists(doctor.getDoctorPhone())) {
            model.addAttribute("errorMessage", "Phone number is already registered!");
            return setupFormAttributes(model);
        }

        Integer currentAdminId = (Integer) session.getAttribute("adminId");
        if (currentAdminId == null) return "redirect:/login";

        if (imageFile != null && !imageFile.isEmpty()) {
            String imageName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            File uploadPath = new File(uploadDir);
            if (!uploadPath.exists()) uploadPath.mkdirs();
            imageFile.transferTo(new File(uploadDir + imageName));
            doctor.setImages(imageName);
        }

        int doctorId = doctorRepo.saveDoctor(doctor, currentAdminId);
        if (specialistIds != null && doctorId > 0) {
            doctorRepo.assignSpecialists(doctorId, specialistIds);
        }

        return "redirect:/doctors/doctor_list";
    }
    
    @PostMapping("/update/{id}")
    public String updateDoctor(@PathVariable int id,
                               @ModelAttribute DoctorBean doctor,
                               @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                               @RequestParam(value = "specialistIds", required = false) List<Integer> specialistIds,
                               HttpSession session,
                               Model model) throws IOException {

        // ၁။ Email နှင့် Phone စစ်ဆေးခြင်း
        if (doctorRepo.isEmailExistsForUpdate(doctor.getDoctorEmail(), id)) {
            model.addAttribute("errorMessage", "Email is used by another doctor!");
            return setupEditAttributes(model, id);
        }
        if (doctorRepo.isPhoneExistsForUpdate(doctor.getDoctorPhone(), id)) {
            model.addAttribute("errorMessage", "Phone number is used by another doctor!");
            return setupEditAttributes(model, id);
        }

        Integer currentAdminId = (Integer) session.getAttribute("adminId");
        if (currentAdminId == null) return "redirect:/login";

        DoctorBean existingDoctor = doctorRepo.getDoctorById(id);
        if (imageFile != null && !imageFile.isEmpty()) {
            String imageName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            imageFile.transferTo(new File(uploadDir + imageName));
            doctor.setImages(imageName);
        } else {
            doctor.setImages(existingDoctor.getImages());
        }

        doctor.setDoctorId(id);
        doctorRepo.updateDoctor(doctor, currentAdminId);

        if (specialistIds != null) {
            doctorRepo.assignSpecialists(id, specialistIds);
        }
        return "redirect:/doctors/doctor_list";
    }
    private String setupFormAttributes(Model model) {
        model.addAttribute("specialists", specialistRepo.getAllSpecialists());
        model.addAttribute("hospitals", hospitalRepo.findAll());
        return "doctor_create";
    }

    private String setupEditAttributes(Model model, int id) {
        model.addAttribute("doctor", doctorRepo.getDoctorById(id));
        model.addAttribute("allSpecialists", specialistRepo.getAllSpecialists());
        model.addAttribute("hospitals", hospitalRepo.findAll());
        return "doctor_edit";
    }
    
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable int id, Model model) {
   
        DoctorBean doctor = doctorRepo.getDoctorById(id);
        
       
        doctor.setSpecialists(specialistRepo.getSpecialistsByDoctorId(id));
        
        
        model.addAttribute("doctor", doctor);
        model.addAttribute("allSpecialists", specialistRepo.getAllSpecialists());
        model.addAttribute("hospitals", hospitalRepo.findAll());
        
        return "doctor_edit";
    }

    @GetMapping("/delete/{id}")
    public String deleteDoctor(@PathVariable int id) {
        doctorRepo.softDeleteDoctor(id);
        return "redirect:/doctors/doctor_list"; 
    }

    @GetMapping("/deleted")
    public String deletedDoctors(Model model) {
        model.addAttribute("doctors", doctorRepo.getDeletedDoctors());
        return "doctor_delete"; 
    }

    @GetMapping("/restore/{id}")
    public String restoreDoctor(@PathVariable int id) {
        doctorRepo.restoreDoctor(id);
        return "redirect:/doctors/deleted"; 
    }
    
    @GetMapping("/doctor-image/{id}")
    @ResponseBody
    public ResponseEntity<byte[]> getDoctorImage(@PathVariable("id") Integer id) { 
        try {
            DoctorBean doctor = doctorRepo.getDoctorById(id);
            String fileName = (doctor != null) ? doctor.getImages() : null;
            
            File file = new File(uploadDir + (fileName != null && !fileName.isEmpty() ? fileName : "default.jpg"));
            
            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }

            byte[] image = Files.readAllBytes(file.toPath());
            
            String contentType = Files.probeContentType(file.toPath());
            
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/jpeg"))
                    .body(image);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/view/{id}")
    public String viewDoctorDetail(@PathVariable("id") int id, Model model) {
        DoctorBean doctor = doctorRepo.getDoctorById(id);
        model.addAttribute("doctor", doctor);

        List<ReviewBean> reviews = reviewRepo.getReviewsByDoctorId(id);
        model.addAttribute("reviews", reviews); 

        return "doctor_detail"; 
    }
}