<template>
  <FrontLayout>
    <div v-loading="loading" class="home-page">
      <el-alert v-if="errorMessage" :title="`首页数据加载失败：${errorMessage}`" type="error" show-icon :closable="false" class="error-alert">
        <template #default><el-button link type="primary" @click="fetchOverview">重新加载</el-button></template>
      </el-alert>

      <div v-if="overview.announcements.length" class="ticker-bar">
        <span class="ticker-label">系统公告</span>
        <div class="ticker-track">
          <button v-for="item in overview.announcements.slice(0, 3)" :key="item.id" @click="activeAnnouncement = item">
            <i></i>{{ item.title }}
          </button>
        </div>
        <span class="ticker-date">{{ todayText }}</span>
      </div>

      <section v-if="carouselItems.length" class="hero-layout">
        <div class="hero-stage">
          <div class="hero-image-wrap" @click="goNews(activeCarousel?.id)">
            <img :src="versionedImage(activeCarousel?.coverImage || FALLBACK_IMAGE)" :alt="activeCarousel?.title" @error="imageFallback" />
            <div class="hero-shade"></div>
            <span class="hero-kicker">头条聚焦 · {{ activeCarousel?.categoryName || '要闻' }}</span>
            <button class="hero-arrow prev" @click.stop="step(-1)">‹</button>
            <button class="hero-arrow next" @click.stop="step(1)">›</button>
            <div class="hero-counter">{{ String(activeIndex + 1).padStart(2, '0') }} / {{ String(carouselItems.length).padStart(2, '0') }}</div>
          </div>
          <div class="hero-caption">
            <div class="caption-main">
              <h1 @click="goNews(activeCarousel?.id)">{{ activeCarousel?.title }}</h1>
              <p>{{ activeCarousel?.summary || '聚焦重要新闻与事件进展，点击进入详情阅读完整报道。' }}</p>
            </div>
            <div class="caption-meta">
              <span>{{ activeCarousel?.sourceName || '站内信源' }}</span>
              <span>{{ formatTime(activeCarousel?.publishTime) }}</span>
            </div>
          </div>
        </div>

        <aside class="headline-panel">
          <div class="headline-head">
            <div><span class="live-dot"></span>头条要闻</div>
            <small>悬停切换 · 点击阅读</small>
          </div>
          <div class="headline-list">
            <button
              v-for="(item, index) in carouselItems"
              :key="`${item.id}-${index}`"
              class="headline-item"
              :class="{ active: index === activeIndex }"
              @mouseenter="selectCarousel(index)"
              @click="goNews(item.id)"
            >
              <span class="headline-no">{{ String(index + 1).padStart(2, '0') }}</span>
              <span class="headline-title">{{ item.title }}</span>
            </button>
          </div>
          <div class="headline-foot">
            <span v-for="(item, index) in carouselItems" :key="index" class="slide-dot" :class="{ active: index === activeIndex }" @click="selectCarousel(index)"></span>
          </div>
        </aside>
      </section>

      <div class="content-shell">
        <div class="main-column">
          <section class="important-section">
            <div class="block-head red-head">
              <div><span class="head-bar"></span><h2>要闻列表</h2><small>中国主题优先 · 最新发布</small></div>
              <button @click="router.push('/news')">更多新闻 →</button>
            </div>
            <el-empty v-if="!loading && overview.latestChinaNews.length === 0" description="暂无要闻" :image-size="60" />
            <div v-else class="important-grid">
              <article v-for="(item, index) in overview.latestChinaNews" :key="item.id" class="important-item" :class="{ lead: index === 0 }" @click="goNews(item.id)">
                <div class="important-img">
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <span>{{ item.categoryName || '要闻' }}</span>
                </div>
                <div class="important-body">
                  <h3>{{ item.title }}</h3>
                  <p>{{ item.summary || '暂无摘要' }}</p>
                  <div class="mini-meta"><span>{{ item.sourceName || '-' }}</span><span>{{ formatTime(item.publishTime) }}</span><span>{{ formatCompact(item.viewCount) }} 阅读</span></div>
                </div>
              </article>
            </div>
          </section>

          <section class="overview-band">
            <div class="overview-title"><span>平台数据概览</span><small>公开数据实时统计</small></div>
            <div class="overview-grid">
              <div class="overview-item blue"><strong>{{ statValue(overview.publishedNewsTotal) }}</strong><span>公开新闻</span><i></i></div>
              <div class="overview-item orange"><strong>{{ statValue(overview.trackingEventCount) }}</strong><span>追踪中事件</span><i></i></div>
              <div class="overview-item green"><strong>{{ statValue(overview.sourceCount) }}</strong><span>信源数量</span><i></i></div>
              <div class="overview-item purple"><strong>{{ statValue(overview.recent7DaysCount) }}</strong><span>近7天更新</span><i></i></div>
            </div>
          </section>

          <section class="category-zone">
            <div class="zone-title"><span class="head-bar blue"></span><h2>分类专题</h2><small>9 个主题板块 · 每板块精选一组</small></div>
            <div
              v-for="section in overview.categorySections"
              :key="section.id"
              class="category-board"
              :style="sectionStyle(section.categoryCode)"
            >
              <div class="category-head">
                <div class="category-name">
                  <span class="category-symbol">{{ section.categoryName.slice(0, 1) }}</span>
                  <div><h3>{{ sectionTitle(section) }}</h3><small>{{ sectionIntro(section.categoryCode) }}</small></div>
                </div>
                <button @click="router.push(`/category/${section.id}`)">更多 {{ section.categoryName }} →</button>
              </div>
              <div class="category-news-grid">
                <article v-for="item in section.news" :key="item.id" class="category-news-card" @click="goNews(item.id)">
                  <div class="category-thumb"><img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" /></div>
                  <div class="category-news-body">
                    <h4>{{ item.title }}</h4>
                    <p>{{ item.summary || '暂无摘要' }}</p>
                    <span>{{ formatTime(item.publishTime) }}</span>
                  </div>
                </article>
              </div>
            </div>
          </section>

          <section class="events-row">
            <div class="event-panel focus">
              <div class="block-head red-head compact"><div><span class="head-bar"></span><h2>高度关注事件</h2></div><button @click="router.push('/events')">更多 →</button></div>
              <div class="focus-list">
                <article v-for="item in overview.highFocusEvents" :key="item.id" class="focus-item" @click="goEvent(item.id)">
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.eventName" @error="imageFallback" />
                  <div>
                    <div class="event-badges"><span class="event-level high">高度关注</span><span class="event-state" :class="`state-${item.status}`">{{ eventStatusText(item.status) }}</span></div>
                    <h3>{{ item.eventName }}</h3>
                    <p>{{ item.latestProgress || '暂无最新进展' }}</p>
                    <small>{{ item.eventType || '-' }} · {{ item.region || '-' }}</small>
                  </div>
                </article>
              </div>
            </div>

            <div class="event-panel tracking">
              <div class="block-head blue-head compact"><div><span class="head-bar blue"></span><h2>事件追踪</h2></div><button @click="router.push('/events')">全部 →</button></div>
              <div class="tracking-list">
                <article v-for="(item, index) in overview.trackingEvents" :key="item.id" class="tracking-item" @click="goEvent(item.id)">
                  <span class="tracking-no">{{ String(index + 1).padStart(2, '0') }}</span>
                  <div>
                    <h3>{{ item.eventName }}</h3>
                    <p>{{ item.latestProgress || '暂无最新进展' }}</p>
                    <small>{{ item.region || '-' }} · {{ focusText(item.focusLevel) }} · {{ eventStatusText(item.status) }}</small>
                  </div>
                  <span class="tracking-arrow">→</span>
                </article>
              </div>
            </div>
          </section>

          <section class="tag-section">
            <div class="block-head purple-head"><div><span class="head-bar purple"></span><h2>热门标签</h2><small>按站内关联热度聚合</small></div><button @click="router.push('/news')">按标签浏览 →</button></div>
            <div class="tag-cloud">
              <button v-for="tag in overview.hotTags" :key="tag.id" :style="tagStyle(tag.count)" @click="router.push({ path: '/news', query: { tagId: tag.id } })">
                #{{ tag.tagName }} <em>{{ tag.count }}</em>
              </button>
            </div>
          </section>
        </div>

        <aside class="side-column">
          <section class="dark-rank">
            <div class="rank-head"><div><span class="flame">热</span><h2>热度排行</h2></div><small>阅读量 Top10</small></div>
            <div class="rank-list">
              <button v-for="(item, index) in overview.hotNews" :key="item.id" class="rank-item" @click="goNews(item.id)">
                <span class="rank-no" :class="`n${index + 1}`">{{ index + 1 }}</span>
                <img class="rank-thumb" :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                <div class="rank-info">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.categoryName || '-' }} · {{ formatCompact(item.viewCount) }} 阅读</span>
                </div>
              </button>
              <el-empty v-if="!loading && overview.hotNews.length === 0" description="暂无排行" :image-size="50" />
            </div>
          </section>

          <section class="notice-panel">
            <div class="side-title"><span class="notice-icon">告</span><h2>系统公告栏</h2><small>更多 {{ overview.announcements.length }} 条</small></div>
            <div class="notice-list">
              <button v-for="item in overview.announcements" :key="item.id" @click="activeAnnouncement = item">
                <span class="notice-type">{{ announcementTypeText(item.announcementType) }}</span>
                <div><strong>{{ item.title }}</strong><small>{{ formatTime(item.publishTime) }}</small></div>
              </button>
            </div>
          </section>

          <section class="comment-panel">
            <div class="side-title"><span class="comment-icon">评</span><h2>最新评论</h2><small>已审核通过</small></div>
            <div class="comment-list">
              <div v-for="comment in overview.latestComments" :key="comment.id" class="comment-item clickable" @click="openCommentDetail(comment)">
                <div class="comment-avatar">{{ (comment.userName || '读').slice(0, 1) }}</div>
                <div>
                  <div class="comment-top"><strong>{{ comment.userName || '读者' }}</strong><span>{{ formatTime(comment.createTime) }}</span></div>
                  <p>{{ comment.content }}</p>
                  <button @click.stop="goNews(comment.newsId)">《{{ shortTitle(comment.newsTitle) }}》</button>
                </div>
              </div>
              <el-empty v-if="!loading && overview.latestComments.length === 0" description="暂无评论" :image-size="50" />
            </div>
          </section>

          <section class="quick-ai-card">
            <AiBadge label="AI 新闻问答" />
            <h3>从站内新闻里找答案</h3>
            <p>支持事件脉络、热度排行与新闻检索；无相关新闻时明确说明并推荐相近内容。</p>
            <button @click="openAiAssistant">打开右下角 AI 助手</button>
          </section>
        </aside>
      </div>

      <el-dialog v-model="announcementVisible" :title="activeAnnouncement?.title" width="540px">
        <div class="announcement-dialog">
          <div class="dialog-meta">
            <el-tag size="small" effect="plain">{{ announcementTypeText(activeAnnouncement?.announcementType) }}</el-tag>
            <span>发布人：{{ activeAnnouncement?.publisherName || '系统管理员' }}</span>
            <span>{{ activeAnnouncement?.publisherDepartment || '系统管理部' }}</span>
            <span>{{ formatTime(activeAnnouncement?.publishTime) }}</span>
          </div>
          <div class="dialog-content"><p v-for="(paragraph, index) in announcementParagraphs(activeAnnouncement)" :key="index">{{ paragraph }}</p></div>
        </div>
      </el-dialog>

      <el-dialog v-model="commentDetailVisible" title="评论详情" width="600px">
        <div v-if="activeComment" class="comment-detail-dialog">
          <div class="comment-detail-meta"><span class="comment-detail-avatar">{{ (activeComment.userName || '读').slice(0, 1) }}</span><div><strong>{{ activeComment.userName || '读者' }}</strong><small>{{ formatTime(activeComment.createTime) }}</small></div></div>
          <p class="comment-detail-content">{{ activeComment.content }}</p>
          <div class="comment-detail-news"><span>所属新闻</span><button type="button" @click="openCommentNews">《{{ activeComment.newsTitle || '查看新闻' }}》 →</button></div>
        </div>
        <template #footer><el-button @click="commentDetailVisible=false">关闭</el-button><el-button type="primary" @click="openCommentNews">查看新闻详情</el-button></template>
      </el-dialog>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import AiBadge from '@/components/AiBadge.vue'
