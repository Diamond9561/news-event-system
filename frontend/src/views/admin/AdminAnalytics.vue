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

    <section class="geo-board">
      <div class="geo-head">
        <div><span class="geo-kicker">GEO INTELLIGENCE</span><h2>全球新闻地理态势</h2></div>
        <span class="geo-total">覆盖 {{ stats.regionStats?.length || 0 }} 个地区</span>
      </div>
      <div class="geo-body">
        <div class="world-map">
          <svg viewBox="0 0 800 360" class="world-svg" aria-hidden="true">
            <path d="M90 78l82-32 95 14 34 39-23 38-62 4-14 43-52-7-32-40-46-18z" />
            <path d="M254 188l34 15 27 58-19 73-30-22-18-57-21-31z" />
            <path d="M360 67l85-24 127 9 67 39 75 5 34 38-57 28-74-15-48 35-74-18-29-49-66-11z" />
            <path d="M392 190l58-13 47 30-8 54-54 43-38-30-22-47z" />
            <path d="M622 240l63-20 48 28-18 49-69 17-49-27z" />
            <path d="M60 300l74-27 66 23 29 37-89 17-75-17z" />
          </svg>
          <div class="map-grid"></div>
          <button v-for="point in regionPoints" :key="point.name" class="map-point" :style="point.style" :title="`${point.name}：${point.count} 条`">
            <i></i><span>{{ point.name }}</span><b>{{ point.count }}</b>
          </button>
        </div>
        <div class="region-bars">
          <div v-for="item in stats.regionStats || []" :key="item.name" class="region-row">
            <div><span>{{ item.name }}</span><b>{{ item.count }} 条</b></div>
            <div class="region-track"><i :style="{ width: regionWidth(item.count) }"></i></div>
          </div>
          <el-empty v-if="!(stats.regionStats || []).length" description="暂无地区数据" :image-size="50" />
        </div>
      </div>
    </section>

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
          role="button"
          tabindex="0"
          @click="openHighFocusEvent(item)"
          @keydown.enter="openHighFocusEvent(item)"
        >
          <img
            :src="versionedImage(item.coverImage || FALLBACK_IMAGE)"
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
          <template #header><div class="chart-card-head"><span class="card-title">按地区统计</span><button type="button" @click="openChartSummary('按地区统计', stats.regionStats)">查看明细</button></div></template>
          <div ref="regionChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><div class="chart-card-head"><span class="card-title">事件类型占比</span><button type="button" @click="openChartSummary('事件类型占比', stats.eventTypeStats)">查看明细</button></div></template>
          <div ref="typeChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card">
      <template #header><div class="chart-card-head"><span class="card-title">按新闻分类统计</span><button type="button" @click="openChartSummary('按新闻分类统计', stats.categoryStats)">查看明细</button></div></template>
      <div ref="categoryChartRef" class="chart"></div>
    </el-card>

    <el-card shadow="never" class="chart-card">
      <template #header><div class="chart-card-head"><span class="card-title">最近 7 天新闻发布趋势</span><button type="button" @click="openChartSummary('最近 7 天新闻发布趋势', stats.publishTrend, 'date')">查看明细</button></div></template>
      <div ref="trendChartRef" class="chart chart-trend"></div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><div class="chart-card-head"><span class="card-title">信源可信度分布</span><button type="button" @click="openChartSummary('信源可信度分布', stats.sourceTrustStats, 'trust')">查看明细</button></div></template>
          <div ref="trustChartRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="chart-card">
          <template #header><div class="chart-card-head"><span class="card-title">事件关注级别分布</span><button type="button" @click="openChartSummary('事件关注级别分布', stats.eventFocusStats, 'focus')">查看明细</button></div></template>
          <div ref="focusChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="chart-card">
      <template #header><div class="chart-card-head"><span class="card-title">标签热度 Top 10</span><button type="button" @click="openChartSummary('标签热度 Top 10', stats.tagHeatTop, 'tag')">查看明细</button></div></template>
      <div ref="tagChartRef" class="chart chart-tag"></div>
    </el-card>

    <el-dialog v-model="chartDetailVisible" :title="chartDetail.title || '图表明细'" width="520px">
      <div class="chart-detail-box">
        <span>{{ chartDetail.label }}</span>
        <strong>{{ chartDetail.value }}</strong>
        <p>{{ chartDetail.description }}</p>
      </div>
      <template #footer><el-button type="primary" @click="chartDetailVisible=false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { getAnalyticsOverview, recordAnalyticsExport } from '@/api/analytics'
