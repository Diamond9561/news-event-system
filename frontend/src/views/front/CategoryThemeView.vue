<template>
  <FrontLayout>
    <div v-loading="loading" class="theme-page">
      <el-result
        v-if="errorMessage && !loading && !theme"
        icon="error"
        title="分类主题页加载失败"
        :sub-title="errorMessage"
      >
        <template #extra>
          <el-button type="primary" @click="fetchTheme">重新加载</el-button>
          <el-button @click="router.push('/news')">进入全站检索</el-button>
        </template>
      </el-result>

      <template v-else-if="theme">
        <section class="category-head">
          <div class="category-head-left">
            <div class="category-kicker">分类主题页</div>
            <h1 class="category-name">{{ theme.category.categoryName }}</h1>
            <p class="category-intro">{{ theme.themeIntro }}</p>
            <div class="category-meta">
              <span>本频道共有 {{ theme.newsTotal || 0 }} 条已发布新闻</span>
              <el-button link type="primary" @click="router.push('/news')">前往全站检索</el-button>
            </div>
          </div>
          <div class="category-head-right">
            <el-button
              v-if="userStore.isLoggedIn"
              :type="followState.followed ? 'success' : 'primary'"
              :loading="followLoading"
              @click="toggleFollow"
            >
              {{ followState.followed ? '已关注分类' : '关注分类' }}
            </el-button>
            <el-button v-else type="primary" plain @click="goLogin">登录后关注分类</el-button>
            <el-button
              v-if="userStore.isLoggedIn && userStore.roleCode === 'ANALYST' && followState.followed"
              :type="followState.special ? 'danger' : 'info'"
              plain
              :loading="followLoading"
              @click="toggleSpecial"
            >
              {{ followState.special ? '♥ 特别关注' : '♡ 设为特别关注' }}
            </el-button>
          </div>
        </section>

        <el-alert
          v-if="errorMessage"
          :title="`数据刷新失败：${errorMessage}`"
          type="warning"
          show-icon
          :closable="false"
          class="error-alert"
        />

        <section v-if="theme.headline" class="headline-section">
          <el-tag v-if="theme.headline.categoryName" size="small" effect="plain">
            {{ theme.headline.categoryName }}
          </el-tag>
          <h2 class="headline-title" @click="goNews(theme.headline.id)">
            {{ theme.headline.title }}
          </h2>
          <p class="headline-subtitle">{{ theme.headline.summary || '暂无摘要' }}</p>
          <div class="headline-meta">
            <span>{{ theme.headline.sourceName || '-' }}</span>
            <span>{{ formatTime(theme.headline.publishTime) }}</span>
            <el-button type="primary" link @click="goNews(theme.headline.id)">阅读全文</el-button>
          </div>
        </section>

        <section class="hero-section">
          <el-carousel
            v-if="theme.slides.length"
            height="320px"
            :interval="5000"
            :autoplay="true"
            :pause-on-hover="true"
            :loop="theme.slides.length > 2"
            arrow="always"
            class="hero-carousel"
          >
            <el-carousel-item v-for="slide in theme.slides" :key="slide.id">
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
          <el-empty v-else description="该分类暂无轮播新闻" />
        </section>

        <el-row :gutter="20" class="content-row">
          <el-col :xs="24" :lg="14">
            <el-card shadow="never" class="important-card">
              <template #header>
                <div class="section-head">
                  <h2>{{ theme.category.categoryName }}要闻</h2>
                  <span class="section-note">按发布时间排序</span>
                </div>
              </template>
              <el-empty v-if="!theme.importantNews.length" description="该分类暂无要闻" />
              <div v-else class="important-list">
                <div
                  v-for="item in theme.importantNews"
                  :key="item.id"
                  class="important-item"
                  @click="goNews(item.id)"
                >
                  <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" />
                  <div class="important-body">
                    <h3>{{ item.title }}</h3>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <span>{{ item.sourceName || '-' }} · {{ formatTime(item.publishTime) }}</span>
                  </div>
                </div>
              </div>
            </el-card>
          </el-col>

          <el-col :xs="24" :lg="10">
            <el-card shadow="never" class="event-card">
              <template #header>
                <div class="section-head">
                  <h2>{{ theme.eventSectionTitle || '相关事件' }}</h2>
                  <el-button link type="primary" @click="router.push('/events')">更多事件</el-button>
                </div>
              </template>
              <el-empty v-if="!theme.highFocusEvents.length" description="该分类暂无相关事件" />
              <div v-else class="event-list">
                <div
                  v-for="item in theme.highFocusEvents"
                  :key="item.id"
                  class="event-item"
                  @click="goEvent(item.id)"
                >
                  <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.eventName" @error="imageFallback" />
                  <div class="event-body">
                    <div class="event-head">
                      <h3>{{ item.eventName }}</h3>
                      <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
                        {{ focusText(item.focusLevel) }}
                      </el-tag>
                    </div>
                    <div class="event-meta">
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

        <section class="all-news-section">
          <div class="section-head section-head-title">
            <h2>{{ theme.category.categoryName }}全部新闻</h2>
            <span class="section-note">共 {{ newsTotal }} 条</span>
          </div>

          <el-alert
            v-if="newsError"
            :title="`新闻加载失败：${newsError}`"
            type="error"
            show-icon
            :closable="false"
            class="error-alert"
          />

          <div v-loading="newsLoading" class="news-list">
            <el-empty v-if="!newsLoading && newsList.length === 0" description="该分类暂无已发布新闻" />
            <el-card
              v-for="item in newsList"
              :key="item.id"
              shadow="hover"
              class="news-card"
              @click="goNews(item.id)"
            >
              <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" />
              <div class="news-body">
                <div class="news-card-meta">
                  <el-tag size="small" effect="plain">{{ item.categoryName || '-' }}</el-tag>
                  <span>{{ item.sourceName || '-' }}</span>
                  <span>{{ formatTime(item.publishTime) }}</span>
                </div>
                <h3>{{ item.title }}</h3>
                <p>{{ item.summary || '暂无摘要' }}</p>
              </div>
            </el-card>
          </div>

          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="pageNum"
              :page-size="pageSize"
              :total="newsTotal"
              layout="total, prev, pager, next"
              background
              @current-change="fetchNews"
            />
          </div>
        </section>

        <section class="tag-section">
          <div class="section-head section-head-title">
            <h2>相关标签</h2>
            <el-button link type="primary" @click="router.push('/news')">按标签检索</el-button>
          </div>
          <el-card shadow="never" class="tag-card">
            <el-empty v-if="!theme.relatedTags.length" description="该分类暂无标签" />
            <div v-else class="tag-cloud">
              <span
                v-for="tag in theme.relatedTags"
                :key="tag.id"
                class="tag-cloud-item"
                :style="tagStyle(tag.count)"
                @click="goTagNews(tag.id)"
              >
                {{ tag.tagName }} <em>{{ tag.count }}</em>
              </span>
            </div>
          </el-card>
        </section>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import { getCategoryTheme } from '@/api/category'
