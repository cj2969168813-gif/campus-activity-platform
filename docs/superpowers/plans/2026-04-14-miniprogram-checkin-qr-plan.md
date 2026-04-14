# 小程序扫码签到功能实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现小程序扫码签到功能，包括后端生成活动签到二维码接口和用户扫码签到接口

**Architecture:**
- 后端新增两个接口：`GET /api/activities/{id}/checkin-qrcode` 生成签到二维码，`POST /api/registrations/scan-checkin` 处理扫码签到
- QR码内容格式：`CHECKIN:{activityId}:{timestamp}:{signature}`，签名使用JWT密钥的HMAC-SHA256，有效期30秒
- 小程序活动详情页在已报名状态下显示签到按钮，用户扫码后自动完成签到

**Tech Stack:** SpringBoot + Hutool QRCodeUtil + 微信小程序 wx.scanCode

---

## 文件变更总览

| 文件 | 操作 |
|------|------|
| `backend/src/main/java/com/example/admin/controller/ActivityController.java` | 修改 |
| `backend/src/main/java/com/example/admin/service/ActivityService.java` | 修改 |
| `backend/src/main/java/com/example/admin/controller/RegistrationController.java` | 修改 |
| `backend/src/main/java/com/example/admin/service/RegistrationService.java` | 修改 |
| `miniprogram/src/pages/activity-detail/index.js` | 修改 |
| `miniprogram/src/pages/activity-detail/index.wxml` | 修改 |
| `miniprogram/src/pages/activity-detail/index.wxss` | 修改 |

---

## Task 1: 后端 - ActivityController 新增加签到二维码接口

**Files:**
- Modify: `backend/src/main/java/com/example/admin/controller/ActivityController.java`

- [ ] **Step 1: 添加 import 和新接口**

在 `ActivityController.java` 中添加以下 import：
```java
import cn.hutool.core.codec.Base64;
import com.example.admin.security.JwtTokenProvider;
import io.jsonwebtoken.security.Keys;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
```

在类末尾添加新接口（紧接在 `delete` 方法之后）：
```java
@GetMapping("/{id}/checkin-qrcode")
public void getCheckinQrcode(@PathVariable Long id) {
    activityService.generateCheckinQrcode(id);
}
```

完成后重新构建后端：`cd backend && mvn package -DskipTests`

---

## Task 2: 后端 - ActivityService 实现生成签到二维码逻辑

**Files:**
- Modify: `backend/src/main/java/com/example/admin/service/ActivityService.java`

- [ ] **Step 1: 添加 import**

在文件顶部添加：
```java
import cn.hutool.core.codec.Base64;
import cn.hutool.extra.qrcode.QrCodeUtil;
import cn.hutool.extra.qrcode.QrConfig;
import com.example.admin.config.JwtProperties;
import com.example.admin.entity.Registration;
import com.example.admin.mapper.RegistrationMapper;
import com.example.admin.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.LocalDateTime;
```

- [ ] **Step 2: 添加依赖和字段**

在类中添加：
```java
private final RegistrationMapper registrationMapper;
private final JwtProperties jwtProperties;
```

- [ ] **Step 3: 添加 generateCheckinQrcode 方法**

在类末尾添加（注意：需要同时添加私有方法 `getCurrentUserId` 和 `getSecretKey`）：
```java
public void generateCheckinQrcode(Long activityId) {
    // 验证组织者身份
    Activity activity = activityMapper.selectById(activityId);
    if (activity == null) {
        throw new BusinessException("Activity not found");
    }
    Long currentUserId = getCurrentUserId();
    if (!activity.getOrganizerId().equals(currentUserId)) {
        throw new BusinessException("Only organizer can generate checkin QR code");
    }

    // 生成签名
    long timestamp = System.currentTimeMillis();
    String content = activityId + ":" + timestamp;
    String signature = hmacSha256(content, getSecretKey());

    // 生成二维码内容
    String qrContent = "CHECKIN:" + activityId + ":" + timestamp + ":" + signature;

    // 生成二维码图片并直接输出
    byte[] qrBytes = QrCodeUtil.generatePng(qrContent, new QrConfig(300, 300));

    // 写入响应
    javax.servlet.http.HttpServletResponse response = getResponse();
    response.setContentType("image/png");
    response.setHeader("Content-Disposition", "inline");
    response.getOutputStream().write(qrBytes);
    response.getOutputStream().flush();
}

private String hmacSha256(String data, String secret) {
    try {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKeySpec);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    } catch (Exception e) {
        throw new RuntimeException("Failed to generate signature", e);
    }
}

private String getSecretKey() {
    return jwtProperties.getSecret();
}

private Long getCurrentUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
        return ((LoginUser) authentication.getPrincipal()).getUserId();
    }
    throw new BusinessException("User not authenticated");
}

private javax.servlet.http.HttpServletResponse getResponse() {
    return ((org.springframework.web.context.request.ServletRequestAttributes)
        org.springframework.web.context.support.WebApplicationContextUtils
            .getRequiredWebApplicationContext(org.springframework.web.context.ContextLoader.listenerRetriever)
            .getBean("dynamicAttribute", org.springframework.web.context.request)
    ).getResponse();
}
```