import { getHomeOverview } from '@/api/home'
import { FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'
import { categoryTheme, formatCompact, formatDateTime } from '@/utils/categoryTheme'
import { eventStatusText } from '@/utils/eventStatus'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const activeIndex = ref(0)
const announcementVisible = ref(false)
const activeAnnouncement = ref(null)
const commentDetailVisible = ref(false)
const activeComment = ref(null)
let carouselTimer = null

const overview = reactive({
  publishedNewsTotal: null,
  trackingEventCount: null,
  sourceCount: null,
  recent7DaysCount: null,
  headline: null,
  heroSlides: [],
  latestChinaNews: [],
  categorySections: [],
  highFocusEvents: [],
  trackingEvents: [],
  hotTags: [],
  hotNews: [],
  latestComments: [],
  announcements: [],
  carouselBanners: [],
})

const todayText = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', weekday: 'short' }).format(new Date())

const sectionTitleMap = {
  politics: '时政要闻', diplomacy: '外交纵横', economy: '经济观察', technology: '科技创新',
  society: '社会民生', culture: '文化传承', sports: '体育在线', ecology: '生态文明', international: '国际观察',
}
const sectionIntroMap = {
  politics: '国家治理与法治建设', diplomacy: '大国外交与全球治理', economy: '开放合作与产业升级',
  technology: '航天、算力与人工智能', society: '乡村振兴与民生保障', culture: '文脉传承与文旅融合',
  sports: '竞技体育与全民健身', ecology: '绿色转型与生态修复', international: '全球安全与区域动态',
}
const focusMap = { normal: '普通关注', watch: '重点关注', high: '高度关注' }
const announcementTypes = { NOTICE: '通知', MAINTENANCE: '维护', ACTIVITY: '活动', POLICY: '制度' }

const baseBriefMap = computed(() => {
  const map = new Map()
  const candidates = [overview.headline, ...(overview.heroSlides || []), ...(overview.latestChinaNews || [])].filter(Boolean)
  candidates.forEach((item) => map.set(Number(item.id), item))
  return map
})

const carouselItems = computed(() => {
  if (overview.carouselBanners?.length) {
    return overview.carouselBanners.map((banner) => {
      const base = baseBriefMap.value.get(Number(banner.newsId)) || {}
      return {
        id: banner.newsId || base.id,
        title: base.title || banner.title,
        summary: banner.subtitle || base.summary,
        coverImage: base.coverImage || banner.imageUrl,
        sourceName: banner.sourceName || base.sourceName,
        publishTime: base.publishTime,
        categoryName: base.categoryName,
      }
    }).filter((item) => item.id)
  }
  return [overview.headline, ...(overview.heroSlides || [])].filter(Boolean)
})

const activeCarousel = computed(() => carouselItems.value[activeIndex.value] || carouselItems.value[0] || null)

const tagCountRange = computed(() => {
  const counts = overview.hotTags.map((item) => Number(item.count) || 0)
  return counts.length ? { min: Math.min(...counts), max: Math.max(...counts) } : { min: 0, max: 1 }
})

watch(carouselItems, (items) => {
  if (activeIndex.value >= items.length) activeIndex.value = 0
})

watch(activeAnnouncement, (item) => {
  if (item) announcementVisible.value = true
})

function sectionTitle(section) {
  return sectionTitleMap[section.categoryCode] || section.categoryName
}

function sectionIntro(code) {
  return sectionIntroMap[code] || '专题新闻精选'
}

function sectionStyle(code) {
  const theme = categoryTheme(code)
  return { '--cat': theme.primary, '--cat-soft': theme.soft, '--cat-accent': theme.accent }
}

function formatTime(value) {
  return formatDateTime(value)
}

function statValue(value) {
  return value == null ? '-' : value
}

function focusText(level) {
  return focusMap[level] || level || '事件'
}

function announcementTypeText(type) {
  return announcementTypes[type] || type || '公告'
}

function announcementParagraphs(item) {
  return String(item?.content || '').split(/\r?\n+/).map((line) => line.trim()).filter(Boolean)
}

function shortTitle(value) {
  const text = String(value || '')
  return text.length > 18 ? `${text.slice(0, 18)}…` : text
}

function tagStyle(count) {
  const value = Number(count) || 0
  const { min, max } = tagCountRange.value
  const ratio = max === min ? 0.5 : (value - min) / (max - min)
  return {
    fontSize: `${12 + Math.round(ratio * 6)}px`,
    background: ratio > 0.66 ? 'linear-gradient(135deg,#6d28d9,#4f46e5)' : ratio > 0.33 ? '#ede9fe' : '#f5f3ff',
    color: ratio > 0.66 ? '#fff' : '#5b21b6',
  }
}

function goNews(id) {
  if (id) router.push(`/news/${id}`)
}

function goEvent(id) {
  if (id) router.push(`/events/${id}`)
}

function openCommentDetail(comment) {
  activeComment.value = comment
  commentDetailVisible.value = true
}

function openCommentNews() {
  if (!activeComment.value?.newsId) return
  commentDetailVisible.value = false
  goNews(activeComment.value.newsId)
}

function selectCarousel(index) {
  activeIndex.value = index
}

function step(delta) {
  const total = carouselItems.value.length
  if (!total) return
  activeIndex.value = (activeIndex.value + delta + total) % total
}

function startCarousel() {
  stopCarousel()
  carouselTimer = window.setInterval(() => step(1), 5000)
}

function stopCarousel() {
  if (carouselTimer) window.clearInterval(carouselTimer)
  carouselTimer = null
}

function openAiAssistant() {
  const button = document.querySelector('.ai-chat-root .floating-btn')
  if (button) button.click()
}

async function fetchOverview() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getHomeOverview()
    const data = res.result || {}
    Object.assign(overview, {
      publishedNewsTotal: data.publishedNewsTotal,
      trackingEventCount: data.trackingEventCount,
      sourceCount: data.sourceCount,
      recent7DaysCount: data.recent7DaysCount,
      headline: data.headline || null,
      heroSlides: data.heroSlides || [],
      latestChinaNews: data.latestChinaNews || [],
      categorySections: data.categorySections || [],
      highFocusEvents: data.highFocusEvents || [],
      trackingEvents: data.trackingEvents || [],
      hotTags: data.hotTags || [],
      hotNews: data.hotNews || [],
      latestComments: data.latestComments || [],
      announcements: data.announcements || [],
      carouselBanners: data.carouselBanners || [],
    })
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await fetchOverview()
  startCarousel()
})
onBeforeUnmount(stopCarousel)
</script>

