<template>
  <FrontLayout>
    <PageBackButton class="detail-back-button" fallback="/" />
    <section class="search-hero">
      <div>
        <span class="hero-kicker">NEWS ARCHIVE</span>
        <h1>全站新闻检索</h1>
        <p>仅检索已发布新闻，支持关键词、地区、标签、信源和发布日期组合筛选。</p>
      </div>
      <div class="result-counter">
        <strong>{{ total }}</strong>
        <span>条已发布结果</span>
      </div>
    </section>

    <section class="search-zone">
      <div class="search-main">
        <div class="keyword-box">
          <input v-model="query.keyword" placeholder="输入标题或摘要关键词，例如：新能源、中欧班列、人工智能" @keyup.enter="handleSearch" />
          <button @click="handleSearch">搜索新闻</button>
        </div>
        <div class="history-row">
          <span class="row-label">最近搜索</span>
          <div v-if="userStore.isLoggedIn && history.length" class="chip-list">
            <button v-for="item in history" :key="item.id" @click="searchKeyword(item.keyword)">{{ item.keyword }}</button>
            <button class="clear-chip" @click="clearHistory">清空历史</button>
          </div>
          <span v-else-if="userStore.isLoggedIn" class="empty-hint">暂无搜索历史</span>
          <span v-else class="empty-hint">登录后自动保存最近搜索</span>
        </div>
        <div class="history-row hot-row">
          <span class="row-label">热门搜索</span>
          <div class="chip-list">
            <button v-for="(item, index) in hotSearch" :key="item.keyword" :class="{ hot: index < 3 }" @click="searchKeyword(item.keyword)">
              <b>{{ index + 1 }}</b>{{ item.keyword }}<em>{{ item.count }}</em>
            </button>
          </div>
        </div>
      </div>

      <aside class="filter-side">
        <div class="side-title">筛选条件</div>
        <label>地区</label>
        <el-input v-model="query.region" placeholder="如：中东、欧洲、全球" clearable @keyup.enter="handleSearch" />
        <label>新闻标签</label>
        <el-select v-model="query.tagId" clearable placeholder="全部标签" style="width:100%">
          <el-option v-for="item in tags" :key="item.id" :label="item.tagName" :value="item.id" />
        </el-select>
        <label>信源</label>
        <el-select v-model="query.sourceId" clearable placeholder="全部信源" style="width:100%">
          <el-option v-for="item in sources" :key="item.id" :label="item.sourceName" :value="item.id" />
        </el-select>
        <label>发布时间</label>
        <el-date-picker v-model="query.dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" style="width:100%" />
        <label>排序</label>
        <el-select v-model="query.sort" style="width:100%">
          <el-option label="中国主题优先" value="china" /><el-option label="最新发布" value="latest" /><el-option label="最早发布" value="oldest" />
        </el-select>
        <div class="filter-actions"><el-button type="primary" @click="handleSearch">应用筛选</el-button><el-button @click="handleReset">重置</el-button></div>
      </aside>
    </section>

    <el-alert v-if="errorMessage" :title="`加载失败：${errorMessage}`" type="error" show-icon :closable="false" class="error-alert" />

    <div v-loading="loading" class="news-results">
      <el-empty v-if="!loading && list.length === 0" description="暂无符合条件的已发布新闻" />
      <article v-for="item in list" :key="item.id" class="news-card" @click="goDetail(item.id)">
        <div class="news-cover">
          <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" />
          <span :style="{ background: themeOf(item.categoryName).primary }">{{ item.categoryName || '新闻' }}</span>
        </div>
        <div class="news-body">
          <div class="news-topline"><span>{{ item.sourceName || '站内信源' }}</span><i></i><span>{{ formatTime(item.publishTime) }}</span></div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.summary || '暂无摘要' }}</p>
          <div class="news-meta-row">
            <span>地区：{{ item.region || '-' }}</span>
            <span v-if="item.eventName">事件：{{ item.eventName }}</span>
            <span>{{ formatCompact(item.viewCount) }} 阅读</span>
            <span>{{ item.commentCount || 0 }} 评论</span>
          </div>
          <div v-if="item.tags?.length" class="tag-row"><span v-for="tag in item.tags.slice(0, 4)" :key="tag.id">#{{ tag.tagName }}</span></div>
        </div>
        <span class="read-arrow">→</span>
      </article>
    </div>

    <div class="pagination-wrap">
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[12, 24, 36]" layout="total, sizes, prev, pager, next" background @size-change="handlePageSizeChange" @current-change="handlePageChange" />
    </div>
  </FrontLayout>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import { getNewsPage } from '@/api/news'
import { getTagList } from '@/api/tag'
import { getSourceList } from '@/api/source'
import { clearSearchHistory, getHotSearch, getSearchHistory } from '@/api/v14'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'
import { categoryTheme, formatCompact, formatDateTime } from '@/utils/categoryTheme'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const errorMessage = ref('')
const list = ref([])
const total = ref(0)
const tags = ref([])
const sources = ref([])
const history = ref([])
const hotSearch = ref([])

