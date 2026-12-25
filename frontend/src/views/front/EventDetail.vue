<template>
  <FrontLayout>
    <div v-loading="loading" class="event-page">
      <el-result v-if="errorMessage && !loading" icon="error" title="事件加载失败" :sub-title="errorMessage">
        <template #extra><el-button type="primary" @click="router.push('/events')">返回事件列表</el-button><el-button @click="fetchDetail">重新加载</el-button></template>
      </el-result>
      <el-empty v-else-if="notFound && !loading" description="事件不存在"><el-button type="primary" @click="router.push('/events')">返回事件列表</el-button></el-empty>

      <template v-else-if="event">
        <PageBackButton class="detail-back-button" fallback="/events" />
        <div class="breadcrumb"><button @click="router.push('/')">首页</button><span>/</span><button @click="router.push('/events')">事件追踪</button><span>/</span><em>{{ event.eventName }}</em></div>

        <section class="event-hero" :class="`focus-${event.focusLevel}`">
          <div class="hero-image">
            <img :src="event.coverImage || FALLBACK_IMAGE" :alt="event.imageCaption || event.eventName" @error="imageFallback" />
            <span class="status-chip" :class="`status-${event.status}`">{{ eventStatusText(event.status) }}</span>
          </div>
          <div class="hero-content">
            <div class="hero-tags">
              <span class="focus-badge">{{ focusText(event.focusLevel) }}</span>
              <span>{{ event.eventType || '综合事件' }}</span><span>{{ event.region || '全球' }}</span>
            </div>
            <h1>{{ event.eventName }}</h1>
            <div class="hero-progress"><b>最新进展</b><div class="progress-paragraphs"><p v-for="(paragraph, index) in progressParagraphs" :key="index">{{ paragraph }}</p></div></div>
            <div class="hero-meta">
              <span>开始：{{ formatTime(event.startTime) }}</span>
              <span v-if="event.endTime">结束：{{ formatTime(event.endTime) }}</span>
              <span>更新：{{ formatTime(event.latestUpdateTime) }}</span>
            </div>
            <div class="hero-actions">
              <template v-if="userStore.isLoggedIn">
                <el-button :type="isFavorited ? 'success' : 'primary'" :loading="favLoading" @click="toggleFavorite">{{ isFavorited ? '已收藏' : '收藏事件' }}</el-button>
                <el-button v-if="canFollow" :type="followState.followed ? 'success' : 'default'" plain :loading="followLoading" @click="toggleFollow">{{ followState.followed ? '已关注' : '关注事件' }}</el-button>
              </template>
              <el-button v-else type="primary" @click="goLogin">登录后收藏 / 关注</el-button>
              <el-button v-if="userStore.roleCode === 'ANALYST'" class="ai-report-btn" :loading="reportLoading" @click="generateReport">
                <AiBadge label="AI 研判报告" size="sm" />
              </el-button>
            </div>
          </div>
        </section>

        <section class="stat-band">
          <div><strong>{{ event.publishedNewsCount ?? 0 }}</strong><span>关联已发布新闻</span></div>
          <div><strong>{{ event.sourceCount ?? 0 }}</strong><span>涉及信源</span></div>
          <div><strong>{{ event.durationDays ?? '-' }}</strong><span>持续天数</span></div>
          <div><strong>{{ event.participants?.length || 0 }}</strong><span>关联主体</span></div>
          <div><strong>{{ timelineNodes.length }}</strong><span>时间线节点</span></div>
        </section>

        <div class="event-layout">
          <main class="event-main">
            <section class="content-panel">
              <div class="panel-head"><span class="line"></span><h2>事件背景</h2></div>
              <div class="background-text"><p v-for="(paragraph, index) in backgroundParagraphs" :key="index">{{ paragraph }}</p></div>
              <figure v-if="event.imageCaption" class="caption-note"><figcaption>{{ event.imageCaption }} · {{ event.imageCredit || '资料图片' }}</figcaption></figure>
            </section>

            <section class="timeline-panel">
              <div class="panel-head"><span class="line"></span><h2>事件时间线</h2><small>{{ timelineNodes.length }} 个关键节点</small></div>
              <el-empty v-if="!timelineNodes.length" description="暂无时间线节点" :image-size="65" />
              <div v-else class="timeline">
                <article v-for="(node, index) in timelineNodes" :key="node.id || index" class="timeline-node" :class="node.nodeType">
                  <div class="node-marker"><span>{{ String(index + 1).padStart(2, '0') }}</span></div>
                  <div class="node-card">
                    <div class="node-top"><span class="node-type">{{ nodeTypeText(node.nodeType) }}</span><time>{{ formatTime(node.eventTime || node.publishTime) }}</time></div>
                    <h3>{{ node.title || node.newsTitle }}</h3>
                    <p>{{ node.description || node.summary || '暂无节点说明' }}</p>
                    <button v-if="node.relatedNewsId || node.newsId" @click="router.push(`/news/${node.relatedNewsId || node.newsId}`)">查看关联新闻 →</button>
                  </div>
                </article>
              </div>
            </section>

            <section v-if="event.newsList?.length" class="news-panel">
              <div class="panel-head"><span class="line"></span><h2>关联新闻</h2><small>共 {{ event.newsList.length }} 条已发布报道</small></div>
              <div class="event-news-grid">
                <article v-for="item in event.newsList" :key="item.id" class="event-news-card" @click="router.push(`/news/${item.id}`)">
                  <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" />
                  <div><span>{{ item.categoryName || '新闻' }}</span><h3>{{ item.title }}</h3><p>{{ item.summary || '暂无摘要' }}</p><small>{{ item.sourceName || '-' }} · {{ formatTime(item.publishTime) }}</small></div>
                </article>
              </div>
            </section>

            <section v-if="aiReport" class="ai-report-panel">
              <div class="ai-report-head">
                <div><AiBadge label="AI 研判报告" /><h2>{{ event.eventName }} · 结构化研判</h2></div>
                <div class="report-actions"><button @click="copyReport">复制全文</button><button @click="exportReport">导出 Markdown</button></div>
              </div>
              <div class="report-meta"><span class="mode-pill" :class="aiReport.mode === 'MODEL' ? 'model' : 'local'">{{ aiReport.mode === 'MODEL' ? 'AI 模型' : '本地模拟' }}</span><span>{{ aiReport.model }}</span><span class="verify">AI 生成，请人工核实</span></div>
              <div class="report-sections">
                <article v-for="section in reportSections" :key="section.key"><span>{{ section.no }}</span><div><h3>{{ section.title }}</h3><p>{{ aiReport[section.key] || '暂无内容' }}</p></div></article>
              </div>
              <div v-if="aiReport.citations?.length" class="report-citations"><h3>引用新闻</h3><button v-for="(item, index) in aiReport.citations" :key="item.id" @click="router.push(`/news/${item.id}`)"><b>{{ index + 1 }}</b><span>{{ item.title }}</span><em>{{ item.sourceName || '-' }}</em></button></div>
            </section>
            <el-alert v-else-if="userStore.roleCode === 'ANALYST'" title="AI 研判报告尚未生成" type="info" :closable="false" class="report-tip">点击事件标题下方“AI 研判报告”，基于时间线、关联主体与已发布新闻生成五段式报告。</el-alert>
          </main>

          <aside class="event-side">
            <section class="participant-panel">
              <div class="panel-head"><span class="line"></span><h2>关联主体</h2></div>
              <el-empty v-if="!event.participants?.length" description="暂无关联主体" :image-size="55" />
              <div v-else class="participant-list">
                <article v-for="item in event.participants" :key="item.id" class="participant-card" :class="item.participantType">
                  <div class="participant-icon">{{ item.participantName.slice(0, 1) }}</div>
                  <div><div class="participant-top"><h3>{{ item.participantName }}</h3><span>{{ participantTypeText(item.participantType) }}</span></div><small>{{ item.roleDesc }}</small><p>{{ item.stance }}</p></div>
                </article>
              </div>
            </section>

            <section v-if="event.sourceStats?.length" class="source-panel">
              <div class="panel-head"><span class="line"></span><h2>信源分布</h2></div>
              <div v-for="source in event.sourceStats" :key="source.sourceId" class="source-row">
                <div><span>{{ source.sourceName }}</span><b>{{ source.count }} 条</b></div>
                <div class="bar-track"><i :style="{ width: sourceWidth(source.count) }"></i></div>
              </div>
            </section>

            <section v-if="event.relatedEvents?.length" class="related-event-panel">
              <div class="panel-head"><span class="line"></span><h2>相关事件</h2></div>
              <button v-for="item in event.relatedEvents" :key="item.id" @click="router.push(`/events/${item.id}`)"><span>{{ focusText(item.focusLevel) }}</span><strong>{{ item.eventName }}</strong><small>{{ item.region || '-' }} · {{ item.eventType || '事件' }}</small></button>
            </section>
          </aside>
        </div>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import AiBadge from '@/components/AiBadge.vue'
