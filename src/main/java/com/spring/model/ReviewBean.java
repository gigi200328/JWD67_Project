package com.spring.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ReviewBean {
    private Integer reviewId; 
    private int rating;
    private String comment;
    private LocalDate reviewDate;
    private String status;
    private Integer patientId;
    private Integer doctorId;
    private Integer userId;
    private Integer hospitalId;
    private Integer createBy;
    private LocalDateTime createAt;
    private Integer modifyBy;
    private LocalDateTime modifyAt;
    private int isDelete;
    private String doctorName;
    private String hospitalName;
    
   
}