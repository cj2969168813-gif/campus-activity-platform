package com.example.admin.service;

import cn.hutool.extra.qrcode.QrCodeUtil;
import cn.hutool.extra.qrcode.QrConfig;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.config.JwtProperties;
import com.example.admin.dto.ActivityDTO;
import com.example.admin.entity.Activity;
import com.example.admin.mapper.ActivityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityMapper activityMapper;
    private final JwtProperties jwtProperties;
    private final RecommendService recommendService;

    public PageResult<Activity> list(int page, int size, String keyword, String type, Integer status) {
        Page<Activity> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Activity::getTitle, keyword);
        }
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Activity::getActivityType, type);
        }
        if (status != null) {
            wrapper.eq(Activity::getStatus, status);
        }
        wrapper.orderByDesc(Activity::getIsRecommended, Activity::getCreateTime);
        IPage<Activity> result = activityMapper.selectPage(pageParam, wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }

    public List<Activity> getRecommended() {
        return activityMapper.selectRecommended();
    }

    public List<Activity> getUpcoming() {
        return activityMapper.selectUpcoming();
    }

    public List<Activity> getByOrganizer(Long organizerId) {
        return activityMapper.selectByOrganizer(organizerId);
    }

    public Activity getById(Long id) {
        Activity activity = activityMapper.selectById(id);
        if (activity != null) {
            // Increment view count
            activity.setViewCount(activity.getViewCount() + 1);
            activityMapper.updateById(activity);

            // Note: Behavior recording for views requires authenticated user
            // This will be handled when userId is available from security context
        }
        return activity;
    }

    @Transactional
    public void create(ActivityDTO dto) {
        Activity activity = new Activity();
        activity.setTitle(dto.getTitle());
        activity.setCoverImage(dto.getCoverImage());
        activity.setContent(dto.getContent());
        activity.setSummary(dto.getSummary());
        activity.setPosterUrl(dto.getPosterUrl());
        activity.setOrganizerId(dto.getOrganizerId());
        activity.setActivityType(dto.getActivityType());
        activity.setLocation(dto.getLocation());
        activity.setMaxParticipants(dto.getMaxParticipants() != null ? dto.getMaxParticipants() : 0);
        activity.setCurrentParticipants(0);
        activity.setStartTime(dto.getStartTime());
        activity.setEndTime(dto.getEndTime());
        activity.setRegistrationStart(dto.getRegistrationStart());
        activity.setRegistrationEnd(dto.getRegistrationEnd());
        activity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        activity.setIsRecommended(0);
        activity.setRecommendationScore(0.0);
        activity.setTags(dto.getTags());
        activity.setViewCount(0);
        activity.setCreateTime(LocalDateTime.now());
        activityMapper.insert(activity);
    }

    @Transactional
    public void update(Long id, ActivityDTO dto) {
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException("Activity not found");
        }

        if (dto.getTitle() != null) activity.setTitle(dto.getTitle());
        if (dto.getCoverImage() != null) activity.setCoverImage(dto.getCoverImage());
        if (dto.getContent() != null) activity.setContent(dto.getContent());
        if (dto.getSummary() != null) activity.setSummary(dto.getSummary());
        if (dto.getPosterUrl() != null) activity.setPosterUrl(dto.getPosterUrl());
        if (dto.getActivityType() != null) activity.setActivityType(dto.getActivityType());
        if (dto.getLocation() != null) activity.setLocation(dto.getLocation());
        if (dto.getMaxParticipants() != null) activity.setMaxParticipants(dto.getMaxParticipants());
        if (dto.getStartTime() != null) activity.setStartTime(dto.getStartTime());
        if (dto.getEndTime() != null) activity.setEndTime(dto.getEndTime());
        if (dto.getRegistrationStart() != null) activity.setRegistrationStart(dto.getRegistrationStart());
        if (dto.getRegistrationEnd() != null) activity.setRegistrationEnd(dto.getRegistrationEnd());
        if (dto.getStatus() != null) activity.setStatus(dto.getStatus());
        if (dto.getTags() != null) activity.setTags(dto.getTags());

        activityMapper.updateById(activity);
    }

    @Transactional
    public void delete(Long id) {
        activityMapper.deleteById(id);
    }

    @Transactional
    public void updateParticipants(Long activityId, int delta) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity != null) {
            activity.setCurrentParticipants(activity.getCurrentParticipants() + delta);
            activityMapper.updateById(activity);
        }
    }

    public byte[] generateCheckinQrcode(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("Activity not found");
        }

        long timestamp = System.currentTimeMillis();
        String content = activityId + ":" + timestamp;
        String signature = hmacSha256(content, jwtProperties.getSecret());

        String qrContent = "CHECKIN:" + activityId + ":" + timestamp + ":" + signature;
        QrConfig config = new QrConfig(300, 300);

        return QrCodeUtil.generatePng(qrContent, config);
    }

    private String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hmacBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("Failed to generate signature");
        }
    }
}
