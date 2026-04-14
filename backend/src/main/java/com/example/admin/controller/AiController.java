package com.example.admin.controller;

import com.example.admin.common.Result;
import com.example.admin.service.AiGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiGenerationService aiGenerationService;

    @PostMapping("/summary")
    public Result<String> generateSummary(@RequestParam String content) {
        return Result.success(aiGenerationService.generateSummary(content));
    }

    @PostMapping("/poster-prompt")
    public Result<Map<String, String>> generatePosterPrompt(
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String activityType) {
        return Result.success(aiGenerationService.generatePosterPrompt(title, summary, activityType));
    }

    @PostMapping("/qr-content")
    public Result<String> generateQrContent(
            @RequestParam Long activityId,
            @RequestParam Long userId) {
        return Result.success(aiGenerationService.generateQrContent(activityId, userId));
    }

    @PostMapping("/validate-qr")
    public Result<Boolean> validateQr(@RequestParam String content) {
        return Result.success(aiGenerationService.validateQrContent(content));
    }

    @PostMapping("/save-record")
    public Result<Void> saveRecord(
            @RequestParam Long activityId,
            @RequestParam String type,
            @RequestParam String input,
            @RequestParam String output,
            @RequestParam(required = false) String prompt) {
        aiGenerationService.saveGenerationRecord(activityId, type, input, output, prompt);
        return Result.success();
    }
}
