package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_user_interest")
public class UserInterest implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String tag;
    private Double weight;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
