<template>
  <div v-loading="loading" class="analytics-page">
    <div class="page-toolbar">
      <div class="toolbar-note">数据来自当前数据库，图表展示新闻、事件、信源、审核与标签的研判统计。</div>
      <div class="toolbar-actions">
        <el-button :loading="loading" @click="fetchStats">刷新</el-button>
        <el-button type="primary" plain @click="exportBrief">导出研判简报（CSV）</el-button>
      </div>
    </div>

    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <el-row :gutter="16">
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">新闻总数</div>
          <div class="stat-value">{{ statValue(stats.newsTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">事件总数</div>
          <div class="stat-value">{{ statValue(stats.eventTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">待审数量</div>
          <div class="stat-value">{{ statValue(stats.pendingCount) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">审核通过率</div>
          <div class="stat-value">{{ approvalRateText }}</div>
          <div class="stat-sub">通过 {{ stats.reviewApproveCount ?? 0 }} / 驳回 {{ stats.reviewRejectCount ?? 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card">
      <template #header>
        <div class="card-head">
          <span class="card-title">高度关注事件</span>
          <span class="card-sub">按中国主题优先展示</span>
        </div>
      </template>
      <div v-loading="highFocusLoading" class="high-focus-grid">
        <el-empty v-if="!highFocusLoading && highFocusEvents.length === 0" description="暂无高度关注事件" />
        <div
          v-for="item in highFocusEvents"
          :key="item.id"
          class="high-focus-item"
        >
          <img
            :src="item.coverImage || FALLBACK_IMAGE"
            :alt="item.eventName"
            @error="imageFallback"
          />
          <div class="high-focus-body">
            <div class="high-focus-head">
              <h4>{{ item.eventName }}</h4>
              <el-tag type="danger" size="small" effect="plain">高度关注</el-tag>
            </div>
            <div class="high-focus-meta">
              <span>{{ item.eventType || '-' }}</span>
              <span>{{ item.region || '-' }}</span>
            </div>
            <p>{{ item.latestProgress || '暂无最新进展' }}</p>
          </div>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">按地区统计</span></template>
          <div ref="regionChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">事件类型占比</span></template>
          <div ref="typeChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card">
      <template #header><span class="card-title">按新闻分类统计</span></template>
      <div ref="categoryChartRef" class="chart"></div>
    </el-card>

    <el-card shadow="never" class="chart-card">
      <template #header><span class="card-title">最近 7 天新闻发布趋势</span></template>
      <div ref="trendChartRef" class="chart chart-trend"></div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">信源可信度分布</span></template>
          <div ref="trustChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><span class="card-title">事件关注级别分布</span></template>
          <div ref="focusChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card">
      <template #header><span class="card-title">标签热度 Top 10</span></template>
      <div ref="tagChartRef" class="chart chart-tag"></div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { getAnalyticsOverview, recordAnalyticsExport } from '@/api/analytics'
import { getEventList } from '@/api/event'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

const loading = ref(false)
const highFocusLoading = ref(false)
const errorMessage = ref('')
const highFocusEvents = ref([])

const stats = reactive({
  newsTotal: null,
  eventTotal: null,
  pendingCount: null,
  regionStats: [],
  categoryStats: [],
  eventTypeStats: [],
  publishTrend: [],
  sourceTrustStats: [],
  eventFocusStats: [],
  reviewApprovalRate: null,
  reviewApproveCount: null,
  reviewRejectCount: null,
  tagHeatTop: [],
})

const palette = [
  '#1F4E79',
  '#2E75B6',
  '#548235',
  '#BF8F00',
  '#C00000',
  '#7F6000',
  '#8FAADC',
  '#A9D18E',
  '#9E480E',
  '#4472C4',
]

const trustLabels = { high: '高可信', watch: '关注', normal: '普通' }
const focusLabels = { high: '高度关注', watch: '重点关注', normal: '普通关注' }

const regionChartRef = ref(null)
const categoryChartRef = ref(null)
const typeChartRef = ref(null)
const trendChartRef = ref(null)
const trustChartRef = ref(null)
const focusChartRef = ref(null)
const tagChartRef = ref(null)
let chartInstances = []

const approvalRateText = computed(() => {
  if (stats.reviewApprovalRate == null) return '-'
  return `${stats.reviewApprovalRate}%`
})

function statValue(value) {
  return value == null ? '-' : value
}

function labelOf(map, name) {
  return map[name] || name
}

function disposeCharts() {
  chartInstances.forEach((chart) => chart.dispose())
  chartInstances = []
}

function createChart(container, option) {
  if (!container) return null
  const chart = echarts.init(container)
  chart.setOption({ color: palette, ...option })
  return chart
}

function renderCharts() {
  disposeCharts()

  const regionData = stats.regionStats || []
  const categoryData = stats.categoryStats || []
  const typeData = stats.eventTypeStats || []
  const trendData = stats.publishTrend || []
  const trustData = stats.sourceTrustStats || []
  const focusData = stats.eventFocusStats || []
  const tagData = [...(stats.tagHeatTop || [])].reverse()

  const regionChart = createChart(regionChartRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 12, right: 20, top: 20, bottom: 28, containLabel: true },
    xAxis: {
      type: 'category',
      data: regionData.map((item) => item.name),
      axisLabel: { interval: 0, rotate: regionData.length > 5 ? 30 : 0 },
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar',
      barMaxWidth: 38,
      data: regionData.map((item) => item.count),
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#2E75B6' },
      label: { show: true, position: 'top' },
    }],
  })

  const categoryChart = createChart(categoryChartRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 12, right: 20, top: 20, bottom: 28, containLabel: true },
    xAxis: {
      type: 'category',
      data: categoryData.map((item) => item.name),
      axisLabel: { interval: 0, rotate: categoryData.length > 5 ? 30 : 0 },
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar',
      barMaxWidth: 38,
      data: categoryData.map((item) => item.count),
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#1F4E79' },
      label: { show: true, position: 'top' },
    }],
  })

  const typeChart = createChart(typeChartRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [{
      type: 'pie',
      radius: ['38%', '66%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 6, borderColor: '#ffffff', borderWidth: 2 },
      label: { formatter: '{b}\n{c}' },
      data: typeData.map((item) => ({ name: item.name, value: item.count })),
    }],
  })

  const trendChart = createChart(trendChartRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 20, right: 20, top: 20, bottom: 30, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.map((item) => String(item.date).slice(5)),
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'line',
      smooth: true,
      symbolSize: 8,
      data: trendData.map((item) => item.count),
      lineStyle: { width: 3, color: '#1F4E79' },
      itemStyle: { color: '#1F4E79' },
      areaStyle: { color: 'rgba(46, 117, 182, 0.18)' },
    }],
  })

  const trustChart = createChart(trustChartRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['38%', '66%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 6, borderColor: '#ffffff', borderWidth: 2 },
      label: { formatter: '{b}\n{c}' },
      data: trustData.map((item) => ({
        name: labelOf(trustLabels, item.name),
        value: item.count,
      })),
    }],
  })

  const focusChart = createChart(focusChartRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['38%', '66%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 6, borderColor: '#ffffff', borderWidth: 2 },
      label: { formatter: '{b}\n{c}' },
      data: focusData.map((item) => ({
        name: labelOf(focusLabels, item.name),
        value: item.count,
      })),
    }],
  })

  const tagChart = createChart(tagChartRef.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 12, right: 36, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: {
      type: 'category',
      data: tagData.map((item) => item.tagName),
    },
    series: [{
      type: 'bar',
      barMaxWidth: 22,
      data: tagData.map((item) => item.count),
      itemStyle: { color: '#2E75B6', borderRadius: [0, 4, 4, 0] },
      label: { show: true, position: 'right' },
    }],
  })

  chartInstances = [regionChart, categoryChart, typeChart, trendChart, trustChart, focusChart, tagChart].filter(Boolean)
}

