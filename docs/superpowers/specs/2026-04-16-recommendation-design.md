# 智能校园活动平台 - AI混合推荐系统设计

> 创建时间: 2026-04-16
> 状态: 待实现

## 1. 概述

### 1.1 目标
为校园活动平台构建一个**混合推荐系统**，结合协同过滤和内容匹配，并使用AI生成个性化推荐理由，提升用户体验和活动参与率。

### 1.2 核心功能
- **行为记录**：自动记录用户浏览、报名、签到等行为
- **用户画像**：基于行为构建用户兴趣标签
- **协同过滤**：基于相似用户的推荐
- **内容匹配**：基于活动类型/标签的推荐
- **AI理由生成**：使用MiniMax API生成个性化推荐理由

### 1.3 设计原则
- **不回退**：现有推荐API保持兼容，新功能平滑扩展
- **渐进增强**：无数据时使用内容匹配，有数据后启用协同过滤
- **容错降级**：AI服务不可用时降级到模板生成

---

## 2. 系统架构

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                      推荐系统架构                              │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│   用户请求推荐 (GET /api/recommendations)                      │
│          ↓                                                    │
│   ┌─────────────────────────────────────────────────┐        │
│   │              推荐服务 (RecommendService)            │        │
│   │                                                   │        │
│   │   ┌──────────────┐    ┌──────────────┐         │        │
│   │   │ 协同过滤模块   │    │ 内容匹配模块   │         │        │
│   │   │              │    │              │         │        │
│   │   │ 1.找相似用户  │    │ 1.类型匹配    │         │        │
│   │   │ 2.推荐相似活动│    │ 2.标签匹配    │         │        │
│   │   │ 3.评分排序   │    │ 3.兴趣匹配    │         │        │
│   │   └───────┬──────┘    └───────┬──────┘         │        │
│   │           ↓                    ↓                  │        │
│   │   ┌──────────────────────────────────────┐      │        │
│   │   │           混合推荐引擎                  │      │        │
│   │   │   合并候选集 → 评分排序 → 去重过滤     │      │        │
│   │   └───────────────────┬──────────────────┘      │        │
│   └───────────────────────┼──────────────────────────┘        │
│                           ↓                                  │
│   ┌───────────────────────┴──────────────────────────┐      │
│   │              AI理由生成 (MiniMax)                  │      │
│   │   生成个性化推荐理由                                │      │
│   └──────────────────────────────────────────────────┘      │
│                           ↓                                  │
│                    返回推荐结果                               │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 模块职责

| 模块 | 职责 | 依赖 |
|------|------|------|
| RecommendService | 主服务，协调各模块 | UserBehaviorMapper, ActivityMapper, MiniMaxApi |
| CollaborativeFilter | 协同过滤推荐 | UserBehaviorMapper, RegistrationMapper |
| ContentMatcher | 内容匹配推荐 | ActivityMapper, UserInterestMapper |
| HybridEngine | 混合推荐引擎 | CollaborativeFilter, ContentMatcher |
| AiReasonGenerator | AI理由生成 | MiniMax API |

---

## 3. 数据库设计

### 3.1 现有表结构（已存在）

```sql
-- 用户行为记录表 c_user_behavior
CREATE TABLE c_user_behavior (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    activity_id BIGINT COMMENT '活动ID',
    behavior_type VARCHAR(50) NOT NULL COMMENT '行为类型: view/browse/register/checkin/share/like',
    behavior_value VARCHAR(500) COMMENT '行为值',
    context JSON COMMENT '上下文信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_activity (activity_id),
    INDEX idx_behavior_type (behavior_type)
);

-- 用户扩展表 c_activity_user
CREATE TABLE c_activity_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    interests VARCHAR(500) COMMENT '兴趣标签,逗号分隔',
    ...
);

-- 活动表 c_activity
CREATE TABLE c_activity (
    ...
    activity_type VARCHAR(50) COMMENT '活动类型',
    tags VARCHAR(200) COMMENT '活动标签',
    ...
);
```

