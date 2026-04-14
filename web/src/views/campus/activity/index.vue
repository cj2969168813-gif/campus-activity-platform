<template>
  <div class="activity-container">
    <div class="toolbar">
      <el-button type="primary" @click="handleAdd">
        <el-icon><Plus /></el-icon>添加活动
      </el-button>
      <el-input
        v-model="searchForm.keyword"
        placeholder="搜索活动标题"
        style="width: 200px; margin-left: 10px"
        clearable
        @clear="loadData"
        @keyup.enter="loadData"
      />
      <el-select v-model="searchForm.type" placeholder="活动类型" style="width: 150px; margin-left: 10px" clearable @change="loadData">
        <el-option label="学术讲座" value="academic" />
        <el-option label="文艺活动" value="art" />
        <el-option label="体育运动" value="sports" />
        <el-option label="志愿服务" value="volunteer" />
        <el-option label="科技创新" value="tech" />
        <el-option label="职业发展" value="career" />
        <el-option label="其他" value="other" />
      </el-select>
      <el-select v-model="searchForm.status" placeholder="状态" style="width: 120px; margin-left: 10px" clearable @change="loadData">
        <el-option label="草稿" :value="0" />
        <el-option label="报名中" :value="1" />
        <el-option label="进行中" :value="2" />
        <el-option label="已结束" :value="3" />
        <el-option label="已取消" :value="4" />
      </el-select>
      <el-button type="primary" @click="loadData" style="margin-left: 10px">
        <el-icon><Search /></el-icon>搜索
      </el-button>
    </div>

    <el-table :data="tableData" border style="margin-top: 20px" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="title" label="活动标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="activityType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag>{{ getTypeLabel(row.activityType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="location" label="地点" width="120" show-overflow-tooltip />
      <el-table-column prop="startTime" label="开始时间" width="160" />
      <el-table-column prop="maxParticipants" label="上限" width="80" align="center" />
      <el-table-column prop="currentParticipants" label="已报名" width="80" align="center">
        <template #default="{ row }">
          <el-tag type="success">{{ row.currentParticipants }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="isRecommended" label="推荐" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.isRecommended === 1 ? 'warning' : 'info'" size="small">
            {{ row.isRecommended === 1 ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{ getStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right" align="center">
        <template #default="{ row }">
          <el-button type="primary" size="small" link @click="handleEdit(row)">编辑</el-button>
          <el-button type="success" size="small" link @click="handleView(row)">查看</el-button>
          <el-button type="warning" size="small" link @click="handleRegistrations(row)">报名</el-button>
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

    <!-- 添加/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="750px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="活动标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入活动标题" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="封面图片" prop="coverImage">
          <el-input v-model="form.coverImage" placeholder="图片URL" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="活动类型" prop="activityType">
              <el-select v-model="form.activityType" placeholder="请选择" style="width: 100%">
                <el-option label="学术讲座" value="academic" />
                <el-option label="文艺活动" value="art" />
                <el-option label="体育运动" value="sports" />
                <el-option label="志愿服务" value="volunteer" />
                <el-option label="科技创新" value="tech" />
                <el-option label="职业发展" value="career" />
                <el-option label="其他" value="other" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="活动地点" prop="location">
              <el-input v-model="form.location" placeholder="请输入活动地点" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker v-model="form.startTime" type="datetime" style="width: 100%" placeholder="选择开始时间" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker v-model="form.endTime" type="datetime" style="width: 100%" placeholder="选择结束时间" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="报名开始" prop="registrationStart">
              <el-date-picker v-model="form.registrationStart" type="datetime" style="width: 100%" placeholder="选择报名开始时间" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报名结束" prop="registrationEnd">
              <el-date-picker v-model="form.registrationEnd" type="datetime" style="width: 100%" placeholder="选择报名结束时间" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="最大人数" prop="maxParticipants">
              <el-input-number v-model="form.maxParticipants" :min="0" :max="100000" placeholder="0表示不限" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="活动状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio :label="0">草稿</el-radio>
                <el-radio :label="1">报名中</el-radio>
                <el-radio :label="2">进行中</el-radio>
                <el-radio :label="3">已结束</el-radio>
                <el-radio :label="4">已取消</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="活动标签" prop="tags">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：运动,健康" />
        </el-form-item>
        <el-form-item label="活动摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="AI生成的活动摘要" />
        </el-form-item>
        <el-form-item label="活动详情" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="请输入活动详情内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 查看详情弹窗 -->
    <el-dialog v-model="detailVisible" title="活动详情" width="750px">
      <el-descriptions :column="2" border v-if="currentActivity">
        <el-descriptions-item label="活动ID">{{ currentActivity.id }}</el-descriptions-item>
        <el-descriptions-item label="活动状态">
          <el-tag :type="getStatusType(currentActivity.status)">{{ getStatusLabel(currentActivity.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="活动标题" :span="2">{{ currentActivity.title }}</el-descriptions-item>
        <el-descriptions-item label="活动类型">{{ getTypeLabel(currentActivity.activityType) }}</el-descriptions-item>
        <el-descriptions-item label="活动地点">{{ currentActivity.location }}</el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ currentActivity.startTime }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ currentActivity.endTime }}</el-descriptions-item>
        <el-descriptions-item label="报名人数">{{ currentActivity.currentParticipants }} / {{ currentActivity.maxParticipants === 0 ? '不限' : currentActivity.maxParticipants }}</el-descriptions-item>
        <el-descriptions-item label="浏览次数">{{ currentActivity.viewCount }}</el-descriptions-item>
        <el-descriptions-item label="推荐">
          <el-tag :type="currentActivity.isRecommended === 1 ? 'warning' : 'info'">
            {{ currentActivity.isRecommended === 1 ? '是' : '否' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="活动标签" :span="2">{{ currentActivity.tags || '-' }}</el-descriptions-item>
        <el-descriptions-item label="活动摘要" :span="2">{{ currentActivity.summary || '-' }}</el-descriptions-item>
        <el-descriptions-item label="活动详情" :span="2">{{ currentActivity.content || '-' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 报名列表弹窗 -->
    <el-dialog v-model="regDialogVisible" title="报名列表" width="900px">
      <el-table :data="registrationList" border max-height="400">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="registrationTime" label="报名时间" width="180" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getRegStatusType(row.status)">{{ getRegStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkinCode" label="签到码" show-overflow-tooltip />
        <el-table-column prop="checkinTime" label="签到时间" width="180" />
        <el-table-column prop="remarks" label="备注" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { getActivityList, createActivity, updateActivity, deleteActivity } from '@/api/activity'
import { getRegistrationList } from '@/api/registration'

const tableData = ref<any[]>([])
const dialogVisible = ref(false)
const detailVisible = ref(false)
const regDialogVisible = ref(false)
const dialogTitle = ref('添加活动')
const formRef = ref()
const loading = ref(false)
const currentActivity = ref<any>(null)
const registrationList = ref<any[]>([])

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const searchForm = reactive({
  keyword: '',
  type: '',
  status: null as number | null
})

const form = reactive<any>({
  id: null,
  title: '',
  coverImage: '',
  activityType: '',
  location: '',
  maxParticipants: 0,
  startTime: '',
  endTime: '',
  registrationStart: '',
  registrationEnd: '',
  summary: '',
  content: '',
  tags: '',
  status: 1,
  organizerId: 1
})

const rules = {
  title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
  activityType: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }]
}

const typeMap: Record<string, string> = {
  academic: '学术讲座',
  art: '文艺活动',
  sports: '体育运动',
  volunteer: '志愿服务',
  tech: '科技创新',
  career: '职业发展',
  other: '其他'
}

const statusMap: Record<number, string> = {
  0: '草稿',
  1: '报名中',
  2: '进行中',
  3: '已结束',
  4: '已取消'
}

function getTypeLabel(type: string) {
  return typeMap[type] || type || '-'
}

function getStatusLabel(status: number) {
  return statusMap[status] || '未知'
}

function getStatusType(status: number) {
  const map: Record<number, string> = { 0: 'info', 1: 'success', 2: 'warning', 3: 'info', 4: 'danger' }
  return map[status] || 'info'
}

function getRegStatusLabel(status: number) {
  const map: Record<number, string> = { 1: '已报名', 2: '已签到', 3: '已取消' }
  return map[status] || '未知'
}

function getRegStatusType(status: number) {
  const map: Record<number, string> = { 1: 'primary', 2: 'success', 3: 'info' }
  return map[status] || 'info'
}

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const res: any = await getActivityList({
      page: pagination.page,
      size: pagination.size,
      keyword: searchForm.keyword || undefined,
      type: searchForm.type || undefined,
      status: searchForm.status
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
  Object.assign(form, {
    id: null, title: '', coverImage: '', activityType: '', location: '',
    maxParticipants: 0, startTime: '', endTime: '', registrationStart: '',
    registrationEnd: '', summary: '', content: '', tags: '', status: 1, organizerId: 1
  })
  dialogTitle.value = '添加活动'
  dialogVisible.value = true
}

function handleEdit(row: any) {
  Object.assign(form, { ...row })
  dialogTitle.value = '编辑活动'
  dialogVisible.value = true
}

function handleView(row: any) {
  currentActivity.value = row
  detailVisible.value = true
}

async function handleRegistrations(row: any) {
  currentActivity.value = row
  try {
    const res: any = await getRegistrationList({ activityId: row.id })
    registrationList.value = res.data.records || []
  } catch (error) {
    registrationList.value = []
  }
  regDialogVisible.value = true
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定要删除该活动吗？', '提示', { type: 'warning' })
    await deleteActivity(row.id)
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
    const data = { ...form }
    if (form.id) {
      await updateActivity(form.id, data)
      ElMessage.success('更新成功')
    } else {
      await createActivity(data)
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
.activity-container {
  padding: 0;
}

.toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 0;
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
