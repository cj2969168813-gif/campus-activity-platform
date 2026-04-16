package com.example.admin.service;

import com.example.admin.dto.RecommendResultVO;
import com.example.admin.entity.Activity;
import com.example.admin.mapper.UserInterestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiReasonGenerator {

    private final MiniMaxApi miniMaxApi;
    private final UserInterestMapper userInterestMapper;

    /**
     * 为推荐结果生成AI理由
     */
    public void generateReasons(List<RecommendResultVO> results, Long userId) {
        if (results == null || results.isEmpty()) {
            return;
        }

        for (RecommendResultVO result : results) {
            try {
                String reason = miniMaxApi.generate(buildPrompt(userId, result.getActivity()));
                result.setReason(reason);
            } catch (Exception e) {
                log.warn("AI理由生成失败，使用模板: {}", e.getMessage());
                result.setReason(generateTemplateReason(userId, result.getActivity()));
            }
        }
    }

    private String buildPrompt(Long userId, Activity activity) {
        List<String> tags = userInterestMapper.selectTagsByUserId(userId);
        String userTags = tags.isEmpty() ? "暂无记录" : String.join("、", tags);

        return String.format("""
            你是一个校园活动推荐助手。请根据用户的兴趣画像，为推荐的活动生成一段简短的推荐理由。

            用户兴趣画像：
            - 兴趣标签：%s

            推荐的活动：
            - 活动名称：%s
            - 活动类型：%s
            - 活动标签：%s

            要求：
            - 30-50字左右
            - 口语化、亲切
            - 突出与用户兴趣的关联
            - 不要提及AI或算法

            推荐理由：
            """, userTags, activity.getTitle(),
            getTypeName(activity.getActivityType()),
            activity.getTags() != null ? activity.getTags() : "无");
    }

    private String getTypeName(String type) {
        if (type == null) return "其他";
        return switch (type) {
            case "academic" -> "学术讲座";
            case "art" -> "文艺活动";
            case "sports" -> "体育运动";
            case "volunteer" -> "志愿服务";
            case "tech" -> "科技创新";
            case "career" -> "职业发展";
            case "practice" -> "社会实践";
            default -> "其他";
        };
    }

    private String generateTemplateReason(Long userId, Activity activity) {
        List<String> tags = userInterestMapper.selectTagsByUserId(userId);
        if (tags.isEmpty()) {
            return "这是一个热门活动，推荐参加！";
        }
        return String.format("你平时喜欢%s类型的活动，这个「%s」与你兴趣相关，推荐参加！",
            getTypeName(activity.getActivityType()), activity.getTitle());
    }
}