<template>
  <FrontLayout>
    <div class="page-header">
      <h2 class="page-title">全站新闻检索</h2>
      <p class="page-desc">按关键词、地区、标签、信源、发布日期检索已发布新闻；分类主题内容请从顶部导航进入各分类主题页</p>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="搜索标题或摘要"
            clearable
            style="width: 210px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="地区">
          <el-input
            v-model="query.region"
            placeholder="如：中东、欧洲、全球"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="query.tagId" clearable placeholder="全部标签" style="width: 150px">
            <el-option
              v-for="item in tags"
              :key="item.id"
              :label="item.tagName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="信源">
          <el-select v-model="query.sourceId" clearable placeholder="全部信源" style="width: 160px">
            <el-option
              v-for="item in sources"
              :key="item.id"
              :label="item.sourceName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker
            v-model="query.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-select v-model="query.sort" style="width: 140px">
            <el-option label="中国主题优先" value="china" />
            <el-option label="最新发布" value="latest" />
            <el-option label="最早发布" value="oldest" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <div v-loading="loading" class="news-list">
      <el-empty v-if="!loading && list.length === 0" description="暂无符合条件的新闻" />

      <el-card
        v-for="item in list"
        :key="item.id"
        shadow="hover"
        class="news-card"
        @click="goDetail(item.id)"
      >
        <div class="news-card-body">
          <img
            class="news-cover"
            :src="item.coverImage || FALLBACK_IMAGE"
            :alt="item.title"
            @error="imageFallback"
          />
          <div class="news-card-content">
            <div class="news-card-head">
              <h3 class="news-title">{{ item.title }}</h3>
              <el-tag
                v-if="item.status !== 'published'"
                type="warning"
                effect="plain"
                size="small"
              >
                {{ statusText(item.status) }}
              </el-tag>
            </div>

            <p class="news-summary">{{ item.summary || '暂无摘要' }}</p>

            <div class="news-meta">
              <span v-if="item.categoryName">分类：{{ item.categoryName }}</span>
              <span>信源：{{ item.sourceName || '-' }}</span>
              <span>地区：{{ item.region || '-' }}</span>
              <span v-if="item.eventName">关联事件：{{ item.eventName }}</span>
              <span>发布时间：{{ formatTime(item.publishTime) }}</span>
            </div>

            <div v-if="item.tags?.length" class="news-tags">
              <el-tag
                v-for="tag in item.tags"
                :key="tag.id"
                size="small"
                effect="plain"
                type="info"
              >
                {{ tag.tagName }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 30]"
        layout="total, sizes, prev, pager, next"
        background
        @size-change="fetchList"
        @current-change="fetchList"
      />
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getNewsPage } from '@/api/news'
import { getTagList } from '@/api/tag'
import { getSourceList } from '@/api/source'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const errorMessage = ref('')
const list = ref([])
const total = ref(0)
const tags = ref([])
const sources = ref([])

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  region: '',
  tagId: '',
  sourceId: '',
  dateRange: [],
  sort: 'china',
})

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

async function fetchOptions() {
  try {
    const [tagRes, sourceRes] = await Promise.all([
      getTagList(),
      getSourceList(),
    ])
    tags.value = tagRes.result || []
    sources.value = sourceRes.result || []
  } catch (e) {
    tags.value = []
    sources.value = []
  }
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getNewsPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword.trim() || undefined,
      region: query.region.trim() || undefined,
      tagId: query.tagId === '' ? undefined : query.tagId,
      sourceId: query.sourceId === '' ? undefined : query.sourceId,
      startDate: query.dateRange?.[0] || undefined,
      endDate: query.dateRange?.[1] || undefined,
      sort: query.sort || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    list.value = []
    total.value = 0
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  query.keyword = ''
  query.region = ''
  query.tagId = ''
  query.sourceId = ''
  query.dateRange = []
  query.sort = 'china'
  query.pageNum = 1
  fetchList()
}

function applyRouteQuery() {
  const rawCategoryId = route.query.categoryId
  if (rawCategoryId !== undefined && rawCategoryId !== '') {
    const parsed = Number(rawCategoryId)
    if (Number.isFinite(parsed)) {
      router.replace(`/category/${parsed}`)
      return false
    }
  }
  const rawTagId = route.query.tagId
  if (rawTagId !== undefined && rawTagId !== '') {
    const parsed = Number(rawTagId)
    if (Number.isFinite(parsed)) query.tagId = parsed
  }
}

function goDetail(id) {
  router.push(`/news/${id}`)
}

onMounted(async () => {
  if (applyRouteQuery() === false) return
  await fetchOptions()
  await fetchList()
})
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

.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.error-alert {
  margin-bottom: 16px;
}

.news-list {
  min-height: 200px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.news-card {
  border-radius: 8px;
  cursor: pointer;
}

.news-card-body {
  display: flex;
  gap: 16px;
}

.news-cover {
  width: 210px;
  height: 132px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.news-card-content {
  min-width: 0;
  flex: 1;
}

.news-card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.news-title {
  font-size: 17px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 1.4;
}

.news-summary {
  font-size: 14px;
  color: #606266;
  line-height: 1.7;
  margin-bottom: 12px;
}

.news-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}

.news-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pagination-wrap {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 700px) {
  .news-card-body {
    flex-direction: column;
  }

  .news-cover {
    width: 100%;
    height: 180px;
  }
}
</style>
