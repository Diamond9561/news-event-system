<template>
  <FrontLayout>
    <div class="page-header">
      <h2 class="page-title">个人中心</h2>
      <p class="page-desc">查看账号信息、收藏事件以及收藏事件的最新动态</p>
    </div>

    <div v-loading="loading" class="profile-page">
      <el-alert
        v-if="errorMessage"
        :title="`加载失败：${errorMessage}`"
        type="error"
        show-icon
        :closable="false"
        class="error-alert"
      >
        <template #default>
          <el-button link type="primary" @click="fetchProfile">重新加载</el-button>
        </template>
      </el-alert>

      <template v-if="profile">
        <el-card shadow="never" class="user-card">
          <div class="user-head">
            <div class="avatar">{{ avatarText }}</div>
            <div class="user-info">
              <h3 class="user-name">{{ profile.realName || profile.username }}</h3>
              <div class="user-meta">
                <span>账号：{{ profile.username }}</span>
                <span>角色：{{ roleText(profile.roleCode) }}</span>
              </div>
            </div>
            <el-tag type="primary" effect="plain">{{ profile.roleCode }}</el-tag>
          </div>
        </el-card>

        <section class="section">
          <div class="section-head">
            <h2>按关注分类推荐新闻</h2>
            <span class="section-count">根据收藏事件所属分类推荐</span>
          </div>

          <el-empty
            v-if="!profile.recommendedNews?.length"
            description="收藏事件后会推荐相关分类新闻"
          />

          <div v-else class="recommend-grid">
            <el-card
              v-for="item in profile.recommendedNews"
              :key="item.id"
              shadow="hover"
              class="recommend-card"
              @click="router.push(`/news/${item.id}`)"
            >
              <img
                :src="item.coverImage || FALLBACK_IMAGE"
                :alt="item.title"
                @error="imageFallback"
              />
              <div class="recommend-body">
                <div class="recommend-meta">
                  <el-tag size="small" effect="plain">{{ item.categoryName || '-' }}</el-tag>
                  <span>{{ item.sourceName || '-' }}</span>
                </div>
                <h4>{{ item.title }}</h4>
                <p>{{ item.summary || '暂无摘要' }}</p>
                <span class="recommend-time">{{ formatTime(item.publishTime) }}</span>
              </div>
            </el-card>
          </div>
        </section>

        <section class="section">
          <div class="section-head">
            <h2>我的收藏事件</h2>
            <span class="section-count">共 {{ profile.favorites?.length || 0 }} 个</span>
          </div>

          <el-empty
            v-if="!profile.favorites?.length"
            description="还没有收藏任何事件"
          >
            <el-button type="primary" @click="router.push('/events')">去看看事件</el-button>
          </el-empty>

          <div v-else class="favorite-grid">
            <el-card
              v-for="item in profile.favorites"
              :key="item.id"
              shadow="hover"
              class="favorite-card"
            >
              <div class="favorite-head" @click="router.push(`/events/${item.id}`)">
                <h3 class="favorite-name">{{ item.eventName }}</h3>
                <el-tag :type="focusTagType(item.focusLevel)" size="small" effect="plain">
                  {{ focusText(item.focusLevel) }}
                </el-tag>
              </div>

              <div class="favorite-meta" @click="router.push(`/events/${item.id}`)">
                <span>{{ item.eventType || '-' }}</span>
                <span>{{ item.region || '-' }}</span>
                <span>{{ item.status === 'archived' ? '已归档' : '追踪中' }}</span>
              </div>

              <p v-if="item.latestProgress" class="favorite-progress">
                {{ item.latestProgress }}
              </p>

              <div class="latest-news">
                <div class="latest-label">最新动态</div>
                <template v-if="item.latestNews">
                  <div
                    class="latest-title"
                    @click="router.push(`/news/${item.latestNews.id}`)"
                  >
                    {{ item.latestNews.title }}
                  </div>
                  <p class="latest-summary">{{ item.latestNews.summary || '暂无摘要' }}</p>
                  <div class="latest-meta">
                    <span>{{ item.latestNews.sourceName || '-' }}</span>
                    <span>{{ formatTime(item.latestNews.publishTime) }}</span>
                  </div>
                </template>
                <div v-else class="latest-empty">暂无已发布新闻</div>
              </div>

              <div class="favorite-actions">
                <el-button size="small" @click="router.push(`/events/${item.id}`)">
                  查看事件
                </el-button>
                <el-button
                  v-if="item.latestNews"
                  size="small"
                  type="primary"
                  plain
                  @click="router.push(`/news/${item.latestNews.id}`)"
                >
                  查看最新动态
                </el-button>
              </div>
            </el-card>
          </div>
        </section>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getProfile } from '@/api/profile'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const router = useRouter()

