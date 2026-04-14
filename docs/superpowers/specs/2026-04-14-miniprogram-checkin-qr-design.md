# 小程序签到功能设计方案

> 最后更新: 2026/04/14

## 概述

实现小程序端扫码签到功能。用户通过扫描活动组织者展示的二维码完成活动签到。

## 签到流程

```
1. 组织者在小程序活动详情页点击"生成签到二维码"
2. 后端生成包含 activityId + 时间戳 + 签名的二维码
3. 组织者展示二维码供用户扫描
4. 用户在小程序活动详情页点击"签到"，调起相机扫描二维码
5. 后端验证签名和时间戳，找到用户报名记录，完成签到
```

---

## 后端改动

### 1. 新增接口：生成活动签到二维码

**接口**: `GET /api/activities/{activityId}/checkin-qrcode`

**权限**: 仅活动组织者可生成（organizerId == 当前登录用户）

**QR码内容格式**: `CHECKIN:{activityId}:{timestamp}:{signature}`

- `activityId`: 活动ID
- `timestamp`: 生成时间戳（毫秒），QR有效期30秒
- `signature`: HMAC-SHA256签名，防伪造

**签名算法**:
```
signature = HMAC-SHA256(activityId + ":" + timestamp, serverSecret)
```

serverSecret 使用 JWT 签名密钥（JwtTokenProvider 中的密钥）

**返回**: PNG 图片二进制流

---

### 2. 新增接口：扫码签到

**接口**: `POST /api/registrations/scan-checkin`

**请求体**:
```json
{
  "activityId": 123,
  "timestamp": 1713000000000,
  "signature": "abc123..."
}
```

**验证逻辑**:
1. 验证签名是否正确
2. 验证 timestamp 是否在30秒内
3. 获取当前登录用户（JWT）
4. 查询用户是否已报名该活动且状态为"已报名"(1)
5. 更新报名状态为"已签到"(2)

**返回**:
```json
{
  "code": 200,
  "msg": "签到成功",
  "data": null
}
```

**错误情况**:
- 签名无效: "无效的签到码"
- QR已过期: "签到码已过期，请重新扫码"
- 未报名: "您尚未报名该活动"
- 已签到: "您已签到"
- 活动未开始/已结束: "当前活动不在签到时间内"

---

### 3. 依赖

- Hutool 的 QRCodeUtil 生成二维码（已包含在 `hutool-all` 中）

---

## 小程序改动

### 页面: 活动详情页 (pages/activity-detail/)

**新增UI**:
- 已报名用户显示"签到"按钮（绿色）
- 按钮位于报名按钮下方

**签到流程**:
1. 用户点击"签到"按钮
2. 调用 `wx.scanCode` 调起相机扫描
3. 解析 QR 码内容，格式: `CHECKIN:{activityId}:{timestamp}:{signature}`
4. 提取 activityId，验证与当前页面活动ID一致
5. 调用 `POST /api/registrations/scan-checkin` 发送 activityId, timestamp, signature
6. 根据返回结果 showToast 提示成功/失败
7. 刷新页面更新状态

**代码示例**:
```javascript
onCheckin() {
  wx.scanCode({
    success: (res) => {
      const qrContent = res.result // "CHECKIN:123:1713000000000:signature"
      const parts = qrContent.split(':')
      if (parts[0] !== 'CHECKIN') {
        wx.showToast({ title: '无效的签到码', icon: 'none' })
        return
      }
      const activityId = parseInt(parts[1])
      const timestamp = parseInt(parts[2])
      const signature = parts[3]

      if (activityId !== this.data.activity.id) {
        wx.showToast({ title: '签到码与活动不匹配', icon: 'none' })
        return
      }

      this.doCheckin(activityId, timestamp, signature)
    },
    fail: () => {
      wx.showToast({ title: '扫码失败', icon: 'none' })
    }
  })
}

async doCheckin(activityId, timestamp, signature) {
  try {
    await post('/registrations/scan-checkin', {
      activityId, timestamp, signature
    })
    wx.showToast({ title: '签到成功', icon: 'success' })
    this.checkRegistration(activityId)
  } catch (err) {
    wx.showToast({ title: err.message || '签到失败', icon: 'none' })
  }
}
```

---

## 文件变更清单

### 后端

| 文件 | 操作 | 说明 |
|------|------|------|
| `controller/ActivityController.java` | 修改 | 新增 `getCheckinQrcode` 方法 |
| `service/ActivityService.java` | 修改 | 新增 `generateCheckinQrcode` 方法 |
| `controller/RegistrationController.java` | 修改 | 新增 `scanCheckin` 方法 |
| `service/RegistrationService.java` | 修改 | 新增 `scanCheckin` 业务逻辑 |

### 小程序

| 文件 | 操作 | 说明 |
|------|------|------|
| `pages/activity-detail/index.js` | 修改 | 新增签到按钮逻辑和扫码功能 |
| `pages/activity-detail/index.wxml` | 修改 | 新增签到按钮UI |
| `pages/activity-detail/index.wxss` | 修改 | 签到按钮样式 |

---

## 签到状态对应

| status | 含义 | 按钮显示 |
|--------|------|---------|
| 0 | 未报名 | 显示"报名"按钮 |
| 1 | 已报名 | 显示"签到"按钮 |
| 2 | 已签到 | 显示"已签到"（禁用） |
| 3 | 已取消 | 显示"重新报名"按钮 |

---

## 安全考虑

1. **QR码签名**: 使用 HMAC-SHA256 签名，防止伪造
2. **时效性**: QR码30秒内有效，防止旧码被滥用
3. **权限控制**: 只有活动的组织者才能生成签到二维码
4. **用户验证**: 签到时从 JWT 获取当前用户，自动关联报名记录