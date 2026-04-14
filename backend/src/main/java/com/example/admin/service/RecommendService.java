package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.common.PageResult;
import com.example.admin.dto.RecommendDTO;
import com.example.admin.entity.Activity;
import com.example.admin.entity.RecommendationLog;
import com.example.admin.entity.UserBehavior;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.RecommendationLogMapper;
import com.example.admin.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendService {

    private final ActivityMapper activityMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final RecommendationLogMapper recommendationLogMapper;

    /**
     * Get personalized recommendations for user
     * Currently simplified - returns recommended activities
     * Full implementation would use collaborative filtering + content-based + context-aware
     */
    public List<Activity> getRecommendations(Long userId, Integer limit) {
        // Record recommendation request
        List<Activity> recommended = activityMapper.selectRecommended();

        // Filter out activities user already registered
        List<Activity> result = new ArrayList<>();
        for (Activity activity : recommended) {
            if (result.size() >= (limit != null ? limit : 10)) break;

            // Check if user already registered
            boolean alreadyRegistered = false;
            // Skip for now - in full implementation would check registration table
            if (!alreadyRegistered) {
                result.add(activity);
            }
        }

        // Log recommendation
        logRecommendations(userId, result, "hybrid");

        return result;
    }

    /**
     * Get similar activities based on content
     * Simplified implementation - based on activity type and tags
     */
    public List<Activity> getSimilarActivities(Long activityId, Integer limit) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getActivityType, activity.getActivityType());
        wrapper.ne(Activity::getId, activityId);
        wrapper.eq(Activity::getStatus, 1);
        wrapper.orderByDesc(Activity::getIsRecommended);
        wrapper.last("LIMIT " + (limit != null ? limit : 5));

        return activityMapper.selectList(wrapper);
    }

    /**
     * Record user behavior for recommendation system
     */
    public void recordBehavior(Long userId, Long activityId, String behaviorType, String behaviorValue) {
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setActivityId(activityId);
        behavior.setBehaviorType(behaviorType);
        behavior.setBehaviorValue(behaviorValue);
        behavior.setCreateTime(java.time.LocalDateTime.now());
        userBehaviorMapper.insert(behavior);
    }

    private void logRecommendations(Long userId, List<Activity> activities, String type) {
        int position = 1;
        for (Activity activity : activities) {
            RecommendationLog log = new RecommendationLog();
            log.setUserId(userId);
            log.setActivityId(activity.getId());
            log.setRecommendationType(type);
            log.setScore(activity.getRecommendationScore());
            log.setPosition(position++);
            log.setIsClicked(0);
            log.setIsRegistered(0);
            log.setCreateTime(java.time.LocalDateTime.now());
            recommendationLogMapper.insert(log);
        }
    }

    /**
     * Update recommendation feedback
     */
    public void updateFeedback(Long userId, Long activityId, boolean clicked, boolean registered) {
        LambdaQueryWrapper<RecommendationLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RecommendationLog::getUserId, userId);
        wrapper.eq(RecommendationLog::getActivityId, activityId);
        wrapper.orderByDesc(RecommendationLog::getCreateTime);
        wrapper.last("LIMIT 1");

        RecommendationLog log = recommendationLogMapper.selectOne(wrapper);
        if (log != null) {
            log.setIsClicked(clicked ? 1 : 0);
            log.setIsRegistered(registered ? 1 : 0);
            recommendationLogMapper.updateById(log);
        }
    }
}
