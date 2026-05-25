package com.spring.model;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalTime;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ScheduleBean {

    private Integer scheduleId;
    private Integer doctorId;
    private String availableDay;
    private Integer hospitalId;
   
    private String hospitalName;
    private String doctorName;
    private int isDelete;
    private Integer createBy;
    private String createAt; 
    private Integer modifyBy;
    private String modifyAt;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;
	
}