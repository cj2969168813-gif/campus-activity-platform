package com.example.admin.entity;

import lombok.Data;
import java.util.List;

@Data
public class TableEntity {
    private String tableName;
    private String tableComment;
    private String entityName;
    private String packageName;
    private String moduleName;
    private String businessName;
    private String functionName;
    private List<ColumnEntity> columns;
}