### 3.2 新增表结构

```sql
-- 用户兴趣标签表（由系统自动计算，也可用户手动设置）
CREATE TABLE c_user_interest (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    interest_tag VARCHAR(50) NOT NULL COMMENT '兴趣标签',
    weight DOUBLE DEFAULT 1.0 COMMENT '权重',
    source VARCHAR(20) DEFAULT 'behavior' COMMENT '来源: behavior/manual',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_tag (user_id, interest_tag),
    INDEX idx_user (user_id)
);
```

---

## 4. API设计

### 4.1 现有API（保持兼容）

```java
// RecommendController.java 现有接口

@GetMapping
public Result<List<Activity>> getRecommendations(
        @RequestParam Long userId,
        @RequestParam(required = false) Integer limit) {
    // 保持现有签名兼容
    return Result.success(recommendService.getRecommendations(userId, limit));
}
```

### 4.2 新增API

```java
// 推荐结果DTO（新增reason字段）
public class RecommendResultVO {
    private Activity activity;
    private String reason;        // AI生成的推荐理由
    private Double score;         // 推荐评分
    private String recommendType;  // 推荐类型: collaborative/content/hybrid
}

// 获取推荐（增强版）
@GetMapping("/enhanced")
public Result<List<RecommendResultVO>> getEnhancedRecommendations(
        @RequestParam Long userId,
        @RequestParam(required = false) Integer limit) {
    return Result.success(recommendService.getEnhancedRecommendations(userId, limit));
}

// 记录用户行为（已有，补充实现）
@PostMapping("/behavior")
public Result<Void> recordBehavior(@RequestBody RecommendDTO dto) {
    recommendService.recordBehavior(...);
}

// 获取推荐理由
@GetMapping("/reason")
public Result<String> getRecommendReason(
        @RequestParam Long userId,
        @RequestParam Long activityId) {
    return Result.success(recommendService.generateRecommendReason(userId, activityId));
}
```

### 4.3 API响应格式

```json
// GET /api/recommendations/enhanced?userId=1&limit=5

{
  "code": 200,
  "message": "Success",
  "data": [
    {
      "activity": {
        "id": 5,
        "title": "AI与大模型前沿技术讲座",
        "activityType": "academic",
        "location": "图书馆报告厅",
        "startTime": "2026-04-25T14:00:00",
        "coverImage": "https://example.com/ai.jpg",
        "tags": "AI,技术,讲座"
      },
      "reason": "根据你参加了2次学术讲座和1次科技创新活动，这是近期热门的AI主题活动，与你的兴趣高度匹配！",
      "score": 0.85,
      "recommendType": "hybrid"
    }
  ]
}
```

---

## 5. 核心算法设计

### 5.1 协同过滤模块

```java
/**
 * 基于用户的协同过滤
 * 1. 找到与目标用户行为相似的用户
 * 2. 推荐相似用户参与但目标用户未参与的活动
 */
public List<Activity> collaborativeFilter(Long userId, int limit) {
    // 1. 获取目标用户的行为列表
    List<UserBehavior> userBehaviors = getUserBehaviors(userId);

    // 2. 找到相似用户（参与过相同活动的用户）
    List<Long> similarUserIds = findSimilarUsers(userBehaviors);

    // 3. 从相似用户的活动中过滤掉目标用户已参与的
    List<Activity> candidates = getActivitiesFromUsers(similarUserIds);
    candidates = filterAlreadyRegistered(candidates, userId);

    // 4. 按评分排序返回
    return rankBySimilarity(candidates, similarUserIds, limit);
}
```

### 5.2 内容匹配模块