const loading = ref(false)
const errorMessage = ref('')
const profile = ref(null)

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

const roleMap = {
  ADMIN: '系统管理员',
  EDITOR: '新闻编辑',
  REVIEWER: '审核编辑',
  ANALYST: '研判分析员',
  USER: '普通用户',
}

const avatarText = computed(() => {
  const name = profile.value?.realName || profile.value?.username || ''
  return name ? name.slice(0, 1).toUpperCase() : '?'
})

function focusText(level) {
  return focusMap[level]?.text || level
}

function focusTagType(level) {
  return focusMap[level]?.type || 'info'
}

function roleText(role) {
  return roleMap[role] || role
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchProfile() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getProfile()
    profile.value = res.result || null
  } catch (e) {
    profile.value = null
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchProfile)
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

.profile-page {
  min-height: 280px;
}

.error-alert {
  margin-bottom: 16px;
}

.user-card {
  margin-bottom: 24px;
  border-radius: 8px;
}

.user-head {
  display: flex;
  align-items: center;
  gap: 16px;
}

.avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1f4e79, #2e75b6);
  color: #ffffff;
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user-info {
  flex: 1;
}

.user-name {
  margin: 0 0 6px;
  color: #1f4e79;
  font-size: 18px;
}

.user-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: #909399;
  font-size: 13px;
}

.section {
  margin-bottom: 24px;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 14px;
}

.recommend-card {
  border-radius: 8px;
  cursor: pointer;
}

.recommend-card :deep(.el-card__body) {
  display: flex;
  gap: 12px;
  padding: 12px;
}

.recommend-card img {
  width: 124px;
  height: 88px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.recommend-body {
  min-width: 0;
  flex: 1;
}

.recommend-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 12px;
}

.recommend-body h4 {
  margin: 8px 0 6px;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.recommend-body p {
  margin: 0 0 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.recommend-time {
  color: #909399;
  font-size: 11px;
}

.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}

.section-head h2 {
  margin: 0;
  color: #1f4e79;
  font-size: 18px;
}

.section-count {
  color: #909399;
  font-size: 13px;
}

.favorite-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
}

.favorite-card {
  border-radius: 8px;
}

.favorite-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  cursor: pointer;
}

.favorite-name {
  margin: 0;
  color: #1f2d3d;
  font-size: 16px;
  line-height: 1.5;
}

.favorite-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 8px 0 10px;
  color: #909399;
  font-size: 12px;
  cursor: pointer;
}

.favorite-progress {
  margin: 0 0 12px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

.latest-news {
  padding: 12px;
  border-radius: 8px;
  background: #f5f8fc;
}

.latest-label {
  margin-bottom: 6px;
  color: #1f4e79;
  font-size: 12px;
  font-weight: 700;
}

.latest-title {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  cursor: pointer;
}

.latest-title:hover {
  color: #2e75b6;
}

.latest-summary {
  margin: 6px 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.latest-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: #909399;
  font-size: 12px;
}

.latest-empty {
  color: #909399;
  font-size: 13px;
}

.favorite-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 14px;
}
</style>
