package com.example.admin.entity;

import lombok.Data;

@Data
public class ColumnEntity {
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
