package com.example.admin.dto;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class RegistrationVO implements Serializable {
    private Long id;
    private Long activityId;
    private Long userId;
    private String username;
    private String nickname;
    private String phone;
    private Integer status;
    private LocalDateTime registrationTime;
    private LocalDateTime checkinTime;
    private LocalDateTime cancelTime;
    private String remarks;
}
