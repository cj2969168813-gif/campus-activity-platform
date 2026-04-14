package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_recommendation_log")
public class RecommendationLog implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long activityId;
    private String recommendationType;
    private Double score;
    private Integer position;
    private Integer isClicked;
    private Integer isRegistered;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
