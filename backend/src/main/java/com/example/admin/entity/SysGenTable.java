package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_gen_table")
public class SysGenTable implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tableName;
    private String tableComment;
    private String entityName;
    private String packageName;
    private String moduleName;
    private String businessName;
    private String functionName;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
