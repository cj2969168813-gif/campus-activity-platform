package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.common.PageResult;
import com.example.admin.entity.SysLog;
import com.example.admin.service.LogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogController {

    private final LogService logService;

    @GetMapping
    public Result<PageResult<SysLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String module) {
        return Result.success(logService.list(page, size, username, module));
    }

    @GetMapping("/{id}")
    public Result<SysLog> getById(@PathVariable Long id) {
        return Result.success(logService.getById(id));
    }
}
