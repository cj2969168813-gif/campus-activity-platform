package com.example.admin.controller;

import com.example.admin.dto.LoginDTO;
import com.example.admin.dto.UserDTO;
import com.example.admin.common.Result;
import com.example.admin.service.AuthService;
import com.example.admin.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        return authService.login(dto);
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody UserDTO dto) {
        return authService.register(dto);
    }

    @GetMapping("/userinfo")
    public Result<?> getUserInfo() {
        return authService.getUserInfo();
    }

    @PostMapping("/logout")
    public Result<?> logout() {
        return Result.success("Logout successful");
    }
}
