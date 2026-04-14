package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("c_dynamic_qr")
public class DynamicQr implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private String qrContent;
    private LocalDateTime validStart;
    private LocalDateTime validEnd;
    private String currentSignature;
    private Integer refreshInterval;
    private Integer isActive;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
