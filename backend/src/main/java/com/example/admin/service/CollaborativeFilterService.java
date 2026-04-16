package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.entity.Activity;
import com.example.admin.entity.Registration;
import com.example.admin.entity.UserBehavior;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.RegistrationMapper;
import com.example.admin.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CollaborativeFilterService {

    private final UserBehaviorMapper userBehaviorMapper;
    private final RegistrationMapper registrationMapper;
    private final ActivityMapper activityMapper;

    /**
     * 基于用户的协同过滤推荐
     */
    public List<Activity> recommend(Long userId, int limit) {
        // 1. 获取目标用户已报名的活动
        List<Long> userRegisteredActivities = getUserRegisteredActivities(userId);
        if (userRegisteredActivities.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 找到与目标用户有相似行为的其他用户
        Set<Long> similarUsers = findSimilarUsers(userId, userRegisteredActivities);
        if (similarUsers.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 获取相似用户参与的活动
        List<Long> candidateActivityIds = getCandidateActivityIds(similarUsers, userId);

        // 4. 获取活动详情并排序
        if (candidateActivityIds.isEmpty()) {
            return Collections.emptyList();
        }

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Activity::getId, candidateActivityIds);
        wrapper.eq(Activity::getStatus, 1); // 只推荐报名中的
        List<Activity> candidates = activityMapper.selectList(wrapper);

        // 按相似度评分排序
        candidates.sort((a, b) -> {
            double scoreA = calculateScore(a.getId(), similarUsers, userRegisteredActivities);
            double scoreB = calculateScore(b.getId(), similarUsers, userRegisteredActivities);
            return Double.compare(scoreB, scoreA);
        });

        return candidates.subList(0, Math.min(limit, candidates.size()));
    }

    private List<Long> getUserRegisteredActivities(Long userId) {
        List<Registration> regs = registrationMapper.selectList(
            new LambdaQueryWrapper<Registration>()
                .eq(Registration::getUserId, userId)
                .ne(Registration::getStatus, 3)
        );
        return regs.stream().map(Registration::getActivityId).collect(Collectors.toList());
    }

    private Set<Long> findSimilarUsers(Long userId, List<Long> userActivities) {
        // 查找参与过相同活动的其他用户
        List<Registration> similarRegs = registrationMapper.selectList(
            new LambdaQueryWrapper<Registration>()
                .in(Registration::getActivityId, userActivities)
                .ne(Registration::getUserId, userId)
                .ne(Registration::getStatus, 3)
        );

        // 统计每个用户的相似度（共同参与的活动数）
        Map<Long, Long> userCounts = new HashMap<>();
        for (Registration reg : similarRegs) {
            userCounts.merge(reg.getUserId(), 1L, Long::sum);
        }

        // 返回相似度高的用户ID
        return userCounts.entrySet().stream()
            .filter(e -> e.getValue() >= 1) // 至少有一个共同活动
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());
    }

    private List<Long> getCandidateActivityIds(Set<Long> similarUsers, Long excludeUserId) {
        List<Registration> regs = registrationMapper.selectList(
            new LambdaQueryWrapper<Registration>()
                .in(Registration::getUserId, similarUsers)
                .ne(Registration::getUserId, excludeUserId)
                .ne(Registration::getStatus, 3)
        );
        return regs.stream()
            .map(Registration::getActivityId)
            .distinct()
            .collect(Collectors.toList());
    }

    private double calculateScore(Long activityId, Set<Long> similarUsers, List<Long> userActivities) {
        long commonCount = similarUsers.stream()
            .filter(userId -> {
                List<Registration> regs = registrationMapper.selectList(
                    new LambdaQueryWrapper<Registration>()
                        .eq(Registration::getUserId, userId)
                        .eq(Registration::getActivityId, activityId)
                        .ne(Registration::getStatus, 3)
                );
                return !regs.isEmpty();
            })
            .count();
        return commonCount * 1.0;
    }
}
