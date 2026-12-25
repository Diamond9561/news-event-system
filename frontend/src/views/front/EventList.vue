<template>
  <FrontLayout>
    <PageBackButton class="detail-back-button" fallback="/" />
    <div class="page-header">
      <h2 class="page-title">国际事件追踪</h2>
      <p class="page-desc">按事件聚合相关新闻与时间线</p>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="地区">
          <el-input
            v-model="query.region"
            placeholder="如：中东、欧洲、全球"
            clearable
            style="width: 180px"
            @keyup.enter="fetchList"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px">
            <el-option v-for="item in EVENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="事件类型">
          <el-select v-model="query.eventType" clearable placeholder="全部" style="width: 140px">
            <el-option label="安全" value="安全" />
            <el-option label="经济" value="经济" />
            <el-option label="能源" value="能源" />
            <el-option label="科技" value="科技" />
            <el-option label="气候" value="气候" />
            <el-option label="人道主义" value="人道主义" />
          </el-select>
        </el-form-item>
        <el-form-item label="关注级别">
          <el-select v-model="query.focusLevel" clearable placeholder="全部" style="width: 140px">
            <el-option label="高度关注" value="high" />
            <el-option label="重点关注" value="watch" />
            <el-option label="普通关注" value="normal" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <div v-loading="loading" class="event-grid">
      <el-empty v-if="!loading && list.length === 0" description="暂无事件" />

      <el-card
        v-for="item in list"
        :key="item.id"
        shadow="hover"
        class="event-card"
        @click="router.push(`/events/${item.id}`)"
      >
        <div class="event-card-head">
          <h3 class="event-name">{{ item.eventName }}</h3>
          <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
            {{ focusText(item.focusLevel) }}
          </el-tag>
        </div>

        <div class="event-meta">
          <span>类型：{{ item.eventType || '-' }}</span>
          <span>地区：{{ item.region || '-' }}</span>
          <el-tag :type="eventStatusMeta(item.status).tagType" size="small" effect="plain" class="event-status-tag">状态：{{ eventStatusMeta(item.status).label }}</el-tag>
          <span>开始：{{ formatTime(item.startTime) }}</span>
          <span v-if="item.endTime">结束：{{ formatTime(item.endTime) }}</span>
        </div>
      </el-card>
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import { getEventList } from '@/api/event'
import { EVENT_STATUS_OPTIONS, eventStatusMeta } from '@/utils/eventStatus'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const errorMessage = ref('')
const list = ref([])

const query = reactive({
  region: typeof route.query.region === 'string' ? route.query.region : '',
  status: typeof route.query.status === 'string' ? route.query.status : '',
  eventType: typeof route.query.eventType === 'string' ? route.query.eventType : '',
  focusLevel: typeof route.query.focusLevel === 'string' ? route.query.focusLevel : '',
})

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

function focusText(level) {
  return focusMap[level]?.text || level
}

function focusTagType(level) {
  return focusMap[level]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getEventList({
      region: query.region.trim() || undefined,
      status: query.status || undefined,
      eventType: query.eventType || undefined,
      focusLevel: query.focusLevel || undefined,
    })
    list.value = res.result || []
  } catch (e) {
    list.value = []
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  syncQuery()
  fetchList()
}

function syncQuery() {
  const params = {}
  if (query.region.trim()) params.region = query.region.trim()
  if (query.status) params.status = query.status
  if (query.eventType) params.eventType = query.eventType
  if (query.focusLevel) params.focusLevel = query.focusLevel
  router.replace({ path: '/events', query: params })
}

function handleReset() {
  query.region = ''
  query.status = ''
  query.eventType = ''
  query.focusLevel = ''
  syncQuery()
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
  color: #1f4e79;
  margin-bottom: 4px;
}

.page-desc {
  font-size: 13px;
  color: #909399;
}

.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.error-alert {
  margin-bottom: 16px;
}

.event-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
}

.event-card {
  border-radius: 8px;
  cursor: pointer;
}

.event-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.event-name {
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 1.4;
}

.event-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}
.event-status-tag { align-self: flex-start; }
</style>