import { getEventList } from '@/api/event'
import { FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'

const loading = ref(false)
const router = useRouter()
const highFocusLoading = ref(false)
const errorMessage = ref('')
const highFocusEvents = ref([])
const chartDetailVisible = ref(false)
const chartDetail = reactive({ title: '', label: '', value: '', description: '' })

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

const regionPositions = {
  中国: [70, 43], 亚太: [75, 58], 中东: [58, 54], 欧洲: [50, 35], 全球: [46, 48],
  美洲: [21, 43], 非洲: [51, 65], 北美: [20, 34], 南美: [28, 69], 东亚: [77, 43], 东南亚: [74, 58],
}
const regionPoints = computed(() => {
  const list = stats.regionStats || []
  const max = Math.max(1, ...list.map((item) => Number(item.count) || 0))
  return list.map((item, index) => {
    const position = regionPositions[item.name] || [18 + (index * 11) % 68, 24 + (index * 17) % 52]
    const ratio = (Number(item.count) || 0) / max
    const size = Math.round(24 + ratio * 22)
    return {
      ...item,
      style: { left: `${position[0]}%`, top: `${position[1]}%`, width: `${size}px`, height: `${size}px` },
    }
  })
})

function regionWidth(count) {
  const max = Math.max(1, ...(stats.regionStats || []).map((item) => Number(item.count) || 0))
  return `${Math.max(8, Math.round((Number(count) || 0) * 100 / max))}%`
}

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

function openHighFocusEvent(item) {
  if (item?.id) router.push(`/events/${item.id}`)
}

function openChartDetail(title, params) {
  const rawValue = Array.isArray(params.value) ? params.value.join(' / ') : params.value
  chartDetail.title = title + ' · 明细'
  chartDetail.label = params.name || params.seriesName || '统计项'
  chartDetail.value = rawValue == null ? '-' : String(rawValue)
  chartDetail.description = '该数值来自研判工作台统计接口。点击图表中的柱形、折线节点或扇区可查看对应统计项；详细口径可在相关分析卡片和后台数据中继续核对。'
  chartDetailVisible.value = true
}

function openChartSummary(title, items, mode = '') {
  const list = items || []
  const first = list[0] || {}
  const labelKey = mode === 'date' ? 'date' : mode === 'tag' ? 'tagName' : 'name'
  const rawLabel = first[labelKey] || first.name || '暂无数据'
  const label = mode === 'trust' ? labelOf(trustLabels, rawLabel) : mode === 'focus' ? labelOf(focusLabels, rawLabel) : String(rawLabel)
  openChartDetail(title, { name: label, value: first.count ?? first.value ?? 0 })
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

  const chartEntries = [
    [regionChart, '按地区统计'], [categoryChart, '按新闻分类统计'], [typeChart, '事件类型占比'],
    [trendChart, '最近 7 天新闻发布趋势'], [trustChart, '信源可信度分布'],
    [focusChart, '事件关注级别分布'], [tagChart, '标签热度 Top 10'],
  ]
  chartEntries.forEach(([chart, title]) => chart?.on('click', (params) => openChartDetail(title, params)))
  chartInstances = chartEntries.map(([chart]) => chart).filter(Boolean)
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
  cursor: pointer;
  transition: border-color .18s, box-shadow .18s, transform .18s;
}
.high-focus-item:hover, .high-focus-item:focus-visible { border-color: #94a3b8; box-shadow: 0 8px 18px rgba(15,23,42,.1); transform: translateY(-1px); outline: none; }
.high-focus-head h4 { transition: color .18s, text-decoration-color .18s; }
.high-focus-item:hover h4 { color: #475569; text-decoration: underline; text-underline-offset: 3px; }
.chart-detail-box { padding: 18px; border-radius: 10px; background: #f8fafc; text-align: center; }
.chart-detail-box span { display: block; color: #64748b; font-size: 13px; }
.chart-detail-box strong { display: block; margin: 8px 0; color: #1e3a5f; font-size: 34px; }
.chart-detail-box p { margin: 0; color: #64748b; font-size: 12px; line-height: 1.7; }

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
.chart-card-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.chart-card-head button { padding: 0; border: 0; background: transparent; color: #64748b; font-size: 11px; cursor: pointer; }
.chart-card-head button:hover { color: #334155; text-decoration: underline; text-underline-offset: 2px; }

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

/* v1.4 数据大屏视觉层 */
.analytics-page {
  padding: 16px;
  border-radius: 14px;
  background:
    radial-gradient(circle at 88% 4%, rgba(37,99,235,.32), transparent 26%),
    radial-gradient(circle at 8% 45%, rgba(124,58,237,.22), transparent 25%),
    linear-gradient(155deg, #07172d 0%, #0b2647 55%, #071a33 100%);
  box-shadow: inset 0 1px 0 rgba(255,255,255,.06);
}
.analytics-page .page-toolbar { color: #dbeafe; }
.analytics-page .toolbar-note { color: rgba(219,234,254,.72); }
.analytics-page .error-alert { border-radius: 9px; }
.analytics-page .stat-card {
  color: #fff;
  border: 1px solid rgba(125,211,252,.18) !important;
  background: linear-gradient(145deg, rgba(30,64,175,.46), rgba(15,23,42,.76)) !important;
  box-shadow: 0 7px 20px rgba(2,10,25,.24);
}
.analytics-page .stat-card:nth-child(2) { border-color: rgba(167,139,250,.25) !important; }
.analytics-page .stat-label { color: rgba(219,234,254,.62) !important; }
.analytics-page .stat-value { color: #fff !important; text-shadow: 0 0 18px rgba(96,165,250,.36); }
.analytics-page .stat-sub { color: rgba(219,234,254,.56) !important; }
.analytics-page .chart-card {
  border: 1px solid rgba(125,211,252,.15) !important;
  background: rgba(248,251,255,.97) !important;
  box-shadow: 0 8px 24px rgba(2,10,25,.2);
}

.geo-board {
  position: relative;
  margin: 16px 0;
  padding: 15px 17px 17px;
  border-radius: 12px;
  overflow: hidden;
  color: #e2e8f0;
  background: linear-gradient(145deg, rgba(8,30,58,.94), rgba(9,35,64,.78));
  border: 1px solid rgba(96,165,250,.22);
  box-shadow: 0 10px 26px rgba(2,10,25,.23);
}
.geo-board::before {
  content: ''; position: absolute; inset: 0;
  background-image: linear-gradient(rgba(96,165,250,.04) 1px, transparent 1px), linear-gradient(90deg, rgba(96,165,250,.04) 1px, transparent 1px);
  background-size: 28px 28px; pointer-events: none;
}
.geo-head { position: relative; z-index: 1; display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.geo-kicker { color: #60a5fa; font-size: 9px; font-weight: 800; letter-spacing: 2px; }
.geo-head h2 { margin: 3px 0 0; font-size: 17px; }
.geo-total { padding: 4px 9px; border-radius: 999px; background: rgba(59,130,246,.14); color: #93c5fd; font-size: 10px; }
.geo-body { position: relative; z-index: 1; display: grid; grid-template-columns: 1.45fr .8fr; gap: 16px; align-items: center; }
.world-map { position: relative; height: 310px; overflow: hidden; border-radius: 9px; background: radial-gradient(circle at 50% 48%, rgba(30,64,175,.26), rgba(4,17,35,.42) 68%); border: 1px solid rgba(96,165,250,.14); }
.world-svg { position: absolute; inset: 0; width: 100%; height: 100%; }
.world-svg path { fill: rgba(59,130,246,.18); stroke: rgba(96,165,250,.42); stroke-width: 1.2; }
.map-grid { position: absolute; inset: 0; background-image: linear-gradient(rgba(96,165,250,.05) 1px,transparent 1px),linear-gradient(90deg,rgba(96,165,250,.05) 1px,transparent 1px); background-size: 44px 44px; }
.map-point { position: absolute; transform: translate(-50%,-50%); border: none; border-radius: 50%; color: #fff; background: radial-gradient(circle, rgba(59,130,246,.88), rgba(37,99,235,.3) 58%, transparent 72%); display: grid; place-items: center; cursor: default; box-shadow: 0 0 18px rgba(59,130,246,.45); }
.map-point i { position: absolute; inset: -5px; border: 1px solid rgba(125,211,252,.55); border-radius: 50%; animation: geo-pulse 2.5s infinite; }
.map-point span { position: absolute; top: calc(100% + 4px); white-space: nowrap; color: #dbeafe; font-size: 9px; text-shadow: 0 1px 4px #000; }
.map-point b { font-size: 9px; }
@keyframes geo-pulse { 0% { transform: scale(.9); opacity: .85; } 80%,100% { transform: scale(1.35); opacity: 0; } }
.region-bars { display: flex; flex-direction: column; gap: 10px; max-height: 300px; overflow-y: auto; padding-right: 3px; }
.region-row > div:first-child { display: flex; justify-content: space-between; margin-bottom: 4px; font-size: 10px; }
.region-row span { color: rgba(226,232,240,.78); } .region-row b { color: #93c5fd; }
.region-track { height: 7px; border-radius: 999px; background: rgba(255,255,255,.09); overflow: hidden; }
.region-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg,#2563eb,#38bdf8,#a78bfa); box-shadow: 0 0 9px rgba(56,189,248,.4); }

@media (max-width: 950px) {
  .geo-body { grid-template-columns: 1fr; }
  .world-map { height: 260px; }
}
</style>
