<template>
  <div class="permission-container">
    <div class="toolbar">
      <el-button type="primary" @click="handleAdd">
        <el-icon><Plus /></el-icon>添加权限
      </el-button>
    </div>

    <el-tree :data="treeData" :props="treeProps" default-expand-all style="margin-top: 20px" node-key="id">
      <template #default="{ data }">
        <span class="tree-node">
          <span class="node-label">
            <el-icon v-if="data.type === 'menu'"><Menu /></el-icon>
            <el-icon v-else><Operation /></el-icon>
            {{ data.name }}
            <span class="node-code">({{ data.code }})</span>
          </span>
          <span class="actions">
            <el-button type="primary" size="small" link @click="handleEdit(data)">编辑</el-button>
            <el-button type="danger" size="small" link @click="handleDelete(data)">删除</el-button>
          </span>
        </span>
      </template>
    </el-tree>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="上级权限" prop="parentId">
          <el-tree-select
            v-model="form.parentId"
            :data="selectData"
            :props="treeProps"
            check-strictly
            placeholder="选择上级权限"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="权限编码" prop="code">
          <el-input v-model="form.code" placeholder="如: system:user:list" />
        </el-form-item>
        <el-form-item label="权限名称" prop="name">
          <el-input v-model="form.name" placeholder="如: 用户列表" />
        </el-form-item>
        <el-form-item label="权限类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择" style="width: 100%">
            <el-option label="菜单" value="menu" />
            <el-option label="按钮" value="button" />
          </el-select>
        </el-form-item>
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="如: /system/user" />
        </el-form-item>
        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="如: system/user/index" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="Element Plus 图标名" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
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
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Menu, Operation } from '@element-plus/icons-vue'
import request from '@/utils/request'

const treeData = ref<any[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('添加权限')
const formRef = ref()

const form = reactive<any>({
  id: null,
  parentId: 0,
  code: '',
  name: '',
  type: 'menu',
  path: '',
  component: '',
  icon: '',
  sort: 0
})

const rules = {
  code: [{ required: true, message: '请输入权限编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择权限类型', trigger: 'change' }]
}

const treeProps = {
  children: 'children',
  label: 'name',
  value: 'id'
}

const selectData = computed(() => {
  const transform = (data: any[]): any[] => {
    return data.map(item => ({
      ...item,
      children: item.children ? transform(item.children) : undefined
    }))
  }
  return [{ id: 0, name: '根节点' }, ...transform(treeData.value)]
})

onMounted(() => {
  loadData()
})

async function loadData() {
  try {
    const res: any = await request.get('/permissions/tree')
    treeData.value = buildTree(res.data)
  } catch (error: any) {
    ElMessage.error(error.message || '加载数据失败')
  }
}

function buildTree(list: any[]): any[] {
  const map: any = {}
  const result: any[] = []
  list.forEach(item => {
    map[item.id] = { ...item, children: [] }
  })
  list.forEach(item => {
    if (item.parentId === 0) {
      result.push(map[item.id])
    } else if (map[item.parentId]) {
      map[item.parentId].children.push(map[item.id])
    }
  })
  return result
}

function handleAdd() {
  formRef.value?.resetFields()
  Object.assign(form, { id: null, parentId: 0, code: '', name: '', type: 'menu', path: '', component: '', icon: '', sort: 0 })
  dialogTitle.value = '添加权限'
  dialogVisible.value = true
}

function handleEdit(row: any) {
  Object.assign(form, { ...row })
  dialogTitle.value = '编辑权限'
  dialogVisible.value = true
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定要删除该权限吗？', '提示', { type: 'warning' })
    await request.delete(`/permissions/${row.id}`)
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
      await request.put(`/permissions/${form.id}`, form)
      ElMessage.success('更新成功')
    } else {
      await request.post('/permissions', form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}
</script>

<style scoped>
.permission-container {
  padding: 0;
}

.toolbar {
  display: flex;
  align-items: center;
}

.tree-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  padding: 4px 0;
}

.node-label {
  display: flex;
  align-items: center;
  gap: 6px;
}

.node-code {
  color: #909399;
  font-size: 12px;
  margin-left: 4px;
}

.actions {
  margin-left: 20px;
}

:deep(.el-tree-node__content) {
  height: 40px;
}
</style>
