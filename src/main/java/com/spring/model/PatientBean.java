package com.spring.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class PatientBean extends UserBean {
	private int patientId;
	private String patientName;
    private String phone;
    private String email;
    private String password;
    private int dobYear;
    private int dobMonth;
    private int dobDay;
    private String gender;
    private String address;
    private Integer createdBy;
}
