<template>
  <div ref="chartRef" class="mini-bar-chart" :style="{ height: `${height}px` }"></div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  data: { type: Array, default: () => [] },
  height: { type: Number, default: 240 },
  color: { type: String, default: '#1f4e79' },
})

const chartRef = ref(null)
let chart = null

function render() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const data = [...(props.data || [])].reverse()
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 90, right: 26, top: 10, bottom: 20 },
    xAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#edf2f7' } },
      axisLabel: { color: '#909399', fontSize: 11 },
    },
    yAxis: {
      type: 'category',
      data: data.map((item) => item.name),
      axisLine: { lineStyle: { color: '#d9e2ec' } },
      axisLabel: { color: '#606266', fontSize: 12 },
    },
    series: [
      {
        type: 'bar',
        data: data.map((item) => Number(item.count) || 0),
        barMaxWidth: 22,
        itemStyle: { color: props.color, borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: 'right', color: '#606266', fontSize: 11 },
      },
    ],
  })
  if (!data.length) {
    chart.clear()
  }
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
.mini-bar-chart {
  width: 100%;
}
</style>