import { getEventDetail } from '@/api/event'
import { addFavorite, checkFavorite, removeFavorite } from '@/api/favorite'
import { addFollow, checkFollow, removeFollow } from '@/api/follow'
import { aiEventReport } from '@/api/ai'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'
import { formatDateTime } from '@/utils/categoryTheme'
import { eventStatusText } from '@/utils/eventStatus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const errorMessage = ref('')
const notFound = ref(false)
const event = ref(null)
const isFavorited = ref(false)
const favLoading = ref(false)
const followLoading = ref(false)
const followState = reactive({ followed:false, id:null, special:false })
const aiReport = ref(null)
const reportLoading = ref(false)

const canFollow = computed(() => ['USER','ANALYST'].includes(userStore.roleCode))
const backgroundParagraphs = computed(() => splitParagraphs(event.value?.description))
const progressParagraphs = computed(() => splitParagraphs(event.value?.latestProgress))
const timelineNodes = computed(() => {
  if (event.value?.timeline?.length) return event.value.timeline
  return (event.value?.newsList || []).map((item) => ({
    id: `news-${item.id}`, newsId:item.id, title:item.title, description:item.summary,
    eventTime:item.publishTime, nodeType:'progress', relatedNewsId:item.id,
  }))
})
const reportSections = [
  { key:'background', no:'01', title:'事件背景' }, { key:'progress', no:'02', title:'最新进展' },
  { key:'positions', no:'03', title:'各方立场' }, { key:'impact', no:'04', title:'影响研判' },
  { key:'trend', no:'05', title:'趋势观察' },
]

