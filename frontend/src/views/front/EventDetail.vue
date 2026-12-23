<template>
  <FrontLayout>
    <div v-loading="loading" class="detail-wrap">
      <el-button class="back-btn" size="small" @click="router.back()">返回</el-button>

      <template v-if="event">
        <el-card shadow="never" class="event-info">
          <div class="head">
            <div class="head-left">
              <h2 class="name">{{ event.eventName }}</h2>
              <el-tag :type="focusTagType(event.focusLevel)" effect="plain">
                {{ focusText(event.focusLevel) }}
              </el-tag>
            </div>

            <div class="head-right">
              <template v-if="userStore.isLoggedIn">
                <el-button
                  :type="isFavorited ? 'success' : 'primary'"
                  :loading="favLoading"
                  @click="toggleFavorite"
                >
                  {{ isFavorited ? '已收藏（点击取消）' : '收藏事件' }}
                </el-button>
              </template>
              <template v-else>
                <el-button type="primary" plain @click="goLogin">
                  登录后收藏
                </el-button>
              </template>
            </div>
          </div>

          <div class="meta">
            <span>类型：{{ event.eventType || '-' }}</span>
            <span>地区：{{ event.region || '-' }}</span>
            <span>状态：{{ event.status === 'archived' ? '已归档' : '追踪中' }}</span>
            <span>开始：{{ formatTime(event.startTime) }}</span>
          </div>
        </el-card>

        <el-card shadow="never" class="timeline-card">
          <template #header>
            <span class="card-title">事件时间线</span>
          </template>

          <el-empty v-if="!event.newsList?.length" description="暂无已发布的相关新闻" />

          <el-timeline v-else>
            <el-timeline-item
              v-for="news in event.newsList"
              :key="news.id"
              :timestamp="formatTime(news.publishTime)"
              placement="top"
            >
              <div class="timeline-item" @click="router.push(`/news/${news.id}`)">
                <h4 class="timeline-title">{{ news.title }}</h4>
                <p class="timeline-summary">{{ news.summary || '暂无摘要' }}</p>
                <span class="timeline-source">信源：{{ news.sourceName || '-' }}</span>
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </template>

      <el-empty v-else-if="!loading" description="事件不存在" />
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import { getEventDetail } from '@/api/event'
import { addFavorite, removeFavorite, checkFavorite } from '@/api/favorite'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const event = ref(null)
const isFavorited = ref(false)
const favLoading = ref(false)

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

async function fetchDetail() {
  loading.value = true
  try {
    const res = await getEventDetail(route.params.id)
    event.value = res.result
    if (event.value && userStore.isLoggedIn) {
      const checkRes = await checkFavorite(event.value.id)
      isFavorited.value = Boolean(checkRes.result)
    }
  } catch (e) {
    event.value = null
  } finally {
    loading.value = false
  }
}

async function toggleFavorite() {
  if (!event.value) return
  favLoading.value = true
  try {
    if (isFavorited.value) {
      await removeFavorite(event.value.id)
      isFavorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(event.value.id)
      isFavorited.value = true
      ElMessage.success('收藏成功')
    }
  } finally {
    favLoading.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

onMounted(fetchDetail)
</script>

<style scoped>
.detail-wrap {
  max-width: 960px;
  margin: 0 auto;
}

.back-btn {
  margin-bottom: 16px;
}

.event-info {
  margin-bottom: 16px;
  border-radius: 8px;
}

.head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}

.head-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.head-right {
  flex-shrink: 0;
}

.name {
  font-size: 20px;
  font-weight: 700;
  color: #1f4e79;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: #909399;
}

.timeline-card {
  border-radius: 8px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f4e79;
}

.timeline-item {
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background 0.2s;
}

.timeline-item:hover {
  background: #f5f7fa;
}

.timeline-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
  margin-bottom: 6px;
}

.timeline-summary {
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
  margin-bottom: 6px;
}

.timeline-source {
  font-size: 12px;
  color: #909399;
}
</style>