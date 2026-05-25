package com.spring.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class AppointmentBean {
    // 1. Appointment Basic Fields
    private Integer appointmentId;
    private String appointmentDate;
    private Integer timeSlotId;
    private String status;      
    private int flag;          
    private String patientRecordDate;
    private String bloodType;
    
    private Integer hospitalId;
    // 2. Audit Fields
    private Integer createBy; 
    private String createdAt;
    private Integer modifyBy; 
    private String modifyAt;
    private int isDelete;
    
    // 3. Foreign Keys
    private Integer doctorId;
    private Integer patientId;

    // 4. User Side Booking Form 
    // -----------------------------------------------------------
    private String patientName; 
    private String phone;        
    private String dateOfBirth; 
    private String gender;       
    private String address;      
    // -----------------------------------------------------------

    // 5.Admin Dashboard 
    private String doctorName;   
    private String hospitalName; 
    
    private Integer userId;
    private String specialty;   
    private String startTime;
}