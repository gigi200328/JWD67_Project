package com.spring.model;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class NotiBean {
    private int notificationId; 
    private String message;
    private Integer modifyBy;
    private LocalDateTime modifyAt;
    private Integer createBy;
    private LocalDateTime createAt;
    private int isDelete;    
    private int userId;
    private int isRead;
    private String title;
   
    private String name; 
    private String email;
}