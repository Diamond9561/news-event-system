<template>
  <FrontLayout>
    <div v-loading="loading" class="home-page">
      <el-alert
        v-if="errorMessage"
        :title="`首页数据加载失败：${errorMessage}`"
        type="error"
        show-icon
        :closable="false"
        class="error-alert"
      >
        <template #default>
          <el-button link type="primary" @click="fetchOverview">重新加载</el-button>
        </template>
      </el-alert>

      <section v-if="overview.headline" class="headline-section">
        <div class="headline-label">中国主题头条</div>
        <el-tag v-if="overview.headline.categoryName" size="small" effect="plain">
          {{ overview.headline.categoryName }}
        </el-tag>
        <h1 class="headline-title" @click="goNews(overview.headline.id)">
          {{ overview.headline.title }}
        </h1>
        <p class="headline-subtitle">{{ overview.headline.summary || '暂无摘要' }}</p>
        <div class="headline-meta">
          <span>{{ overview.headline.sourceName || '-' }}</span>
          <span>{{ formatTime(overview.headline.publishTime) }}</span>
          <el-button type="primary" link @click="goNews(overview.headline.id)">阅读全文</el-button>
        </div>
      </section>

      <section class="hero-section">
        <el-carousel
          v-if="overview.heroSlides.length"
          height="380px"
          :interval="5000"
          :autoplay="true"
          :pause-on-hover="true"
          arrow="always"
          class="hero-carousel"
        >
          <el-carousel-item v-for="slide in overview.heroSlides" :key="slide.id">
            <div class="hero-slide" @click="goNews(slide.id)">
              <img
                class="hero-image"
                :src="slide.coverImage || FALLBACK_IMAGE"
                :alt="slide.title"
                @error="imageFallback"
              />
              <div class="hero-overlay"></div>
              <div class="hero-text">
                <el-tag size="small" effect="dark" type="warning">{{ slide.categoryName || '要闻' }}</el-tag>
                <h2>{{ slide.title }}</h2>
                <p>{{ slide.summary || '暂无摘要' }}</p>
                <span>{{ slide.sourceName || '-' }} · {{ formatTime(slide.publishTime) }}</span>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
        <el-empty v-else-if="!loading" description="暂无首页轮播内容" />
      </section>

      <el-row :gutter="20" class="news-focus-row">
        <el-col :xs="24" :lg="14">
          <el-card shadow="never" class="important-card">
            <template #header>
              <div class="section-head">
                <h2>要闻列表</h2>
                <el-button link type="primary" @click="router.push('/news')">更多新闻</el-button>
              </div>
            </template>
            <el-empty v-if="!loading && overview.latestChinaNews.length === 0" description="暂无要闻" />
            <div v-else class="important-list">
              <div
                v-for="item in overview.latestChinaNews"
                :key="item.id"
                class="important-item"
                @click="goNews(item.id)"
              >
                <img
                  :src="item.coverImage || FALLBACK_IMAGE"
                  :alt="item.title"
                  @error="imageFallback"
                />
                <div class="important-body">
                  <h3>{{ item.title }}</h3>
                  <p>{{ item.summary || '暂无摘要' }}</p>
                  <span>{{ item.categoryName || '-' }} · {{ item.sourceName || '-' }} · {{ formatTime(item.publishTime) }}</span>
                </div>
              </div>
            </div>
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="10">
          <el-card shadow="never" class="focus-card">
            <template #header>
              <div class="section-head">
                <h2>高度关注事件</h2>
                <el-button link type="primary" @click="router.push('/events')">更多事件</el-button>
              </div>
            </template>
            <el-empty v-if="!loading && overview.highFocusEvents.length === 0" description="暂无高度关注事件" />
            <div v-else class="focus-list">
              <div
                v-for="item in overview.highFocusEvents"
                :key="item.id"
                class="focus-item"
                @click="goEvent(item.id)"
              >
                <img
                  :src="item.coverImage || FALLBACK_IMAGE"
                  :alt="item.eventName"
                  @error="imageFallback"
                />
                <div class="focus-body">
                  <div class="focus-head">
                    <h3>{{ item.eventName }}</h3>
                    <el-tag type="danger" size="small" effect="plain">{{ focusText(item.focusLevel) }}</el-tag>
                  </div>
                  <div class="focus-meta">
                    <span>{{ item.eventType || '-' }}</span>
                    <span>{{ item.region || '-' }}</span>
                  </div>
                  <p>{{ item.latestProgress || '暂无最新进展' }}</p>
                </div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <section class="overview-band">
        <div class="overview-head">
          <span class="overview-title">平台数据概览</span>
          <span class="overview-note">公开数据实时统计</span>
        </div>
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
        <div class="section-head section-head-title">
          <h2>分类新闻</h2>
          <span class="section-note">中国主题板块在前，国际观察板块靠后</span>
        </div>

        <el-empty v-if="!loading && overview.categorySections.length === 0" description="暂无分类新闻" />

        <div
          v-for="section in overview.categorySections"
          :key="section.id"
          class="category-board"
          :class="{ 'international-board': section.categoryCode === 'international' }"
        >
          <div class="category-board-head">
            <h3>{{ sectionTitle(section) }}</h3>
            <el-button link type="primary" @click="router.push({ path: '/news', query: { categoryId: section.id } })">
              更多
            </el-button>
          </div>
          <div class="category-news-grid">
            <el-card
              v-for="item in section.news"
              :key="item.id"
              shadow="hover"
              class="category-news-card"
              @click="goNews(item.id)"
            >
              <img
                :src="item.coverImage || FALLBACK_IMAGE"
                :alt="item.title"
                @error="imageFallback"
              />
              <div class="category-news-body">
                <div class="category-news-meta">
                  <el-tag size="small" effect="plain">{{ item.categoryName || '-' }}</el-tag>
                  <span>{{ item.sourceName || '-' }}</span>
                </div>
                <h4>{{ item.title }}</h4>
                <p>{{ item.summary || '暂无摘要' }}</p>
                <span class="category-news-time">{{ formatTime(item.publishTime) }}</span>
              </div>
            </el-card>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="section-head section-head-title">
          <h2>事件追踪</h2>
          <el-button link type="primary" @click="router.push('/events')">查看全部</el-button>
        </div>
        <div class="event-card-grid">
          <el-card
            v-for="item in overview.trackingEvents"
            :key="item.id"
            shadow="hover"
            class="event-card"
            @click="goEvent(item.id)"
          >
            <img
              :src="item.coverImage || FALLBACK_IMAGE"
              :alt="item.eventName"
              @error="imageFallback"
            />
            <div class="event-card-body">
              <div class="event-card-head">
                <h3>{{ item.eventName }}</h3>
                <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
                  {{ focusText(item.focusLevel) }}
                </el-tag>
              </div>
              <div class="event-card-meta">
                <span>{{ item.eventType || '-' }}</span>
                <span>{{ item.region || '-' }}</span>
              </div>
              <p>{{ item.latestProgress || '暂无最新进展' }}</p>
            </div>
          </el-card>
        </div>
      </section>

      <section class="section">
        <div class="section-head section-head-title">
          <h2>热门标签</h2>
          <el-button link type="primary" @click="router.push('/news')">按标签浏览新闻</el-button>
        </div>
        <el-card shadow="never" class="tag-card">
          <el-empty v-if="!loading && overview.hotTags.length === 0" description="暂无标签数据" />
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
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getHomeOverview } from '@/api/home'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')

