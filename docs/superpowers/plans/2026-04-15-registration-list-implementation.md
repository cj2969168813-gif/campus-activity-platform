# 组织者查看活动报名列表实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现组织者查看自己发布活动的报名列表功能，后端加权限校验和用户信息 JOIN 查询，Web端优化显示，小程序端新增入口。

**Architecture:** 后端新增 RegistrationVO DTO，用 SQL JOIN 一次查询返回报名用户信息；修改 RegistrationController 加权限校验（组织者或管理员）；前端适配新接口；小程序活动详情页新增组织者专属入口。

**Tech Stack:** SpringBoot + MyBatis-Plus | Vue 3 + Element Plus | 微信小程序

---

## 文件影响范围

| 层 | 文件 | 操作 |
|----|------|------|
| Backend | `dto/RegistrationVO.java` | 新建 |
| Backend | `mapper/RegistrationMapper.java` | 新增2个方法 |
| Backend | `service/RegistrationService.java` | 新增方法 + 权限校验 |
| Backend | `controller/RegistrationController.java` | 修改接口支持分页 |
| Web | `api/registration.ts` | 新增 API 函数 |
| Web | `views/campus/activity/index.vue` | 报名列表弹窗显示完整用户信息 |
| 小程序 | `pages/activity-detail/index.js` | 新增报名列表弹窗 + 组织者判断 |
| 小程序 | `pages/activity-detail/index.wxml` | 新增"查看报名列表"按钮 + 弹窗UI |
| 小程序 | `pages/activity-detail/index.wxss` | 新增弹窗样式 |

---

## Task 1: 后端 - 新增 RegistrationVO DTO

**Files:**
- Create: `backend/src/main/java/com/example/admin/dto/RegistrationVO.java`

- [ ] **Step 1: 创建 RegistrationVO.java**

```java
package com.example.admin.dto;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class RegistrationVO implements Serializable {
    private Long id;
    private Long activityId;
    private Long userId;
    private String username;
    private String nickname;
    private String phone;
    private Integer status;
    private LocalDateTime registrationTime;
    private LocalDateTime checkinTime;
    private LocalDateTime cancelTime;
    private String remarks;
}
```

- [ ] **Step 2: 提交**

```bash
git add backend/src/main/java/com/example/admin/dto/RegistrationVO.java
git commit -m "feat(backend): add RegistrationVO DTO with user info fields"
```

---

## Task 2: 后端 - RegistrationMapper 新增 SQL JOIN 查询

**Files:**
- Modify: `backend/src/main/java/com/example/admin/mapper/RegistrationMapper.java`

- [ ] **Step 1: 在 RegistrationMapper.java 新增两个方法**

在 `selectByActivityId` 方法下方新增：

```java
@Select("SELECT r.*, u.username, u.nickname, u.phone " +
        "FROM c_registration r " +
        "LEFT JOIN sys_user u ON r.user_id = u.id " +
        "WHERE r.activity_id = #{activityId} " +
        "ORDER BY r.registration_time DESC " +
        "LIMIT #{offset}, #{size}")
List<RegistrationVO> selectByActivityIdWithUser(@Param("activityId") Long activityId,
                                                @Param("offset") int offset,
                                                @Param("size") int size);

@Select("SELECT COUNT(*) FROM c_registration WHERE activity_id = #{activityId}")
int countByActivityId(Long activityId);
```

文件顶部 import 需要添加：
```java
import com.example.admin.dto.RegistrationVO;
import org.apache.ibatis.annotations.Param;
```

- [ ] **Step 2: 提交**

```bash
git add backend/src/main/java/com/example/admin/mapper/RegistrationMapper.java
git commit -m "feat(backend): add JOIN query for registration list with user info"
```

---

## Task 3: 后端 - RegistrationService 新增带权限校验的查询方法

**Files:**
- Modify: `backend/src/main/java/com/example/admin/service/RegistrationService.java`

- [ ] **Step 1: 添加 import**

文件顶部新增：
```java
import com.example.admin.dto.RegistrationVO;
```

- [ ] **Step 2: 新增 isAdmin() 方法（放在类末尾辅助方法区）**

```java
private boolean isAdmin() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
        List<String> roles = ((LoginUser) authentication.getPrincipal()).getRoles();
        return roles != null && roles.contains("ADMIN");
    }
    return false;
}
```

