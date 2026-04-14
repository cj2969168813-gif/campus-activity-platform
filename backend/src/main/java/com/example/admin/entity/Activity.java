package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_activity")
public class Activity implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String coverImage;
    private String content;
    private String summary;
    private String posterUrl;
    private Long organizerId;
    private String activityType;
    private String location;
    private Integer maxParticipants;
    private Integer currentParticipants;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime registrationStart;
    private LocalDateTime registrationEnd;
    private Integer status;
    private Integer isRecommended;
    private Double recommendationScore;
    private String tags;
    private Integer viewCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
