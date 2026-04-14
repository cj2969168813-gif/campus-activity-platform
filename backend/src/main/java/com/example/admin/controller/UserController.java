package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.common.PageResult;
import com.example.admin.dto.UserDTO;
import com.example.admin.entity.SysUser;
import com.example.admin.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public Result<PageResult<SysUser>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username) {
        return Result.success(userService.list(page, size, username));
    }

    @GetMapping("/{id}")
    public Result<SysUser> getById(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }

    @PostMapping
    public Result<?> create(@Valid @RequestBody UserDTO dto) {
        userService.create(dto);
        return Result.success("User created successfully");
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody UserDTO dto) {
        userService.update(id, dto);
        return Result.success("User updated successfully");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.success("User deleted successfully");
    }

    @PutMapping("/{id}/password")
    public Result<?> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> params) {
        String password = params.get("password");
        userService.resetPassword(id, password);
        return Result.success("Password reset successfully");
    }

    @GetMapping("/{id}/roles")
    public Result<List<String>> getRoles(@PathVariable Long id) {
        return Result.success(userService.getRoles(id));
    }
}
