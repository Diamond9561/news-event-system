<template>
  <FrontLayout>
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
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 160px">
            <el-option label="追踪中" value="tracking" />
            <el-option label="已归档" value="archived" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchList">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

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
          <span>状态：{{ item.status === 'archived' ? '已归档' : '追踪中' }}</span>
          <span>开始：{{ formatTime(item.startTime) }}</span>
        </div>
      </el-card>
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getEventList } from '@/api/event'

const router = useRouter()

const loading = ref(false)
const list = ref([])

const query = reactive({
  region: '',
  status: '',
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
  try {
    const res = await getEventList({
      region: query.region || undefined,
      status: query.status || undefined,
    })
    list.value = res.result || []
  } finally {
    loading.value = false
  }
}

function handleReset() {
  query.region = ''
  query.status = ''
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
</style>