```java
/**
 * 基于内容的推荐
 * 1. 构建用户兴趣画像
 * 2. 匹配活动类型和标签
 */
public List<Activity> contentMatch(Long userId, int limit) {
    // 1. 获取用户兴趣标签
    List<String> userInterests = getUserInterests(userId);

    // 2. 查询匹配的活动
    LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(Activity::getStatus, 1); // 只推荐报名中的活动

    // 3. 类型或标签匹配
    if (!userInterests.isEmpty()) {
        wrapper.and(w -> w
            .in(Activity::getActivityType, userInterests)
            .or()
            .like(Activity::getTags, userInterests.get(0))
        );
    }

    wrapper.orderByDesc(Activity::getIsRecommended);
    wrapper.last("LIMIT " + limit);

    return activityMapper.selectList(wrapper);
}
```

### 5.3 混合推荐引擎

```java
/**
 * 混合推荐
 * 协同过滤 + 内容匹配 按比例混合
 */
public List<RecommendResultVO> hybridRecommend(Long userId, int limit) {
    List<RecommendResultVO> results = new ArrayList<>();

    // 协同过滤推荐 (40%)
    List<Activity> cfResults = collaborativeFilter(userId, limit * 2);
    for (Activity activity : cfResults) {
        results.add(toRecommendResult(activity, "collaborative", 0.4));
    }

    // 内容匹配推荐 (60%)
    List<Activity> cmResults = contentMatch(userId, limit * 2);
    for (Activity activity : cmResults) {
        if (!containsActivity(results, activity)) {
            results.add(toRecommendResult(activity, "content", 0.6));
        }
    }

    // 按评分排序
    results.sort((a, b) -> b.getScore().compareTo(a.getScore()));

    return results.subList(0, Math.min(limit, results.size()));
}
```

### 5.4 AI理由生成

```java
/**
 * 使用MiniMax生成推荐理由
 */
public String generateReason(Long userId, Activity activity) {
    // 1. 获取用户画像
    UserProfile profile = buildUserProfile(userId);

    // 2. 构造Prompt
    String prompt = String.format("""
        你是一个校园活动推荐助手。请根据用户的兴趣画像，为推荐的活动生成一段简短的推荐理由。

        用户兴趣画像：
        - 参与过的活动类型：%s
        - 兴趣标签：%s
        - 参与活动次数：%d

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
        """,
        profile.getActivityTypes(),
        profile.getTags(),
        profile.getTotalActivities(),
        activity.getTitle(),
        activity.getActivityType(),
        activity.getTags()
    );

    // 3. 调用MiniMax API
    return miniMaxApi.generate(prompt);
}
```

---

## 6. MiniMax API集成

### 6.1 配置

```yaml
# application.yml
mini-max:
  api-url: https://api.minimaxi.com/anthropic
  api-key: sk-cp-J_uVflHnPC1oyfjRJuNwtz7HGZQS3Je3y_kFTukMJmMKEu9JM6ni7SyQS2MEt36WzUPSA_-EbeE5_JLRQ0zteseONrp43fJ3Os1ZRyRuGHaafQnogIeYvhM
  model: MiniMax-Text-01
  timeout: 10000
```

### 6.2 降级策略

```java
public String generateReason(Long userId, Activity activity) {
    try {
        // 尝试调用MiniMax
        return miniMaxApi.generate(prompt);
    } catch (Exception e) {
        log.warn("MiniMax API调用失败，降级到模板生成: {}", e.getMessage());
        // 降级到模板生成
        return generateTemplateReason(userId, activity);
    }
}

private String generateTemplateReason(Long userId, Activity activity) {
    List<String> interests = getUserInterests(userId);
    if (interests.isEmpty()) {
        return "这是一个热门活动，推荐参加！";
    }
    return String.format("你平时喜欢%s类型的活动，这个%s与你兴趣相关，推荐参加！",
        interests.get(0), activity.getTitle());
}
```

---

## 7. 行为记录

### 7.1 自动记录点

| 行为 | 触发时机 | 记录内容 |
|------|---------|---------|
| 浏览 | 用户点击活动详情 | activity_id, "view" |
| 报名 | 报名成功 | activity_id, "register" |
| 签到 | 签到成功 | activity_id, "checkin" |
| 收藏 | 收藏活动 | activity_id, "like" |

