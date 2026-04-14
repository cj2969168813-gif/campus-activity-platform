<template>
  <div class="generator-container">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>数据库表</span>
              <el-button size="small" @click="loadTables">
                <el-icon><Refresh /></el-icon>刷新
              </el-button>
            </div>
          </template>
          <el-table :data="tables" border height="500" @row-click="handleRowClick" highlight-current-row>
            <el-table-column prop="tableName" label="表名" />
            <el-table-column prop="tableComment" label="备注" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card v-if="selectedTable" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>表: {{ selectedTable.tableName }}</span>
              <el-button type="primary" @click="handleGenerate">
                <el-icon><Download /></el-icon>生成代码
              </el-button>
            </div>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="表名">{{ selectedTable.tableName }}</el-descriptions-item>
            <el-descriptions-item label="备注">{{ selectedTable.tableComment }}</el-descriptions-item>
            <el-descriptions-item label="实体名">{{ selectedTable.entityName }}</el-descriptions-item>
          </el-descriptions>

          <el-table :data="columns" border style="margin-top: 20px">
            <el-table-column prop="columnName" label="字段名" />
            <el-table-column prop="columnComment" label="注释" />
            <el-table-column prop="columnType" label="类型" />
            <el-table-column prop="javaType" label="Java类型" />
            <el-table-column prop="javaField" label="Java字段" />
          </el-table>
        </el-card>
        <el-card v-else shadow="hover">
          <div style="text-align: center; color: #909399; padding: 100px">
            <el-icon size="48"><Document /></el-icon>
            <p style="margin-top: 16px">请从左侧选择一张表</p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="previewVisible" title="代码预览" width="80%">
      <el-tabs>
        <el-tab-pane v-for="(content, name) in previewCode" :key="name" :label="name" :name="name">
          <pre style="max-height: 500px; overflow: auto; background: #f5f7fa; padding: 16px; border-radius: 4px;">{{ content }}</pre>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Download, Document } from '@element-plus/icons-vue'
import request from '@/utils/request'

const tables = ref<any[]>([])
const selectedTable = ref<any>(null)
const columns = ref<any[]>([])
const previewVisible = ref(false)
const previewCode = ref<Record<string, string>>({})

onMounted(() => {
  loadTables()
})

async function loadTables() {
  try {
    const res: any = await request.get('/generator/tables')
    tables.value = res.data
  } catch (error) {
    ElMessage.error('加载数据表失败')
  }
}

async function handleRowClick(row: any) {
  selectedTable.value = row
  try {
    const res: any = await request.get(`/generator/table/${row.tableName}`)
    columns.value = res.data.columns
  } catch (error) {
    ElMessage.error('加载表结构失败')
  }
}

async function handleGenerate() {
  if (!selectedTable.value) {
    ElMessage.warning('请先选择一张表')
    return
  }
  try {
    const res: any = await request.post('/generator/generate', selectedTable.value)
    previewCode.value = res.data
    previewVisible.value = true
  } catch (error) {
    ElMessage.error('生成代码失败')
  }
}
</script>

<style scoped>
.generator-container {
  padding: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

:deep(.el-card) {
  border-radius: 8px;
}

:deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid #f0f0f0;
}
</style>
