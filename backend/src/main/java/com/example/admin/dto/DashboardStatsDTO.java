package com.example.admin.dto;

import lombok.Data;

@Data
public class DashboardStatsDTO {
    private Long userCount;
    private Long activityCount;
    private Long registrationCount;
    private Long activeRegistrationCount;
    private Long ongoingActivityCount;
    private Long todayRegistrationCount;
    private Long weekActivityCount;
}
