package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.RegistrationDTO;
import com.example.admin.dto.RegistrationVO;
import com.example.admin.dto.UserRegistrationVO;
import com.example.admin.entity.Activity;
import com.example.admin.entity.Registration;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.RegistrationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.admin.security.LoginUser;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final RegistrationMapper registrationMapper;
    private final ActivityMapper activityMapper;
    private final ActivityService activityService;
    private final RecommendService recommendService;

    public PageResult<Registration> list(int page, int size, Long activityId, Long userId) {
        Page<Registration> pageParam = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        LambdaQueryWrapper<Registration> wrapper = new LambdaQueryWrapper<>();
        if (activityId != null) {
            wrapper.eq(Registration::getActivityId, activityId);
        }
        if (userId != null) {
            wrapper.eq(Registration::getUserId, userId);
        }
        wrapper.orderByDesc(Registration::getRegistrationTime);
        com.baomidou.mybatisplus.core.metadata.IPage<Registration> result = registrationMapper.selectPage(pageParam, wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    public List<Registration> getUserRegistrations(Long userId) {
        return registrationMapper.selectByUserId(userId);
    }

    public List<UserRegistrationVO> getUserRegistrationsWithActivity(Long userId) {
        return registrationMapper.selectUserRegistrationsWithActivity(userId);
    }

    public List<Registration> getActivityRegistrations(Long activityId) {
        return registrationMapper.selectByActivityId(activityId);
    }

    public PageResult<RegistrationVO> getActivityRegistrationsWithAuth(Long activityId, int page, int size) {
        // 1. 校验活动存在性
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("活动不存在");
        }

        // 2. 权限校验：组织者或管理员可查看
        Long currentUserId = getCurrentUserId();
        if (!activity.getOrganizerId().equals(currentUserId) && !isAdmin()) {
            throw new BusinessException("无权限查看该活动的报名列表");
        }

        // 3. 分页查询
        int offset = (page - 1) * size;
        List<RegistrationVO> list = registrationMapper.selectByActivityIdWithUser(activityId, offset, size);
        int total = registrationMapper.countByActivityId(activityId);
        return PageResult.of(total, list);
    }

    @Transactional
    public void register(Long activityId, Long userId, String remarks) {
        // Check if already registered
        Registration exist = registrationMapper.selectOne(
            new LambdaQueryWrapper<Registration>()
                .eq(Registration::getActivityId, activityId)
                .eq(Registration::getUserId, userId)
                .ne(Registration::getStatus, 3)
        );
        if (exist != null) {
            throw new BusinessException("Already registered");
        }

        // Check activity
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("Activity not found");
        }
        if (activity.getStatus() != 1) {
            throw new BusinessException("Activity registration is not open");
        }
        if (activity.getMaxParticipants() > 0 &&
            activity.getCurrentParticipants() >= activity.getMaxParticipants()) {
            throw new BusinessException("Activity is full");
        }

        // Create registration
        Registration registration = new Registration();
        registration.setActivityId(activityId);
        registration.setUserId(userId);
        registration.setStatus(1);
        registration.setRegistrationTime(LocalDateTime.now());
        registration.setRemarks(remarks);
        registration.setCheckinCode(generateCheckinCode());
        registration.setCreateTime(LocalDateTime.now());
        registrationMapper.insert(registration);

        // Update activity participants count
        activityService.updateParticipants(activityId, 1);

        // 报名成功后记录行为
        recommendService.recordBehavior(userId, activityId, "register", null);
    }

    @Transactional
    public void cancel(Long activityId, Long userId) {
        Registration registration = registrationMapper.selectOne(
            new LambdaQueryWrapper<Registration>()
                .eq(Registration::getActivityId, activityId)
                .eq(Registration::getUserId, userId)
                .ne(Registration::getStatus, 3)
        );
        if (registration == null) {
            throw new BusinessException("Registration not found");
        }

        registration.setStatus(3);
        registration.setCancelTime(LocalDateTime.now());
        registrationMapper.updateById(registration);

        // Update activity participants count
        activityService.updateParticipants(activityId, -1);
    }

    @Transactional
    public void checkin(Long activityId, String checkinCode, Long userId) {
        Registration registration = registrationMapper.selectOne(
            new LambdaQueryWrapper<Registration>()
                .eq(Registration::getActivityId, activityId)
                .eq(Registration::getCheckinCode, checkinCode)
                .eq(Registration::getUserId, userId)
        );
        if (registration == null) {
            throw new BusinessException("Invalid checkin code");
        }
        if (registration.getStatus() == 2) {
            throw new BusinessException("Already checked in");
        }

        registration.setStatus(2);
        registration.setCheckinTime(LocalDateTime.now());
        registrationMapper.updateById(registration);

        // 签到成功后记录行为
        recommendService.recordBehavior(userId, activityId, "checkin", null);
    }

    @Transactional
    public void scanCheckin(Long activityId) {
        Long userId = getCurrentUserId();
        Registration registration = registrationMapper.selectOne(
            new LambdaQueryWrapper<Registration>()
                .eq(Registration::getActivityId, activityId)
                .eq(Registration::getUserId, userId)
                .eq(Registration::getStatus, 1)
        );
        if (registration == null) {
            throw new BusinessException("您尚未报名该活动");
        }
        if (registration.getStatus() == 2) {
            throw new BusinessException("您已签到");
        }

        registration.setStatus(2);
        registration.setCheckinTime(LocalDateTime.now());
        registrationMapper.updateById(registration);
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return loginUser.getUserId();
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
            List<String> roles = ((LoginUser) authentication.getPrincipal()).getRoles();
            return roles != null && roles.contains("ADMIN");
        }
        return false;
    }

    private String generateCheckinCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
