package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_dict")
public class SysDict implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String type;
    private String code;
    private String label;
    private String value;
    private Integer sort;
    private Integer status;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
