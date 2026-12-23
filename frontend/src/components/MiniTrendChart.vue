<template>
  <div ref="chartRef" class="mini-chart" :style="{ height: `${height}px` }"></div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  data: { type: Array, default: () => [] },
  height: { type: Number, default: 220 },
  color: { type: String, default: '#1f4e79' },
})

const chartRef = ref(null)
let chart = null

function shortDate(value) {
  if (!value) return ''
  return String(value).slice(5)
}

function render() {
  if (!chartRef.value) return
  if (!chart) {
    chart = echarts.init(chartRef.value)
  }
  const data = props.data || []
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 18, top: 16, bottom: 28 },
    xAxis: {
      type: 'category',
      data: data.map((item) => shortDate(item.date)),
      axisLine: { lineStyle: { color: '#d9e2ec' } },
      axisLabel: { color: '#909399', fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#edf2f7' } },
      axisLabel: { color: '#909399', fontSize: 11 },
    },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: data.map((item) => Number(item.count) || 0),
        itemStyle: { color: props.color },
        lineStyle: { width: 2, color: props.color },
        areaStyle: { color: 'rgba(46, 117, 182, 0.08)' },
      },
    ],
  })
}

function handleResize() {
  chart?.resize()
}

onMounted(async () => {
  await nextTick()
  render()
  window.addEventListener('resize', handleResize)
})

watch(
  () => props.data,
  async () => {
    await nextTick()
    render()
  },
  { deep: true }
)

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.mini-chart {
  width: 100%;
}
</style>
