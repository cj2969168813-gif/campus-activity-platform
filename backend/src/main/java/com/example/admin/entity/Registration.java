package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_registration")
public class Registration implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private Long userId;
    private Integer status;
    private LocalDateTime registrationTime;
    private LocalDateTime cancelTime;
    private LocalDateTime checkinTime;
    private String checkinCode;
    private String remarks;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