- [ ] **Step 3: 新增 getActivityRegistrationsWithAuth 方法**

在 `getActivityRegistrations` 方法后新增：

```java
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
```

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/example/admin/service/RegistrationService.java
git commit -m "feat(backend): add permission check for activity registration list"
```

---

## Task 4: 后端 - RegistrationController 修改接口支持分页

**Files:**
- Modify: `backend/src/main/java/com/example/admin/controller/RegistrationController.java`

- [ ] **Step 1: 添加 import**

```java
import com.example.admin.dto.RegistrationVO;
import com.example.admin.common.PageResult;
```

- [ ] **Step 2: 修改 activityRegistrations 方法**

将原来的：
```java
@GetMapping("/activity/{activityId}")
public Result<List<Registration>> activityRegistrations(@PathVariable Long activityId) {
    return Result.success(registrationService.getActivityRegistrations(activityId));
}
```

替换为：
```java
@GetMapping("/activity/{activityId}")
public Result<PageResult<RegistrationVO>> activityRegistrations(
        @PathVariable Long activityId,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size) {
    return Result.success(registrationService.getActivityRegistrationsWithAuth(activityId, page, size));
}
```

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/example/admin/controller/RegistrationController.java
git commit -m "feat(backend): add pagination and permission check to activity registration API"
```

---

## Task 5: Web前端 - 新增 API 函数

**Files:**
- Modify: `web/src/api/registration.ts`

- [ ] **Step 1: 在文件末尾新增函数**

```typescript
export function getActivityRegistrationList(activityId: number, page = 1, size = 20) {
  return request({
    url: `/registrations/activity/${activityId}`,
    method: 'get',
    params: { page, size }
  })
}
```

- [ ] **Step 2: 提交**

```bash
git add web/src/api/registration.ts
git commit -m "feat(web): add getActivityRegistrationList API function"
```

---

## Task 6: Web前端 - 活动管理页报名列表弹窗显示完整用户信息

**Files:**
- Modify: `web/src/views/campus/activity/index.vue`

- [ ] **Step 1: 修改 import**

将：
```typescript
import { getRegistrationList } from '@/api/registration'
```

改为：
```typescript
import { getActivityRegistrationList } from '@/api/registration'
```

- [ ] **Step 2: 修改 handleRegistrations 函数**

将：
```typescript
async function handleRegistrations(row: any) {
  currentActivity.value = row
  try {
    const res: any = await getRegistrationList({ activityId: row.id })
    registrationList.value = res.data.records || []
  } catch (error) {
    registrationList.value = []
  }
  regDialogVisible.value = true
}
```

改为：
```typescript
async function handleRegistrations(row: any) {
  currentActivity.value = row
  try {
    const res: any = await getActivityRegistrationList(row.id)
    registrationList.value = res.data.records || []
  } catch (error: any) {
    ElMessage.error(error.message || '获取报名列表失败')
    registrationList.value = []
  }
  regDialogVisible.value = true
}
```

- [ ] **Step 3: 修改报名列表弹窗 el-table 的列**

将报名列表弹窗中的表格列从：
```html
<el-table-column prop="id" label="ID" width="80" />
<el-table-column prop="userId" label="用户ID" width="100" />
<el-table-column prop="registrationTime" label="报名时间" width="180" />
<el-table-column prop="status" label="状态" width="100" align="center">
  <template #default="{ row }">
    <el-tag :type="getRegStatusType(row.status)">{{ getRegStatusLabel(row.status) }}</el-tag>
  </template>
</el-table-column>
<el-table-column prop="checkinCode" label="签到码" show-overflow-tooltip />
<el-table-column prop="checkinTime" label="签到时间" width="180" />
<el-table-column prop="remarks" label="备注" show-overflow-tooltip />
```

改为：
```html
<el-table-column prop="username" label="用户名" width="120" />
<el-table-column prop="nickname" label="昵称" width="120" />
<el-table-column prop="phone" label="手机号" width="140" />
<el-table-column prop="registrationTime" label="报名时间" width="170" />
<el-table-column prop="status" label="状态" width="100" align="center">
  <template #default="{ row }">
    <el-tag :type="getRegStatusType(row.status)">{{ getRegStatusLabel(row.status) }}</el-tag>
  </template>
</el-table-column>
<el-table-column prop="checkinTime" label="签到时间" width="170" />
```

