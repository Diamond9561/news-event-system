<template>
  <FrontLayout>
    <section class="hero">
      <div class="hero-content">
        <h1>国际新闻事件管理系统</h1>
        <p>以事件为核心，聚合新闻、信源、标签与审核流程，服务国际新闻研判与追踪。</p>
        <div class="hero-actions">
          <el-button type="primary" @click="router.push('/news')">浏览新闻</el-button>
          <el-button @click="router.push('/events')">查看事件</el-button>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>最新新闻</h2>
        <el-button link type="primary" @click="router.push('/news')">查看全部</el-button>
      </div>

      <div v-loading="newsLoading" class="news-grid">
        <el-empty v-if="!newsLoading && latestNews.length === 0" description="暂无已发布新闻" />
        <el-card
          v-for="item in latestNews"
          :key="item.id"
          shadow="hover"
          class="news-card"
          @click="router.push(`/news/${item.id}`)"
        >
          <h3 class="news-title">{{ item.title }}</h3>
          <p class="news-summary">{{ item.summary || '暂无摘要' }}</p>
          <div class="news-meta">
            <span>{{ item.sourceName || '-' }}</span>
            <span>{{ formatTime(item.publishTime) }}</span>
          </div>
        </el-card>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>追踪事件</h2>
        <el-button link type="primary" @click="router.push('/events')">查看全部</el-button>
      </div>

      <div v-loading="eventLoading" class="event-grid">
        <el-empty v-if="!eventLoading && events.length === 0" description="暂无事件" />
        <el-card
          v-for="item in events"
          :key="item.id"
          shadow="hover"
          class="event-card"
          @click="router.push(`/events/${item.id}`)"
        >
          <div class="event-head">
            <h3 class="event-name">{{ item.eventName }}</h3>
            <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
              {{ focusText(item.focusLevel) }}
            </el-tag>
          </div>
          <div class="event-meta">
            <span>{{ item.eventType || '-' }}</span>
            <span>{{ item.region || '-' }}</span>
            <span>{{ formatTime(item.startTime) }}</span>
          </div>
        </el-card>
      </div>
    </section>
  </FrontLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getNewsPage } from '@/api/news'
import { getEventList } from '@/api/event'

const router = useRouter()

const newsLoading = ref(false)
const eventLoading = ref(false)
const latestNews = ref([])
const events = ref([])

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

async function fetchLatestNews() {
  newsLoading.value = true
  try {
    const res = await getNewsPage({ pageNum: 1, pageSize: 6 })
    latestNews.value = res.result?.records || []
  } finally {
    newsLoading.value = false
  }
}

async function fetchEvents() {
  eventLoading.value = true
  try {
    const res = await getEventList()
    events.value = (res.result || []).slice(0, 3)
  } finally {
    eventLoading.value = false
  }
}

onMounted(() => {
  fetchLatestNews()
  fetchEvents()
})
</script>

<style scoped>
.hero {
  background: linear-gradient(135deg, #1f4e79 0%, #2e75b6 100%);
  color: #ffffff;
  border-radius: 12px;
  padding: 40px 36px;
  margin-bottom: 28px;
}

.hero-content h1 {
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 10px;
}

.hero-content p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.8;
  max-width: 640px;
  margin-bottom: 20px;
}

.hero-actions {
  display: flex;
  gap: 12px;
}

.section {
  margin-bottom: 32px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.section-head h2 {
  font-size: 18px;
  font-weight: 700;
  color: #1f4e79;
}

.news-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
  min-height: 120px;
}

.news-card {
  border-radius: 8px;
  cursor: pointer;
}

.news-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 1.5;
  margin-bottom: 8px;
}

.news-summary {
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.news-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
}

.event-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
  min-height: 100px;
}

.event-card {
  border-radius: 8px;
  cursor: pointer;
}

.event-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}

.event-name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.event-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 12px;
  color: #909399;
}
</style>