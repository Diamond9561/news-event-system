<template>
  <FrontLayout>
    <div v-loading="loading" class="detail-wrap">
      <el-button class="back-btn" size="small" @click="router.back()">返回</el-button>

      <el-result
        v-if="errorMessage && !loading"
        icon="error"
        title="事件加载失败"
        :sub-title="errorMessage"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/events')">返回事件列表</el-button>
          <el-button @click="fetchDetail">重新加载</el-button>
        </template>
      </el-result>

      <el-empty v-else-if="notFound && !loading" description="事件不存在">
        <el-button type="primary" @click="router.push('/events')">返回事件列表</el-button>
      </el-empty>

      <template v-else-if="event">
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
                <el-button
                  v-if="canFollow"
                  :type="followState.followed ? 'success' : 'primary'"
                  plain
                  :loading="followLoading"
                  @click="toggleFollow"
                >
                  {{ followState.followed ? '已关注事件' : '关注事件' }}
                </el-button>
                <el-button
                  v-if="canFollow && userStore.roleCode === 'ANALYST' && followState.followed"
                  :type="followState.special ? 'danger' : 'info'"
                  plain
                  :loading="followLoading"
                  @click="toggleSpecial"
                >
                  {{ followState.special ? '♥ 特别关注' : '♡ 设为特别关注' }}
                </el-button>
              </template>
              <template v-else>
                <el-button type="primary" plain @click="goLogin">
                  登录后收藏
                </el-button>
                <el-button v-if="userStore.roleCode === 'USER' || !userStore.roleCode" plain @click="goLogin">
                  登录后关注
                </el-button>
              </template>
            </div>
          </div>

          <div class="meta">
            <span>类型：{{ event.eventType || '-' }}</span>
            <span>地区：{{ event.region || '-' }}</span>
            <span>状态：{{ event.status === 'archived' ? '已归档' : '追踪中' }}</span>
            <span>开始：{{ formatTime(event.startTime) }}</span>
            <span v-if="event.endTime">结束：{{ formatTime(event.endTime) }}</span>
          </div>

          <figure class="event-figure">
            <img
              :src="event.coverImage || FALLBACK_IMAGE"
              :alt="event.imageCaption || event.eventName"
              @error="imageFallback"
            />
            <figcaption>
              {{ event.imageCaption || '事件配图（示意图）' }}
              <span class="image-credit">{{ event.imageCredit || 'AI 生成示意图' }}</span>
            </figcaption>
          </figure>

          <div class="content-block">
            <h3 class="content-title">事件背景</h3>
            <p class="content-text">{{ event.description || '暂无事件背景说明' }}</p>
          </div>

          <div class="content-block progress-block">
            <h3 class="content-title">最新进展</h3>
            <p class="content-text">{{ event.latestProgress || '暂无最新进展' }}</p>
          </div>
        </el-card>

        <el-row :gutter="16" class="stat-row">
          <el-col :xs="12" :sm="6">
            <el-card shadow="never" class="stat-card">
              <div class="stat-label">关联已发布新闻</div>
              <div class="stat-value">{{ event.publishedNewsCount ?? 0 }}<span class="stat-unit"> 条</span></div>
            </el-card>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-card shadow="never" class="stat-card">
              <div class="stat-label">涉及信源</div>
              <div class="stat-value">{{ event.sourceCount ?? 0 }}<span class="stat-unit"> 家</span></div>
            </el-card>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-card shadow="never" class="stat-card">
              <div class="stat-label">事件持续天数</div>
              <div class="stat-value">
                {{ event.durationDays != null ? event.durationDays : '-' }}<span class="stat-unit"> 天</span>
              </div>
            </el-card>
          </el-col>
          <el-col :xs="12" :sm="6">
            <el-card shadow="never" class="stat-card">
              <div class="stat-label">最近更新时间</div>
              <div class="stat-value stat-date">{{ formatTime(event.latestUpdateTime) }}</div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="source-card">
              <template #header>
                <span class="card-title">信源分布</span>
              </template>
              <el-empty
                v-if="!event.sourceStats?.length"
                description="暂无信源统计"
                :image-size="60"
              />
              <div v-else class="source-list">
                <div
                  v-for="source in event.sourceStats"
                  :key="source.sourceId"
                  class="source-row"
                >
                  <span class="source-name">{{ source.sourceName }}</span>
                  <div class="source-bar">
                    <div
                      class="source-bar-inner"
                      :style="{ width: sourceBarWidth(source.count) }"
                    ></div>
                  </div>
                  <span class="source-count">{{ source.count }} 条</span>
                </div>
              </div>
            </el-card>
          </el-col>

          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="related-card">
              <template #header>
                <span class="card-title">相关事件推荐</span>
              </template>
              <el-empty
                v-if="!event.relatedEvents?.length"
                description="暂无相关事件"
                :image-size="60"
              />
              <div v-else class="related-list">
                <div
                  v-for="item in event.relatedEvents"
                  :key="item.id"
                  class="related-item"
                  @click="router.push(`/events/${item.id}`)"
                >
                  <div class="related-head">
                    <h4 class="related-name">{{ item.eventName }}</h4>
                    <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
                      {{ focusText(item.focusLevel) }}
                    </el-tag>
                  </div>
                  <div class="related-meta">
                    <span>{{ item.eventType || '-' }}</span>
                    <span>{{ item.region || '-' }}</span>
                  </div>
                  <p v-if="item.latestProgress" class="related-progress">{{ item.latestProgress }}</p>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>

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
                <img
                  class="timeline-thumb"
                  :src="news.coverImage || FALLBACK_IMAGE"
                  :alt="news.title"
                  @error="imageFallback"
                />
                <div class="timeline-body">
                  <h4 class="timeline-title">{{ news.title }}</h4>
                  <p class="timeline-summary">{{ news.summary || '暂无摘要' }}</p>
                  <span class="timeline-source">信源：{{ news.sourceName || '-' }}</span>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import { getEventDetail } from '@/api/event'
