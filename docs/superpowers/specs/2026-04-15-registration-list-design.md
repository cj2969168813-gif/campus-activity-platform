# 活动报名列表查看功能设计

> 日期: 2026/04/15
> 状态: 已批准

## 1. 概述

**功能**: 组织者查看自己发布活动的报名列表
**范围**: 后端 + Web前端 + 微信小程序
**权限**: 只有活动组织者（organizerId == 当前用户）或管理员可查看

---

## 2. 后端改动

### 2.1 新增 DTO

**文件**: `dto/RegistrationVO.java`

```java
@Data
public class RegistrationVO {
    private Long id;
    private Long activityId;
    private Long userId;
    private String username;      // 用户名
    private String nickname;      // 昵称
    private String phone;         // 手机号
    private Integer status;        // 1已报名 2已签到 3已取消
    private LocalDateTime registrationTime;
    private LocalDateTime checkinTime;
    private LocalDateTime cancelTime;
    private String remarks;
}
```

### 2.2 修改 RegistrationMapper

**新增方法**:
```java
@Select("SELECT r.*, u.username, u.nickname, u.phone " +
        "FROM c_registration r " +
        "LEFT JOIN sys_user u ON r.user_id = u.id " +
        "WHERE r.activity_id = #{activityId} " +
        "ORDER BY r.registration_time DESC")
List<RegistrationVO> selectByActivityIdWithUser(Long activityId);

@Select("SELECT COUNT(*) FROM c_registration WHERE activity_id = #{activityId}")
int countByActivityId(Long activityId);
```

### 2.3 修改 RegistrationService

**新增方法**:
```java
public PageResult<RegistrationVO> getActivityRegistrations(Long activityId, int page, int size) {
    // 1. 查询活动信息，校验权限
    Activity activity = activityMapper.selectById(activityId);
    if (activity == null) throw new BusinessException("活动不存在");
    Long currentUserId = getCurrentUserId();
    if (!activity.getOrganizerId().equals(currentUserId) && !isAdmin()) {
        throw new BusinessException("无权限查看该活动的报名列表");
    }

    // 2. 分页查询
    int offset = (page - 1) * size;
    List<RegistrationVO> list = registrationMapper.selectByActivityIdWithUser(activityId, offset, size);
    int total = registrationMapper.countByActivityId(activityId);
    return PageResult.of(total, list);
}
```

### 2.4 修改 RegistrationController

**修改接口**:
```
GET /api/registrations/activity/{activityId}?page=1&size=20
- 权限校验: 只有组织者或管理员可访问
- 返回: PageResult<RegistrationVO>
```

**返回示例**:
```json
{
  "code": 200,
  "data": {
    "total": 25,
    "records": [
      {
        "id": 1,
        "activityId": 10,
        "userId": 5,
        "username": "zhangsan",
        "nickname": "张三",
        "phone": "13800138000",
        "status": 1,
        "registrationTime": "2026-04-10T14:30:00",
        "checkinTime": null,
        "remarks": "想参加"
      }
    ]
  }
}
```

---

## 3. Web 前端改动

### 3.1 新增 API

**文件**: `api/registration.ts`

```typescript
export const getActivityRegistrationList = (activityId: number, page = 1, size = 20) => {
  return request.get(`/registrations/activity/${activityId}`, { params: { page, size } })
}
```

### 3.2 修改活动管理页

**文件**: `views/campus/activity/index.vue`

**报名列表弹窗修改**:
- 列: 用户名 | 昵称 | 手机号 | 报名时间 | 状态 | 签到时间
- 调用新的 `getActivityRegistrationList` 接口
- 状态筛选: 全部 / 已报名 / 已签到 / 已取消

---

## 4. 小程序端改动

### 4.1 修改活动详情页

**文件**: `miniprogram/src/pages/activity-detail/index.js`

**判断逻辑**:
```javascript
// 判断是否为组织者
const isOrganizer = activity.organizerId === currentUser.userId
```

**新增 UI**:
- 如果 `isOrganizer === true`，在页面底部显示「查看报名列表」按钮
- 点击后展示半屏弹窗（底部弹出），列出报名用户

**报名列表弹窗内容**:
- 列: 昵称 | 手机号 | 报名时间 | 状态
- 状态筛选标签: 全部 / 已报名 / 已签到 / 已取消
- 空状态提示: 暂无报名信息

**API 调用**:
```javascript
wx.request({
  url: `${API_BASE}/registrations/activity/${activityId}`,
  method: 'GET',
  header: { Authorization: `Bearer ${token}` }
})
```

---

## 5. 数据库

无需改动，使用现有字段。

---

## 6. 权限说明

| 角色 | 能否查看报名列表 |
|------|-----------------|
| 活动组织者 | 仅能查看自己创建的活动 |
| 管理员 | 可查看所有活动 |
| 普通用户 | 不能查看（返回403） |

---

## 7. 错误处理

| 场景 | 返回 |
|------|------|
| 活动不存在 | BusinessException "活动不存在" |
| 无权限查看 | BusinessException "无权限查看该活动的报名列表" |
| 未登录 | 401 Unauthorized |
