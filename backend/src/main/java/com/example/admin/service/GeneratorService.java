package com.example.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.example.admin.entity.ColumnEntity;
import com.example.admin.entity.TableEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GeneratorService {

    private final JdbcTemplate jdbcTemplate;

    public List<TableEntity> getTables() {
        String sql = "SHOW TABLE STATUS WHERE 1=1";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        List<TableEntity> tables = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            TableEntity table = new TableEntity();
            table.setTableName((String) row.get("Name"));
            table.setTableComment((String) row.get("Comment"));
            table.setEntityName(convertToJavaName(table.getTableName(), true));
            tables.add(table);
        }
        return tables;
    }

    public TableEntity getTableInfo(String tableName) {
        String sql = "SHOW TABLE STATUS WHERE NAME = ?";
        Map<String, Object> row = jdbcTemplate.queryForMap(sql, tableName);

        TableEntity table = new TableEntity();
        table.setTableName((String) row.get("Name"));
        table.setTableComment((String) row.get("Comment"));
        table.setEntityName(convertToJavaName(table.getTableName(), true));

        // Get columns
        List<ColumnEntity> columns = getColumns(tableName);
        table.setColumns(columns);

        return table;
    }

    public List<ColumnEntity> getColumns(String tableName) {
        String sql = "SHOW FULL COLUMNS FROM " + tableName;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        List<ColumnEntity> columns = new ArrayList<>();
        int sort = 0;
        for (Map<String, Object> row : rows) {
            ColumnEntity column = new ColumnEntity();
            String columnName = (String) row.get("Field");
            String columnType = (String) row.get("Type");
            String columnComment = (String) row.get("Comment");
            String isNullable = row.get("Null").toString();
            String key = (String) row.get("Key");

            column.setColumnName(columnName);
            column.setColumnComment(columnComment != null ? columnComment : columnName);
            column.setColumnType(columnType);
            column.setJavaField(convertToJavaName(columnName, false));
            column.setJavaType(getJavaType(columnType));
            column.setIsPk("PRI".equals(key) ? 1 : 0);
            column.setIsRequired("NO".equals(isNullable) ? 1 : 0);
            column.setIsList(1);
            column.setIsForm(1);
            column.setQueryType("EQ");
            column.setHtmlType("input");
            column.setSort(sort++);

            columns.add(column);
        }
        return columns;
    }

    private String convertToJavaName(String str, boolean capitalize) {
        if (str == null) return "";
        str = str.replaceAll("_", " ");
        str = cn.hutool.core.util.StrUtil.upperFirst(StrUtil.toCamelCase(str));
        if (!capitalize) {
            str = cn.hutool.core.util.StrUtil.lowerFirst(str);
        }
        return str.replaceAll("\\s+", "");
    }

    private String getJavaType(String columnType) {
        if (columnType.startsWith("varchar") || columnType.startsWith("text") ||
            columnType.startsWith("char") || columnType.startsWith("enum")) {
            return "String";
        } else if (columnType.startsWith("int") || columnType.startsWith("tinyint")) {
            return "Integer";
        } else if (columnType.startsWith("bigint")) {
            return "Long";
        } else if (columnType.startsWith("decimal") || columnType.startsWith("double")) {
            return "Double";
        } else if (columnType.startsWith("datetime") || columnType.startsWith("timestamp")) {
            return "LocalDateTime";
        } else if (columnType.startsWith("date")) {
            return "LocalDate";
        } else if (columnType.startsWith("bit") || columnType.startsWith("bool")) {
            return "Boolean";
        }
        return "String";
    }

    public Map<String, String> generateCode(TableEntity table) {
        Map<String, String> result = new HashMap<>();

        // Entity
        result.put("Entity.java", generateEntity(table));

        // Mapper
        result.put("Mapper.java", generateMapper(table));

        // Mapper XML
        result.put("Mapper.xml", generateMapperXml(table));

        // Service
        result.put("Service.java", generateService(table));

        // ServiceImpl
        result.put("ServiceImpl.java", generateServiceImpl(table));

        // Controller
        result.put("Controller.java", generateController(table));

        // Vue List
        result.put("index.vue", generateVueList(table));

        // Vue Form
        result.put("form.vue", generateVueForm(table));

        // Miniprogram List
        result.put("miniprogram/list.js", generateMiniprogramList(table));

        // Miniprogram Form
        result.put("miniprogram/form.js", generateMiniprogramForm(table));

        // SQL
        result.put("menu.sql", generateMenuSql(table));

        return result;
    }

    private String generateEntity(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example.admin.entity;\n\n");
        sb.append("import com.baomidou.mybatisplus.annotation.*;\n");
        sb.append("import lombok.Data;\n");
        sb.append("import java.io.Serializable;\n");
        sb.append("import java.time.LocalDateTime;\n\n");
        sb.append("@Data\n");
        sb.append("@TableName(\"").append(table.getTableName()).append("\")\n");
        sb.append("public class ").append(table.getEntityName()).append(" implements Serializable {\n");
        sb.append("    @TableId(type = IdType.AUTO)\n");

        for (ColumnEntity column : table.getColumns()) {
            sb.append("    private ").append(column.getJavaType()).append(" ").append(column.getJavaField()).append(";\n");
        }
        sb.append("}\n");
        return sb.toString();
    }

    private String generateMapper(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example.admin.mapper;\n\n");
        sb.append("import com.baomidou.mybatisplus.core.mapper.BaseMapper;\n");
        sb.append("import com.example.admin.entity.").append(table.getEntityName()).append(";\n");
        sb.append("import org.apache.ibatis.annotations.Mapper;\n\n");
        sb.append("@Mapper\n");
        sb.append("public interface ").append(table.getEntityName()).append("Mapper extends BaseMapper<")
            .append(table.getEntityName()).append("> {\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String generateMapperXml(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<!DOCTYPE mapper PUBLIC \"-//mybatis.org//DTD Mapper 3.0//EN\" \"http://mybatis.org/dtd/mybatis-3-mapper.dtd\">\n");
        sb.append("<mapper namespace=\"com.example.admin.mapper.").append(table.getEntityName()).append("Mapper\">\n");
        sb.append("</mapper>\n");
        return sb.toString();
    }

    private String generateService(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example.admin.service;\n\n");
        sb.append("import com.baomidou.mybatisplus.extension.plugins.pagination.Page;\n");
        sb.append("import com.example.admin.common.PageResult;\n");
        sb.append("import com.example.admin.entity.").append(table.getEntityName()).append(";\n");
        sb.append("import java.util.List;\n\n");
        sb.append("public interface ").append(table.getEntityName()).append("Service {\n");
        sb.append("    PageResult<").append(table.getEntityName()).append("> list(int page, int size");
        for (ColumnEntity c : table.getColumns()) {
            if (c.getIsList() == 1) {
                sb.append(", ").append(c.getJavaType().toLowerCase()).append(" ").append(c.getJavaField());
            }
        }
        sb.append(");\n");
        sb.append("    ").append(table.getEntityName()).append(" getById(Long id);\n");
        sb.append("    void create(").append(table.getEntityName()).append(" dto);\n");
        sb.append("    void update(Long id, ").append(table.getEntityName()).append(" dto);\n");
        sb.append("    void delete(Long id);\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String generateServiceImpl(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example.admin.service.impl;\n\n");
        sb.append("import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;\n");
        sb.append("import com.baomidou.mybatisplus.core.metadata.IPage;\n");
        sb.append("import com.baomidou.mybatisplus.extension.plugins.pagination.Page;\n");
        sb.append("import com.example.admin.common.BusinessException;\n");
        sb.append("import com.example.admin.common.PageResult;\n");
        sb.append("import com.example.admin.entity.").append(table.getEntityName()).append(";\n");
        sb.append("import com.example.admin.mapper.").append(table.getEntityName()).append("Mapper;\n");
        sb.append("import com.example.admin.service.").append(table.getEntityName()).append("Service;\n");
        sb.append("import lombok.RequiredArgsConstructor;\n");
        sb.append("import org.springframework.stereotype.Service;\n");
        sb.append("import org.springframework.transaction.annotation.Transactional;\n\n");
        sb.append("@Service\n");
        sb.append("@RequiredArgsConstructor\n");
        sb.append("public class ").append(table.getEntityName()).append("ServiceImpl implements ")
            .append(table.getEntityName()).append("Service {\n\n");
        sb.append("    private final ").append(table.getEntityName()).append("Mapper mapper;\n\n");
        sb.append("    @Override\n");
        sb.append("    public PageResult<").append(table.getEntityName()).append("> list(int page, int size");
        for (ColumnEntity c : table.getColumns()) {
            if (c.getIsList() == 1) {
                sb.append(", ").append(c.getJavaType().toLowerCase()).append(" ").append(c.getJavaField());
            }
        }
        sb.append(") {\n");
        sb.append("        Page<").append(table.getEntityName()).append("> pageParam = new Page<>(page, size);\n");
        sb.append("        LambdaQueryWrapper<").append(table.getEntityName()).append("> wrapper = new LambdaQueryWrapper<>();\n");
        sb.append("        IPage<").append(table.getEntityName()).append("> result = mapper.selectPage(pageParam, wrapper);\n");
        sb.append("        return PageResult.of(result.getTotal(), result.getRecords());\n");
        sb.append("    }\n\n");
        sb.append("    @Override\n");
        sb.append("    public ").append(table.getEntityName()).append(" getById(Long id) {\n");
        sb.append("        return mapper.selectById(id);\n");
        sb.append("    }\n\n");
        sb.append("    @Override\n");
        sb.append("    @Transactional\n");
        sb.append("    public void create(").append(table.getEntityName()).append(" entity) {\n");
        sb.append("        mapper.insert(entity);\n");
        sb.append("    }\n\n");
        sb.append("    @Override\n");
        sb.append("    @Transactional\n");
        sb.append("    public void update(Long id, ").append(table.getEntityName()).append(" entity) {\n");
        sb.append("        mapper.updateById(entity);\n");
        sb.append("    }\n\n");
        sb.append("    @Override\n");
        sb.append("    @Transactional\n");
        sb.append("    public void delete(Long id) {\n");
        sb.append("        mapper.deleteById(id);\n");
        sb.append("    }\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String generateController(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("package com.example.admin.controller;\n\n");
        sb.append("import com.example.admin.common.Result;\n");
        sb.append("import com.example.admin.common.PageResult;\n");
        sb.append("import com.example.admin.entity.").append(table.getEntityName()).append(";\n");
        sb.append("import com.example.admin.service.").append(table.getEntityName()).append("Service;\n");
        sb.append("import lombok.RequiredArgsConstructor;\n");
        sb.append("import org.springframework.web.bind.annotation.*;\n\n");
        sb.append("@RestController\n");
        sb.append("@RequestMapping(\"/api/").append(StrUtil.lowerFirst(table.getEntityName())).append("s\")\n");
        sb.append("@RequiredArgsConstructor\n");
        sb.append("public class ").append(table.getEntityName()).append("Controller {\n\n");
        sb.append("    private final ").append(table.getEntityName()).append("Service service;\n\n");
        sb.append("    @GetMapping\n");
        sb.append("    public Result<PageResult<").append(table.getEntityName()).append(">> list(");
        sb.append("@RequestParam(defaultValue=\"1\") int page, @RequestParam(defaultValue=\"10\") int size) {\n");
        sb.append("        return Result.success(service.list(page, size));\n");
        sb.append("    }\n\n");
        sb.append("    @GetMapping(\"/{id}\")\n");
        sb.append("    public Result<").append(table.getEntityName()).append("> getById(@PathVariable Long id) {\n");
        sb.append("        return Result.success(service.getById(id));\n");
        sb.append("    }\n\n");
        sb.append("    @PostMapping\n");
        sb.append("    public Result<?> create(@RequestBody ").append(table.getEntityName()).append(" entity) {\n");
        sb.append("        service.create(entity);\n");
        sb.append("        return Result.success(\"Created successfully\");\n");
        sb.append("    }\n\n");
        sb.append("    @PutMapping(\"/{id}\")\n");
        sb.append("    public Result<?> update(@PathVariable Long id, @RequestBody ").append(table.getEntityName()).append(" entity) {\n");
        sb.append("        service.update(id, entity);\n");
        sb.append("        return Result.success(\"Updated successfully\");\n");
        sb.append("    }\n\n");
        sb.append("    @DeleteMapping(\"/{id}\")\n");
        sb.append("    public Result<?> delete(@PathVariable Long id) {\n");
        sb.append("        service.delete(id);\n");
        sb.append("        return Result.success(\"Deleted successfully\");\n");
        sb.append("    }\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String generateVueList(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("<template>\n");
        sb.append("  <div>\n");
        sb.append("    <el-table :data=\"data\" border>\n");
        for (ColumnEntity column : table.getColumns()) {
            if (column.getIsList() == 1) {
                sb.append("      <el-table-column prop=\"").append(column.getJavaField())
                    .append("\" label=\"").append(column.getColumnComment()).append("\" />\n");
            }
        }
        sb.append("    </el-table>\n");
        sb.append("  </div>\n");
        sb.append("</template>\n\n");
        sb.append("<script setup lang=\"ts\">\n");
        sb.append("import { ref, onMounted } from 'vue'\n");
        sb.append("import { get, del } from '@/api/").append(StrUtil.lowerFirst(table.getEntityName())).append("'\n");
        sb.append("const data = ref([])\n\n");
        sb.append("onMounted(() => {\n");
        sb.append("  load()\n");
        sb.append("})\n\n");
        sb.append("function load() {\n");
        sb.append("  get().then(res => {\n");
        sb.append("    data.value = res.data.records\n");
        sb.append("  })\n");
        sb.append("}\n");
        sb.append("</script>\n");
        return sb.toString();
    }

    private String generateVueForm(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("<template>\n");
        sb.append("  <el-form :model=\"form\" label-width=\"120px\">\n");
        for (ColumnEntity column : table.getColumns()) {
            if (column.getIsForm() == 1 && !"id".equals(column.getJavaField())) {
                sb.append("    <el-form-item label=\"").append(column.getColumnComment()).append("\">\n");
                sb.append("      <el-input v-model=\"form.").append(column.getJavaField()).append("\" />\n");
                sb.append("    </el-form-item>\n");
            }
        }
        sb.append("  </el-form>\n");
        sb.append("</template>\n\n");
        sb.append("<script setup lang=\"ts\">\n");
        sb.append("defineProps<{ form: any }>()\n");
        sb.append("</script>\n");
        return sb.toString();
    }

    private String generateMiniprogramList(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("const { get } = require('../../utils/request')\n\n");
        sb.append("Page({\n");
        sb.append("  data: {\n");
        sb.append("    list: []\n");
        sb.append("  },\n\n");
        sb.append("  onLoad() {\n");
        sb.append("    this.load()\n");
        sb.append("  },\n\n");
        sb.append("  load() {\n");
        sb.append("    get('/").append(StrUtil.lowerFirst(table.getEntityName())).append("s').then(res => {\n");
        sb.append("      this.setData({ list: res.data.records })\n");
        sb.append("    })\n");
        sb.append("  }\n");
        sb.append("})\n");
        return sb.toString();
    }

    private String generateMiniprogramForm(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("const { get, post } = require('../../utils/request')\n\n");
        sb.append("Page({\n");
        sb.append("  data: {\n");
        sb.append("    form: {}\n");
        sb.append("  },\n\n");
        sb.append("  onLoad(options) {\n");
        sb.append("    if (options.id) {\n");
        sb.append("      get('/").append(StrUtil.lowerFirst(table.getEntityName())).append("s/' + options.id).then(res => {\n");
        sb.append("        this.setData({ form: res.data })\n");
        sb.append("      })\n");
        sb.append("    }\n");
        sb.append("  },\n\n");
        sb.append("  submit() {\n");
        sb.append("    const method = this.data.form.id ? 'put' : 'post'\n");
        sb.append("    const url = this.data.form.id ? '/").append(StrUtil.lowerFirst(table.getEntityName()))
            .append("s/' + this.data.form.id : '/").append(StrUtil.lowerFirst(table.getEntityName())).append("s'\n");
        sb.append("    post(url, this.data.form).then(() => {\n");
        sb.append("      wx.showToast({ title: 'Success' })\n");
        sb.append("      wx.navigateBack()\n");
        sb.append("    })\n");
        sb.append("  }\n");
        sb.append("})\n");
        return sb.toString();
    }

    private String generateMenuSql(TableEntity table) {
        StringBuilder sb = new StringBuilder();
        sb.append("-- Menu SQL for ").append(table.getTableComment()).append("\n\n");
        sb.append("INSERT INTO sys_permission (parent_id, code, name, type, path, component, icon, sort) VALUES\n");
        sb.append("(0, '").append(StrUtil.lowerFirst(table.getEntityName())).append("', '")
            .append(table.getTableComment()).append("', 'menu', '/")
            .append(StrUtil.lowerFirst(table.getEntityName())).append("', '")
            .append(StrUtil.lowerFirst(table.getEntityName())).append("/index', 'Document', 10);\n");
        return sb.toString();
    }
}