function formatTime(value) { return formatDateTime(value) }
function splitParagraphs(value) {
  return String(value || '').split(/\r?\n+\s*/).map((item) => item.trim()).filter(Boolean)
}
function focusText(level) { return { high:'高度关注', watch:'重点关注', normal:'普通关注' }[level] || '相关事件' }
function nodeTypeText(type) { return { background:'背景', progress:'进展', response:'响应', impact:'影响' }[type] || '进展' }
function participantTypeText(type) { return { country:'国家', org:'机构', person:'人物' }[type] || '主体' }
function sourceWidth(count) { const max = Math.max(1, ...(event.value?.sourceStats || []).map((s) => Number(s.count) || 0)); return `${Math.max(8, Math.round((Number(count) || 0) * 100 / max))}%` }
function goLogin() { router.push({ path:'/login', query:{ redirect:route.fullPath } }) }

async function fetchDetail() {
  loading.value = true; notFound.value = false; errorMessage.value = ''
  try {
    const res = await getEventDetail(route.params.id)
    event.value = res.result || null
    if (!event.value) { notFound.value = true; return }
    if (userStore.isLoggedIn) {
      const fav = await checkFavorite(event.value.id); isFavorited.value = Boolean(fav.result)
      if (canFollow.value) { const f = await checkFollow('EVENT', event.value.id); Object.assign(followState, f.result || { followed:false, id:null, special:false }) }
    }
  } catch (e) {
    if (e.response?.status === 404 || String(e.message || '').includes('不存在')) notFound.value = true
    else errorMessage.value = e.response?.data?.message || e.message || '网络异常'
  } finally { loading.value = false }
}

async function toggleFavorite() {
  favLoading.value = true
  try {
    if (isFavorited.value) { await removeFavorite(event.value.id); isFavorited.value = false; ElMessage.success('已取消收藏') }
    else { await addFavorite(event.value.id); isFavorited.value = true; ElMessage.success('收藏成功') }
  } finally { favLoading.value = false }
}

