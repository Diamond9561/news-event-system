<template>
  <FrontLayout>
    <div v-loading="loading" class="detail-wrap">
      <div class="top-actions">
        <el-button size="small" @click="router.back()">返回</el-button>
      </div>

      <el-result
        v-if="errorMessage && !loading"
        icon="error"
        title="新闻加载失败"
        :sub-title="errorMessage"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/news')">返回新闻列表</el-button>
          <el-button @click="fetchDetail">重新加载</el-button>
        </template>
      </el-result>

      <el-empty
        v-else-if="notFound && !loading"
        description="新闻不存在或尚未发布"
      >
        <el-button type="primary" @click="router.push('/news')">返回新闻列表</el-button>
      </el-empty>

      <template v-else-if="news">
        <el-card shadow="never" class="article-card">
          <div class="article-head">
            <h1 class="article-title">{{ news.title }}</h1>
            <el-tag
              v-if="news.status !== 'published'"
              type="warning"
              effect="plain"
              size="small"
              class="status-tag"
            >
              {{ statusText(news.status) }}
            </el-tag>
          </div>

          <div class="article-meta">
            <el-tag v-if="news.categoryName" size="small" effect="plain">{{ news.categoryName }}</el-tag>
            <span>来源：{{ news.sourceName || '-' }}</span>
            <span>发布时间：{{ formatTime(news.publishTime) }}</span>
            <span v-if="news.region">地区：{{ news.region }}</span>
          </div>

          <div v-if="!userStore.isLoggedIn" class="follow-actions">
            <el-button size="small" type="primary" plain @click="goLogin">登录后关注</el-button>
          </div>
          <div v-else-if="canFollow" class="follow-actions">
            <el-button
              size="small"
              :type="newsFollow.followed ? 'success' : 'primary'"
              :loading="followLoading"
              @click="toggleFollow('NEWS', news.id, newsFollow, '新闻')"
            >
              {{ newsFollow.followed ? '已关注新闻' : '关注新闻' }}
            </el-button>
            <el-button
              v-if="userStore.roleCode === 'ANALYST' && newsFollow.followed"
              size="small"
              :type="newsFollow.special ? 'danger' : 'info'"
              plain
              :loading="followLoading"
              @click="toggleSpecial('NEWS', news.id, newsFollow)"
            >
              {{ newsFollow.special ? '♥ 特别关注' : '♡ 设为特别关注' }}
            </el-button>
            <el-button
              v-if="news.categoryId"
              size="small"
              :type="categoryFollow.followed ? 'success' : 'primary'"
              plain
              :loading="followLoading"
              @click="toggleFollow('CATEGORY', news.categoryId, categoryFollow, '分类')"
            >
              {{ categoryFollow.followed ? '已关注分类' : '关注分类' }}
            </el-button>
            <el-button
              v-if="userStore.roleCode === 'ANALYST' && news.categoryId && categoryFollow.followed"
              size="small"
              :type="categoryFollow.special ? 'danger' : 'info'"
              plain
              :loading="followLoading"
              @click="toggleSpecial('CATEGORY', news.categoryId, categoryFollow)"
            >
              {{ categoryFollow.special ? '♥ 特别关注' : '♡ 设为特别关注' }}
            </el-button>
          </div>

          <figure class="article-figure cover-figure">
            <img
              :src="coverImageSrc"
              :alt="news.imageCaption || news.title"
              @error="imageFallback"
            />
            <figcaption>
              {{ news.imageCaption || '新闻配图（示意图）' }}
              <span class="image-credit">{{ news.imageCredit || 'AI 生成示意图' }}</span>
            </figcaption>
          </figure>

          <el-divider />

          <p class="article-summary">{{ news.summary || '暂无摘要' }}</p>

          <div class="key-points">
            <h3 class="key-points-title">要点摘录</h3>
            <ul v-if="keyPointsList.length" class="key-points-list">
              <li v-for="(point, idx) in keyPointsList" :key="idx">{{ point }}</li>
            </ul>
            <p v-else class="key-points-empty">暂无要点摘录</p>
          </div>

          <section class="content-section">
            <h3 class="content-title">详细介绍</h3>
            <template v-if="contentParagraphs.length">
              <template v-for="(paragraph, idx) in contentParagraphs" :key="idx">
                <p class="content-paragraph">{{ paragraph }}</p>
                <figure
                  v-if="idx === Math.min(1, contentParagraphs.length - 1)"
                  class="article-figure content-figure"
                >
                  <img
                    :src="contentImageSrc"
                    :alt="news.imageCaption || news.title"
                    @error="imageFallback"
                  />
                  <figcaption>
                    正文配图（示意图）
                    <span class="image-credit">{{ news.imageCredit || 'AI 生成示意图' }}</span>
                  </figcaption>
                </figure>
              </template>
            </template>
            <template v-else>
              <p class="content-paragraph">暂无详细介绍</p>
              <figure class="article-figure content-figure">
                <img :src="contentImageSrc" :alt="news.title" @error="imageFallback" />
                <figcaption>
                  正文配图（示意图）
                  <span class="image-credit">{{ news.imageCredit || 'AI 生成示意图' }}</span>
                </figcaption>
              </figure>
            </template>
          </section>

          <div v-if="news.tags?.length" class="article-tags">
            <el-tag
              v-for="tag in news.tags"
              :key="tag.id"
              size="small"
              effect="plain"
              type="info"
            >
              {{ tag.tagName }}
            </el-tag>
          </div>

          <div class="article-footer">
            <div v-if="news.eventId" class="footer-row">
              <span class="footer-label">所属事件：</span>
              <el-button link type="primary" @click="router.push(`/events/${news.eventId}`)">
                {{ news.eventName || '查看事件' }}
              </el-button>
            </div>
            <div v-if="news.sourceUrl" class="footer-row">
              <span class="footer-label">原文链接：</span>
              <el-link
                :href="news.sourceUrl"
                target="_blank"
                rel="noopener noreferrer"
                type="primary"
              >
                {{ news.sourceUrl }}
              </el-link>
            </div>
            <div v-if="!news.eventId && !news.sourceUrl" class="footer-row footer-empty">
              暂无关联事件与原文链接
            </div>
          </div>
        </el-card>

        <el-card v-if="news.relatedNews?.length" shadow="never" class="related-card">
          <template #header>
            <span class="related-title">相关新闻推荐</span>
          </template>
          <div class="related-grid">
            <div
              v-for="item in news.relatedNews"
              :key="item.id"
              class="related-item"
              @click="router.push(`/news/${item.id}`)"
            >
              <img
                class="related-thumb"
                :src="item.coverImage || FALLBACK_IMAGE"
                :alt="item.title"
                @error="imageFallback"
              />
              <div class="related-info">
                <h4>{{ item.title }}</h4>
                <p>{{ item.summary || '暂无摘要' }}</p>
                <div class="related-meta">
                  <span>{{ item.categoryName || '-' }}</span>
                  <span>{{ item.sourceName || '-' }}</span>
                  <span>{{ formatTime(item.publishTime) }}</span>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import { getNewsDetail } from '@/api/news'
