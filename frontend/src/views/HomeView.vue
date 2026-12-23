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

    <section v-loading="overviewLoading" class="overview-band">
      <div class="overview-head">
        <span class="overview-title">平台数据概览</span>
        <span class="overview-note">公开数据实时统计</span>
      </div>
      <el-alert
        v-if="overviewError"
        :title="`数据概览加载失败：${overviewError}`"
        type="error"
        show-icon
        :closable="false"
        class="overview-error"
      />
      <el-row :gutter="16">
        <el-col :xs="12" :sm="6">
          <div class="overview-item">
            <div class="overview-label">公开新闻</div>
            <div class="overview-value">{{ statValue(overview.publishedNewsTotal) }}</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="overview-item">
            <div class="overview-label">追踪中事件</div>
            <div class="overview-value">{{ statValue(overview.trackingEventCount) }}</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="overview-item">
            <div class="overview-label">信源数量</div>
            <div class="overview-value">{{ statValue(overview.sourceCount) }}</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="overview-item">
            <div class="overview-label">近7天更新</div>
            <div class="overview-value">{{ statValue(overview.recent7DaysCount) }}</div>
          </div>
        </el-col>
      </el-row>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>高度关注事件</h2>
        <el-button link type="primary" @click="router.push('/events')">查看全部</el-button>
      </div>

      <div v-loading="overviewLoading" class="event-grid">
        <el-empty
          v-if="!overviewLoading && overview.highFocusEvents.length === 0"
          description="暂无高度关注事件"
        />
        <el-card
          v-for="item in overview.highFocusEvents"
          :key="item.id"
          shadow="hover"
          class="event-card"
          @click="router.push(`/events/${item.id}`)"
        >
          <div class="event-head">
            <h3 class="event-name">{{ item.eventName }}</h3>
            <el-tag type="danger" size="small" effect="plain">
              {{ focusText(item.focusLevel) }}
            </el-tag>
          </div>
          <div class="event-meta">
            <span>{{ item.eventType || '-' }}</span>
            <span>{{ item.region || '-' }}</span>
            <span>{{ formatTime(item.startTime) }}</span>
          </div>
          <p v-if="item.latestProgress" class="high-progress">{{ item.latestProgress }}</p>
        </el-card>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <h2>最新新闻</h2>
        <el-button link type="primary" @click="router.push('/news')">查看全部</el-button>
      </div>

      <el-alert
        v-if="newsError"
        :title="`最新新闻加载失败：${newsError}`"
        type="error"
        show-icon
        :closable="false"
        class="section-error"
      />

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

      <el-alert
        v-if="eventsError"
        :title="`追踪事件加载失败：${eventsError}`"
        type="error"
        show-icon
        :closable="false"
        class="section-error"
      />

      <div v-loading="eventLoading" class="event-grid">
        <el-empty v-if="!eventLoading && events.length === 0" description="暂无追踪中事件" />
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

    <section class="section">
      <div class="section-head">
        <h2>热门标签</h2>
        <el-button link type="primary" @click="router.push('/news')">按标签浏览新闻</el-button>
      </div>

      <el-card shadow="never" class="tag-card" v-loading="overviewLoading">
        <el-empty v-if="!overviewLoading && overview.hotTags.length === 0" description="暂无标签数据" />
        <div v-else class="tag-cloud">
          <span
            v-for="tag in overview.hotTags"
            :key="tag.id"
            class="tag-cloud-item"
            :style="tagStyle(tag.count)"
            @click="goTagNews(tag.id)"
          >
            {{ tag.tagName }}
            <em>{{ tag.count }}</em>
          </span>
        </div>
      </el-card>
    </section>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getHomeOverview } from '@/api/home'
import { getNewsPage } from '@/api/news'
import { getEventList } from '@/api/event'

const router = useRouter()

const overviewLoading = ref(false)
const overviewError = ref('')
const newsLoading = ref(false)
const newsError = ref('')
const eventLoading = ref(false)
const eventsError = ref('')
const latestNews = ref([])
const events = ref([])