const overview = reactive({
  publishedNewsTotal: null,
  trackingEventCount: null,
  sourceCount: null,
  recent7DaysCount: null,
  headline: null,
  heroSlides: [],
  latestChinaNews: [],
  categorySections: [],
  highFocusEvents: [],
  trackingEvents: [],
  hotTags: [],
})

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

const sectionTitleMap = {
  politics: '时政要闻',
  diplomacy: '外交纵横',
  economy: '经济观察',
  technology: '科技创新',
  society: '社会民生',
  culture: '文化传承',
  sports: '体育在线',
  ecology: '生态文明',
  international: '国际观察',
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

function sectionTitle(section) {
  return sectionTitleMap[section.categoryCode] || section.categoryName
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

function goNews(id) {
  router.push(`/news/${id}`)
}

function goEvent(id) {
  router.push(`/events/${id}`)
}

function goTagNews(tagId) {
  router.push({ path: '/news', query: { tagId } })
}

async function fetchOverview() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getHomeOverview()
    const data = res.result || {}
    Object.assign(overview, {
      publishedNewsTotal: data.publishedNewsTotal,
      trackingEventCount: data.trackingEventCount,
      sourceCount: data.sourceCount,
      recent7DaysCount: data.recent7DaysCount,
      headline: data.headline || null,
      heroSlides: data.heroSlides || [],
      latestChinaNews: data.latestChinaNews || [],
      categorySections: data.categorySections || [],
      highFocusEvents: data.highFocusEvents || [],
      trackingEvents: data.trackingEvents || [],
      hotTags: data.hotTags || [],
    })
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchOverview)
</script>

<style scoped>
.home-page {
  min-height: 420px;
}

.error-alert {
  margin-bottom: 16px;
}

.headline-section {
  padding: 24px 28px;
  margin-bottom: 18px;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
}

.headline-label {
  margin-bottom: 10px;
  color: #c00000;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 1px;
}

.headline-title {
  margin: 10px 0 10px;
  color: #1f2d3d;
  font-size: 30px;
  line-height: 1.35;
  cursor: pointer;
}

.headline-title:hover {
  color: #1f4e79;
}

.headline-subtitle {
  margin: 0 0 14px;
  color: #606266;
  font-size: 15px;
  line-height: 1.8;
}

.headline-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  color: #909399;
  font-size: 13px;
}