- [ ] **Step 4: 提交**

```bash
git add web/src/views/campus/activity/index.vue
git commit -m "feat(web): update registration list to show user info (username, nickname, phone)"
```

---

## Task 7: 小程序 - 活动详情页 JS 新增报名列表功能

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.js`

- [ ] **Step 1: 在 data 中新增字段**

将：
```javascript
data: {
  activity: null,
  registrationStatus: 0,
  loading: false
},
```

改为：
```javascript
data: {
  activity: null,
  registrationStatus: 0,
  loading: false,
  showRegList: false,
  regList: [],
  currentUserId: null
},
```

- [ ] **Step 2: 在 onLoad 中获取当前用户 ID**

将：
```javascript
onLoad(options) {
  if (options.id) {
    this.loadActivity(options.id)
    this.checkRegistration(options.id)
  }
},
```

改为：
```javascript
onLoad(options) {
  if (options.id) {
    const userInfo = wx.getStorageSync('userInfo')
    this.setData({ currentUserId: userInfo ? userInfo.userId : null })
    this.loadActivity(options.id)
    this.checkRegistration(options.id)
  }
},
```

- [ ] **Step 3: 新增 onViewRegistrations 方法（放在 onCheckin 方法之后）**

```javascript
async onViewRegistrations() {
  const activity = this.data.activity
  if (!activity) return

  const userInfo = wx.getStorageSync('userInfo')
  if (!userInfo || !userInfo.userId) {
    wx.showModal({
      title: '提示',
      content: '请先登录',
      confirmText: '去登录',
      success: (res) => {
        if (res.confirm) {
          wx.navigateTo({ url: '/pages/login/index' })
        }
      }
    })
    return
  }

  const token = wx.getStorageSync('token')
  if (!token) {
    wx.showToast({ title: '请先登录', icon: 'none' })
    return
  }

  try {
    const res = await wx.request({
      url: `${getApp().globalData.apiBase}/registrations/activity/${activity.id}`,
      method: 'GET',
      header: { Authorization: `Bearer ${token}` }
    })
    if (res.data.code === 200) {
      this.setData({
        regList: res.data.data.records || [],
        showRegList: true
      })
    } else {
      wx.showToast({ title: res.data.message || '获取报名列表失败', icon: 'none' })
    }
  } catch (err) {
    wx.showToast({ title: '获取报名列表失败', icon: 'none' })
  }
},

onCloseRegList() {
  this.setData({ showRegList: false })
},
```

- [ ] **Step 4: 提交**

```bash
git add miniprogram/src/pages/activity-detail/index.js
git commit -m "feat(miniprogram): add organizer registration list view in activity detail"
```

---

## Task 8: 小程序 - 活动详情页 WXML 新增组织者入口和报名弹窗

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.wxml`

- [ ] **Step 1: 在"活动标签"section之后（`</view>` 闭合前）新增组织者入口**

在 `</view>` (section标签闭合) 后面，报名信息 section 之前，新增：
```xml
  <!-- 组织者查看报名入口 -->
  <view class="section" wx:if="{{activity && currentUserId && activity.organizerId === currentUserId}}">
    <view class="section-title">管理功能</view>
    <button class="reg-list-btn" bindtap="onViewRegistrations" type="primary">查看报名列表</button>
  </view>

  <!-- 报名列表弹窗 -->
  <view wx:if="{{showRegList}}" class="reg-list-mask" bindtap="onCloseRegList">
    <view class="reg-list-panel" catchtap="">
      <view class="reg-list-header">
        <text class="reg-list-title">报名列表</text>
        <text class="reg-list-close" bindtap="onCloseRegList">✕</text>
      </view>
      <scroll-view scroll-y class="reg-list-scroll">
        <view wx:if="{{regList.length === 0}}" class="reg-list-empty">暂无报名信息</view>
        <view wx:else>
          <view class="reg-item-row header-row">
            <text class="reg-col">昵称</text>
            <text class="reg-col">手机号</text>
            <text class="reg-col">报名时间</text>
            <text class="reg-col">状态</text>
          </view>
          <view wx:for="{{regList}}" wx:key="id" class="reg-item-row">
            <text class="reg-col">{{item.nickname || '-'}}</text>
            <text class="reg-col">{{item.phone || '-'}}</text>
            <text class="reg-col">{{item.registrationTime}}</text>
            <text class="reg-col">
              <text wx:if="{{item.status === 1}}" class="status-tag primary">已报名</text>
              <text wx:elif="{{item.status === 2}}" class="status-tag success">已签到</text>
              <text wx:elif="{{item.status === 3}}" class="status-tag info">已取消</text>
              <text wx:else class="status-tag">未知</text>
            </text>
          </view>
        </view>
      </scroll-view>
    </view>
  </view>
```

