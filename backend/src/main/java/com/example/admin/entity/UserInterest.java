package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("c_user_interest")
public class UserInterest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String interestTag;
    private Double weight;
    private String source;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
