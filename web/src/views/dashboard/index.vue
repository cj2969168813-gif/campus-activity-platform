<template>
  <div class="dashboard">
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card class="stat-card stat-card-blue" shadow="hover">
          <div class="stat-icon">
            <el-icon><User /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-label">用户总数</div>
            <div class="stat-value">{{ stats.userCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card stat-card-purple" shadow="hover">
          <div class="stat-icon">
            <el-icon><Key /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-label">活动总数</div>
            <div class="stat-value">{{ stats.activityCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card stat-card-green" shadow="hover">
          <div class="stat-icon">
            <el-icon><Lock /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-label">报名总数</div>
            <div class="stat-value">{{ stats.registrationCount }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card stat-card-orange" shadow="hover">
          <div class="stat-icon">
            <el-icon><Document /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-label">进行中活动</div>
            <div class="stat-value">{{ stats.ongoingActivityCount }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="16">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><DataLine /></el-icon>
              <span>数据概览</span>
            </div>
          </template>
          <div class="chart-placeholder">
            <el-icon class="chart-icon"><TrendCharts /></el-icon>
            <p>数据可视化图表区域</p>
            <p class="chart-tip">可接入 ECharts 实现统计图表展示</p>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><Bell /></el-icon>
              <span>最新动态</span>
            </div>
          </template>
          <div class="activity-list">
            <el-timeline>
              <el-timeline-item timestamp="10分钟前" placement="top" color="#409EFF">
                <p>管理员 admin 登录系统</p>
              </el-timeline-item>
              <el-timeline-item timestamp="30分钟前" placement="top" color="#67C23A">
                <p>新增活动：校园马拉松</p>
              </el-timeline-item>
              <el-timeline-item timestamp="1小时前" placement="top" color="#E6A23C">
                <p>用户注册：新用户张三</p>
              </el-timeline-item>
              <el-timeline-item timestamp="2小时前" placement="top" color="#909399">
                <p>系统配置更新</p>
              </el-timeline-item>
            </el-timeline>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="info-row">
      <el-col :span="8">
        <el-card class="info-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><Clock /></el-icon>
              <span>系统信息</span>
            </div>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="系统版本">v1.0.0</el-descriptions-item>
            <el-descriptions-item label="数据库状态">
              <el-tag type="success" size="small">正常</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="后端服务">
              <el-tag type="success" size="small">运行中</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="前端版本">Vue 3 + Vite</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="info-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><Calendar /></el-icon>
              <span>快捷操作</span>
            </div>
          </template>
          <div class="quick-actions">
            <el-button type="primary" plain @click="$router.push('/campus/activity')">
              <el-icon><Plus /></el-icon>创建活动
            </el-button>
            <el-button type="success" plain @click="$router.push('/system/user')">
              <el-icon><CirclePlus /></el-icon>添加用户
            </el-button>
            <el-button type="warning" plain @click="$router.push('/monitor/log')">
              <el-icon><View /></el-icon>查看日志
            </el-button>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="info-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <el-icon><TrendCharts /></el-icon>
              <span>活动统计</span>
            </div>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="进行中活动">{{ stats.ongoingActivityCount }}</el-descriptions-item>
            <el-descriptions-item label="今日报名">{{ stats.todayRegistrationCount }}</el-descriptions-item>
            <el-descriptions-item label="本周活动">{{ stats.weekActivityCount }}</el-descriptions-item>
            <el-descriptions-item label="有效报名数">{{ stats.activeRegistrationCount }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  User, Key, Lock, Document, DataLine, TrendCharts,
  Bell, Clock, Calendar, Plus, CirclePlus, View
} from '@element-plus/icons-vue'
import { getDashboardStats } from '@/api/activity'

const stats = ref({
  userCount: 0,
  activityCount: 0,
  registrationCount: 0,
  activeRegistrationCount: 0,
  ongoingActivityCount: 0,
  todayRegistrationCount: 0,
  weekActivityCount: 0
})

onMounted(async () => {
  try {
    const res: any = await getDashboardStats()
    if (res.data) {
      stats.value = res.data
    }
  } catch (error: any) {
    ElMessage.error('获取统计数据失败')
  }
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  border-radius: 12px;
  transition: transform 0.3s, box-shadow 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-card-blue {
  background: linear-gradient(135deg, #667eea, #764ba2);
  border: none;
}
.stat-card-blue .stat-icon { background: rgba(255,255,255,0.2); color: #fff; }
.stat-card-blue .stat-label { color: rgba(255,255,255,0.8); }
.stat-card-blue .stat-value { color: #fff; }

.stat-card-purple {
  background: linear-gradient(135deg, #f093fb, #f5576c);
  border: none;
}
.stat-card-purple .stat-icon { background: rgba(255,255,255,0.2); color: #fff; }
.stat-card-purple .stat-label { color: rgba(255,255,255,0.8); }
.stat-card-purple .stat-value { color: #fff; }

.stat-card-green {
  background: linear-gradient(135deg, #4facfe, #00f2fe);
  border: none;
}
.stat-card-green .stat-icon { background: rgba(255,255,255,0.2); color: #fff; }
.stat-card-green .stat-label { color: rgba(255,255,255,0.8); }
.stat-card-green .stat-value { color: #fff; }

.stat-card-orange {
  background: linear-gradient(135deg, #fa709a, #fee140);
  border: none;
}
.stat-card-orange .stat-icon { background: rgba(255,255,255,0.2); color: #fff; }
.stat-card-orange .stat-label { color: rgba(255,255,255,0.8); }
.stat-card-orange .stat-value { color: #fff; }

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  margin-right: 20px;
}

.stat-info {
  flex: 1;
}

.stat-label {
  font-size: 14px;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 32px;
  font-weight: 600;
}

.chart-row {
  margin-bottom: 20px;
}

.chart-card {
  border-radius: 12px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
}

.card-header .el-icon {
  color: #409EFF;
}

.chart-placeholder {
  height: 280px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f7fa, #e4e8f0);
  border-radius: 8px;
  color: #909399;
}

.chart-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.chart-tip {
  font-size: 12px;
  margin-top: 8px;
  color: #c0c4cc;
}

.activity-list {
  max-height: 280px;
  overflow-y: auto;
}

.activity-list p {
  margin: 0;
  font-size: 14px;
  color: #606266;
}

.info-row {
  margin-bottom: 20px;
}

.info-card {
  border-radius: 12px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.quick-actions .el-button {
  width: 100%;
  justify-content: flex-start;
}

.info-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
}

.chart-card :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
}

:deep(.el-timeline-item__timestamp) {
  color: #909399;
  font-size: 12px;
}
</style>