**注意：** ActivityService 是 Service 层不是 Controller 层，直接操作 HttpServletResponse 不合适。上述实现在 Task 3 中改进，将 QR 生成逻辑放在 Controller 层。

---

## Task 3: 重构 - 将 QR 生成移到 Controller 层

由于 Service 层不应直接操作 HttpServletResponse，重新设计方案：

**修改策略：**
- `ActivityService.generateCheckinQrcode` 返回 `byte[]`（QR图片字节数组）
- `ActivityController.getCheckinQrcode` 负责写入响应

- [ ] **Step 1: 重写 ActivityService.generateCheckinQrcode 方法**

替换 Task 2 添加的方法为：
```java
public byte[] generateCheckinQrcode(Long activityId) {
    // 验证活动存在
    Activity activity = activityMapper.selectById(activityId);
    if (activity == null) {
        throw new BusinessException("Activity not found");
    }

    // 生成签名
    long timestamp = System.currentTimeMillis();
    String content = activityId + ":" + timestamp;
    String signature = hmacSha256(content, jwtProperties.getSecret());

    // 生成二维码内容
    String qrContent = "CHECKIN:" + activityId + ":" + timestamp + ":" + signature;

    // 生成二维码图片
    return QrCodeUtil.generatePng(qrContent, new QrConfig(300, 300));
}

private String hmacSha256(String data, String secret) {
    try {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKeySpec);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    } catch (Exception e) {
        throw new RuntimeException("Failed to generate signature", e);
    }
}
```

- [ ] **Step 2: 更新 ActivityController.getCheckinQrcode 方法**

替换 Task 1 添加的接口为：
```java
@GetMapping("/{id}/checkin-qrcode")
public void getCheckinQrcode(@PathVariable Long id, HttpServletResponse response) {
    try {
        byte[] qrBytes = activityService.generateCheckinQrcode(id);
        response.setContentType("image/png");
        response.setHeader("Content-Disposition", "inline");
        response.getOutputStream().write(qrBytes);
        response.getOutputStream().flush();
    } catch (BusinessException e) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }
}
```

添加必要的 import：
```java
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
```

完成后重新构建后端

---

## Task 4: 后端 - RegistrationController 新增扫码签到接口

**Files:**
- Modify: `backend/src/main/java/com/example/admin/controller/RegistrationController.java`

- [ ] **Step 1: 添加 import**

```java
import com.example.admin.common.BusinessException;
import cn.hutool.core.codec.Base64;
import io.jsonwebtoken.security.Keys;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
```

- [ ] **Step 2: 添加 scanCheckin 接口**

在 `checkin` 方法之后添加：
```java
@PostMapping("/scan-checkin")
public Result<Void> scanCheckin(@RequestBody Map<String, Object> params) {
    Long activityId = Long.valueOf(params.get("activityId").toString());
    long timestamp = Long.valueOf(params.get("timestamp").toString());
    String signature = params.get("signature").toString();

    // 验证时间戳（30秒内有效）
    long currentTime = System.currentTimeMillis();
    if (currentTime - timestamp > 30000) {
        throw new BusinessException("签到码已过期，请重新扫码");
    }

    // 验证签名
    String content = activityId + ":" + timestamp;
    String expectedSignature = hmacSha256(content, jwtProperties.getSecret());
    if (!signature.equals(expectedSignature)) {
        throw new BusinessException("无效的签到码");
    }

    // 执行业务签到
    registrationService.scanCheckin(activityId);
    return Result.success();
}

private String hmacSha256(String data, String secret) {
    try {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        mac.init(secretKeySpec);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    } catch (Exception e) {
        throw new RuntimeException("Failed to generate signature", e);
    }
}
```

- [ ] **Step 3: 添加依赖字段**

在类中添加：
```java
private final com.example.admin.config.JwtProperties jwtProperties;
```

同时在构造函数中通过 `@RequiredArgsConstructor` 自动注入（确保类上有此注解）。

完成后重新构建后端

---

## Task 5: 后端 - RegistrationService 实现 scanCheckin 业务逻辑

**Files:**
- Modify: `backend/src/main/java/com/example/admin/service/RegistrationService.java`

- [ ] **Step 1: 添加 scanCheckin 方法**