.hero-section {
  margin-bottom: 22px;
}

.hero-carousel {
  border-radius: 12px;
  overflow: hidden;
}

.hero-slide {
  position: relative;
  width: 100%;
  height: 100%;
  cursor: pointer;
  overflow: hidden;
}

.hero-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(13, 34, 58, 0.08) 0%, rgba(13, 34, 58, 0.82) 100%);
}

.hero-text {
  position: absolute;
  left: 28px;
  right: 28px;
  bottom: 30px;
  color: #ffffff;
}

.hero-text h2 {
  margin: 10px 0 8px;
  max-width: 820px;
  font-size: 26px;
  line-height: 1.45;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.35);
}

.hero-text p {
  margin: 0 0 10px;
  max-width: 760px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.hero-text span {
  color: rgba(255, 255, 255, 0.75);
  font-size: 12px;
}

.news-focus-row {
  margin-bottom: 18px;
}

.important-card,
.focus-card {
  height: 100%;
  border-radius: 10px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-head h2 {
  margin: 0;
  color: #1f4e79;
  font-size: 18px;
}

.section-head-title {
  margin: 26px 0 14px;
}

.section-note {
  color: #909399;
  font-size: 12px;
}

.important-list,
.focus-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.important-item,
.focus-item {
  display: flex;
  gap: 12px;
  cursor: pointer;
}

.important-item img,
.focus-item img {
  width: 122px;
  height: 82px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
  flex-shrink: 0;
}

.important-body,
.focus-body {
  min-width: 0;
  flex: 1;
}

.important-body h3,
.focus-body h3 {
  margin: 0 0 6px;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.important-body p,
.focus-body p {
  margin: 0 0 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.important-body span {
  color: #909399;
  font-size: 11px;
}

.focus-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.focus-meta {
  display: flex;
  gap: 10px;
  margin-bottom: 6px;
  color: #909399;
  font-size: 12px;
}

.overview-band {
  margin-bottom: 26px;
  padding: 18px 20px 2px;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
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

.category-board {
  margin-bottom: 18px;
  padding: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  background: #ffffff;
}

.international-board {
  background: #fafcff;
}

.category-board-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.category-board-head h3 {
  margin: 0;
  color: #1f4e79;
  font-size: 16px;
}

.category-news-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 12px;
}

.category-news-card {
  border-radius: 8px;
  cursor: pointer;
  overflow: hidden;
}

.category-news-card :deep(.el-card__body) {
  padding: 0;
}

.category-news-card img {
  display: block;
  width: 100%;
  height: 130px;
  object-fit: cover;
  background: #eef3f9;
}

.category-news-body {
  padding: 12px;
}

.category-news-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 12px;
}

.category-news-body h4 {
  margin: 8px 0 6px;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.category-news-body p {
  margin: 0 0 8px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.category-news-time {
  color: #909399;
  font-size: 11px;
}

.event-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(330px, 1fr));
  gap: 16px;
}

.event-card {
  border-radius: 8px;
  cursor: pointer;
  overflow: hidden;
}

.event-card :deep(.el-card__body) {
  padding: 0;
}

.event-card > :deep(.el-card__body) > img {
  display: block;
  width: 100%;
  height: 150px;
  object-fit: cover;
  background: #eef3f9;
}

.event-card-body {
  padding: 14px;
}

.event-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.event-card-head h3 {
  margin: 0;
  color: #1f2d3d;
  font-size: 15px;
  line-height: 1.5;
}

.event-card-meta {
  display: flex;
  gap: 12px;
  margin: 6px 0 8px;
  color: #909399;
  font-size: 12px;
}

.event-card-body p {
  margin: 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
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

@media (max-width: 900px) {
  .headline-title {
    font-size: 24px;
  }

  .hero-text h2 {
    font-size: 21px;
  }

  .important-item img,
  .focus-item img {
    width: 96px;
    height: 68px;
  }
}

@media (max-width: 640px) {
  .headline-section {
    padding: 18px;
  }

  .headline-title {
    font-size: 21px;
  }

  .hero-text {
    left: 16px;
    right: 16px;
    bottom: 20px;
  }

  .hero-text h2 {
    font-size: 18px;
  }

  .category-news-grid,
  .event-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
