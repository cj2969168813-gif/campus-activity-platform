package com.example.admin.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserRegistrationVO {
    private Long registrationId;
    private Long activityId;
    private String title;
    private String coverImage;
    private String activityType;
    private String location;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer maxParticipants;
    private Integer currentParticipants;
    private Integer status; // 1已报名 2已签到 3已取消
    private LocalDateTime registrationTime;
    private LocalDateTime checkinTime;
    private LocalDateTime cancelTime;
    private String checkinCode;
    private String remarks;
}
