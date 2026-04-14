package com.example.admin.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.json.JSONUtil;
import com.example.admin.entity.SysLog;
import com.example.admin.mapper.SysLogMapper;
import com.example.admin.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class LogAspect {

    private final SysLogMapper sysLogMapper;

    @Pointcut("execution(* com.example.admin.controller..*.*(..))")
    public void controllerPointcut() {}

    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        SysLog sysLog = new SysLog();
        sysLog.setCreateTime(LocalDateTime.now());

        if (request != null) {
            sysLog.setRequestUrl(request.getRequestURI());
            sysLog.setMethod(request.getMethod());
            sysLog.setIp(getIpAddress(request));
            sysLog.setLocation("");
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = signature.getName();
        sysLog.setModule(className);
        sysLog.setOperation(methodName);

        // Get username from security context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser) {
            LoginUser loginUser = (LoginUser) authentication.getPrincipal();
            sysLog.setUsername(loginUser.getUsername());
        }

        // Get parameters
        Object[] args = joinPoint.getArgs();
        if (args.length > 0) {
            String params = getParams(args);
            if (params.length() < 2000) {
                sysLog.setParams(params);
            } else {
                sysLog.setParams(params.substring(0, 2000));
            }
        }

        Object result = null;
        try {
            result = joinPoint.proceed();
            sysLog.setResult("Success");
        } catch (Exception e) {
            sysLog.setResult("Error: " + e.getMessage());
            throw e;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            sysLog.setDuration(duration);
            try {
                sysLogMapper.insert(sysLog);
            } catch (Exception e) {
                log.error("Failed to save log", e);
            }
        }

        return result;
    }

    private String getParams(Object[] args) {
        StringBuilder params = new StringBuilder();
        for (Object arg : args) {
            if (arg == null) continue;
            if (arg instanceof MultipartFile) continue;
            if (arg instanceof HttpServletRequest) continue;
            if (arg instanceof String || arg instanceof Number || arg instanceof Boolean) {
                params.append(arg.toString()).append(",");
            } else {
                try {
                    String json = JSONUtil.toJsonStr(arg);
                    params.append(json).append(",");
                } catch (Exception e) {
                    params.append(arg.toString()).append(",");
                }
            }
        }
        return params.toString();
    }

    private String getIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            ip = "127.0.0.1";
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