const query = reactive({ pageNum: 1, pageSize: 12, keyword: '', region: '', tagId: '', sourceId: '', dateRange: [], sort: 'china' })
const themeByName = { 时政: 'politics', 外交: 'diplomacy', 国际: 'international', 经济: 'economy', 科技: 'technology', 社会: 'society', 文化: 'culture', 体育: 'sports', 生态: 'ecology' }

function themeOf(name) { return categoryTheme(themeByName[name] || 'news') }
function formatTime(value) { return formatDateTime(value) }

async function fetchOptions() {
  try {
    const [tagRes, sourceRes] = await Promise.all([getTagList(), getSourceList()])
    tags.value = tagRes.result || []
    sources.value = sourceRes.result || []
  } catch (e) { tags.value = []; sources.value = [] }
  try {
    const hotRes = await getHotSearch()
    hotSearch.value = hotRes.result || []
  } catch (e) { hotSearch.value = [] }
  await fetchHistory()
}

async function fetchHistory() {
  if (!userStore.isLoggedIn) { history.value = []; return }
  try {
    const res = await getSearchHistory()
    history.value = res.result || []
  } catch (e) { history.value = [] }
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getNewsPage({
      pageNum: query.pageNum, pageSize: query.pageSize, frontOnly: true,
      keyword: query.keyword.trim() || undefined, region: query.region.trim() || undefined,
      tagId: query.tagId === '' ? undefined : query.tagId,
      sourceId: query.sourceId === '' ? undefined : query.sourceId,
      startDate: query.dateRange?.[0] || undefined, endDate: query.dateRange?.[1] || undefined,
      sort: query.sort || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
    if (query.keyword.trim()) fetchHistory()
  } catch (e) {
    list.value = []; total.value = 0
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally { loading.value = false }
}

function syncListQuery() {
  const params = {}
  if (query.keyword.trim()) params.keyword = query.keyword.trim()
  if (query.region.trim()) params.region = query.region.trim()
  if (query.tagId !== '') params.tagId = query.tagId
  if (query.sourceId !== '') params.sourceId = query.sourceId
  if (query.dateRange?.length === 2) { params.startDate = query.dateRange[0]; params.endDate = query.dateRange[1] }
  if (query.sort && query.sort !== 'china') params.sort = query.sort
  if (query.pageNum > 1) params.pageNum = query.pageNum
  router.replace({ path: '/news', query: params })
}
function handleSearch() { query.pageNum = 1; syncListQuery(); fetchList() }
function handleReset() {
  Object.assign(query, { pageNum: 1, keyword: '', region: '', tagId: '', sourceId: '', dateRange: [], sort: 'china' })
  syncListQuery()
  fetchList()
}
function searchKeyword(keyword) { query.keyword = keyword; query.pageNum = 1; syncListQuery(); fetchList() }
function handlePageChange() { syncListQuery(); fetchList() }
function handlePageSizeChange() { query.pageNum = 1; syncListQuery(); fetchList() }
async function clearHistory() {
  try { await clearSearchHistory(); history.value = []; ElMessage.success('搜索历史已清空') }
  catch (e) { ElMessage.error('清空失败') }
}
function goDetail(id) { router.push(`/news/${id}`) }

function applyRouteQuery() {
  const rawCategoryId = route.query.categoryId
  if (rawCategoryId !== undefined && rawCategoryId !== '') {
    const parsed = Number(rawCategoryId)
    if (Number.isFinite(parsed)) { router.replace(`/category/${parsed}`); return false }
  }
  const rawTagId = route.query.tagId
  if (rawTagId !== undefined && rawTagId !== '') {
    const parsed = Number(rawTagId)
    if (Number.isFinite(parsed)) query.tagId = parsed
  }
  query.keyword = String(route.query.keyword || '')
  query.region = String(route.query.region || '')
  if (route.query.sourceId) query.sourceId = Number(route.query.sourceId) || ''
  if (route.query.startDate && route.query.endDate) query.dateRange = [String(route.query.startDate), String(route.query.endDate)]
  if (['china', 'latest', 'oldest'].includes(String(route.query.sort || ''))) query.sort = String(route.query.sort)
  query.pageNum = Math.max(1, Number(route.query.pageNum || 1) || 1)
  return true
}

onMounted(async () => {
  if (!applyRouteQuery()) return
  await fetchOptions()
  await fetchList()
})
</script>

<style scoped>
.search-hero { margin-bottom: 14px; padding: 24px 26px; border-radius: 12px; display: flex; align-items: center; justify-content: space-between; gap: 20px; color: #fff; background: linear-gradient(115deg,#0d2d55 0%,#1d4ed8 62%,#6d28d9 100%); box-shadow: 0 8px 24px rgba(29,78,216,.17); }
.hero-kicker { color: #93c5fd; font-size: 10px; font-weight: 800; letter-spacing: 2px; }
.search-hero h1 { margin: 5px 0 5px; font-size: 28px; }
.search-hero p { margin: 0; color: rgba(255,255,255,.72); font-size: 13px; }
.result-counter { min-width: 125px; padding: 11px 17px; border-radius: 10px; background: rgba(255,255,255,.11); text-align: center; }
.result-counter strong { display: block; font-size: 31px; line-height: 1; }
.result-counter span { color: rgba(255,255,255,.68); font-size: 11px; }

.search-zone { display: grid; grid-template-columns: minmax(0,1fr) 330px; gap: 14px; margin-bottom: 14px; }
.search-main, .filter-side { padding: 15px 16px; background: #fff; border: 1px solid #dbe4ef; border-radius: 10px; }
.keyword-box { display: flex; gap: 8px; }
.keyword-box input { flex: 1; height: 42px; padding: 0 13px; border: 1px solid #cbd5e1; border-radius: 8px; outline: none; font-size: 14px; }
.keyword-box input:focus { border-color: #3b82f6; box-shadow: 0 0 0 3px rgba(59,130,246,.11); }
.keyword-box button { width: 110px; border: none; border-radius: 8px; color: #fff; background: #1d4ed8; font-weight: 700; cursor: pointer; }
.history-row { display: flex; align-items: flex-start; gap: 10px; margin-top: 12px; }
.row-label { flex-shrink: 0; padding-top: 5px; color: #64748b; font-size: 11px; font-weight: 700; }
.chip-list { display: flex; flex-wrap: wrap; gap: 6px; }
.chip-list button { border: 1px solid #dbe4f0; border-radius: 999px; padding: 4px 9px; background: #f8fafc; color: #475569; font-size: 11px; cursor: pointer; }
.chip-list button:hover { border-color: #93c5fd; color: #1d4ed8; background: #eff6ff; }
.chip-list button.hot { background: #fff7ed; border-color: #fed7aa; color: #9a3412; }
.chip-list button.hot b { margin-right: 4px; color: #dc2626; }
.chip-list em { margin-left: 4px; color: #94a3b8; font-style: normal; }
.chip-list .clear-chip { color: #b91c1c; border-color: #fecaca; background: #fff5f5; }
.empty-hint { padding-top: 4px; color: #94a3b8; font-size: 11px; }

.filter-side { display: grid; grid-template-columns: 1fr 1fr; gap: 7px 10px; align-items: center; }
.filter-side .side-title { grid-column: 1 / -1; margin-bottom: 2px; color: #172b45; font-size: 14px; font-weight: 800; }
.filter-side label { grid-column: 1 / -1; margin-top: 3px; color: #64748b; font-size: 11px; font-weight: 700; }
.filter-actions { grid-column: 1 / -1; display: flex; gap: 8px; margin-top: 5px; }
.filter-actions .el-button { flex: 1; margin: 0; }

.error-alert { margin-bottom: 14px; }
.news-results { min-height: 180px; display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 12px; }
.news-card { position: relative; display: flex; gap: 14px; padding: 12px; background: #fff; border: 1px solid #dbe4ef; border-radius: 10px; cursor: pointer; transition: .2s; }
.news-card:hover { border-color: #93c5fd; transform: translateY(-1px); box-shadow: 0 8px 22px rgba(29,78,216,.1); }
.news-cover { position: relative; width: 190px; height: 126px; flex-shrink: 0; overflow: hidden; border-radius: 7px; background: #eef3f9; }
.news-cover img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .25s; }
.news-card:hover .news-cover img { transform: scale(1.04); }
.news-cover > span { position: absolute; left: 7px; top: 7px; padding: 3px 7px; border-radius: 4px; color: #fff; font-size: 10px; font-weight: 700; }
.news-body { min-width: 0; flex: 1; }
.news-topline { display: flex; align-items: center; gap: 6px; color: #94a3b8; font-size: 10px; }
.news-topline i { width: 3px; height: 3px; border-radius: 50%; background: #cbd5e1; }
.news-body h3 { margin: 6px 0 7px; color: #1e293b; font-size: 16px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.news-card:hover h3 { color: #1d4ed8; }
.news-body p { margin: 0 0 8px; color: #64748b; font-size: 12px; line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.news-meta-row { display: flex; flex-wrap: wrap; gap: 5px 11px; color: #94a3b8; font-size: 10px; }
.tag-row { display: flex; flex-wrap: wrap; gap: 5px; margin-top: 7px; }
.tag-row span { color: #4f46e5; background: #eef2ff; padding: 2px 6px; border-radius: 4px; font-size: 10px; }
.read-arrow { align-self: center; color: #cbd5e1; font-size: 20px; }
.pagination-wrap { margin-top: 18px; display: flex; justify-content: flex-end; }

@media (max-width: 1180px) { .news-results { grid-template-columns: 1fr; } .search-zone { grid-template-columns: 1fr; } }
@media (max-width: 720px) {
  .search-hero { padding: 19px; }
  .result-counter { display: none; }
  .keyword-box { flex-direction: column; }
  .keyword-box button { height: 40px; width: 100%; }
  .news-card { flex-direction: column; }
  .news-cover { width: 100%; height: 185px; }
  .read-arrow { display: none; }
}
</style>
