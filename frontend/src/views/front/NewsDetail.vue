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
            <span>来源：{{ news.sourceName || '-' }}</span>
            <span>发布时间：{{ formatTime(news.publishTime) }}</span>
            <span v-if="news.region">地区：{{ news.region }}</span>
          </div>

          <el-divider />

          <p class="article-summary">{{ news.summary || '暂无摘要' }}</p>

          <div class="key-points">
            <h3 class="key-points-title">要点摘录</h3>
            <ul v-if="keyPointsList.length" class="key-points-list">
              <li v-for="(point, idx) in keyPointsList" :key="idx">{{ point }}</li>
            </ul>
            <p v-else class="key-points-empty">暂无要点摘录</p>
          </div>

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
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getNewsDetail } from '@/api/news'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const news = ref(null)
const notFound = ref(false)
const errorMessage = ref('')

const keyPointsList = computed(() =>
  String(news.value?.keyPoints || '')
    .split(/\r?\n/)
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

async function fetchDetail() {
  loading.value = true
  news.value = null
  notFound.value = false
  errorMessage.value = ''
  try {
    const res = await getNewsDetail(route.params.id)
    news.value = res.result || null
    if (!news.value) {
      notFound.value = true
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
</style>