function handleResize() {
  chartInstances.forEach((chart) => chart.resize())
}

async function fetchStats() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getAnalyticsOverview()
    const data = res.result || {}
    stats.newsTotal = data.newsTotal
    stats.eventTotal = data.eventTotal
    stats.pendingCount = data.pendingCount
    stats.regionStats = data.regionStats || []
    stats.categoryStats = data.categoryStats || []
    stats.eventTypeStats = data.eventTypeStats || []
    stats.publishTrend = data.publishTrend || []
    stats.sourceTrustStats = data.sourceTrustStats || []
    stats.eventFocusStats = data.eventFocusStats || []
    stats.reviewApprovalRate = data.reviewApprovalRate
    stats.reviewApproveCount = data.reviewApproveCount
    stats.reviewRejectCount = data.reviewRejectCount
    stats.tagHeatTop = data.tagHeatTop || []
    await nextTick()
    renderCharts()
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

function csvEscape(value) {
  const text = value == null ? '' : String(value)
  return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
}

function dateStamp() {
  const now = new Date()
  const pad = (value) => String(value).padStart(2, '0')
  return `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}`
}

function buildCsv() {
  const rows = []
  const add = (...cells) => rows.push(cells)
  add('研判简报')
  add('生成时间', new Date().toLocaleString('zh-CN'))
  add()
  add('指标', '数值')
  add('新闻总数', stats.newsTotal ?? '')
  add('事件总数', stats.eventTotal ?? '')
  add('待审数量', stats.pendingCount ?? '')
  add('审核通过率', stats.reviewApprovalRate == null ? '' : `${stats.reviewApprovalRate}%`)
  add('审核通过数', stats.reviewApproveCount ?? '')
  add('审核驳回数', stats.reviewRejectCount ?? '')

  add()
  add('按地区统计', '新闻数')
  stats.regionStats.forEach((item) => add(item.name, item.count))

  add()
  add('新闻分类', '新闻数')
  stats.categoryStats.forEach((item) => add(item.name, item.count))

  add()
  add('事件类型', '事件数')
  stats.eventTypeStats.forEach((item) => add(item.name, item.count))

  add()
  add('日期', '发布数')
  stats.publishTrend.forEach((item) => add(item.date, item.count))

  add()
  add('信源可信度', '信源数')
  stats.sourceTrustStats.forEach((item) => add(labelOf(trustLabels, item.name), item.count))

  add()
  add('事件关注级别', '事件数')
  stats.eventFocusStats.forEach((item) => add(labelOf(focusLabels, item.name), item.count))

  add()
  add('标签', '关联新闻数')
  stats.tagHeatTop.forEach((item) => add(item.tagName, item.count))

  return `\ufeff${rows.map((row) => row.map(csvEscape).join(',')).join('\r\n')}`
}

