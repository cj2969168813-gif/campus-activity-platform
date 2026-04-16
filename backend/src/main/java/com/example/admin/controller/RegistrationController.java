package com.example.admin.controller;

import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.RegistrationVO;
import com.example.admin.dto.UserRegistrationVO;
import com.example.admin.common.Result;
import com.example.admin.config.JwtProperties;
import com.example.admin.dto.RegistrationDTO;
import com.example.admin.entity.Registration;
import com.example.admin.security.LoginUser;
import com.example.admin.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;
    private final JwtProperties jwtProperties;

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
            return ((LoginUser) authentication.getPrincipal()).getUserId();
        }
        throw new RuntimeException("User not authenticated");
    }

    @GetMapping
    public Result<PageResult<Registration>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long activityId,
            @RequestParam(required = false) Long userId) {
        return Result.success(registrationService.list(page, size, activityId, userId));
    }

    @GetMapping("/user/{userId}")
    public Result<List<Registration>> userRegistrations(@PathVariable Long userId) {
        return Result.success(registrationService.getUserRegistrations(userId));
    }

    @GetMapping("/user/{userId}/with-activity")
    public Result<List<UserRegistrationVO>> userRegistrationsWithActivity(@PathVariable Long userId) {
        return Result.success(registrationService.getUserRegistrationsWithActivity(userId));
    }

    @GetMapping("/activity/{activityId}")
    public Result<PageResult<RegistrationVO>> activityRegistrations(
            @PathVariable Long activityId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(registrationService.getActivityRegistrationsWithAuth(activityId, page, size));
    }

    @PostMapping
    public Result<Void> register(@RequestBody RegistrationDTO dto) {
        Long userId = getCurrentUserId();
        registrationService.register(dto.getActivityId(), userId, dto.getRemarks());
        return Result.success();
    }

    @DeleteMapping("/cancel")
    public Result<Void> cancel(@RequestParam Long activityId) {
        Long userId = getCurrentUserId();
        registrationService.cancel(activityId, userId);
        return Result.success();
    }

    @PostMapping("/checkin")
    public Result<Void> checkin(@RequestParam Long activityId, @RequestParam String checkinCode) {
        Long userId = getCurrentUserId();
        registrationService.checkin(activityId, checkinCode, userId);
        return Result.success();
    }

    @PostMapping("/scan-checkin")
    public Result<Void> scanCheckin(@RequestBody Map<String, Object> params) {
        Long activityId = Long.valueOf(params.get("activityId").toString());
        Long timestamp = Long.valueOf(params.get("timestamp").toString());
        String signature = params.get("signature").toString();

        // Verify timestamp
        long currentTime = System.currentTimeMillis();
        if (currentTime - timestamp > 30000) {
            throw new BusinessException("签到码已过期，请重新扫码");
        }

        // Verify signature
        String expectedSignature = hmacSha256(activityId + ":" + timestamp, jwtProperties.getSecret());
        if (!expectedSignature.equals(signature)) {
            throw new BusinessException("无效的签到码");
        }

        registrationService.scanCheckin(activityId);
        return Result.success();
    }

    private String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hmacBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("签名验证失败");
        }
    }
}
