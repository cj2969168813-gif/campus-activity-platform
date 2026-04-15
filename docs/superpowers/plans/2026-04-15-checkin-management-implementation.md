# 管理员签到管理页面实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建独立的签到管理页面，组织者选择活动后可查看签到二维码和报名人员签到状态。

**Architecture:** 新建签到管理页面组件，左侧/上部展示报名人员列表，右侧/下部展示签到二维码图片。复用已实现的 `getActivityRegistrationList` API 获取报名数据，直接用 `<img>` 标签渲染后端返回的 PNG 二维码。

**Tech Stack:** Vue 3 + Element Plus + TypeScript

---

## 文件影响范围

| 层 | 文件 | 操作 |
|----|------|------|
| Web | `views/campus/checkin/index.vue` | 新建 |
| Web | `router/index.ts` | 新增路由 |
| Web | `views/layout/index.vue` | 新增侧边栏菜单项 |

---

## Task 1: 创建签到管理页面

**Files:**
- Create: `web/src/views/campus/checkin/index.vue`

- [ ] **Step 1: 创建签到管理页面组件**

完整文件内容如下：

```vue
<template>
  <div class="checkin-container">
    <el-card class="activity-selector">
      <el-form-item label="选择活动">
        <el-select
          v-model="selectedActivityId"
          placeholder="请选择活动"
          style="width: 400px"
          @change="onActivityChange"
        >
          <el-option
            v-for="item in activityList"
            :key="item.id"
            :label="item.title"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
    </el-card>

    <div class="checkin-content" v-if="selectedActivityId">
      <div class="qrcode-section">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>签到二维码</span>
            </div>
          </template>
          <div class="qrcode-wrapper">
            <img
              :src="qrcodeUrl"
              alt="签到二维码"
              class="qrcode-img"
              @error="onQrcodeError"
            />
          </div>
          <div class="activity-info" v-if="selectedActivity">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="活动名称">{{ selectedActivity.title }}</el-descriptions-item>
              <el-descriptions-item label="活动地点">{{ selectedActivity.location || '待定' }}</el-descriptions-item>
              <el-descriptions-item label="活动时间">{{ selectedActivity.startTime }}</el-descriptions-item>
              <el-descriptions-item label="报名人数">
                {{ signedCount }} / {{ selectedActivity.maxParticipants === 0 ? '不限' : selectedActivity.maxParticipants }}
                <span class="signed-tip">(已签到 {{ signedCount }} 人)</span>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>
      </div>

      <div class="registration-section">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>报名人员列表</span>
              <el-radio-group v-model="statusFilter" size="small" @change="loadRegistrations">
                <el-radio-button label="">全部</el-radio-button>
                <el-radio-button label="1">已报名</el-radio-button>
                <el-radio-button label="2">已签到</el-radio-button>
                <el-radio-button label="3">已取消</el-radio-button>
              </el-radio-group>
            </div>
          </template>

          <el-table :data="registrationList" border max-height="400" v-loading="loading">
            <el-table-column prop="nickname" label="昵称" width="120" />
            <el-table-column prop="phone" label="手机号" width="140" />
            <el-table-column prop="registrationTime" label="报名时间" width="170" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)" size="small">
                  {{ getStatusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="checkinTime" label="签到时间" width="170">
              <template #default="{ row }">
                {{ row.checkinTime || '-' }}
              </template>
            </el-table-column>
          </el-table>

          <div v-if="registrationList.length === 0 && !loading" class="empty-tip">
            暂无报名人员
          </div>
        </el-card>
      </div>
    </div>

    <el-empty v-else description="请选择活动以查看签到二维码和报名人员" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getActivityList, getActivity } from '@/api/activity'
import { getActivityRegistrationList } from '@/api/registration'

const selectedActivityId = ref<number | null>(null)
const activityList = ref<any[]>([])
const selectedActivity = ref<any>(null)
const registrationList = ref<any[]>([])
const statusFilter = ref('')
const loading = ref(false)

const API_BASE = '/api'

const qrcodeUrl = computed(() => {
  if (!selectedActivityId.value) return ''
  return `${API_BASE}/activities/${selectedActivityId.value}/checkin-qrcode`
})

const signedCount = computed(() => {
  return registrationList.value.filter(r => r.status === 2).length
})

const statusMap: Record<number, string> = { 1: '已报名', 2: '已签到', 3: '已取消' }
const statusTypeMap: Record<number, string> = { 1: 'primary', 2: 'success', 3: 'info' }

function getStatusLabel(status: number) {
  return statusMap[status] || '未知'
}

function getStatusType(status: number) {
  return statusTypeMap[status] || 'info'
}

function onQrcodeError() {
  ElMessage.error('签到二维码加载失败')
}

async function loadActivities() {
  try {
    const res: any = await getActivityList({ page: 1, size: 100, status: 1 })
    activityList.value = res.data.records || []
  } catch (error) {
    ElMessage.error('加载活动列表失败')
  }
}

async function onActivityChange(activityId: number) {
  if (!activityId) return
  selectedActivityId.value = activityId
  await loadActivityDetail(activityId)
  await loadRegistrations()
}

async function loadActivityDetail(activityId: number) {
  try {
    const res: any = await getActivity(activityId)
    selectedActivity.value = res.data
  } catch (error) {
    selectedActivity.value = null
  }
}

async function loadRegistrations() {
  if (!selectedActivityId.value) return
  loading.value = true
  try {
    const res: any = await getActivityRegistrationList(selectedActivityId.value, 1, 100)
    let list = res.data.records || []
    if (statusFilter.value !== '') {
      list = list.filter((r: any) => r.status === parseInt(statusFilter.value))
    }
    registrationList.value = list
  } catch (error: any) {
    ElMessage.error(error.message || '获取报名列表失败')
    registrationList.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadActivities()
})
</script>

<style scoped>
.checkin-container {
  padding: 0;
}

.activity-selector {
  margin-bottom: 20px;
}

.checkin-content {
  display: flex;
  gap: 20px;
}

.qrcode-section {
  width: 340px;
  flex-shrink: 0;
}

.qrcode-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 0;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 16px;
}

.qrcode-img {
  width: 200px;
  height: 200px;
  display: block;
}

.activity-info {
  margin-top: 8px;
}

.signed-tip {
  color: #52c41a;
  margin-left: 8px;
}

.registration-section {
  flex: 1;
  min-width: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.empty-tip {
  text-align: center;
  padding: 40px 0;
  color: #999;
}
</style>
```

