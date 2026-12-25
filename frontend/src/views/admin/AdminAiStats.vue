<template>
  <div v-loading="loading" class="ai-stats-page">
    <section class="ai-stats-hero">
      <div>
        <AiBadge label="AI 调用统计" size="lg" />
        <h2>AI 任务运行态势</h2>
        <p>数据来自 ai_task_record，记录 AI 摘要、要点提取、分类推荐、审核辅助、研判报告与新闻问答的每次调用。</p>
      </div>
      <div class="hero-mode">
        <span class="mode-dot"></span>
        <div><strong>{{ stats.modelCallCount ? '在线模型与本地模拟并行' : '本地模拟模式运行中' }}</strong><small>无 Key / 断网时自动降级，不中断业务演示</small></div>
      </div>
    </section>

    <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" class="error-alert" />

    <div class="metric-grid">
      <article class="metric-card total"><span>总调用次数</span><strong>{{ stats.totalCount ?? 0 }}</strong><small>ai_task_record</small></article>
      <article class="metric-card success"><span>调用成功率</span><strong>{{ stats.successRate ?? 0 }}%</strong><small>成功 {{ stats.successCount ?? 0 }} 次</small></article>
      <article class="metric-card duration"><span>平均耗时</span><strong>{{ stats.averageDurationMs ?? 0 }}<em>ms</em></strong><small>含在线模型与本地模拟</small></article>
      <article class="metric-card model"><span>在线模型</span><strong>{{ stats.modelCallCount ?? 0 }}</strong><small>AI 模型调用</small></article>
      <article class="metric-card local"><span>本地模拟</span><strong>{{ stats.localFallbackCount ?? 0 }}</strong><small>规则引擎降级</small></article>
    </div>

    <div class="chart-grid">
      <section class="chart-card"><div class="chart-head"><span class="chart-line"></span><h3>任务类型占比</h3><small>按调用次数</small></div><div ref="pieRef" class="chart"></div></section>
      <section class="chart-card"><div class="chart-head"><span class="chart-line green"></span><h3>各任务类型调用次数</h3><small>含成功率与平均耗时</small></div><div ref="barRef" class="chart"></div></section>
    </div>

    <section class="type-table-card">
      <div class="chart-head"><span class="chart-line purple"></span><h3>类型统计明细</h3><small>成功率与耗时均实时聚合</small></div>
      <el-table :data="stats.byType || []" border stripe>
        <el-table-column prop="taskType" label="任务类型" width="150"><template #default="{row}"><span class="type-name">{{ taskTypeText(row.taskType) }}</span><small class="type-code">{{ row.taskType }}</small></template></el-table-column>
        <el-table-column prop="count" label="调用次数" width="100" />
        <el-table-column label="占比" min-width="190"><template #default="{row}"><div class="inline-bar"><i :style="{ width: `${row.percentage}%` }"></i><span>{{ row.percentage }}%</span></div></template></el-table-column>
        <el-table-column label="成功率" width="110"><template #default="{row}"><el-tag size="small" :type="row.successRate >= 90 ? 'success' : row.successRate >= 70 ? 'warning' : 'danger'">{{ row.successRate }}%</el-tag></template></el-table-column>
        <el-table-column label="平均耗时" width="115"><template #default="{row}">{{ row.averageDurationMs }} ms</template></el-table-column>
      </el-table>
    </section>

    <section class="records-card">
      <div class="chart-head"><span class="chart-line"></span><h3>最近调用记录</h3><small>最近 {{ stats.recentRecords?.length || 0 }} 条</small><el-button size="small" style="margin-left:auto" @click="fetchStats">刷新</el-button></div>
      <el-table :data="stats.recentRecords || []" border stripe max-height="520">
        <el-table-column prop="id" label="ID" width="62" /><el-table-column label="时间" width="150"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="任务" width="125"><template #default="{row}">{{ taskTypeText(row.taskType) }}</template></el-table-column>
        <el-table-column label="模式" width="105"><template #default="{row}"><el-tag size="small" :type="row.mode==='MODEL'?'success':'warning'">{{ row.mode==='MODEL'?'AI 模型':'本地模拟' }}</el-tag></template></el-table-column>
        <el-table-column prop="model" label="模型" width="125" />
        <el-table-column label="结果" width="78"><template #default="{row}"><el-tag size="small" :type="row.success===1?'success':'danger'">{{ row.success===1?'成功':'失败' }}</el-tag></template></el-table-column>
        <el-table-column label="耗时" width="88"><template #default="{row}">{{ row.durationMs }} ms</template></el-table-column>
        <el-table-column label="请求摘要" min-width="230"><template #default="{row}"><ExpandableText :text="row.requestSummary" :lines="2" /></template></el-table-column>
        <el-table-column label="错误信息" min-width="210"><template #default="{row}"><ExpandableText :text="row.errorMessage || '—'" :lines="2" /></template></el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import AiBadge from '@/components/AiBadge.vue'
