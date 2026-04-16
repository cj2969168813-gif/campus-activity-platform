# AI混合推荐系统实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现混合推荐系统（协同过滤+内容匹配）+ AI生成推荐理由，兼容现有API

**Architecture:** 混合推荐引擎整合协同过滤和内容匹配模块，AI理由生成器使用MiniMax API，现有推荐API保持向后兼容

**Tech Stack:** Spring Boot, MyBatis-Plus, MiniMax API, MySQL

---

## 文件结构

```
backend/src/main/java/com/example/admin/
├── dto/
│   └── RecommendResultVO.java      # 推荐结果VO
├── mapper/
│   ├── UserInterestMapper.java    # 用户兴趣Mapper
│   └── UserBehaviorMapper.java    # 修改：新增查询方法
├── service/
│   ├── CollaborativeFilterService.java  # 协同过滤服务
│   ├── ContentMatchService.java        # 内容匹配服务
│   ├── AiReasonGenerator.java         # AI理由生成器
│   └── MiniMaxApi.java                # MiniMax API客户端
└── config/
    └── MiniMaxConfig.java             # MiniMax配置

修改文件:
├── application.yml                    # 新增MiniMax配置
├── RecommendService.java             # 重构：集成新模块
├── RecommendController.java          # 新增API端点
├── ActivityService.java              # 添加行为记录
└── RegistrationService.java         # 添加行为记录
```

---

## 实现任务

### Task 1: 数据库表创建

**Files:**
- Modify: `sql/init.sql` - 新增 `c_user_interest` 表

- [ ] **Step 1: 添加用户兴趣表**

在 `sql/init.sql` 末尾添加：

```sql
-- 用户兴趣标签表
CREATE TABLE IF NOT EXISTS c_user_interest (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    interest_tag VARCHAR(50) NOT NULL COMMENT '兴趣标签',
    weight DOUBLE DEFAULT 1.0 COMMENT '权重',
    source VARCHAR(20) DEFAULT 'behavior' COMMENT '来源: behavior/manual',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_tag (user_id, interest_tag),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='用户兴趣标签表';
```

- [ ] **Step 2: 执行SQL创建表**

```bash
mysql -u root -p123456 campus_activity < /c/Users/lenovo/admin-system/sql/init.sql
```

---

### Task 2: MiniMax配置

**Files:**
- Create: `backend/src/main/java/com/example/admin/config/MiniMaxConfig.java`
- Modify: `backend/src/main/resources/application.yml`

- [ ] **Step 1: 创建MiniMax配置类**

Create: `backend/src/main/java/com/example/admin/config/MiniMaxConfig.java`

```java
package com.example.admin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "mini-max")
public class MiniMaxConfig {
    private String apiUrl;
    private String apiKey;
    private String model;
    private int timeout;
}
```

- [ ] **Step 2: 添加MiniMax配置到application.yml**

在 `application.yml` 末尾添加：

```yaml
mini-max:
  api-url: https://api.minimaxi.com/anthropic
  api-key: sk-cp-J_uVflHnPC1oyfjRJuNwtz7HGZQS3Je3y_kFTukMJmMKEu9JM6ni7SyQS2MEt36WzUPSA_-EbeE5_JLRQ0zteseONrp43fJ3Os1ZRyRuGHaafQnogIeYvhM
  model: MiniMax-Text-01
  timeout: 10000
```

---

### Task 3: RecommendResultVO DTO

**Files:**
- Create: `backend/src/main/java/com/example/admin/dto/RecommendResultVO.java`

- [ ] **Step 1: 创建推荐结果VO**

Create: `backend/src/main/java/com/example/admin/dto/RecommendResultVO.java`

```java
package com.example.admin.dto;

import com.example.admin.entity.Activity;
import lombok.Data;

@Data
public class RecommendResultVO {
    private Activity activity;
    private String reason;        // AI生成的推荐理由
    private Double score;         // 推荐评分
    private String recommendType;  // 推荐类型: collaborative/content/hybrid

    public RecommendResultVO() {}

    public RecommendResultVO(Activity activity, String reason, Double score, String recommendType) {
        this.activity = activity;
        this.reason = reason;
        this.score = score;
        this.recommendType = recommendType;
    }
}
```

---

### Task 4: MiniMaxApi客户端

**Files:**
- Create: `backend/src/main/java/com/example/admin/service/MiniMaxApi.java`

- [ ] **Step 1: 创建MiniMax API客户端**

Create: `backend/src/main/java/com/example/admin/service/MiniMaxApi.java`

