<template>
  <div v-loading="loading" class="analytics-page">
    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <el-row :gutter="16">
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">新闻总数</div>
          <div class="stat-value">{{ statValue(stats.newsTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">事件总数</div>
          <div class="stat-value">{{ statValue(stats.eventTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">待审数量</div>
          <div class="stat-value">{{ statValue(stats.pendingCount) }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="table-row">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="table-card">
          <template #header>
            <span class="card-title">按地区统计</span>
          </template>
          <el-table :data="stats.regionStats" border stripe style="width: 100%">
            <el-table-column prop="name" label="地区" min-width="140" />
            <el-table-column prop="count" label="新闻数量" width="120" align="center" />
            <template #empty>
              <el-empty description="暂无地区数据" :image-size="60" />
            </template>
          </el-table>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="table-card">
          <template #header>
            <span class="card-title">按事件类型统计</span>
          </template>
          <el-table :data="stats.eventTypeStats" border stripe style="width: 100%">
            <el-table-column prop="name" label="事件类型" min-width="140" />
            <el-table-column prop="count" label="事件数量" width="120" align="center" />
            <template #empty>
              <el-empty description="暂无事件类型数据" :image-size="60" />
            </template>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="trend-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">最近 7 天新闻发布趋势</span>
          <el-button link type="primary" :loading="loading" @click="fetchStats">刷新</el-button>
        </div>
      </template>
      <el-table :data="stats.publishTrend" border stripe style="width: 100%">
        <el-table-column prop="date" label="日期" min-width="160" />
        <el-table-column prop="count" label="发布数量" width="140" align="center" />
        <template #empty>
          <el-empty description="暂无发布趋势数据" :image-size="60" />
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getAnalyticsOverview } from '@/api/analytics'

const loading = ref(false)
const errorMessage = ref('')
const stats = reactive({
  newsTotal: null,
  eventTotal: null,
  pendingCount: null,
  regionStats: [],
  eventTypeStats: [],
  publishTrend: [],
})

function statValue(value) {
  return value == null ? '-' : value
}

async function fetchStats() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getAnalyticsOverview()
    const data = res.result || {}
    stats.newsTotal = data.newsTotal
    stats.eventTotal = data.eventTotal
    stats.pendingCount = data.pendingCount
    stats.regionStats = data.regionStats || []
    stats.eventTypeStats = data.eventTypeStats || []
    stats.publishTrend = data.publishTrend || []
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchStats)
</script>

<style scoped>
.analytics-page {
  min-height: 300px;
}

.error-alert {
  margin-bottom: 16px;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border-left: 4px solid #1f4e79;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: #1f4e79;
  line-height: 1.2;
}

.table-row {
  margin-bottom: 16px;
}

.table-card,
.trend-card {
  border-radius: 8px;
  margin-bottom: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f4e79;
}
</style>