在 `checkin` 方法之后添加：
```java
@Transactional
public void scanCheckin(Long activityId) {
    Long userId = getCurrentUserId();

    // 查找用户对该活动的报名记录
    Registration registration = registrationMapper.selectOne(
        new LambdaQueryWrapper<Registration>()
            .eq(Registration::getActivityId, activityId)
            .eq(Registration::getUserId, userId)
            .eq(Registration::getStatus, 1)  // 只能签到已报名的
    );

    if (registration == null) {
        throw new BusinessException("您尚未报名该活动");
    }

    if (registration.getStatus() == 2) {
        throw new BusinessException("您已签到");
    }

    // 更新为已签到状态
    registration.setStatus(2);
    registration.setCheckinTime(LocalDateTime.now());
    registrationMapper.updateById(registration);
}

private Long getCurrentUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
        return ((LoginUser) authentication.getPrincipal()).getUserId();
    }
    throw new BusinessException("User not authenticated");
}
```

- [ ] **Step 2: 添加缺失的 import**

```java
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.example.admin.security.LoginUser;
```

完成后重新构建后端

---

## Task 6: 小程序 - 活动详情页添加签到按钮 UI

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.wxml`

- [ ] **Step 1: 在报名按钮下方添加签到按钮**

找到报名按钮（`bindtap="onRegister"` 的 view），在其后添加：
```xml
<!-- 签到按钮（已报名状态显示） -->
<view class="checkin-section" wx:if="{{registrationStatus === 1}}">
  <button class="checkin-btn" bindtap="onCheckin" type="primary">签到</button>
</view>

<!-- 已签到状态显示 -->
<view class="checked-in-section" wx:if="{{registrationStatus === 2}}">
  <button class="checked-in-btn" type="default" disabled>已签到</button>
</view>
```

---

## Task 7: 小程序 - 活动详情页添加签到样式

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.wxss`

- [ ] **Step 1: 添加签到按钮样式**

在文件末尾添加：
```css
.checkin-section {
  margin-top: 20rpx;
}

.checkin-btn {
  background-color: #07c160;
  color: #fff;
  border-radius: 8rpx;
  font-size: 28rpx;
  padding: 20rpx 0;
}

.checked-in-section {
  margin-top: 20rpx;
}

.checked-in-btn {
  background-color: #e6e6e6;
  color: #999;
  border-radius: 8rpx;
  font-size: 28rpx;
  padding: 20rpx 0;
}
```

---

## Task 8: 小程序 - 活动详情页添加签到逻辑

**Files:**
- Modify: `miniprogram/src/pages/activity-detail/index.js`

- [ ] **Step 1: 添加 request import**

在文件顶部找到：
```javascript
const { get, post } = require('../../utils/request')
```

添加 `post` 到 import（如果还没有）

- [ ] **Step 2: 添加签到方法**

在 `onRegister` 方法之后添加：
```javascript
onCheckin() {
  wx.scanCode({
    success: (res) => {
      const qrContent = res.result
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

      this.doScanCheckin(activityId, timestamp, signature)
    },
    fail: () => {
      wx.showToast({ title: '扫码失败', icon: 'none' })
    }
  })
},

async doScanCheckin(activityId, timestamp, signature) {
  try {
    await post('/registrations/scan-checkin', {
      activityId,
      timestamp,
      signature
    })
    wx.showToast({ title: '签到成功', icon: 'success' })
    this.checkRegistration(activityId)
  } catch (err) {
    wx.showToast({ title: err.message || '签到失败', icon: 'none' })
  }
}
```

- [ ] **Step 3: 在 activity-detail/index.js 顶部添加 post 引用**

确认文件顶部有：
```javascript
const { get, post } = require('../../utils/request')
```

如果只有 `get`，改为 `const { get, post } = require('../../utils/request')`

---

## Task 9: 测试验证

- [ ] **Step 1: 启动后端**

```bash
cd backend
mvn package -DskipTests
java -jar target/admin-system-1.0.0.jar
```

- [ ] **Step 2: 测试生成签到二维码接口**

使用 Postman 或浏览器访问：
`GET http://localhost:8080/api/activities/1/checkin-qrcode`

使用 organizer 账号（organizerId=1）登录后的 token，在 Header 添加：
`Authorization: Bearer <token>`

应返回一张 PNG 二维码图片

- [ ] **Step 3: 测试扫码签到接口**

用 Postman 发送：
```
POST http://localhost:8080/api/registrations/scan-checkin
Content-Type: application/json
Authorization: Bearer <token>

{
  "activityId": 1,
  "timestamp": <从二维码中解析出的timestamp>,
  "signature": "<从二维码中解析出的signature>"
}
```

预期：返回签到成功

- [ ] **Step 4: 测试小程序签到流程**

1. 用 organizer 账号登录小程序
2. 进入活动详情页，点击生成签到二维码（如果组织了者界面需要额外添加此按钮）
3. 用普通用户账号登录
4. 进入同一活动详情页（需已报名）
5. 点击签到按钮，扫描二维码
6. 应显示"签到成功"

---

## 错误排查

- QR码生成失败：检查 Hutool QRCodeUtil 是否正确引入
- 签名验证失败：确保前后端使用相同的 secret 和算法
- 签到失败"您尚未报名"：确认用户已报名该活动且状态为1
- 小程序扫码无反应：检查 wx.scanCode 是否在真机上测试，开发者工具需开启调试