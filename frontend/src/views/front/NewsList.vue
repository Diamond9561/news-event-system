<template>
  <FrontLayout>
    <div class="page-header">
      <h2 class="page-title">新闻资讯</h2>
      <p class="page-desc">按发布时间展示已发布的国际新闻事件报道</p>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="搜索标题或摘要"
            clearable
            style="width: 240px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="地区">
          <el-input
            v-model="query.region"
            placeholder="如：中东、欧洲、全球"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div v-loading="loading" class="news-list">
      <el-empty v-if="!loading && list.length === 0" description="暂无符合条件的新闻" />

      <el-card
        v-for="item in list"
        :key="item.id"
        shadow="hover"
        class="news-card"
        @click="goDetail(item.id)"
      >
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
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import { getNewsPage } from '@/api/news'

const router = useRouter()

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  region: '',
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

async function fetchList() {
  loading.value = true
  try {
    const res = await getNewsPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      region: query.region || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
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
  query.pageNum = 1
  fetchList()
}

function goDetail(id) {
  router.push(`/news/${id}`)
}

onMounted(fetchList)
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
</style>