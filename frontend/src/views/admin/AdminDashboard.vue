<template>
  <div v-loading="loading" class="admin-dashboard">
    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <div class="dashboard-head">
      <div>
        <h2>系统管理工作台</h2>
        <p>集中查看系统数据规模、进入各项基础数据管理，并关注最近操作日志。</p>
      </div>
      <el-button :loading="loading" @click="fetchDashboard">刷新数据</el-button>
    </div>

    <el-row :gutter="16">
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">系统用户</div>
          <div class="stat-value">{{ stats.users }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">信源数量</div>
          <div class="stat-value">{{ stats.sources }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">标签数量</div>
          <div class="stat-value">{{ stats.tags }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">新闻分类</div>
          <div class="stat-value">{{ stats.categories }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">新闻总数</div>
          <div class="stat-value">{{ stats.news }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">事件总数</div>
          <div class="stat-value">{{ stats.events }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="quick-card">
      <template #header><span class="card-title">系统管理入口</span></template>
      <div class="quick-links">
        <el-button @click="router.push('/admin/users')">用户管理</el-button>
        <el-button @click="router.push('/admin/sources')">信源管理</el-button>
        <el-button @click="router.push('/admin/tags')">标签管理</el-button>
        <el-button @click="router.push('/admin/categories')">分类管理</el-button>
        <el-button @click="router.push('/admin/logs')">操作日志</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="log-card">
      <template #header>
        <div class="card-head">
          <span class="card-title">最近操作日志</span>
          <el-button link type="primary" @click="router.push('/admin/logs')">查看全部</el-button>
        </div>
      </template>
      <el-table :data="recentLogs" border stripe style="width: 100%">
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column label="动作" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" type="info">{{ actionText(row.action) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="详情" min-width="280"><template #default="{ row }"><ExpandableText :text="row.detail" :lines="2" /></template></el-table-column>
        <template #empty>
          <el-empty description="暂无操作日志" />
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getUsers } from '@/api/users'
import { getSourceList } from '@/api/source'
import { getTagList } from '@/api/tag'
import { getCategoryList } from '@/api/category'
import { getNewsPage } from '@/api/news'
import { getEventList } from '@/api/event'
import { getLogs } from '@/api/logs'
import ExpandableText from '@/components/ExpandableText.vue'

const router = useRouter()

const loading = ref(false)
const errorMessage = ref('')
const recentLogs = ref([])

const stats = reactive({
  users: 0,
  sources: 0,
  tags: 0,
  categories: 0,
  news: 0,
  events: 0,
})

const actionMap = {
  LOGIN: '登录',
  NEWS_SUBMIT: '提交审核',
  REVIEW_APPROVE: '审核通过',
  REVIEW_REJECT: '审核驳回',
  NEWS_PUBLISH: '发布',
  NEWS_OFFLINE: '下线',
}

function actionText(action) {
  return actionMap[action] || action
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchDashboard() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [usersRes, sourcesRes, tagsRes, categoriesRes, newsRes, eventsRes, logsRes] = await Promise.all([
      getUsers(),
      getSourceList(),
      getTagList(),
      getCategoryList(),
      getNewsPage({ pageNum: 1, pageSize: 1 }),
      getEventList(),
      getLogs({ pageNum: 1, pageSize: 5 }),
    ])
    stats.users = usersRes.result?.length || 0
    stats.sources = sourcesRes.result?.length || 0
    stats.tags = tagsRes.result?.length || 0
    stats.categories = categoriesRes.result?.length || 0
    stats.news = Number(newsRes.result?.total || 0)
    stats.events = eventsRes.result?.length || 0
    recentLogs.value = logsRes.result?.records || []
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.admin-dashboard {
  min-height: 360px;
}

.error-alert {
  margin-bottom: 16px;
}

.dashboard-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.dashboard-head h2 {
  margin: 0 0 6px;
  color: #1f4e79;
  font-size: 20px;
}

.dashboard-head p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border-left: 4px solid #1f4e79;
}

.stat-label {
  margin-bottom: 8px;
  color: #909399;
  font-size: 13px;
}

.stat-value {
  color: #1f4e79;
  font-size: 28px;
  font-weight: 700;
}

.quick-card,
.log-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.card-title {
  color: #1f4e79;
  font-size: 15px;
  font-weight: 600;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

@media (max-width: 760px) {
  .dashboard-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