import { addFavorite, removeFavorite, checkFavorite } from '@/api/favorite'
import { addFollow, checkFollow, removeFollow, updateFollow } from '@/api/follow'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const event = ref(null)
const isFavorited = ref(false)
const favLoading = ref(false)
const followLoading = ref(false)
const followState = reactive({ followed: false, id: null, special: false })
const canFollow = computed(() => ['USER', 'ANALYST'].includes(userStore.roleCode))
const notFound = ref(false)
const errorMessage = ref('')

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

const maxSourceCount = computed(() => {
  const counts = event.value?.sourceStats?.map((item) => Number(item.count) || 0) || []
  return Math.max(1, ...counts)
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

function sourceBarWidth(count) {
  const percent = Math.round((Number(count) / maxSourceCount.value) * 100)
  return `${Math.max(4, percent)}%`
}

async function fetchDetail() {
  loading.value = true
  event.value = null
  notFound.value = false
  errorMessage.value = ''
  followState.followed = false
  followState.id = null
  followState.special = false
  try {
    const res = await getEventDetail(route.params.id)
    event.value = res.result || null
    if (!event.value) {
      notFound.value = true
    } else if (userStore.isLoggedIn) {
      const checkRes = await checkFavorite(event.value.id)
      isFavorited.value = Boolean(checkRes.result)
      if (canFollow.value) {
        await loadFollowState()
      }
    }
  } catch (e) {
    const status = e.response?.status
    if (status === 404 || String(e.message || '').includes('不存在')) {
      notFound.value = true
    } else {
      errorMessage.value = e.response?.data?.message || e.message || '网络异常，请稍后重试'
    }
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

async function loadFollowState() {
  if (!event.value || !userStore.isLoggedIn || !canFollow.value) {
    followState.followed = false
    followState.id = null
    followState.special = false
    return
  }
  try {
    const res = await checkFollow('EVENT', event.value.id)
    const data = res.result || {}
    followState.followed = Boolean(data.followed)
    followState.id = data.id || null
    followState.special = Boolean(data.special)
  } catch (e) {
    followState.followed = false
    followState.id = null
    followState.special = false
  }
}

async function toggleFollow() {
  if (!event.value) return
  followLoading.value = true
  try {
    if (followState.followed) {
      await removeFollow(followState.id)
      ElMessage.success('已取消关注该事件')
    } else {
      await addFollow('EVENT', event.value.id)
      ElMessage.success('已关注该事件')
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
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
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

.content-block {
  margin-top: 18px;
  padding: 14px 16px;
  border-radius: 8px;
  background: #f5f8fc;
}

.event-figure {
  margin: 18px 0 0;
}

.event-figure img {
  display: block;
  width: 100%;
  max-height: 420px;
  object-fit: cover;
  border-radius: 8px;
  background: #eef3f9;
}

.event-figure figcaption {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.image-credit {
  margin-left: 8px;
  padding: 1px 6px;
  border-radius: 3px;
  background: #f0f4f9;
  color: #7f95ab;
}

.progress-block {
  border-left: 4px solid #2e75b6;
}

.content-title {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: #1f4e79;
}

.content-text {
  margin: 0;
  color: #303133;
  font-size: 14px;
  line-height: 1.85;
  white-space: pre-wrap;
}

.stat-row {
  margin-bottom: 0;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.stat-label {
  margin-bottom: 10px;
  color: #909399;
  font-size: 13px;
}

.stat-value {
  color: #1f4e79;
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
}

.stat-unit {
  font-size: 13px;
  font-weight: 400;
  color: #909399;
}

.stat-date {
  font-size: 15px;
  line-height: 1.6;
}

.source-card,
.related-card,
.timeline-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f4e79;
}

.source-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.source-row {
  display: grid;
  grid-template-columns: 90px 1fr 46px;
  align-items: center;
  gap: 10px;
}

.source-name {
  color: #303133;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-bar {
  height: 10px;
  border-radius: 5px;
  background: #eaf0f7;
  overflow: hidden;
}

.source-bar-inner {
  height: 100%;
  min-width: 4px;
  border-radius: 5px;
  background: linear-gradient(90deg, #1f4e79, #2e75b6);
}

.source-count {
  color: #606266;
  font-size: 13px;
  text-align: right;
}

.related-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.related-item {
  padding: 12px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.related-item:hover {
  border-color: #2e75b6;
  box-shadow: 0 2px 10px rgba(31, 78, 121, 0.08);
}

.related-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.related-name {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 1.5;
}

.related-meta {
  display: flex;
  gap: 12px;
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}

.related-progress {
  margin: 8px 0 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.timeline-item {
  display: flex;
  gap: 14px;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background 0.2s;
}

.timeline-thumb {
  width: 112px;
  height: 72px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.timeline-body {
  flex: 1;
  min-width: 0;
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
