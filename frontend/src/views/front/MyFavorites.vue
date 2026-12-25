<template>
  <FrontLayout>
    <PageBackButton class="detail-back-button" fallback="/profile" />
    <div class="page-header">
      <h2 class="page-title">我的收藏</h2>
      <p class="page-desc">你收藏和持续关注的事件</p>
    </div>

    <div v-loading="loading" class="event-grid">
      <el-empty v-if="!loading && list.length === 0" description="还没有收藏任何事件">
        <el-button type="primary" @click="router.push('/events')">去看看事件</el-button>
      </el-empty>

      <el-card
        v-for="item in list"
        :key="item.id"
        shadow="hover"
        class="event-card"
      >
        <div class="event-card-head" @click="router.push(`/events/${item.id}`)">
          <h3 class="event-name">{{ item.eventName }}</h3>
          <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
            {{ focusText(item.focusLevel) }}
          </el-tag>
        </div>

        <div class="event-meta" @click="router.push(`/events/${item.id}`)">
          <span>类型：{{ item.eventType || '-' }}</span>
          <span>地区：{{ item.region || '-' }}</span>
          <span>状态：{{ eventStatusText(item.status) }}</span>
          <span>开始：{{ formatTime(item.startTime) }}</span>
        </div>

        <div class="event-actions">
          <el-button size="small" @click="router.push(`/events/${item.id}`)">查看详情</el-button>
          <el-button size="small" type="danger" plain @click="handleRemove(item.id)">取消收藏</el-button>
        </div>
      </el-card>
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import { getMyFavorites, removeFavorite } from '@/api/favorite'
import { eventStatusText } from '@/utils/eventStatus'

const router = useRouter()

const loading = ref(false)
const list = ref([])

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
    const res = await getMyFavorites()
    list.value = res.result || []
  } finally {
    loading.value = false
  }
}

async function handleRemove(eventId) {
  await removeFavorite(eventId)
  ElMessage.success('已取消收藏')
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

.event-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
  min-height: 160px;
}

.event-card {
  border-radius: 8px;
}

.event-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  cursor: pointer;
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
  margin-bottom: 14px;
  cursor: pointer;
}

.event-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
