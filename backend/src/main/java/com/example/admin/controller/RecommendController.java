package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.dto.RecommendDTO;
import com.example.admin.dto.RecommendResultVO;
import com.example.admin.entity.Activity;
import com.example.admin.service.RecommendService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    @GetMapping
    public Result<List<Activity>> getRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false) Integer limit) {
        return Result.success(recommendService.getRecommendations(userId, limit));
    }

    @GetMapping("/enhanced")
    public Result<List<RecommendResultVO>> getEnhancedRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false) Integer limit) {
        return Result.success(recommendService.getEnhancedRecommendations(userId, limit));
    }

    @GetMapping("/similar/{activityId}")
    public Result<List<Activity>> similarActivities(
            @PathVariable Long activityId,
            @RequestParam(required = false) Integer limit) {
        return Result.success(recommendService.getSimilarActivities(activityId, limit));
    }

    @PostMapping("/behavior")
    public Result<Void> recordBehavior(@RequestBody RecommendDTO dto) {
        recommendService.recordBehavior(dto.getUserId(), dto.getActivityIds().get(0),
                dto.getRecommendType(), null);
        return Result.success();
    }

    @PostMapping("/feedback")
    public Result<Void> feedback(@RequestParam Long userId,
                                  @RequestParam Long activityId,
                                  @RequestParam boolean clicked,
                                  @RequestParam boolean registered) {
        recommendService.updateFeedback(userId, activityId, clicked, registered);
        return Result.success();
    }
}