<style scoped>
.home-page { min-height: 500px; }
.error-alert { margin-bottom: 14px; }

.ticker-bar {
  height: 38px; margin-bottom: 12px; padding: 0 12px;
  display: flex; align-items: center; gap: 12px;
  background: #fff; border: 1px solid #dbe4ef; border-left: 4px solid #d62828; border-radius: 6px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, .04);
}
.ticker-label { flex-shrink: 0; color: #b91c1c; font-size: 12px; font-weight: 800; letter-spacing: .5px; }
.ticker-track { flex: 1; min-width: 0; display: flex; gap: 20px; overflow-x: auto; scrollbar-width: none; }
.ticker-track::-webkit-scrollbar { display: none; }
.ticker-track button { flex-shrink: 0; border: none; background: transparent; color: #475569; font-size: 12px; cursor: pointer; white-space: nowrap; }
.ticker-track button:hover { color: #1d4ed8; }
.ticker-track i { display: inline-block; width: 5px; height: 5px; margin-right: 6px; border-radius: 50%; background: #d62828; vertical-align: 2px; }
.ticker-date { flex-shrink: 0; color: #94a3b8; font-size: 11px; }

.hero-layout { display: grid; grid-template-columns: minmax(0, 1fr) 390px; gap: 14px; margin-bottom: 16px; }
.hero-stage { min-width: 0; overflow: hidden; border-radius: 12px; background: #0f2742; box-shadow: 0 8px 24px rgba(8, 33, 64, .16); }
.hero-image-wrap { position: relative; height: 390px; overflow: hidden; cursor: pointer; }
.hero-image-wrap img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .6s ease; }
.hero-image-wrap:hover img { transform: scale(1.025); }
.hero-shade { position: absolute; inset: 0; background: linear-gradient(180deg, rgba(5,20,40,.06) 35%, rgba(5,20,40,.7) 100%); }
.hero-kicker { position: absolute; left: 18px; bottom: 17px; padding: 5px 10px; border-radius: 4px; color: #fff; background: #c81e1e; font-size: 12px; font-weight: 700; }
.hero-arrow { position: absolute; top: 50%; transform: translateY(-50%); width: 36px; height: 50px; border: none; background: rgba(2,17,34,.46); color: #fff; font-size: 30px; cursor: pointer; opacity: 0; transition: .2s; }
.hero-image-wrap:hover .hero-arrow { opacity: 1; }
.hero-arrow:hover { background: rgba(214,40,40,.86); }
.hero-arrow.prev { left: 0; border-radius: 0 6px 6px 0; }
.hero-arrow.next { right: 0; border-radius: 6px 0 0 6px; }
.hero-counter { position: absolute; right: 15px; bottom: 15px; padding: 4px 9px; border-radius: 999px; background: rgba(0,0,0,.48); color: #fff; font-size: 11px; letter-spacing: .5px; }
.hero-caption { padding: 16px 18px 15px; display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; color: #fff; }
.caption-main { min-width: 0; }
.caption-main h1 { margin: 0 0 7px; font-size: 23px; line-height: 1.35; cursor: pointer; letter-spacing: .1px; }
.caption-main h1:hover { color: #fde68a; }
.caption-main p { margin: 0; color: rgba(255,255,255,.7); font-size: 12px; line-height: 1.65; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.caption-meta { flex-shrink: 0; padding-top: 4px; display: flex; flex-direction: column; align-items: flex-end; gap: 5px; color: rgba(255,255,255,.64); font-size: 11px; white-space: nowrap; }

.headline-panel { display: flex; flex-direction: column; overflow: hidden; border-radius: 12px; background: #fff; border: 1px solid #dbe4ef; box-shadow: 0 6px 18px rgba(15,23,42,.07); }
.headline-head { padding: 13px 15px; display: flex; align-items: center; justify-content: space-between; background: linear-gradient(90deg,#fff5f5,#fff); border-bottom: 2px solid #c81e1e; }
.headline-head > div { display: flex; align-items: center; gap: 7px; color: #9f1239; font-size: 16px; font-weight: 800; }
.live-dot { width: 7px; height: 7px; border-radius: 50%; background: #dc2626; box-shadow: 0 0 0 3px rgba(220,38,38,.13); }
.headline-head small { color: #94a3b8; font-size: 10px; }
.headline-list { flex: 1; min-height: 0; overflow-y: auto; }
.headline-item { width: 100%; min-height: 47px; padding: 8px 14px; border: none; border-bottom: 1px solid #eef2f7; background: #fff; display: flex; align-items: center; gap: 10px; text-align: left; cursor: pointer; transition: .18s; }
.headline-item:hover { background: #fff7f7; }
.headline-item.active { background: #c81e1e; color: #fff; }
.headline-no { flex-shrink: 0; width: 25px; color: #94a3b8; font-size: 12px; font-weight: 800; font-variant-numeric: tabular-nums; }
.headline-item.active .headline-no { color: rgba(255,255,255,.75); }
.headline-title { font-size: 13px; line-height: 1.45; font-weight: 600; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.headline-item.active .headline-title { color: #fff; }
.headline-foot { padding: 10px 14px; display: flex; justify-content: center; gap: 7px; border-top: 1px solid #eef2f7; }
.slide-dot { width: 16px; height: 4px; border-radius: 999px; background: #dbe3ee; cursor: pointer; }
.slide-dot.active { width: 30px; background: #c81e1e; }

.content-shell { display: grid; grid-template-columns: minmax(0, 1fr) 355px; gap: 16px; align-items: start; }
.main-column, .side-column { min-width: 0; }
.main-column > section { margin-bottom: 16px; }

.block-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 11px; }
.block-head > div { display: flex; align-items: center; gap: 8px; }
.block-head h2, .zone-title h2, .side-title h2 { margin: 0; color: #172b45; font-size: 18px; font-weight: 800; }
.block-head small, .zone-title small, .side-title small { color: #94a3b8; font-size: 11px; }
.block-head button { border: none; background: transparent; color: #64748b; font-size: 12px; cursor: pointer; }
.block-head button:hover { color: #1d4ed8; }
.head-bar { width: 4px; height: 19px; border-radius: 3px; background: #d62828; }
.head-bar.blue { background: #1d4ed8; }
.head-bar.purple { background: #7c3aed; }
.red-head { border-bottom: 1px solid #f1d5d5; padding-bottom: 8px; }
.blue-head { border-bottom: 1px solid #d7e4f5; padding-bottom: 8px; }
.purple-head { border-bottom: 1px solid #e4d8fa; padding-bottom: 8px; }
.block-head.compact { margin-bottom: 8px; }

.important-section { padding: 14px 15px 8px; background: #fff; border: 1px solid #dbe4ef; border-top: 3px solid #c81e1e; border-radius: 10px; }
.important-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 13px 18px; }
.important-item { display: flex; gap: 11px; min-width: 0; cursor: pointer; }
.important-item.lead { grid-column: 1 / -1; padding-bottom: 13px; border-bottom: 1px dashed #e2e8f0; }
.important-img { position: relative; width: 112px; height: 76px; flex-shrink: 0; overflow: hidden; border-radius: 7px; background: #eef3f9; }
.important-item.lead .important-img { width: 43%; height: 190px; }
.important-img img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .25s; }
.important-item:hover .important-img img { transform: scale(1.04); }
.important-img span { position: absolute; left: 6px; top: 6px; padding: 2px 6px; border-radius: 4px; background: rgba(15,23,42,.72); color: #fff; font-size: 10px; }
.important-body { min-width: 0; flex: 1; }
.important-item.lead .important-body h3 { font-size: 21px; line-height: 1.45; }
.important-body h3 { margin: 0 0 6px; color: #1e293b; font-size: 14px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.important-item.lead .important-body h3 { -webkit-line-clamp: 3; }
.important-item:hover h3 { color: #b91c1c; }
.important-body p { margin: 0 0 7px; color: #64748b; font-size: 12px; line-height: 1.65; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.important-item.lead .important-body p { font-size: 13px; -webkit-line-clamp: 4; }
.mini-meta { display: flex; flex-wrap: wrap; gap: 10px; color: #94a3b8; font-size: 10px; }

.overview-band { padding: 13px 15px; border-radius: 10px; background: linear-gradient(135deg,#0c2c52,#123f70); color: #fff; box-shadow: 0 5px 18px rgba(12,44,82,.16); }
.overview-title { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; }
.overview-title span { font-size: 14px; font-weight: 800; }
.overview-title small { color: rgba(255,255,255,.55); font-size: 10px; }
.overview-grid { display: grid; grid-template-columns: repeat(4,1fr); gap: 10px; }
.overview-item { position: relative; padding: 10px 12px; border-radius: 8px; background: rgba(255,255,255,.08); overflow: hidden; }
.overview-item strong { display: block; font-size: 25px; line-height: 1.15; font-variant-numeric: tabular-nums; }
.overview-item span { display: block; margin-top: 4px; color: rgba(255,255,255,.65); font-size: 11px; }
.overview-item i { position: absolute; right: -8px; bottom: -14px; width: 48px; height: 48px; border-radius: 50%; opacity: .18; }
.overview-item.blue i { background: #60a5fa; } .overview-item.orange i { background: #fb923c; }
.overview-item.green i { background: #4ade80; } .overview-item.purple i { background: #c084fc; }

.category-zone { padding: 14px 15px 2px; background: #fff; border: 1px solid #dbe4ef; border-radius: 10px; }
.zone-title { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.zone-title small { margin-left: auto; }
.category-board { margin-bottom: 12px; padding: 11px 12px 12px; border-radius: 9px; background: linear-gradient(90deg,var(--cat-soft),#fff 68%); border-left: 4px solid var(--cat); }
.category-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 10px; }
.category-name { display: flex; align-items: center; gap: 9px; }
.category-symbol { width: 30px; height: 30px; border-radius: 8px; display: grid; place-items: center; background: var(--cat); color: #fff; font-size: 15px; font-weight: 800; }
.category-name h3 { margin: 0; color: var(--cat); font-size: 16px; line-height: 1.25; }
.category-name small { color: #7b8798; font-size: 10px; }
.category-head button { border: none; background: transparent; color: var(--cat); font-size: 12px; font-weight: 700; cursor: pointer; }
.category-news-grid { display: grid; grid-template-columns: repeat(4,minmax(0,1fr)); gap: 10px; }
.category-news-card { display: flex; gap: 8px; min-width: 0; cursor: pointer; }
.category-thumb { width: 78px; height: 61px; flex-shrink: 0; overflow: hidden; border-radius: 6px; background: #eef2f7; }
.category-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .25s; }
.category-news-card:hover img { transform: scale(1.06); }
.category-news-body { min-width: 0; flex: 1; }
.category-news-body h4 { margin: 0 0 4px; color: #253449; font-size: 12px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.category-news-card:hover h4 { color: var(--cat); }
.category-news-body p { display: none; }
.category-news-body span { color: #94a3b8; font-size: 10px; }

.events-row { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.event-panel { padding: 13px 14px; border-radius: 10px; border: 1px solid #dbe4ef; background: #fff; }
.event-panel.focus { background: linear-gradient(180deg,#fff7f7,#fff 70%); }
.event-panel.tracking { background: linear-gradient(180deg,#f4f8ff,#fff 70%); }
.focus-list { display: flex; flex-direction: column; gap: 10px; }
.focus-item { display: flex; gap: 10px; cursor: pointer; }
.focus-item img { width: 112px; height: 74px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.focus-item > div { min-width: 0; }
.event-level { display: inline-block; padding: 2px 5px; border-radius: 4px; color: #b91c1c; background: #fee2e2; font-size: 9px; font-weight: 700; }
.event-badges { display: flex; flex-wrap: wrap; gap: 4px; }
.event-state { display: inline-block; padding: 2px 5px; border-radius: 4px; font-size: 9px; font-weight: 700; background: #dcfce7; color: #166534; }
.event-state.state-phase_completed { background: #dbeafe; color: #1d4ed8; }
.event-state.state-ended { background: #e2e8f0; color: #475569; }
.event-state.state-paused { background: #ffedd5; color: #c2410c; }
.focus-item h3, .tracking-item h3 { margin: 4px 0; color: #1e293b; font-size: 13px; line-height: 1.4; }
.focus-item p, .tracking-item p { margin: 0 0 4px; color: #64748b; font-size: 11px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.focus-item small, .tracking-item small { color: #94a3b8; font-size: 10px; }
.tracking-list { display: flex; flex-direction: column; gap: 7px; }
.tracking-item { display: flex; align-items: center; gap: 10px; padding: 8px 9px; border-radius: 8px; background: #fff; border: 1px solid #e1eaf5; cursor: pointer; }
.tracking-item:hover { border-color: #93c5fd; box-shadow: 0 3px 10px rgba(29,78,216,.08); }
.tracking-no { flex-shrink: 0; width: 30px; height: 30px; border-radius: 8px; display: grid; place-items: center; color: #1d4ed8; background: #eff6ff; font-size: 12px; font-weight: 800; }
.tracking-item > div { min-width: 0; flex: 1; }
.tracking-arrow { color: #60a5fa; }

.tag-section { padding: 13px 14px; background: #fff; border: 1px solid #e5dcf8; border-radius: 10px; }
.tag-cloud { display: flex; flex-wrap: wrap; gap: 9px; align-items: center; }
.tag-cloud button { border: none; border-radius: 999px; padding: 6px 12px; cursor: pointer; transition: .2s; }
.tag-cloud button:hover { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(124,58,237,.18); }
.tag-cloud em { margin-left: 4px; opacity: .62; font-style: normal; font-size: 10px; }

.side-column > section { margin-bottom: 14px; border-radius: 10px; overflow: hidden; }
.dark-rank { padding: 14px; color: #fff; background: linear-gradient(160deg,#0d2746,#163e69); box-shadow: 0 6px 18px rgba(13,39,70,.18); }
.rank-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 9px; }
.rank-head > div { display: flex; align-items: center; gap: 7px; }
.rank-head h2 { margin: 0; font-size: 17px; }
.rank-head small { color: rgba(255,255,255,.5); font-size: 10px; }
.flame { width: 24px; height: 24px; border-radius: 7px; display: grid; place-items: center; background: #dc2626; color: #fff; font-size: 12px; font-weight: 800; }
.rank-list { display: flex; flex-direction: column; gap: 2px; }
.rank-item { width: 100%; padding: 8px 5px; border: none; border-bottom: 1px solid rgba(255,255,255,.08); background: transparent; display: flex; align-items: flex-start; gap: 9px; color: inherit; text-align: left; cursor: pointer; }
.rank-item:hover { background: rgba(255,255,255,.06); }
.rank-no { flex-shrink: 0; width: 20px; height: 20px; border-radius: 5px; display: grid; place-items: center; background: rgba(255,255,255,.12); color: #cbd5e1; font-size: 11px; font-weight: 800; }
.rank-thumb { width: 46px; height: 32px; flex-shrink: 0; border-radius: 5px; object-fit: cover; background: rgba(255,255,255,.08); }
.rank-no.n1 { background: #dc2626; color: #fff; } .rank-no.n2 { background: #f59e0b; color: #fff; } .rank-no.n3 { background: #eab308; color: #422006; }
.rank-info { min-width: 0; flex: 1; }
.rank-info strong { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; color: #f8fafc; font-size: 12px; font-weight: 600; line-height: 1.45; }
.rank-info span { display: block; margin-top: 3px; color: rgba(255,255,255,.46); font-size: 10px; }

.notice-panel { padding: 13px 14px; background: #fffaf0; border: 1px solid #fde3af; }
.side-title { display: flex; align-items: center; gap: 7px; margin-bottom: 9px; }
.side-title small { margin-left: auto; }
.notice-icon, .comment-icon { width: 24px; height: 24px; border-radius: 7px; display: grid; place-items: center; color: #fff; font-size: 11px; font-weight: 800; }
.notice-icon { background: #d97706; } .comment-icon { background: #0f766e; }
.notice-list { display: flex; flex-direction: column; gap: 7px; }
.notice-list button { width: 100%; padding: 7px 0; border: none; border-bottom: 1px dashed #f3d49a; background: transparent; display: flex; gap: 8px; text-align: left; cursor: pointer; }
.notice-type { flex-shrink: 0; height: 20px; padding: 0 5px; border-radius: 4px; display: inline-flex; align-items: center; background: #fef3c7; color: #92400e; font-size: 9px; font-weight: 700; }
.notice-list button > div { min-width: 0; }
.notice-list strong { display: block; color: #5b3a10; font-size: 12px; line-height: 1.45; }
.notice-list small { color: #b08954; font-size: 10px; }

.comment-panel { padding: 13px 14px; background: #f5fbfa; border: 1px solid #cce8e3; }
.comment-list { display: flex; flex-direction: column; gap: 10px; }
.comment-item { display: flex; gap: 8px; }
.comment-item.clickable { padding: 5px; margin: -5px; border-radius: 8px; cursor: pointer; transition: background .18s; }
.comment-item.clickable:hover { background: #e8f5f2; }
.comment-avatar { flex-shrink: 0; width: 27px; height: 27px; border-radius: 8px; display: grid; place-items: center; background: linear-gradient(135deg,#0f766e,#0891b2); color: #fff; font-size: 11px; font-weight: 800; }
.comment-item > div:last-child { min-width: 0; }
.comment-top { display: flex; align-items: center; gap: 7px; }
.comment-top strong { color: #1e3a3a; font-size: 11px; }
.comment-top span { color: #9ab3b0; font-size: 9px; }
.comment-item p { margin: 3px 0; color: #516b68; font-size: 11px; line-height: 1.55; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.comment-item button { border: none; background: transparent; color: #0f766e; font-size: 10px; padding: 0; cursor: pointer; }

.quick-ai-card { padding: 15px; background: linear-gradient(145deg,#172554,#4c1d95 76%,#831843); color: #fff; }
.quick-ai-card h3 { margin: 10px 0 6px; font-size: 16px; }
.quick-ai-card p { margin: 0 0 12px; color: rgba(255,255,255,.7); font-size: 11px; line-height: 1.65; }
.quick-ai-card button { width: 100%; padding: 8px; border: 1px solid rgba(255,255,255,.25); border-radius: 8px; background: rgba(255,255,255,.11); color: #fff; font-size: 12px; font-weight: 700; cursor: pointer; }
.quick-ai-card button:hover { background: rgba(255,255,255,.2); }

.announcement-dialog .dialog-meta { display: flex; align-items: center; gap: 9px; margin-bottom: 12px; color: #94a3b8; font-size: 12px; }
.announcement-dialog p { margin: 0; color: #334155; font-size: 14px; line-height: 1.9; white-space: pre-wrap; }
.announcement-dialog .dialog-content p { margin: 0 0 12px; text-indent: 2em; }
.comment-detail-dialog { padding: 2px 0; }
.comment-detail-meta { display: flex; align-items: center; gap: 9px; margin-bottom: 13px; }
.comment-detail-avatar { width: 38px; height: 38px; border-radius: 11px; display: grid; place-items: center; color: #fff; background: linear-gradient(135deg,#0f766e,#0891b2); font-weight: 800; }
.comment-detail-meta strong { display: block; color: #1e3a3a; font-size: 14px; }
.comment-detail-meta small { display: block; margin-top: 2px; color: #94a3b8; font-size: 11px; }
.comment-detail-content { margin: 0; padding: 14px; border-radius: 9px; background: #f5fbfa; border: 1px solid #cce8e3; color: #334155; font-size: 15px; line-height: 1.85; white-space: pre-wrap; }
.comment-detail-news { margin-top: 13px; padding: 10px 12px; border-radius: 8px; background: #f8fafc; }
.comment-detail-news span { display: block; color: #94a3b8; font-size: 10px; }
.comment-detail-news button { margin-top: 3px; padding: 0; border: 0; background: transparent; color: #334155; font-size: 13px; line-height: 1.6; text-align: left; cursor: pointer; }
.comment-detail-news button:hover { color: #475569; text-decoration: underline; }

@media (max-width: 1320px) {
  .hero-layout { grid-template-columns: minmax(0,1fr) 350px; }
  .content-shell { grid-template-columns: minmax(0,1fr) 330px; }
  .category-news-grid { grid-template-columns: repeat(2,minmax(0,1fr)); }
  .important-grid { grid-template-columns: 1fr; }
  .important-item.lead { grid-column: auto; }
}

@media (max-width: 1040px) {
  .hero-layout, .content-shell { grid-template-columns: 1fr; }
  .headline-panel { max-height: 360px; }
  .side-column { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
  .side-column > section { margin-bottom: 0; }
}

@media (max-width: 760px) {
  .hero-image-wrap { height: 250px; }
  .hero-caption { flex-direction: column; gap: 8px; }
  .caption-main h1 { font-size: 19px; }
  .caption-meta { flex-direction: row; }
  .important-item.lead { flex-direction: column; }
  .important-item.lead .important-img { width: 100%; height: 190px; }
  .overview-grid { grid-template-columns: repeat(2,1fr); }
  .events-row { grid-template-columns: 1fr; }
  .category-news-grid { grid-template-columns: 1fr; }
  .side-column { display: block; }
  .side-column > section { margin-bottom: 14px; }
  .ticker-date { display: none; }
  .content-shell { display: block; }
}
</style>