import { addFollow, checkFollow, removeFollow, updateFollow } from '@/api/follow'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const news = ref(null)
const notFound = ref(false)
const errorMessage = ref('')
const followLoading = ref(false)
const newsFollow = reactive({ followed: false, id: null, special: false })
const categoryFollow = reactive({ followed: false, id: null, special: false })
const canFollow = computed(() => ['USER', 'ANALYST'].includes(userStore.roleCode))

const keyPointsList = computed(() =>
  String(news.value?.keyPoints || '')
    .split(/\r?\n/)
    .map((item) => item.trim())
    .filter(Boolean)
)

const coverImageSrc = computed(() => news.value?.coverImage || FALLBACK_IMAGE)
const contentImageSrc = computed(() => news.value?.contentImage || FALLBACK_IMAGE)

const contentParagraphs = computed(() =>
  String(news.value?.content || '')
    .split(/\r?\n\s*\r?\n/)
    .map((item) => item.trim())
    .filter(Boolean)
)

const statusMap = {
  draft: '草稿',
  pending: '待审核',
  published: '已发布',
  rejected: '已驳回',
  offline: '已下线',
}

function statusText(status) {
  return statusMap[status] || status
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function resetFollowState(state) {
  state.followed = false
  state.id = null
  state.special = false
}

async function loadFollowState(type, id, state) {
  if (!userStore.isLoggedIn || !id || !canFollow.value) {
    resetFollowState(state)
    return
  }
  try {
    const res = await checkFollow(type, id)
    const data = res.result || {}
    state.followed = Boolean(data.followed)
    state.id = data.id || null
    state.special = Boolean(data.special)
  } catch (e) {
    resetFollowState(state)
  }
}

async function toggleFollow(type, id, state, label) {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  followLoading.value = true
  try {
    if (state.followed) {
      await removeFollow(state.id)
      ElMessage.success(`已取消关注该${label}`)
    } else {
      await addFollow(type, id)
      ElMessage.success(`已关注该${label}`)
    }
    await loadFollowState(type, id, state)
  } finally {
    followLoading.value = false
  }
}

async function toggleSpecial(type, targetId, state) {
  if (!state.id) return
  followLoading.value = true
  try {
    await updateFollow(state.id, !state.special)
    ElMessage.success(state.special ? '已取消特别关注' : '已设为特别关注')
    await loadFollowState(type, targetId, state)
  } catch (e) {
    // 错误由请求拦截器提示
  } finally {
    followLoading.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function fetchDetail() {
  loading.value = true
  news.value = null
  notFound.value = false
  errorMessage.value = ''
  resetFollowState(newsFollow)
  resetFollowState(categoryFollow)
  try {
    const res = await getNewsDetail(route.params.id)
    news.value = res.result || null
    if (!news.value) {
      notFound.value = true
    } else {
      await loadFollowState('NEWS', news.value.id, newsFollow)
      if (news.value.categoryId) {
        await loadFollowState('CATEGORY', news.value.categoryId, categoryFollow)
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

watch(
  () => route.params.id,
  () => {
    fetchDetail()
  },
  { immediate: true }
)
</script>

<style scoped>
.detail-wrap {
  max-width: 960px;
  min-height: 280px;
  margin: 0 auto;
}

.top-actions {
  margin-bottom: 16px;
}

.article-card {
  border-radius: 8px;
}

.article-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.article-title {
  font-size: 24px;
  line-height: 1.4;
  font-weight: 700;
  color: #1f4e79;
}

.status-tag {
  flex-shrink: 0;
}

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  margin-top: 12px;
  font-size: 13px;
  color: #909399;
}

.article-summary {
  font-size: 15px;
  line-height: 1.9;
  color: #303133;
  white-space: pre-wrap;
}

.follow-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.article-figure {
  margin: 20px 0 0;
}

.article-figure img {
  display: block;
  width: 100%;
  max-height: 480px;
  object-fit: cover;
  border-radius: 8px;
  background: #eef3f9;
}

.article-figure figcaption {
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

.key-points {
  margin-top: 22px;
  padding: 16px 18px;
  border-left: 4px solid #1f4e79;
  border-radius: 0 8px 8px 0;
  background: #f5f8fc;
}

.key-points-title {
  margin: 0 0 10px;
  font-size: 15px;
  font-weight: 700;
  color: #1f4e79;
}

.key-points-list {
  margin: 0;
  padding-left: 20px;
  color: #303133;
  font-size: 14px;
  line-height: 1.9;
}

.key-points-empty {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.content-section {
  margin-top: 26px;
}

.content-title {
  margin: 0 0 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid #e4e7ed;
  font-size: 17px;
  color: #1f4e79;
}

.content-paragraph {
  margin: 0 0 16px;
  color: #303133;
  font-size: 15px;
  line-height: 1.95;
  text-indent: 2em;
}

.content-figure {
  margin: 18px 0 22px;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.article-footer {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
  color: #606266;
}

.footer-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.footer-label {
  color: #909399;
}

.footer-empty {
  color: #909399;
}

.related-card {
  margin-top: 16px;
  border-radius: 8px;
}

.related-title {
  color: #1f4e79;
  font-size: 15px;
  font-weight: 600;
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.related-item {
  display: flex;
  gap: 12px;
  padding: 10px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.related-item:hover {
  border-color: #2e75b6;
  box-shadow: 0 2px 10px rgba(31, 78, 121, 0.08);
}

.related-thumb {
  width: 104px;
  height: 72px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.related-info {
  min-width: 0;
}

.related-info h4 {
  margin: 0 0 6px;
  color: #1f2d3d;
  font-size: 13px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.related-info p {
  margin: 0 0 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.related-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  color: #909399;
  font-size: 11px;
}

@media (max-width: 760px) {
  .article-title {
    font-size: 20px;
  }

  .related-grid {
    grid-template-columns: 1fr;
  }
}
</style>