async function toggleFollow() {
  followLoading.value = true
  try {
    if (followState.followed && followState.id) { await removeFollow(followState.id); followState.followed = false; followState.id = null; ElMessage.success('已取消关注') }
    else { await addFollow('EVENT', event.value.id, false); const f = await checkFollow('EVENT', event.value.id); Object.assign(followState, f.result || { followed:true }); ElMessage.success('已关注事件') }
  } finally { followLoading.value = false }
}

async function generateReport() {
  reportLoading.value = true
  try {
    const res = await aiEventReport(route.params.id)
    aiReport.value = res.result || null
    ElMessage.success('研判报告已生成，请人工核实后使用')
    setTimeout(() => document.querySelector('.ai-report-panel')?.scrollIntoView({ behavior:'smooth' }), 50)
  } catch (e) { ElMessage.error(e.response?.data?.message || '报告生成失败，请稍后重试') }
  finally { reportLoading.value = false }
}

async function copyReport() {
  try { await navigator.clipboard.writeText(aiReport.value?.markdown || ''); ElMessage.success('报告已复制') }
  catch (e) { ElMessage.warning('复制失败') }
}

function exportReport() {
  if (!aiReport.value) return
  const blob = new Blob([aiReport.value.markdown || ''], { type:'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href = url; a.download = `${event.value.eventName}-研判报告.md`; a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 Markdown 报告')
}

onMounted(fetchDetail)
</script>

<style scoped>
.event-page { min-height: 500px; }
.breadcrumb { margin-bottom: 11px; display: flex; gap: 6px; align-items: center; color: #94a3b8; font-size: 11px; }
.breadcrumb button { border: none; background: transparent; color: #475569; font-size: 11px; cursor: pointer; padding: 0; }
.breadcrumb em { color: #64748b; font-style: normal; }
.event-hero { display: grid; grid-template-columns: 42% 1fr; overflow: hidden; margin-bottom: 12px; border-radius: 13px; background: #fff; border: 1px solid #dbe4ef; border-left: 5px solid #d97706; box-shadow: 0 6px 20px rgba(15,23,42,.06); }
.event-hero.focus-high { border-left-color: #c81e1e; } .event-hero.focus-normal { border-left-color: #64748b; }
.hero-image { position: relative; min-height: 275px; overflow: hidden; background: #eef2f7; }
.hero-image img { width: 100%; height: 100%; object-fit: cover; display: block; }
.status-chip { position: absolute; left: 13px; top: 13px; padding: 5px 9px; border-radius: 5px; background: rgba(8,25,45,.78); color: #fff; font-size: 11px; font-weight: 700; }
.status-chip.status-tracking { background: #15803d; }
.status-chip.status-phase_completed { background: #2563eb; }
.status-chip.status-ended { background: #64748b; }
.status-chip.status-paused { background: #d97706; }
.hero-content { padding: 25px 27px; display: flex; flex-direction: column; justify-content: center; }
.hero-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.hero-tags span { padding: 3px 8px; border-radius: 4px; background: #eef2f7; color: #64748b; font-size: 10px; }
.hero-tags .focus-badge { background: #c81e1e; color: #fff; font-weight: 700; }
.focus-watch .focus-badge { background: #d97706; } .focus-normal .focus-badge { background: #475569; }
.hero-content h1 { margin: 11px 0 10px; color: #14243b; font-size: clamp(25px,2.8vw,35px); line-height: 1.35; }
.hero-progress { margin: 0 0 10px; padding: 10px 12px; border-radius: 7px; display: grid; grid-template-columns: auto minmax(0,1fr); gap: 8px; background: #f8fafc; color: #475569; font-size: 13px; line-height: 1.7; }
.hero-progress b { color: #c81e1e; }
.progress-paragraphs p { margin: 0 0 6px; } .progress-paragraphs p:last-child { margin-bottom: 0; }
.hero-meta { display: flex; flex-wrap: wrap; gap: 8px 15px; color: #94a3b8; font-size: 10px; }
.hero-actions { margin-top: 16px; display: flex; flex-wrap: wrap; gap: 8px; }
.ai-report-btn { color: #fff; border: none; background: linear-gradient(135deg,#1d4ed8,#7c3aed); }
.stat-band { margin-bottom: 14px; padding: 12px 15px; border-radius: 10px; display: grid; grid-template-columns: repeat(5,1fr); gap: 10px; background: linear-gradient(120deg,#0d2b50,#154676); color: #fff; }
.stat-band div { padding: 5px 10px; border-right: 1px solid rgba(255,255,255,.13); }
.stat-band div:last-child { border-right: none; }
.stat-band strong { display:block; font-size: 23px; line-height: 1.15; } .stat-band span { color: rgba(255,255,255,.62); font-size: 10px; }
.event-layout { display: grid; grid-template-columns: minmax(0,1fr) 335px; gap: 15px; align-items: start; }
.event-main { min-width: 0; } .event-main > section { margin-bottom: 14px; padding: 16px 18px; background: #fff; border: 1px solid #dbe4ef; border-radius: 11px; }
.panel-head { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.panel-head .line { width: 4px; height: 18px; border-radius: 3px; background: #1d4ed8; }
.panel-head h2 { margin: 0; color: #172b45; font-size: 17px; }
.panel-head small { margin-left: auto; color: #94a3b8; font-size: 10px; }
.background-text { margin: 0; color: #42526b; font-size: 15px; line-height: 1.9; }
.background-text p { margin: 0 0 10px; text-indent: 2em; } .background-text p:last-child { margin-bottom: 0; }
.caption-note { margin: 14px 0 0; padding-top: 10px; border-top: 1px dashed #e2e8f0; }
.caption-note figcaption { color: #94a3b8; font-size: 10px; }

.timeline { display: flex; flex-direction: column; }
.timeline-node { position: relative; display: grid; grid-template-columns: 42px 1fr; gap: 11px; padding-bottom: 15px; }
.timeline-node:last-child { padding-bottom: 0; }
.timeline-node::before { content:''; position: absolute; left: 20px; top: 34px; bottom: 0; width: 1px; background: #dbe4ef; }
.timeline-node:last-child::before { display: none; }
.node-marker { position: relative; z-index: 1; width: 40px; height: 40px; border-radius: 10px; display: grid; place-items: center; background: #e8f0fb; color: #1d4ed8; font-size: 11px; font-weight: 900; border: 1px solid #c9dcf4; }
.timeline-node.background .node-marker { background:#eef2f7; color:#64748b; border-color:#dbe3ee; }
.timeline-node.response .node-marker { background:#fff7ed; color:#c2410c; border-color:#fed7aa; }
.timeline-node.impact .node-marker { background:#ecfdf5; color:#047857; border-color:#a7f3d0; }
.node-card { padding: 11px 13px; border-radius: 8px; background: #f8fafc; border: 1px solid #e4ebf3; }
.node-top { display: flex; justify-content: space-between; gap: 9px; }
.node-type { color: #1d4ed8; font-size: 10px; font-weight: 800; } .node-top time { color: #94a3b8; font-size: 10px; }
.node-card h3 { margin: 5px 0; color: #27384f; font-size: 14px; } .node-card p { margin: 0; color: #64748b; font-size: 12px; line-height: 1.65; }
.node-card button { margin-top: 7px; padding: 0; border: none; background: transparent; color: #1d4ed8; font-size: 10px; cursor: pointer; }

.event-news-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 11px; }
.event-news-card { display: flex; gap: 9px; cursor: pointer; }
.event-news-card img { width: 112px; height: 78px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.event-news-card > div { min-width: 0; } .event-news-card span { color:#1d4ed8; font-size:9px; font-weight:700; }
.event-news-card h3 { margin:3px 0; color:#334155; font-size:12px; line-height:1.45; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.event-news-card p { margin:0 0 4px; color:#64748b; font-size:10px; line-height:1.45; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.event-news-card small { color:#94a3b8; font-size:9px; }

.ai-report-panel { color: #fff; background: linear-gradient(145deg,#101f3d,#25275a 58%,#3b1d57) !important; border-color: #3d427a !important; }
.ai-report-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
.ai-report-head > div:first-child { display: flex; flex-direction: column; gap: 7px; }
.ai-report-head h2 { margin: 0; font-size: 19px; }
.report-actions { display: flex; gap: 7px; }
.report-actions button { padding: 6px 9px; border: 1px solid rgba(255,255,255,.2); border-radius: 6px; background: rgba(255,255,255,.1); color: #fff; font-size: 10px; cursor: pointer; }
.report-meta { margin: 12px 0; padding: 8px 10px; border-radius: 7px; display: flex; gap: 8px; align-items: center; background: rgba(255,255,255,.07); font-size: 10px; }
.mode-pill { padding: 3px 6px; border-radius: 4px; font-weight: 700; } .mode-pill.model { background:#dcfce7; color:#166534; } .mode-pill.local { background:#fef3c7; color:#92400e; }
.verify { margin-left: auto; color: #fde68a; }
.report-sections { display: grid; gap: 9px; }
.report-sections article { display: flex; gap: 11px; padding: 11px; border-radius: 8px; background: rgba(255,255,255,.07); border: 1px solid rgba(255,255,255,.09); }
.report-sections article > span { flex-shrink: 0; color: #93c5fd; font-size: 13px; font-weight: 900; }
.report-sections h3 { margin: 0 0 4px; font-size: 13px; color: #fff; } .report-sections p { margin: 0; color: rgba(255,255,255,.75); font-size: 12px; line-height: 1.75; }
.report-citations { margin-top: 13px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,.12); }
.report-citations h3 { margin: 0 0 7px; font-size: 12px; } .report-citations button { width:100%; display:flex; align-items:center; gap:7px; padding:6px 0; border:none; background:transparent; color:#dbeafe; text-align:left; cursor:pointer; font-size:11px; }
.report-citations b { width:19px; height:19px; border-radius:5px; display:grid; place-items:center; background:rgba(255,255,255,.12); }
.report-citations span { flex:1; } .report-citations em { color:rgba(255,255,255,.45); font-style:normal; font-size:9px; }
.report-tip { background: #eff6ff; border-color: #bfdbfe; }

.event-side > section { margin-bottom: 13px; padding: 14px; background: #fff; border: 1px solid #dbe4ef; border-radius: 10px; }
.participant-list { display: flex; flex-direction: column; gap: 9px; }
.participant-card { display: flex; gap: 9px; padding: 9px; border-radius: 8px; background: #f8fafc; border: 1px solid #e4ebf3; }
.participant-icon { flex-shrink: 0; width: 32px; height: 32px; border-radius: 8px; display: grid; place-items: center; background: #dbeafe; color: #1d4ed8; font-size: 12px; font-weight: 800; }
.participant-card.org .participant-icon { background:#ede9fe; color:#6d28d9; } .participant-card.person .participant-icon { background:#dcfce7; color:#15803d; }
.participant-top { display: flex; justify-content: space-between; gap: 7px; } .participant-top h3 { margin:0; color:#334155; font-size:12px; } .participant-top span { color:#64748b; font-size:9px; background:#e2e8f0; padding:1px 5px; border-radius:4px; }
.participant-card small { color:#64748b; font-size:10px; } .participant-card p { margin:4px 0 0; color:#475569; font-size:10px; line-height:1.55; }
.source-row { margin-bottom: 10px; } .source-row > div:first-child { display:flex; justify-content:space-between; margin-bottom:4px; color:#64748b; font-size:10px; } .source-row b { color:#334155; }
.bar-track { height:7px; border-radius:999px; background:#e8edf4; overflow:hidden; } .bar-track i { display:block; height:100%; border-radius:inherit; background:linear-gradient(90deg,#2563eb,#60a5fa); }
.related-event-panel button { width:100%; padding:9px 0; border:none; border-top:1px dashed #e2e8f0; background:transparent; display:flex; flex-direction:column; align-items:flex-start; gap:3px; text-align:left; cursor:pointer; }
.related-event-panel button span { color:#c81e1e; font-size:9px; font-weight:700; } .related-event-panel strong { color:#334155; font-size:11px; line-height:1.45; } .related-event-panel small { color:#94a3b8; font-size:9px; }

@media (max-width: 1050px) { .event-layout { grid-template-columns: 1fr; } .event-side { display: grid; grid-template-columns: repeat(2,1fr); gap: 13px; } .event-side > section { margin-bottom: 0; } }
@media (max-width: 760px) {
  .event-hero { grid-template-columns: 1fr; } .hero-image { min-height: 210px; } .hero-content { padding: 18px; }
  .stat-band { grid-template-columns: repeat(2,1fr); } .stat-band div { border-right: none; }
  .event-news-grid { grid-template-columns: 1fr; } .ai-report-head { flex-direction: column; }
  .event-side { display: block; } .event-side > section { margin-bottom: 13px; }
}
</style>
