package com.spring.model;

import java.time.LocalTime;

import lombok.Data;

@Data
public class TimeSlotBean {
    private Integer timeSlotId;
    private Integer scheduleId;
    private LocalTime startTime;    
    private LocalTime endTime;      
    private String status;       
    private Integer createBy;
    private String createAt; 
    private Integer modifyBy;
    private String modifyAt;
    private Integer isDelete;

    public boolean isBooked() {
        return "BOOKED".equalsIgnoreCase(this.status);
    }
}