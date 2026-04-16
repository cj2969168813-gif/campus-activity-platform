package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.common.Result;
import com.example.admin.dto.RecommendResultVO;
import com.example.admin.entity.Activity;
import com.example.admin.entity.RecommendationLog;
import com.example.admin.entity.UserBehavior;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.RecommendationLogMapper;
import com.example.admin.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendService {

    private final ActivityMapper activityMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final RecommendationLogMapper recommendationLogMapper;
    private final CollaborativeFilterService collaborativeFilterService;
    private final ContentMatchService contentMatchService;
    private final AiReasonGenerator aiReasonGenerator;

    /**
     * 获取推荐（兼容现有API，只返回Activity列表）
     */
    public List<Activity> getRecommendations(Long userId, Integer limit) {
        List<RecommendResultVO> results = hybridRecommend(userId, limit != null ? limit : 10);
        return results.stream()
            .map(RecommendResultVO::getActivity)
            .collect(Collectors.toList());
    }

    /**
     * 获取增强推荐（含AI理由）
     */
    public List<RecommendResultVO> getEnhancedRecommendations(Long userId, Integer limit) {
        return hybridRecommend(userId, limit != null ? limit : 10);
    }

    /**
     * 混合推荐
     */
    private List<RecommendResultVO> hybridRecommend(Long userId, int limit) {
        List<RecommendResultVO> results = new ArrayList<>();
        Set<Long> addedActivityIds = new HashSet<>();

        // 1. 协同过滤推荐 (40%)
        List<Activity> cfResults = collaborativeFilterService.recommend(userId, limit * 2);
        for (Activity activity : cfResults) {
            if (!addedActivityIds.contains(activity.getId())) {
                results.add(new RecommendResultVO(activity, null, 0.8, "collaborative"));
                addedActivityIds.add(activity.getId());
            }
        }

        // 2. 内容匹配推荐 (60%)
        List<Activity> cmResults = contentMatchService.recommend(userId, limit * 2);
        for (Activity activity : cmResults) {
            if (!addedActivityIds.contains(activity.getId())) {
                results.add(new RecommendResultVO(activity, null, 0.6, "content"));
                addedActivityIds.add(activity.getId());
            }
        }

        // 3. 如果推荐不足，返回默认推荐
        if (results.size() < limit) {
            List<Activity> defaults = getDefaultActivities(limit - results.size(), addedActivityIds);
            for (Activity activity : defaults) {
                results.add(new RecommendResultVO(activity, null, 0.3, "default"));
                addedActivityIds.add(activity.getId());
            }
        }

        // 4. 排序
        results.sort((a, b) -> b.getScore().compareTo(a.getScore()));
        results = results.subList(0, Math.min(limit, results.size()));

        // 5. 生成AI理由
        aiReasonGenerator.generateReasons(results, userId);

        // 6. 记录推荐日志
        logRecommendations(userId, results);

        return results;
    }

    private List<Activity> getDefaultActivities(int limit, Set<Long> excludeIds) {
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, 1);
        if (!excludeIds.isEmpty()) {
            wrapper.notIn(Activity::getId, excludeIds);
        }
        wrapper.orderByDesc(Activity::getIsRecommended, Activity::getCreateTime);
        wrapper.last("LIMIT " + limit);
        return activityMapper.selectList(wrapper);
    }

    /**
     * 获取相似活动
     */
    public List<Activity> getSimilarActivities(Long activityId, Integer limit) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            return Collections.emptyList();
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
     * 记录用户行为
     */
    public void recordBehavior(Long userId, Long activityId, String behaviorType, String behaviorValue) {
        // 避免重复记录（同一用户同一活动同一行为类型5分钟内只记录一次）
        if (hasRecentBehavior(userId, activityId, behaviorType, 5)) {
            return;
        }

        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setActivityId(activityId);
        behavior.setBehaviorType(behaviorType);
        behavior.setBehaviorValue(behaviorValue);
        behavior.setCreateTime(LocalDateTime.now());
        userBehaviorMapper.insert(behavior);
    }

    /**
     * 更新推荐反馈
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

    private boolean hasRecentBehavior(Long userId, Long activityId, String behaviorType, int minutes) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minutes);
        Long count = userBehaviorMapper.selectCount(
            new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(activityId != null, UserBehavior::getActivityId, activityId)
                .eq(UserBehavior::getBehaviorType, behaviorType)
                .ge(UserBehavior::getCreateTime, cutoff)
        );
        return count != null && count > 0;
    }

    private void logRecommendations(Long userId, List<RecommendResultVO> results) {
        int position = 1;
        for (RecommendResultVO result : results) {
            RecommendationLog log = new RecommendationLog();
            log.setUserId(userId);
            log.setActivityId(result.getActivity().getId());
            log.setRecommendationType(result.getRecommendType());
            log.setScore(result.getScore());
            log.setPosition(position++);
            log.setIsClicked(0);
            log.setIsRegistered(0);
            log.setCreateTime(LocalDateTime.now());
            recommendationLogMapper.insert(log);
        }
    }
}