- [ ] **Step 2: 提交**

```bash
git add miniprogram/src/pages/activity-detail/index.wxml
git commit -m "feat(miniprogram): add organizer registration list button and popup in activity detail"
```

---

## Task 9: 小程序 - 活动详情页 WXSS 新增弹窗样式

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.wxss`

- [ ] **Step 1: 在文件末尾新增样式**

```wxss
/* 组织者报名列表按钮 */
.reg-list-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  border-radius: 8rpx;
  font-size: 28rpx;
  height: 80rpx;
  line-height: 80rpx;
  margin-top: 16rpx;
}

/* 报名列表弹窗 */
.reg-list-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 999;
  display: flex;
  align-items: flex-end;
}

.reg-list-panel {
  width: 100%;
  max-height: 70vh;
  background: #fff;
  border-radius: 24rpx 24rpx 0 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.reg-list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 30rpx;
  border-bottom: 1rpx solid #eee;
}

.reg-list-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
}

.reg-list-close {
  font-size: 40rpx;
  color: #999;
  padding: 0 10rpx;
}

.reg-list-scroll {
  flex: 1;
  max-height: 60vh;
  padding: 0 20rpx 30rpx;
}

.reg-list-empty {
  text-align: center;
  padding: 60rpx 0;
  color: #999;
  font-size: 28rpx;
}

.reg-item-row {
  display: flex;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #f0f0f0;
  font-size: 24rpx;
  color: #666;
}

.header-row {
  font-weight: bold;
  color: #333;
  background: #f5f7fa;
  border-radius: 8rpx;
  padding: 16rpx 0;
  margin-top: 16rpx;
}

.reg-col {
  flex: 1;
  text-align: center;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reg-col:last-child {
  flex: 0.8;
}

.status-tag {
  display: inline-block;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
}

.status-tag.primary {
  background: #e8f4ff;
  color: #1890ff;
}

.status-tag.success {
  background: #e8f8f0;
  color: #52c41a;
}

.status-tag.info {
  background: #f5f5f5;
  color: #999;
}
```

- [ ] **Step 2: 提交**

```bash
git add miniprogram/src/pages/activity-detail/index.wxss
git commit -m "feat(miniprogram): add registration list popup styles in activity detail"
```

---

## Task 10: 整体测试

- [ ] **Step 1: 后端启动测试**

启动后端后，用 organizer 账号调用：
```bash
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/registrations/activity/1
```
预期：返回报名列表（带 username, nickname, phone）

用非组织者账号调用：
预期：返回"无权限查看该活动的报名列表"

- [ ] **Step 2: Web 端测试**

登录 Web 端，进入活动管理页，点击某活动的"报名"按钮，预期：弹窗显示用户名/昵称/手机号

- [ ] **Step 3: 小程序测试**

以组织者身份进入活动详情页，预期：显示"查看报名列表"按钮，点击后弹出报名用户信息

- [ ] **Step 4: 提交全部更改**

```bash
git add -A
git commit -m "feat: complete organizer registration list feature

- Backend: RegistrationVO, JOIN query, permission check
- Web: show full user info in registration dialog
- Miniprogram: add organizer registration list entry in activity detail

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

## 自查清单

- [ ] RegistrationVO 字段与 Registration 实体一致（id, activityId, userId 等）
- [ ] Mapper JOIN 查询左联 sys_user 处理用户不存在情况
- [ ] 权限校验覆盖：活动不存在 / 非组织者非管理员
- [ ] Web 端报名列表弹窗列宽够用，不溢出
- [ ] 小程序弹窗用 catchtap 阻止冒泡关闭
- [ ] 小程序 organizerId 比较时类型一致（都是 Number）
- [ ] 小程序报名列表弹窗在 iPhone 等有底部安全区的设备上正常显示
