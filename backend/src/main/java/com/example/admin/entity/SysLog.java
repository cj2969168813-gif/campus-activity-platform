package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_log")
public class SysLog implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String module;
    private String operation;
    private String method;
    private String requestUrl;
    private String ip;
    private String location;
    private String params;
    private String result;
    private Long duration;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