function exportBrief() {
  const blob = new Blob([buildCsv()], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const fileName = `研判简报_${dateStamp()}.csv`
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  // 浏览器开始下载后再释放对象 URL，避免下载被立即 revoke 取消
  setTimeout(() => URL.revokeObjectURL(url), 5000)
  recordAnalyticsExport(fileName).catch(() => {})
}

async function fetchHighFocusEvents() {
  highFocusLoading.value = true
  try {
    const res = await getEventList({ focusLevel: 'high' })
    highFocusEvents.value = res.result || []
  } catch (e) {
    highFocusEvents.value = []
  } finally {
    highFocusLoading.value = false
  }
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  fetchStats()
  fetchHighFocusEvents()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  disposeCharts()
})
</script>

<style scoped>
.analytics-page {
  min-height: 360px;
}

.page-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar-note {
  color: #606266;
  font-size: 13px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.error-alert {
  margin-bottom: 16px;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border-left: 4px solid #1f4e79;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
}

.stat-value {
  font-size: 30px;
  font-weight: 700;
  color: #1f4e79;
  line-height: 1.2;
}

.stat-sub {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}

.chart-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.card-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.card-sub {
  color: #909399;
  font-size: 12px;
}

.high-focus-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 14px;
  min-height: 90px;
}

.high-focus-item {
  display: flex;
  gap: 12px;
  padding: 10px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
}

.high-focus-item img {
  width: 112px;
  height: 78px;
  object-fit: cover;
  border-radius: 6px;
  flex-shrink: 0;
  background: #eef3f9;
}

.high-focus-body {
  min-width: 0;
  flex: 1;
}

.high-focus-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.high-focus-head h4 {
  margin: 0;
  color: #1f2d3d;
  font-size: 14px;
  line-height: 1.5;
}

.high-focus-meta {
  display: flex;
  gap: 10px;
  margin: 4px 0 6px;
  color: #909399;
  font-size: 12px;
}

.high-focus-body p {
  margin: 0;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f4e79;
}

.chart {
  width: 100%;
  height: 300px;
}

.chart-trend {
  height: 290px;
}

.chart-tag {
  height: 330px;
}
</style>