- [ ] **Step 2: 提交**

```bash
git add web/src/views/campus/checkin/index.vue
git commit -m "feat(web): add checkin management page with QR code display

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

## Task 2: 添加路由

**Files:**
- Modify: `web/src/router/index.ts`

- [ ] **Step 1: 在路由数组的 campus/activity 后添加新路由**

在以下位置添加：
```typescript
{
  path: 'campus/activity',
  name: 'Activity',
  component: () => import('@/views/campus/activity/index.vue'),
  meta: { title: '活动管理' }
},
// 在此之后添加：
{
  path: 'campus/checkin',
  name: 'Checkin',
  component: () => import('@/views/campus/checkin/index.vue'),
  meta: { title: '签到管理' }
}
```

- [ ] **Step 2: 提交**

```bash
git add web/src/router/index.ts
git commit -m "feat(web): add checkin management route

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

## Task 3: 添加侧边栏菜单

**Files:**
- Modify: `web/src/views/layout/index.vue`

**需要修改两处：**

**1. 在 el-sub-menu 的 campus 菜单中添加签到管理菜单项**

将：
```html
<el-sub-menu index="/campus">
  <template #title>
    <el-icon><School /></el-icon>
    <span>校园活动</span>
  </template>
  <el-menu-item index="/campus/activity">活动管理</el-menu-item>
</el-sub-menu>
```

改为：
```html
<el-sub-menu index="/campus">
  <template #title>
    <el-icon><School /></el-icon>
    <span>校园活动</span>
  </template>
  <el-menu-item index="/campus/activity">活动管理</el-menu-item>
  <el-menu-item index="/campus/checkin">签到管理</el-menu-item>
</el-sub-menu>
```

**2. 在 menuMap 中添加面包屑映射**

将：
```typescript
const menuMap: Record<string, string> = {
  '/dashboard': '首页概览',
  // ... 其他映射
  '/campus/activity': '活动管理'
}
```

在 `'/campus/activity': '活动管理'` 后添加：
```typescript
  '/campus/checkin': '签到管理'
```

- [ ] **Step 3: 提交**

```bash
git add web/src/views/layout/index.vue
git commit -m "feat(web): add checkin management sidebar menu

Co-Authored-By: Claude Opus 4.6 <noreply@anthropic.com>"
```

---

## Task 4: 推送到 GitHub

- [ ] **Step 1: 推送所有 commit**

```bash
git push
```

---

## 自查清单

- [ ] 签到二维码通过 `<img src="/api/activities/{id}/checkin-qrcode" />` 正确渲染
- [ ] 选择活动后自动加载活动详情和报名列表
- [ ] 状态筛选（全部/已报名/已签到/已取消）正常工作
- [ ] 侧边栏菜单「签到管理」链接正确
- [ ] 面包屑导航正确显示「签到管理」
- [ ] 页面在未选活动时显示空状态提示
