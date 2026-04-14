package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_user_behavior")
public class UserBehavior implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long activityId;
    private String behaviorType;
    private String behaviorValue;
    private String context;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
