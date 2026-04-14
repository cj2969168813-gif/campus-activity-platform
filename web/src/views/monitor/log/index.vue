<template>
  <div class="log-container">
    <div class="toolbar">
      <el-input
        v-model="searchForm.username"
        placeholder="搜索用户名"
        style="width: 200px"
        clearable
        @keyup.enter="loadData"
      />
      <el-input
        v-model="searchForm.module"
        placeholder="搜索模块"
        style="width: 200px; margin-left: 10px"
        clearable
        @keyup.enter="loadData"
      />
      <el-button type="primary" @click="loadData" style="margin-left: 10px">
        <el-icon><Search /></el-icon>搜索
      </el-button>
    </div>

    <el-table :data="tableData" border style="margin-top: 20px" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" width="120" />
      <el-table-column prop="module" label="模块" width="150" />
      <el-table-column prop="operation" label="操作" width="120" />
      <el-table-column prop="method" label="请求方法" width="100" />
      <el-table-column prop="requestUrl" label="请求URL" show-overflow-tooltip />
      <el-table-column prop="ip" label="IP地址" width="150" />
      <el-table-column prop="duration" label="耗时(ms)" width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.duration > 1000 ? 'danger' : row.duration > 500 ? 'warning' : 'success'">
            {{ row.duration }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="操作时间" width="180" />
    </el-table>

    <el-pagination
      v-model:current-page="pagination.page"
      v-model:page-size="pagination.size"
      :total="pagination.total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 20px"
      @size-change="loadData"
      @current-change="loadData"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import request from '@/utils/request'

const tableData = ref<any[]>([])
const loading = ref(false)
const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const searchForm = reactive({
  username: '',
  module: ''
})

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const res: any = await request.get('/logs', {
      params: {
        page: pagination.page,
        size: pagination.size,
        username: searchForm.username || undefined,
        module: searchForm.module || undefined
      }
    })
    tableData.value = res.data.records
    pagination.total = res.data.total
  } catch (error: any) {
    ElMessage.error(error.message || '加载数据失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.log-container {
  padding: 0;
}

.toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

:deep(.el-table) {
  border-radius: 8px;
  overflow: hidden;
}

:deep(.el-table__header th) {
  background-color: #f5f7fa !important;
  color: #606266;
  font-weight: 600;
}
</style>
