package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.dto.DashboardStatsDTO;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.RegistrationMapper;
import com.example.admin.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final SysUserMapper userMapper;
    private final ActivityMapper activityMapper;
    private final RegistrationMapper registrationMapper;

    @GetMapping("/stats")
    public Result<DashboardStatsDTO> stats() {
        DashboardStatsDTO dto = new DashboardStatsDTO();
        dto.setUserCount((long) userMapper.selectCount(null));
        dto.setActivityCount((long) activityMapper.selectCount(null));
        dto.setRegistrationCount((long) registrationMapper.selectCount(null));
        dto.setActiveRegistrationCount((long) registrationMapper.countActive());
        dto.setOngoingActivityCount((long) activityMapper.countOngoing());
        dto.setTodayRegistrationCount((long) registrationMapper.countToday());
        dto.setWeekActivityCount((long) activityMapper.countWeekCreated());
        return Result.success(dto);
    }
}
