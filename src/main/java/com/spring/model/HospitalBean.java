package com.spring.model;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter
public class HospitalBean {
    
    // Primary Identity
    private int hospitalId; 
    
    // Basic Information
    private String hospitalName;
    private String address;
    private String phone;
    private String imageName;
    private String availability;
    private String website;
    
    
    // Status Logic
    private Integer isDelete; 
    
    // Audit Fields
    private String createBy;
    private LocalDateTime createAt;
    private String modifyBy;
    private LocalDateTime modifyAt;
}