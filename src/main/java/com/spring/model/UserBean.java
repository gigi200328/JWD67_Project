package com.spring.model;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString 
public class UserBean {
    private int userId;
    private String userName;
    private String email;
    private String phone;
    private String password;
    private String address;
    private LocalDate dateOfBirth;
    private String role;     
    private int isActive;   
    private int isDelete;   
    private String dob; 
    private String gender;
    private Integer modifyBy;  
    private Integer createdBy;
    private String modifyAt; 
   
}