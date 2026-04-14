package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.common.PageResult;
import com.example.admin.dto.DictDTO;
import com.example.admin.entity.SysDict;
import com.example.admin.service.DictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dicts")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping
    public Result<PageResult<SysDict>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String label) {
        return Result.success(dictService.list(page, size, type, label));
    }

    @GetMapping("/types")
    public Result<List<String>> getTypes() {
        return Result.success(dictService.getTypes());
    }

    @GetMapping("/type/{type}")
    public Result<List<SysDict>> getByType(@PathVariable String type) {
        return Result.success(dictService.getByType(type));
    }

    @GetMapping("/{id}")
    public Result<SysDict> getById(@PathVariable Long id) {
        return Result.success(dictService.getById(id));
    }

    @PostMapping
    public Result<?> create(@Valid @RequestBody DictDTO dto) {
        dictService.create(dto);
        return Result.success("Dict created successfully");
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody DictDTO dto) {
        dictService.update(id, dto);
        return Result.success("Dict updated successfully");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        dictService.delete(id);
        return Result.success("Dict deleted successfully");
    }
}
