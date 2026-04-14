package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.common.PageResult;
import com.example.admin.dto.RoleDTO;
import com.example.admin.entity.SysRole;
import com.example.admin.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    public Result<PageResult<SysRole>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String name) {
        return Result.success(roleService.list(page, size, name));
    }

    @GetMapping("/all")
    public Result<List<SysRole>> getAll() {
        return Result.success(roleService.getAll());
    }

    @GetMapping("/{id}")
    public Result<SysRole> getById(@PathVariable Long id) {
        return Result.success(roleService.getById(id));
    }

    @PostMapping
    public Result<?> create(@Valid @RequestBody RoleDTO dto) {
        roleService.create(dto);
        return Result.success("Role created successfully");
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody RoleDTO dto) {
        roleService.update(id, dto);
        return Result.success("Role updated successfully");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success("Role deleted successfully");
    }
}
