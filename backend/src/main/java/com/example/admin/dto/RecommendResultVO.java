package com.example.admin.dto;

import com.example.admin.entity.Activity;
import lombok.Data;

@Data
public class RecommendResultVO {
    private Activity activity;
    private String reason;        // AI生成的推荐理由
    private Double score;         // 推荐评分
    private String recommendType;  // 推荐类型: collaborative/content/hybrid

    public RecommendResultVO() {}

    public RecommendResultVO(Activity activity, String reason, Double score, String recommendType) {
        this.activity = activity;
        this.reason = reason;
        this.score = score;
        this.recommendType = recommendType;
    }
}