import { getNewsPage } from '@/api/news'
import { addFollow, checkFollow, removeFollow, updateFollow } from '@/api/follow'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const errorMessage = ref('')
const theme = ref(null)
const newsList = ref([])
const newsTotal = ref(0)
const pageNum = ref(1)
const pageSize = 6
const newsLoading = ref(false)
const newsError = ref('')
const followLoading = ref(false)
const followState = reactive({ followed: false, id: null, special: false })

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

const tagCountRange = computed(() => {
  const counts = (theme.value?.relatedTags || []).map((item) => Number(item.count) || 0)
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

function tagStyle(count) {
  const value = Number(count) || 0
  const { min, max } = tagCountRange.value
  const ratio = max === min ? 0.5 : (value - min) / (max - min)
  return {
    fontSize: `${13 + Math.round(ratio * 7)}px`,
    fontWeight: ratio > 0.5 ? 700 : 500,
    background: ratio > 0.66 ? '#d9e8f7' : ratio > 0.33 ? '#eaf2fb' : '#f5f9fd',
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

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function fetchTheme() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getCategoryTheme(route.params.id)
    theme.value = res.result || null
    pageNum.value = 1
    newsTotal.value = Number(theme.value?.newsTotal || 0)
    await loadFollowState()
    await fetchNews()
  } catch (e) {
    theme.value = null
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

async function fetchNews() {
  if (!theme.value) return
  newsLoading.value = true
  newsError.value = ''
  try {
    const isAggregate = theme.value.category?.categoryCode === 'news'
    const res = await getNewsPage({
      pageNum: pageNum.value,
      pageSize,
      categoryId: isAggregate ? undefined : theme.value.category.id,
      sort: 'latest',
    })
    const data = res.result || {}
    newsList.value = data.records || []
    newsTotal.value = Number(data.total || 0)
  } catch (e) {
    newsList.value = []
    newsError.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    newsLoading.value = false
  }
}

async function loadFollowState() {
  if (!userStore.isLoggedIn || !theme.value?.category) {
    followState.followed = false
    followState.id = null
    followState.special = false
    return
  }
  try {
    const res = await checkFollow('CATEGORY', theme.value.category.id)
    const data = res.result || {}
    followState.followed = Boolean(data.followed)
    followState.id = data.id || null
    followState.special = Boolean(data.special)
  } catch (e) {
    followState.followed = false
  }
}

async function toggleFollow() {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  followLoading.value = true
  try {
    if (followState.followed) {
      await removeFollow(followState.id)
      ElMessage.success('已取消关注该分类')
    } else {
      await addFollow('CATEGORY', theme.value.category.id, false)
      ElMessage.success('已关注该分类')
    }
    await loadFollowState()
  } finally {
    followLoading.value = false
  }
}

async function toggleSpecial() {
  if (!followState.id) return
  followLoading.value = true
  try {
    await updateFollow(followState.id, !followState.special)
    ElMessage.success(followState.special ? '已取消特别关注' : '已设为特别关注')
    await loadFollowState()
  } finally {
    followLoading.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    route.name === 'category-theme' && fetchTheme()
  },
  { immediate: true }
)
</script>

<style scoped>
.theme-page {
  min-height: 420px;
}

.category-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding: 22px 24px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: linear-gradient(110deg, #1f4e79 0%, #2e75b6 100%);
  color: #ffffff;
}

.category-head-left {
  min-width: 0;
}

.category-kicker {
  margin-bottom: 6px;
  font-size: 12px;
  opacity: 0.8;
  letter-spacing: 1px;
}

.category-name {
  margin: 0 0 8px;
  font-size: 30px;
  line-height: 1.2;
}

.category-intro {
  margin: 0 0 12px;
  max-width: 720px;
  font-size: 14px;
  line-height: 1.7;
  opacity: 0.92;
}

.category-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 12px;
  opacity: 0.85;
}

.category-meta .el-button {
  color: #ffffff;
}

.category-head-right {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex-shrink: 0;
}

.error-alert {
  margin-bottom: 16px;
}

.headline-section {
  padding: 20px 24px;
  margin-bottom: 16px;
  border-radius: 10px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
}

.headline-title {
  margin: 10px 0 8px;
  color: #1f2d3d;
  font-size: 27px;
  line-height: 1.4;
  cursor: pointer;
}

.headline-title:hover {
  color: #1f4e79;
}

.headline-subtitle {
  margin: 0 0 12px;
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
  margin-bottom: 18px;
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
  bottom: 24px;
  color: #ffffff;
}

.hero-text h2 {
  margin: 10px 0 8px;
  max-width: 820px;
  font-size: 24px;
  line-height: 1.45;
}

.hero-text p {
  margin: 0 0 8px;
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

.content-row {
  margin-bottom: 18px;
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
  margin: 22px 0 14px;
}

.section-note {
  color: #909399;
  font-size: 12px;
}

.important-card,
.event-card {
  height: 100%;
  border-radius: 10px;
}

.important-list,
.event-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.important-item,
.event-item {
  display: flex;
  gap: 12px;
  cursor: pointer;
}

.important-item img,
.event-item img {
  width: 122px;
  height: 82px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
  flex-shrink: 0;
}

.important-body,
.event-body {
  min-width: 0;
  flex: 1;
}

.important-body h3,
.event-body h3 {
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
.event-body p {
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

.event-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.event-meta {
  display: flex;
  gap: 10px;
  margin-bottom: 6px;
  color: #909399;
  font-size: 12px;
}

.news-list {
  min-height: 160px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.news-card {
  border-radius: 8px;
  cursor: pointer;
}

.news-card :deep(.el-card__body) {
  display: flex;
  gap: 16px;
  padding: 12px;
}

.news-card img {
  width: 210px;
  height: 132px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.news-body {
  min-width: 0;
  flex: 1;
}

.news-card-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  color: #909399;
  font-size: 12px;
}

.news-body h3 {
  margin: 8px 0 6px;
  color: #1f2d3d;
  font-size: 17px;
  line-height: 1.5;
}

.news-body p {
  margin: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.pagination-wrap {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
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
  line-height: 1.8;
}

.tag-cloud-item em {
  color: #909399;
  font-size: 11px;
  font-style: normal;
  font-weight: 400;
}

@media (max-width: 760px) {
  .category-head {
    flex-direction: column;
  }

  .category-head-right {
    flex-direction: row;
    flex-wrap: wrap;
  }

  .news-card :deep(.el-card__body) {
    flex-direction: column;
  }

  .news-card img {
    width: 100%;
    height: 180px;
  }
}
</style>
