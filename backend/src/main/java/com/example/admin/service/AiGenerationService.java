package com.example.admin.service;

import com.example.admin.entity.AiGeneration;
import com.example.admin.mapper.AiGenerationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * AI Generation Service
 * Currently stub implementation - returns placeholder results
 * Full implementation would integrate with LLM APIs (GPT/LLaMA/ChatGLM)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiGenerationService {

    private final AiGenerationMapper aiGenerationMapper;

    /**
     * Generate activity summary using LLM
     * Currently returns placeholder - actual implementation would call LLM API
     */
    public String generateSummary(String content) {
        log.info("Generating summary for content length: {}", content != null ? content.length() : 0);

        // TODO: Integrate with LLM API
        // In production, would call OpenAI/Claude/LLaMA API
        String summary = "[AI摘要] 本活动内容丰富，涵盖多方面内容，适合广大学子参与...";

        return summary;
    }

    /**
     * Generate poster prompt for image generation
     * Returns prompt template - actual image generation would use Stable Diffusion/Midjourney
     */
    public Map<String, String> generatePosterPrompt(String title, String summary, String activityType) {
        log.info("Generating poster prompt for: {}", title);

        Map<String, String> result = new HashMap<>();

        // Generate prompt for image generation model
        String prompt = String.format(
            "Design a vibrant campus activity poster for: %s. " +
            "Style: modern, energetic, suitable for university students. " +
            "Include activity type: %s. " +
            "Make it eye-catching with dynamic composition.",
            title, activityType != null ? activityType : "general"
        );

        String negativePrompt = "blurry, low quality, text heavy, cluttered";

        result.put("prompt", prompt);
        result.put("negativePrompt", negativePrompt);
        result.put("placeholderUrl", "https://example.com/generated-poster-placeholder.jpg");

        return result;
    }

    /**
     * Generate dynamic QR code content
     * Includes signature for anti-forgery
     */
    public String generateQrContent(Long activityId, Long userId) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = UUID.randomUUID().toString().substring(0, 8);

        // In production, would use proper signature with secret key
        String signature = generateSignature(activityId, userId, timestamp, nonce);

        return String.format("campus:checkin:%d:%d:%s:%s:%s",
            activityId, userId, timestamp, nonce, signature);
    }

    /**
     * Validate QR code signature
     */
    public boolean validateQrContent(String content) {
        if (content == null || !content.startsWith("campus:checkin:")) {
            return false;
        }

        String[] parts = content.split(":");
        if (parts.length != 6) {
            return false;
        }

        try {
            Long activityId = Long.parseLong(parts[1]);
            Long userId = Long.parseLong(parts[2]);
            String timestamp = parts[3];
            String nonce = parts[4];
            String signature = parts[5];

            // Check timestamp validity (5 minutes)
            long qrTime = Long.parseLong(timestamp);
            long currentTime = System.currentTimeMillis();
            if (currentTime - qrTime > 5 * 60 * 1000) {
                log.warn("QR code expired: {}", content);
                return false;
            }

            // Validate signature
            String expectedSignature = generateSignature(activityId, userId, timestamp, nonce);
            return expectedSignature.equals(signature);

        } catch (Exception e) {
            log.error("QR validation error: {}", e.getMessage());
            return false;
        }
    }

    private String generateSignature(Long activityId, Long userId, String timestamp, String nonce) {
        // Simplified signature - in production use HMAC-SHA256
        String data = activityId + ":" + userId + ":" + timestamp + ":" + nonce + ":campus-secret";
        return UUID.nameUUIDFromBytes(data.getBytes()).toString().substring(0, 8);
    }

    /**
     * Save generation record
     */
    public void saveGenerationRecord(Long activityId, String type, String input, String output, String prompt) {
        AiGeneration record = new AiGeneration();
        record.setActivityId(activityId);
        record.setGenerationType(type);
        record.setInputData(input);
        record.setOutputData(output);
        record.setPromptText(prompt);
        record.setModelVersion("v1.0-stub");
        record.setStatus(1); // Success
        record.setCreateTime(LocalDateTime.now());
        aiGenerationMapper.insert(record);
    }
}