import { getAiStats } from '@/api/ai'
import ExpandableText from '@/components/ExpandableText.vue'

const loading = ref(false); const errorMessage = ref('')
const pieRef = ref(null); const barRef = ref(null)
let pieChart = null; let barChart = null
const stats = reactive({ totalCount:0, successCount:0, successRate:0, averageDurationMs:0, modelCallCount:0, localFallbackCount:0, byType:[], recentRecords:[] })
const typeLabels = { SUMMARY:'AI 摘要', KEY_POINTS:'要点提取', RECOMMEND:'分类标签推荐', REVIEW_ASSIST:'审核辅助', EVENT_REPORT:'研判报告', CHAT:'新闻问答' }
const palette = ['#3b82f6','#8b5cf6','#f59e0b','#10b981','#ec4899','#06b6d4']

function taskTypeText(type) { return typeLabels[type] || type }
function fmt(value) { return value ? String(value).replace('T',' ').slice(0,16) : '-' }
function dispose() { pieChart?.dispose(); barChart?.dispose(); pieChart=null; barChart=null }

function renderCharts() {
  dispose()
  const data = stats.byType || []
  if (pieRef.value) {
    pieChart = echarts.init(pieRef.value)
    pieChart.setOption({ color:palette, tooltip:{ trigger:'item', formatter:'{b}<br/>{c} 次（{d}%）' }, legend:{ bottom:0, textStyle:{ color:'#64748b', fontSize:11 } }, series:[{ type:'pie', radius:['42%','68%'], center:['50%','44%'], padAngle:3, itemStyle:{ borderRadius:7, borderColor:'#fff', borderWidth:2 }, label:{ formatter:'{b}\n{d}%', color:'#475569', fontSize:11 }, data:data.map((item)=>({ name:taskTypeText(item.taskType), value:item.count })) }] })
  }
  if (barRef.value) {
    barChart = echarts.init(barRef.value)
    barChart.setOption({ color:['#3b82f6'], tooltip:{ trigger:'axis' }, grid:{ left:20, right:18, top:20, bottom:35, containLabel:true }, xAxis:{ type:'category', data:data.map((item)=>taskTypeText(item.taskType)), axisLabel:{ color:'#64748b', fontSize:10, interval:0, rotate:data.length>4?20:0 }, axisLine:{ lineStyle:{ color:'#dbe4ef' } } }, yAxis:{ type:'value', minInterval:1, axisLabel:{ color:'#64748b' }, splitLine:{ lineStyle:{ color:'#edf2f7' } } }, series:[{ type:'bar', barMaxWidth:42, data:data.map((item)=>item.count), itemStyle:{ borderRadius:[6,6,0,0], color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'#6366f1'},{offset:1,color:'#22d3ee'}]) }, label:{ show:true, position:'top', color:'#334155', fontSize:11 } }] })
  }
}

async function fetchStats() {
  loading.value = true; errorMessage.value = ''
  try {
    const res = await getAiStats()
    Object.assign(stats, res.result || {})
    await nextTick(); renderCharts()
  } catch (e) { errorMessage.value = e.response?.data?.message || e.message || 'AI 统计加载失败' }
  finally { loading.value = false }
}

