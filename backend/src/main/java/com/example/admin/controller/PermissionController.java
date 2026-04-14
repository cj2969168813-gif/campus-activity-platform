package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.dto.PermissionDTO;
import com.example.admin.entity.SysPermission;
import com.example.admin.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping("/tree")
    public Result<List<SysPermission>> tree() {
        return Result.success(permissionService.tree());
    }

    @GetMapping
    public Result<List<SysPermission>> list() {
        return Result.success(permissionService.list());
    }

    @GetMapping("/{id}")
    public Result<SysPermission> getById(@PathVariable Long id) {
        return Result.success(permissionService.getById(id));
    }

    @PostMapping
    public Result<?> create(@Valid @RequestBody PermissionDTO dto) {
        permissionService.create(dto);
        return Result.success("Permission created successfully");
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody PermissionDTO dto) {
        permissionService.update(id, dto);
        return Result.success("Permission updated successfully");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        permissionService.delete(id);
        return Result.success("Permission deleted successfully");
    }
}
