package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_ai_generation")
public class AiGeneration implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private String generationType;
    private String inputData;
    private String outputData;
    private String promptText;
    private String modelVersion;
    private Integer status;
    private String errorMessage;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