function resize() { pieChart?.resize(); barChart?.resize() }
onMounted(() => { fetchStats(); window.addEventListener('resize', resize) })
onBeforeUnmount(() => { window.removeEventListener('resize', resize); dispose() })
</script>

<style scoped>
.ai-stats-page { min-height: 500px; }
.ai-stats-hero { margin-bottom: 14px; padding: 22px 23px; border-radius: 13px; color: #fff; display: flex; justify-content: space-between; align-items: center; gap: 24px; background: radial-gradient(circle at 82% 20%,rgba(168,85,247,.55),transparent 32%), linear-gradient(120deg,#0a2444,#1d3f82 58%,#4c1d95); box-shadow: 0 9px 25px rgba(30,64,175,.2); }
.ai-stats-hero h2 { margin: 11px 0 5px; font-size: 24px; } .ai-stats-hero p { max-width: 690px; margin: 0; color: rgba(255,255,255,.7); font-size: 12px; line-height: 1.7; }
.hero-mode { min-width: 285px; padding: 13px 15px; border-radius: 10px; display: flex; align-items: center; gap: 10px; background: rgba(255,255,255,.1); border: 1px solid rgba(255,255,255,.13); }
.mode-dot { width: 10px; height: 10px; border-radius: 50%; background: #4ade80; box-shadow: 0 0 0 5px rgba(74,222,128,.16); }
.hero-mode strong { display: block; font-size: 12px; } .hero-mode small { color: rgba(255,255,255,.6); font-size: 9px; }
.error-alert { margin-bottom: 14px; }
.metric-grid { display: grid; grid-template-columns: repeat(5,1fr); gap: 11px; margin-bottom: 14px; }
.metric-card { position: relative; padding: 15px 16px; border-radius: 10px; background: #fff; border: 1px solid #dbe4ef; overflow: hidden; }
.metric-card::after { content:''; position:absolute; left:0; top:0; bottom:0; width:4px; background:#3b82f6; }
.metric-card.success::after { background:#10b981; } .metric-card.duration::after { background:#f59e0b; } .metric-card.model::after { background:#8b5cf6; } .metric-card.local::after { background:#ec4899; }
.metric-card span { display: block; color: #64748b; font-size: 11px; }
.metric-card strong { display: block; margin: 6px 0 3px; color: #172b45; font-size: 27px; line-height: 1.1; } .metric-card strong em { margin-left: 3px; color:#64748b; font-size:12px; font-style:normal; font-weight:500; }
.metric-card small { color: #94a3b8; font-size: 9px; }
.chart-grid { display: grid; grid-template-columns: 0.9fr 1.3fr; gap: 14px; margin-bottom: 14px; }
.chart-card, .type-table-card, .records-card { padding: 14px 15px; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; margin-bottom: 14px; }
.chart-grid .chart-card { margin-bottom: 0; }
.chart-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; } .chart-head h3 { margin:0; color:#172b45; font-size:15px; } .chart-head small { color:#94a3b8; font-size:10px; }
.chart-line { width:4px; height:16px; border-radius:3px; background:#3b82f6; } .chart-line.green { background:#10b981; } .chart-line.purple { background:#8b5cf6; }
.chart { height: 285px; }
.type-name { display:block; color:#334155; font-size:12px; font-weight:700; } .type-code { color:#94a3b8; font-size:9px; }
.inline-bar { display:flex; align-items:center; gap:8px; }
.inline-bar i { display:block; height:8px; max-width:140px; border-radius:999px; background:linear-gradient(90deg,#6366f1,#22d3ee); }
.inline-bar span { width:45px; color:#64748b; font-size:10px; }
@media (max-width: 1100px) { .metric-grid { grid-template-columns: repeat(3,1fr); } .chart-grid { grid-template-columns: 1fr; } }
@media (max-width: 720px) { .ai-stats-hero { flex-direction: column; align-items: flex-start; } .hero-mode { min-width: 0; width: 100%; box-sizing: border-box; } .metric-grid { grid-template-columns: repeat(2,1fr); } }
</style>
