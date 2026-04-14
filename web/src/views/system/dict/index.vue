<template>
  <div class="dict-container">
    <div class="toolbar">
      <el-button type="primary" @click="handleAdd">
        <el-icon><Plus /></el-icon>添加字典
      </el-button>
      <el-select v-model="searchForm.type" placeholder="选择类型" clearable style="width: 200px; margin-left: 10px" @change="loadData">
        <el-option v-for="t in types" :key="t" :label="t" :value="t" />
      </el-select>
      <el-input
        v-model="searchForm.label"
        placeholder="搜索标签"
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
      <el-table-column prop="type" label="字典类型" width="120" />
      <el-table-column prop="code" label="字典编码" width="120" />
      <el-table-column prop="label" label="字典标签" />
      <el-table-column prop="value" label="字典值" />
      <el-table-column prop="sort" label="排序" width="80" align="center" />
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right" align="center">
        <template #default="{ row }">
          <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="字典类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择" style="width: 100%">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="字典编码" prop="code">
          <el-input v-model="form.code" placeholder="请输入字典编码" />
        </el-form-item>
        <el-form-item label="字典标签" prop="label">
          <el-input v-model="form.label" placeholder="请输入字典标签" />
        </el-form-item>
        <el-form-item label="字典值">
          <el-input v-model="form.value" placeholder="请输入字典值" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">正常</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import request from '@/utils/request'

const tableData = ref<any[]>([])
const types = ref<string[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('添加字典')
const formRef = ref()
const loading = ref(false)

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const searchForm = reactive({
  type: '',
  label: ''
})

const form = reactive<any>({
  id: null,
  type: '',
  code: '',
  label: '',
  value: '',
  sort: 0,
  status: 1,
  remark: ''
})

const rules = {
  type: [{ required: true, message: '请选择字典类型', trigger: 'change' }],
  code: [{ required: true, message: '请输入字典编码', trigger: 'blur' }],
  label: [{ required: true, message: '请输入字典标签', trigger: 'blur' }]
}

onMounted(() => {
  loadTypes()
  loadData()
})

async function loadTypes() {
  try {
    const res: any = await request.get('/dicts/types')
    types.value = res.data
  } catch (error) {
    console.error('加载字典类型失败')
  }
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await request.get('/dicts', {
      params: {
        page: pagination.page,
        size: pagination.size,
        type: searchForm.type || undefined,
        label: searchForm.label || undefined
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

function handleAdd() {
  formRef.value?.resetFields()
  Object.assign(form, { id: null, type: '', code: '', label: '', value: '', sort: 0, status: 1, remark: '' })
  dialogTitle.value = '添加字典'
  dialogVisible.value = true
}

function handleEdit(row: any) {
  Object.assign(form, { ...row })
  dialogTitle.value = '编辑字典'
  dialogVisible.value = true
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定要删除该字典吗？', '提示', { type: 'warning' })
    await request.delete(`/dicts/${row.id}`)
    ElMessage.success('删除成功')
    loadData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

async function handleSubmit() {
  await formRef.value?.validate()
  try {
    if (form.id) {
      await request.put(`/dicts/${form.id}`, form)
      ElMessage.success('更新成功')
    } else {
      await request.post('/dicts', form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadTypes()
    loadData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}
</script>

<style scoped>
.dict-container {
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