```java
package com.example.admin.service;

import com.example.admin.config.MiniMaxConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@Slf4j
@Component
@RequiredArgsConstructor
public class MiniMaxApi {

    private final MiniMaxConfig config;

    public String generate(String prompt) throws Exception {
        URL url = new URL(config.getApiUrl());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
        conn.setDoOutput(true);
        conn.setConnectTimeout(config.getTimeout());
        conn.setReadTimeout(config.getTimeout());

        String jsonBody = String.format("""
            {
                "model": "%s",
                "messages": [
                    {"role": "user", "content": %s}
                ]
            }
            """, config.getModel(), toJsonString(prompt));

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new RuntimeException("MiniMax API error: " + responseCode);
        }

        String response;
        try (Scanner scanner = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8)) {
            response = scanner.useDelimiter("\\A").next();
        }

        // 简单解析JSON获取content
        return extractContent(response);
    }

    private String toJsonString(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    private String extractContent(String json) {
        // 简单解析：{"choices":[{"message":{"content":"xxx"}}]}
        int contentIndex = json.indexOf("\"content\":\"");
        if (contentIndex == -1) {
            return "推荐这个活动，值得参加！";
        }
        int start = contentIndex + 11;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
```

---

### Task 5: UserInterestMapper

**Files:**
- Create: `backend/src/main/java/com/example/admin/mapper/UserInterestMapper.java`

- [ ] **Step 1: 创建UserInterestMapper**

Create: `backend/src/main/java/com/example/admin/mapper/UserInterestMapper.java`

```java
package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.UserInterest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserInterestMapper extends BaseMapper<UserInterest> {

    @Select("SELECT interest_tag FROM c_user_interest WHERE user_id = #{userId} ORDER BY weight DESC")
    List<String> selectTagsByUserId(@Param("userId") Long userId);

    @Select("SELECT DISTINCT interest_tag FROM c_user_interest WHERE user_id = #{userId}")
    List<String> selectDistinctTagsByUserId(@Param("userId") Long userId);
}
```

---

### Task 6: UserInterest实体

**Files:**
- Create: `backend/src/main/java/com/example/admin/entity/UserInterest.java`

- [ ] **Step 1: 创建UserInterest实体**

Create: `backend/src/main/java/com/example/admin/entity/UserInterest.java`

```java
package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("c_user_interest")
public class UserInterest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String interestTag;
    private Double weight;
    private String source;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

---

### Task 7: UserBehaviorMapper扩展

**Files:**
- Modify: `backend/src/main/java/com/example/admin/mapper/UserBehaviorMapper.java`

- [ ] **Step 1: 添加用户行为查询方法**

Modify: 在 `UserBehaviorMapper.java` 添加以下方法：

```java
// 在接口末尾添加

@Select("SELECT DISTINCT behavior_type FROM c_user_behavior WHERE user_id = #{userId}")
List<String> selectBehaviorTypesByUserId(@Param("userId") Long userId);

@Select("SELECT activity_id FROM c_user_behavior WHERE user_id = #{userId} AND behavior_type IN ('register', 'checkin')")
List<Long> selectRegisteredActivityIds(@Param("userId") Long userId);

@Select("SELECT COUNT(*) FROM c_user_behavior WHERE user_id = #{userId} AND behavior_type = #{behaviorType}")
int countBehaviorByType(@Param("userId") Long userId, @Param("behaviorType") String behaviorType);
```

---

### Task 8: 协同过滤服务

**Files:**
- Create: `backend/src/main/java/com/example/admin/service/CollaborativeFilterService.java`

- [ ] **Step 1: 创建协同过滤服务**

Create: `backend/src/main/java/com/example/admin/service/CollaborativeFilterService.java`

```java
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
```

---

### Task 9: 内容匹配服务

**Files:**
- Create: `backend/src/main/java/com/example/admin/service/ContentMatchService.java`

- [ ] **Step 1: 创建内容匹配服务**

Create: `backend/src/main/java/com/example/admin/service/ContentMatchService.java`

```java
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
```

---

### Task 10: AI理由生成器

**Files:**
- Create: `backend/src/main/java/com/example/admin/service/AiReasonGenerator.java`

- [ ] **Step 1: 创建AI理由生成器**

Create: `backend/src/main/java/com/example/admin/service/AiReasonGenerator.java`

```java
package com.example.admin.service;

