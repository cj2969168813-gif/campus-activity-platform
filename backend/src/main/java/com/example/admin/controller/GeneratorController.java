package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.entity.TableEntity;
import com.example.admin.service.GeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.io.ByteArrayOutputStream;

@RestController
@RequestMapping("/api/generator")
@RequiredArgsConstructor
public class GeneratorController {

    private final GeneratorService generatorService;

    @GetMapping("/tables")
    public Result<List<TableEntity>> getTables() {
        return Result.success(generatorService.getTables());
    }

    @GetMapping("/table/{tableName}")
    public Result<TableEntity> getTableInfo(@PathVariable String tableName) {
        return Result.success(generatorService.getTableInfo(tableName));
    }

    @PostMapping("/generate")
    public Result<Map<String, String>> generate(@RequestBody TableEntity table) {
        Map<String, String> code = generatorService.generateCode(table);
        return Result.success(code);
    }
}
