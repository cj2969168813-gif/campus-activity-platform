package com.example.admin.dto;

import lombok.Data;

@Data
public class RegistrationDTO {
    private Long id;
    private Long activityId;
    private Long userId;
    private Integer status;
    private String remarks;
}
