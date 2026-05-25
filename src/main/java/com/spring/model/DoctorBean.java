package com.spring.model;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class DoctorBean {

	private int doctorId; 
	private Integer hospitalId;
    private String doctorName;
    private String doctorPhone;
    private String doctorEmail;
    private String doctorAddress;
    private int experienceYears;
    private String bio;
    private Integer isActive; 
    private Integer isDelete;
    private String images;
    private List<SpecialistBean> specialists;

    private String specialty; 
    private String hospitalName;
    private String hospitalImage;
    

}