import com.example.admin.dto.RecommendResultVO;
import com.example.admin.entity.Activity;
import com.example.admin.mapper.UserInterestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReasonGenerator {

    private final MiniMaxApi miniMaxApi;
    private final UserInterestMapper userInterestMapper;

    /**
     * 为推荐结果生成AI理由
     */
    public void generateReasons(List<RecommendResultVO> results, Long userId) {
        if (results == null || results.isEmpty()) {
            return;
        }

        for (RecommendResultVO result : results) {
            try {
                String reason = miniMaxApi.generate(buildPrompt(userId, result.getActivity()));
                result.setReason(reason);
            } catch (Exception e) {
                log.warn("AI理由生成失败，使用模板: {}", e.getMessage());
                result.setReason(generateTemplateReason(userId, result.getActivity()));
            }
        }
    }

    private String buildPrompt(Long userId, Activity activity) {
        List<String> tags = userInterestMapper.selectTagsByUserId(userId);
        String userTags = tags.isEmpty() ? "暂无记录" : String.join("、", tags);

        return String.format("""
            你是一个校园活动推荐助手。请根据用户的兴趣画像，为推荐的活动生成一段简短的推荐理由。

            用户兴趣画像：
            - 兴趣标签：%s

            推荐的活动：
            - 活动名称：%s
            - 活动类型：%s
            - 活动标签：%s

            要求：
            - 30-50字左右
            - 口语化、亲切
            - 突出与用户兴趣的关联
            - 不要提及AI或算法

            推荐理由：
            """, userTags, activity.getTitle(),
            getTypeName(activity.getActivityType()),
            activity.getTags() != null ? activity.getTags() : "无");
    }

    private String getTypeName(String type) {
        if (type == null) return "其他";
        return switch (type) {
            case "academic" -> "学术讲座";
            case "art" -> "文艺活动";
            case "sports" -> "体育运动";
            case "volunteer" -> "志愿服务";
            case "tech" -> "科技创新";
            case "career" -> "职业发展";
            case "practice" -> "社会实践";
            default -> "其他";
        };
    }

    private String generateTemplateReason(Long userId, Activity activity) {
        List<String> tags = userInterestMapper.selectTagsByUserId(userId);
        if (tags.isEmpty()) {
            return "这是一个热门活动，推荐参加！";
        }
        return String.format("你平时喜欢%s类型的活动，这个「%s」与你兴趣相关，推荐参加！",
            getTypeName(activity.getActivityType()), activity.getTitle());
    }
}
```

---

### Task 11: RecommendService重构

**Files:**
- Modify: `backend/src/main/java/com/example/admin/service/RecommendService.java`

- [ ] **Step 1: 重构RecommendService**

完全替换 `RecommendService.java` 内容：

```java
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
```

---

### Task 12: RecommendController扩展

**Files:**
- Modify: `backend/src/main/java/com/example/admin/controller/RecommendController.java`

- [ ] **Step 1: 添加增强推荐API端点**

在 `RecommendController.java` 中添加新端点：

```java
// 在现有方法之后添加

@GetMapping("/enhanced")
public Result<List<RecommendResultVO>> getEnhancedRecommendations(
        @RequestParam Long userId,
        @RequestParam(required = false) Integer limit) {
    return Result.success(recommendService.getEnhancedRecommendations(userId, limit));
}
```

---

### Task 13: 行为记录集成

**Files:**
- Modify: `backend/src/main/java/com/example/admin/service/ActivityService.java`
- Modify: `backend/src/main/java/com/example/admin/service/RegistrationService.java`

- [ ] **Step 1: 在ActivityService中添加行为记录**

在 `ActivityService.java` 的 `getById` 方法中添加浏览记录：

```java
// 在 getById 方法中添加（获取活动详情时记录浏览行为）
public Activity getById(Long id) {
    Activity activity = activityMapper.selectById(id);
    if (activity != null) {
        // 增加浏览次数
        activity.setViewCount(activity.getViewCount() + 1);
        activityMapper.updateById(activity);

        // TODO: 记录浏览行为（等用户系统完善后启用）
        // Long userId = getCurrentUserId();
        // recommendService.recordBehavior(userId, id, "view", null);
    }
    return activity;
}
```

- [ ] **Step 2: 在RegistrationService中添加报名/签到记录**

在 `register` 方法成功后面添加：
```java
// 报名成功后记录行为
recommendService.recordBehavior(userId, activityId, "register", null);
```

在 `checkin` 或 `scanCheckin` 方法成功后面添加：
```java
// 签到成功后记录行为
recommendService.recordBehavior(userId, activityId, "checkin", null);
```

---

### Task 14: 测试验证

**Files:**
- Test: API endpoint

- [ ] **Step 1: 测试增强推荐API**

```bash
curl -s "http://localhost:8080/api/recommendations/enhanced?userId=1&limit=5" | head -500
```

预期返回：
```json
{
  "code": 200,
  "data": [
    {
      "activity": {...},
      "reason": "根据你的兴趣标签，推荐...",
      "score": 0.8,
      "recommendType": "collaborative"
    }
  ]
}
```

- [ ] **Step 2: 测试原有推荐API兼容**

```bash
curl -s "http://localhost:8080/api/recommendations?userId=1&limit=3"
```

预期返回Activity列表（向后兼容）

---

## 计划总结

| Task | 描述 | 复杂度 |
|------|------|--------|
| 1 | 数据库表创建 | 低 |
| 2 | MiniMax配置 | 低 |
| 3 | RecommendResultVO DTO | 低 |
| 4 | MiniMaxApi客户端 | 中 |
| 5 | UserInterestMapper | 低 |
| 6 | UserInterest实体 | 低 |
| 7 | UserBehaviorMapper扩展 | 低 |
| 8 | 协同过滤服务 | 高 |
| 9 | 内容匹配服务 | 中 |
| 10 | AI理由生成器 | 中 |
| 11 | RecommendService重构 | 高 |
| 12 | Controller扩展 | 低 |
| 13 | 行为记录集成 | 低 |
| 14 | 测试验证 | - |

---

**Plan complete and saved to `docs/superpowers/plans/2026-04-16-recommendation-implementation.md`**

Two execution options:

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints

Which approach?
