package com.example.admin.controller;

import com.example.admin.common.PageResult;
import com.example.admin.common.Result;
import com.example.admin.dto.ActivityDTO;
import com.example.admin.entity.Activity;
import com.example.admin.service.ActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping
    public Result<PageResult<Activity>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer status) {
        return Result.success(activityService.list(page, size, keyword, type, status));
    }

    @GetMapping("/recommended")
    public Result<List<Activity>> recommended() {
        return Result.success(activityService.getRecommended());
    }

    @GetMapping("/upcoming")
    public Result<List<Activity>> upcoming() {
        return Result.success(activityService.getUpcoming());
    }

    @GetMapping("/organizer/{organizerId}")
    public Result<List<Activity>> byOrganizer(@PathVariable Long organizerId) {
        return Result.success(activityService.getByOrganizer(organizerId));
    }

    @GetMapping("/{id}")
    public Result<Activity> getById(@PathVariable Long id) {
        return Result.success(activityService.getById(id));
    }

    @GetMapping("/{id}/checkin-qrcode")
    public void getCheckinQrcode(@PathVariable Long id, HttpServletResponse response) {
        byte[] qrcode = activityService.generateCheckinQrcode(id);
        response.setContentType("image/png");
        response.setStatus(HttpStatus.OK.value());
        try {
            response.getOutputStream().write(qrcode);
            response.getOutputStream().flush();
        } catch (Exception e) {
            throw new RuntimeException("Failed to write QR code to response", e);
        }
    }

    @PostMapping
    public Result<Void> create(@RequestBody ActivityDTO dto) {
        activityService.create(dto);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ActivityDTO dto) {
        activityService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        activityService.delete(id);
        return Result.success();
    }
}