### 7.2 记录实现

```java
// 在ActivityService/RegistrationService中自动调用
public void recordBehavior(Long userId, Long activityId, String behaviorType) {
    // 避免重复记录（同一用户同一活动5分钟内只记录一次）
    if (hasRecentBehavior(userId, activityId, behaviorType, 5)) {
        return;
    }

    UserBehavior behavior = new UserBehavior();
    behavior.setUserId(userId);
    behavior.setActivityId(activityId);
    behavior.setBehaviorType(behaviorType);
    behavior.setCreateTime(LocalDateTime.now());
    userBehaviorMapper.insert(behavior);

    // 更新用户兴趣标签
    updateUserInterests(userId, activityId, behaviorType);
}
```

---

## 8. 向后兼容性

### 8.1 现有API保持兼容

```java
// 现有接口保持不变，向后兼容
@GetMapping
public Result<List<Activity>> getRecommendations(
        @RequestParam Long userId,
        @RequestParam(required = false) Integer limit) {

    // 新实现调用混合推荐，但只返回Activity列表（保持原有返回格式）
    List<RecommendResultVO> results = recommendService.hybridRecommend(userId, limit);
    List<Activity> activities = results.stream()
        .map(RecommendResultVO::getActivity)
        .collect(Collectors.toList());

    return Result.success(activities);
}
```

### 8.2 新增增强API

```java
// 新增API，提供更多信息
@GetMapping("/enhanced")
public Result<List<RecommendResultVO>> getEnhancedRecommendations(...) {
    // 返回完整的推荐结果（含理由）
}
```

---

## 9. 错误处理

| 场景 | 处理方式 |
|------|---------|
| MiniMax API超时 | 降级到模板生成 |
| MiniMax API返回错误 | 降级到模板生成，记录日志 |
| 用户无行为数据 | 仅使用内容匹配推荐 |
| 推荐列表为空 | 返回空列表，不报错 |
| 数据库连接失败 | 返回错误码，记录异常 |

---

## 10. 实现计划

### 阶段一：基础框架（不影响现有功能）
1. 新增 `RecommendResultVO` DTO
2. 新增 `MiniMaxApi` 配置和客户端
3. 新增 `UserInterestMapper`
4. 修改 `RecommendService` 实现混合推荐
5. 实现行为自动记录

### 阶段二：AI集成
1. 集成 MiniMax API
2. 实现 AI理由生成
3. 实现降级策略

### 阶段三：测试优化
1. 单元测试
2. 集成测试
3. 性能优化

---

## 11. 文件清单

### 新增文件
```
backend/src/main/java/com/example/admin/
├── dto/
│   └── RecommendResultVO.java      # 推荐结果VO
├── mapper/
│   └── UserInterestMapper.java    # 用户兴趣Mapper
├── service/
│   ├── CollaborativeFilterService.java  # 协同过滤服务
│   ├── ContentMatchService.java        # 内容匹配服务
│   ├── HybridRecommendService.java      # 混合推荐服务
│   ├── AiReasonGenerator.java         # AI理由生成器
│   └── MiniMaxApi.java                # MiniMax API客户端
└── config/
    └── MiniMaxConfig.java             # MiniMax配置
```

### 修改文件
```
backend/src/main/java/com/example/admin/
├── service/RecommendService.java       # 集成新模块
├── service/ActivityService.java        # 添加行为记录
├── service/RegistrationService.java    # 添加行为记录
├── mapper/UserBehaviorMapper.java      # 新增查询方法
└── controller/RecommendController.java  # 新增API端点
```

### 不需要修改的文件
- `SecurityConfig.java` - 已有 `/api/recommendations` 配置
- `ActivityMapper.java` - 已有的查询方法可用
- 前端小程序代码 - API响应格式兼容