const overview = reactive({
  publishedNewsTotal: null,
  trackingEventCount: null,
  sourceCount: null,
  recent7DaysCount: null,
  highFocusEvents: [],
  hotTags: [],
})

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

const tagCountRange = computed(() => {
  const counts = overview.hotTags.map((item) => Number(item.count) || 0)
  if (!counts.length) return { min: 0, max: 1 }
  return { min: Math.min(...counts), max: Math.max(...counts) }
})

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

function statValue(value) {
  return value == null ? '-' : value
}

function tagStyle(count) {
  const value = Number(count) || 0
  const { min, max } = tagCountRange.value
  const ratio = max === min ? 0.5 : (value - min) / (max - min)
  const background = ratio > 0.66 ? '#d9e8f7' : ratio > 0.33 ? '#eaf2fb' : '#f5f9fd'
  return {
    fontSize: `${13 + Math.round(ratio * 7)}px`,
    fontWeight: ratio > 0.5 ? 700 : 500,
    background,
  }
}

function goTagNews(tagId) {
  router.push({ path: '/news', query: { tagId } })
}

async function fetchOverview() {
  overviewLoading.value = true
  overviewError.value = ''
  try {
    const res = await getHomeOverview()
    const data = res.result || {}
    overview.publishedNewsTotal = data.publishedNewsTotal
    overview.trackingEventCount = data.trackingEventCount
    overview.sourceCount = data.sourceCount
    overview.recent7DaysCount = data.recent7DaysCount
    overview.highFocusEvents = data.highFocusEvents || []
    overview.hotTags = data.hotTags || []
  } catch (e) {
    overviewError.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    overviewLoading.value = false
  }
}

async function fetchLatestNews() {
  newsLoading.value = true
  newsError.value = ''
  try {
    const res = await getNewsPage({ pageNum: 1, pageSize: 6, status: 'published' })
    latestNews.value = res.result?.records || []
  } catch (e) {
    latestNews.value = []
    newsError.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    newsLoading.value = false
  }
}

async function fetchEvents() {
  eventLoading.value = true
  eventsError.value = ''
  try {
    const res = await getEventList({ status: 'tracking' })
    events.value = (res.result || []).slice(0, 3)
  } catch (e) {
    events.value = []
    eventsError.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    eventLoading.value = false
  }
}

onMounted(() => {
  fetchOverview()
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
  margin-bottom: 24px;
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

.overview-band {
  margin-bottom: 28px;
  padding: 18px 20px 2px;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  box-shadow: 0 4px 16px rgba(31, 78, 121, 0.06);
}

.overview-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}

.overview-title {
  color: #1f4e79;
  font-size: 16px;
  font-weight: 700;
}

.overview-note {
  color: #909399;
  font-size: 12px;
}

.overview-error {
  margin-bottom: 14px;
}

.overview-item {
  margin-bottom: 16px;
  padding: 14px 16px;
  border-radius: 8px;
  background: #f5f8fc;
}

.overview-label {
  margin-bottom: 8px;
  color: #909399;
  font-size: 13px;
}

.overview-value {
  color: #1f4e79;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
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

.section-error {
  margin-bottom: 14px;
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

.high-progress {
  margin: 10px 0 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.tag-card {
  border-radius: 8px;
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px 12px;
}

.tag-cloud-item {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 16px;
  color: #1f4e79;
  cursor: pointer;
  transition: color 0.2s, box-shadow 0.2s, transform 0.2s;
  line-height: 1.8;
}

.tag-cloud-item:hover {
  color: #2e75b6;
  box-shadow: 0 2px 8px rgba(31, 78, 121, 0.12);
  transform: translateY(-1px);
}

.tag-cloud-item em {
  color: #909399;
  font-size: 11px;
  font-style: normal;
  font-weight: 400;
}
</style>
