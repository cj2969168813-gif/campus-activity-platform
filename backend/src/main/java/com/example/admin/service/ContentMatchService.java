package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.entity.Activity;
import com.example.admin.entity.UserInterest;
import com.example.admin.mapper.ActivityMapper;
import com.example.admin.mapper.UserInterestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContentMatchService {

    private final ActivityMapper activityMapper;
    private final UserInterestMapper userInterestMapper;

    /**
     * 基于内容的匹配推荐
     */
    public List<Activity> recommend(Long userId, int limit) {
        // 1. 获取用户兴趣标签
        List<String> userTags = userInterestMapper.selectDistinctTagsByUserId(userId);
        if (userTags.isEmpty()) {
            // 如果没有兴趣标签，返回推荐活动
            return getDefaultRecommendations(limit);
        }

        // 2. 构建查询条件
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, 1); // 只推荐报名中的活动

        // 3. 匹配用户兴趣标签
        String firstTag = userTags.get(0);
        wrapper.and(w -> w
            .in(Activity::getActivityType, userTags)
            .or()
            .like(Activity::getTags, firstTag)
        );

        wrapper.orderByDesc(Activity::getIsRecommended);
        wrapper.last("LIMIT " + limit);

        return activityMapper.selectList(wrapper);
    }

    private List<Activity> getDefaultRecommendations(int limit) {
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, 1);
        wrapper.orderByDesc(Activity::getIsRecommended, Activity::getCreateTime);
        wrapper.last("LIMIT " + limit);
        return activityMapper.selectList(wrapper);
    }
}
