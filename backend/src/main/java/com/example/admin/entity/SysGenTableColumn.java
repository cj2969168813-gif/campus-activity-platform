package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;

@Data
@TableName("sys_gen_table_column")
public class SysGenTableColumn implements Serializable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tableId;
    private String columnName;
    private String columnComment;
    private String columnType;
    private String javaType;
    private String javaField;
    private Integer isPk;
    private Integer isRequired;
    private Integer isList;
    private Integer isForm;
    private String queryType;
    private String htmlType;
    private String dictType;
    private Integer sort;
}
