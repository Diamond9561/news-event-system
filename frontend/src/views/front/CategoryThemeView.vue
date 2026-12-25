<template>
  <FrontLayout>
    <div v-loading="loading" class="category-page" :style="themeVars">
      <el-result v-if="errorMessage && !loading" icon="error" title="分类加载失败" :sub-title="errorMessage">
        <template #extra><el-button type="primary" @click="fetchTheme">重新加载</el-button><el-button @click="router.push('/') ">返回首页</el-button></template>
      </el-result>

      <template v-else-if="theme">
        <PageBackButton class="detail-back-button" fallback="/" />
        <section class="theme-hero">
          <div class="hero-copy">
            <span class="theme-code">{{ theme.category.categoryCode.toUpperCase() }} CHANNEL</span>
            <h1>{{ theme.category.categoryName }}专题</h1>
            <p>{{ theme.themeIntro }}</p>
            <div class="hero-stats">
              <div><strong>{{ theme.newsTotal ?? 0 }}</strong><span>已发布新闻</span></div>
              <div><strong>{{ theme.highFocusEvents?.length || 0 }}</strong><span>关联事件</span></div>
              <div><strong>{{ theme.relatedTags?.length || 0 }}</strong><span>主题标签</span></div>
            </div>
          </div>
          <div class="hero-pattern">
            <span>{{ theme.category.categoryName.slice(0, 1) }}</span>
            <i></i><i></i><i></i>
          </div>
        </section>

        <div class="theme-shell">
          <main class="theme-main">
            <section v-if="theme.headline" class="lead-story" @click="goNews(theme.headline.id)">
              <div class="lead-image">
                <img :src="theme.headline.coverImage || FALLBACK_IMAGE" :alt="theme.headline.title" @error="imageFallback" />
                <span>{{ theme.category.categoryName }}头条</span>
              </div>
              <div class="lead-body">
                <h2>{{ theme.headline.title }}</h2>
                <p>{{ theme.headline.summary || '点击查看完整报道' }}</p>
                <div class="story-meta"><span>{{ theme.headline.sourceName || '-' }}</span><span>{{ formatTime(theme.headline.publishTime) }}</span><span>{{ formatCompact(theme.headline.viewCount) }} 阅读</span></div>
                <button>进入专题报道 →</button>
              </div>
            </section>

            <section v-if="theme.slides?.length" class="slide-ribbon">
              <div class="ribbon-head"><span class="head-mark"></span><h2>最新聚焦</h2><small>按发布时间更新</small></div>
              <div class="slide-grid">
                <article v-for="item in theme.slides" :key="item.id" class="slide-card" @click="goNews(item.id)">
                  <div class="slide-img"><img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" /></div>
                  <div><h3>{{ item.title }}</h3><p>{{ item.summary || '暂无摘要' }}</p><span>{{ formatTime(item.publishTime) }}</span></div>
                </article>
              </div>
            </section>

            <section class="news-listing">
              <div class="listing-head"><div><span class="head-mark"></span><h2>深度报道</h2></div><small>共 {{ theme.newsTotal || 0 }} 条已发布新闻</small></div>
              <el-empty v-if="!theme.importantNews?.length" description="暂无更多报道" :image-size="70" />
              <div class="listing-grid">
                <article v-for="(item, index) in theme.importantNews" :key="item.id" class="listing-card" @click="goNews(item.id)">
                  <span class="listing-no">{{ String(index + 1).padStart(2, '0') }}</span>
                  <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.title" @error="imageFallback" />
                  <div><h3>{{ item.title }}</h3><p>{{ item.summary || '暂无摘要' }}</p><div class="story-meta"><span>{{ item.sourceName || '-' }}</span><span>{{ formatTime(item.publishTime) }}</span></div></div>
                </article>
              </div>
            </section>

            <section v-if="theme.highFocusEvents?.length" class="event-zone">
              <div class="listing-head"><div><span class="head-mark"></span><h2>{{ theme.eventSectionTitle || '关联事件' }}</h2></div><button @click="router.push('/events')">全部事件 →</button></div>
              <div class="event-grid">
                <article v-for="item in theme.highFocusEvents" :key="item.id" class="event-card" @click="router.push(`/events/${item.id}`)">
                  <img :src="item.coverImage || FALLBACK_IMAGE" :alt="item.eventName" @error="imageFallback" />
                  <div class="event-overlay"><span>{{ focusText(item.focusLevel) }}</span><h3>{{ item.eventName }}</h3><p>{{ item.latestProgress || '暂无最新进展' }}</p></div>
                </article>
              </div>
            </section>
          </main>

          <aside class="theme-side">
            <section class="data-panel">
              <div class="panel-title">频道概览</div>
              <div class="donut" :style="{ '--p': channelPercent + '%' }"><div><strong>{{ theme.newsTotal || 0 }}</strong><span>篇报道</span></div></div>
              <div class="data-row"><span>事件关联</span><b>{{ theme.highFocusEvents?.length || 0 }}</b></div>
              <div class="data-row"><span>主题标签</span><b>{{ theme.relatedTags?.length || 0 }}</b></div>
              <div class="data-row"><span>覆盖信源</span><b>{{ uniqueSources }}</b></div>
            </section>

            <section class="tag-panel">
              <div class="panel-title light">主题标签</div>
              <div class="tag-cloud">
                <button v-for="tag in theme.relatedTags" :key="tag.id" :style="tagStyle(tag.count)" @click="router.push({ path:'/news', query:{ tagId:tag.id } })">#{{ tag.tagName }} <em>{{ tag.count }}</em></button>
              </div>
            </section>

            <section class="timeline-panel">
              <div class="panel-title">最新时间线</div>
              <div class="time-list">
                <button v-for="item in timelineNews" :key="item.id" @click="goNews(item.id)">
                  <i></i><div><strong>{{ item.title }}</strong><span>{{ formatTime(item.publishTime) }} · {{ item.sourceName || '-' }}</span></div>
                </button>
              </div>
            </section>

            <section v-if="theme.slides?.[0]" class="visual-panel" :style="{ backgroundImage: `linear-gradient(180deg,rgba(10,20,35,.08),rgba(10,20,35,.9)),url(${theme.slides[0].coverImage})` }" @click="goNews(theme.slides[0].id)">
              <span>编辑推荐</span><h3>{{ theme.slides[0].title }}</h3><p>阅读全文 →</p>
            </section>
          </aside>
        </div>
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import FrontLayout from '@/components/FrontLayout.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import { getCategoryTheme } from '@/api/category'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'
import { categoryTheme, formatCompact, formatDateTime } from '@/utils/categoryTheme'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const theme = ref(null)

const palette = computed(() => categoryTheme(theme.value?.category?.categoryCode || 'news'))
const themeVars = computed(() => ({ '--theme': palette.value.primary, '--theme-soft': palette.value.soft, '--theme-accent': palette.value.accent }))
const channelPercent = computed(() => Math.min(100, Math.max(12, Number(theme.value?.newsTotal || 0) * 4)))
const uniqueSources = computed(() => new Set([theme.value?.headline, ...(theme.value?.slides || []), ...(theme.value?.importantNews || [])].filter(Boolean).map((item) => item.sourceName).filter(Boolean)).size)
const timelineNews = computed(() => [theme.value?.headline, ...(theme.value?.slides || []), ...(theme.value?.importantNews || [])].filter(Boolean).slice(0, 6))
const maxTagCount = computed(() => Math.max(1, ...(theme.value?.relatedTags || []).map((item) => Number(item.count) || 0)))

function formatTime(value) { return formatDateTime(value) }
function focusText(level) { return { high: '高度关注', watch: '重点关注', normal: '普通关注' }[level] || '关联事件' }
function goNews(id) { if (id) router.push(`/news/${id}`) }
function tagStyle(count) {
  const ratio = (Number(count) || 0) / maxTagCount.value
  return { fontSize: `${11 + Math.round(ratio * 5)}px`, background: ratio > .66 ? 'var(--theme)' : ratio > .33 ? 'var(--theme-soft)' : '#fff', color: ratio > .66 ? '#fff' : 'var(--theme)' }
}

async function fetchTheme() {
  loading.value = true; errorMessage.value = ''
  try {
    const res = await getCategoryTheme(route.params.id)
    theme.value = res.result || null
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally { loading.value = false }
}

watch(() => route.params.id, fetchTheme)
onMounted(fetchTheme)
</script>

<style scoped>
.category-page { min-height: 500px; --theme:#1f5fa8; --theme-soft:#eef4fb; --theme-accent:#3b82f6; }
.theme-hero { position: relative; margin-bottom: 15px; padding: 25px 28px; border-radius: 13px; display: flex; justify-content: space-between; gap: 20px; overflow: hidden; color: #fff; background: linear-gradient(115deg,var(--theme) 0%,color-mix(in srgb,var(--theme) 72%,#091c34) 100%); box-shadow: 0 9px 24px color-mix(in srgb,var(--theme) 28%,transparent); }
.theme-code { color: rgba(255,255,255,.62); font-size: 10px; font-weight: 800; letter-spacing: 2px; }
.hero-copy h1 { margin: 5px 0 7px; font-size: 31px; }
.hero-copy p { margin: 0; color: rgba(255,255,255,.78); font-size: 13px; }
.hero-stats { display: flex; gap: 10px; margin-top: 18px; }
.hero-stats div { min-width: 100px; padding: 9px 12px; border-radius: 8px; background: rgba(255,255,255,.12); }
.hero-stats strong { display: block; font-size: 22px; line-height: 1.1; }
.hero-stats span { color: rgba(255,255,255,.7); font-size: 10px; }
.hero-pattern { position: relative; width: 170px; flex-shrink: 0; display: grid; place-items: center; }
.hero-pattern span { position: relative; z-index: 2; font-size: 78px; font-weight: 900; opacity: .82; }
.hero-pattern i { position: absolute; right: 5px; bottom: -30px; width: 120px; height: 120px; border: 18px solid rgba(255,255,255,.07); border-radius: 50%; }
.hero-pattern i:nth-child(3) { right: 45px; bottom: 25px; width: 65px; height: 65px; border-width: 10px; }
.hero-pattern i:nth-child(4) { right: -35px; bottom: 95px; width: 50px; height: 50px; border-width: 8px; }

.theme-shell { display: grid; grid-template-columns: minmax(0,1fr) 335px; gap: 15px; align-items: start; }
.theme-main { min-width: 0; }
.theme-main > section { margin-bottom: 15px; }
.lead-story { display: grid; grid-template-columns: 48% 1fr; overflow: hidden; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; border-top: 4px solid var(--theme); cursor: pointer; }
.lead-image { position: relative; min-height: 280px; overflow: hidden; }
.lead-image img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .35s; }
.lead-story:hover .lead-image img { transform: scale(1.04); }
.lead-image span { position: absolute; left: 12px; top: 12px; padding: 4px 9px; border-radius: 4px; background: var(--theme); color: #fff; font-size: 11px; font-weight: 700; }
.lead-body { padding: 24px 25px; display: flex; flex-direction: column; justify-content: center; }
.lead-body h2 { margin: 0 0 11px; color: #172b45; font-size: 25px; line-height: 1.42; }
.lead-story:hover h2 { color: var(--theme); }
.lead-body p { margin: 0 0 15px; color: #64748b; font-size: 13px; line-height: 1.75; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.story-meta { display: flex; flex-wrap: wrap; gap: 7px 14px; color: #94a3b8; font-size: 10px; }
.lead-body button { align-self: flex-start; margin-top: 18px; padding: 8px 14px; border: none; border-radius: 7px; background: var(--theme); color: #fff; font-size: 12px; font-weight: 700; cursor: pointer; }

.slide-ribbon, .news-listing, .event-zone { padding: 14px 15px; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; }
.ribbon-head, .listing-head { display: flex; align-items: center; gap: 8px; margin-bottom: 11px; }
.ribbon-head h2, .listing-head h2 { margin: 0; color: #172b45; font-size: 17px; }
.ribbon-head small, .listing-head small { margin-left: auto; color: #94a3b8; font-size: 10px; }
.listing-head button { margin-left: auto; border: none; background: transparent; color: var(--theme); font-size: 12px; cursor: pointer; }
.head-mark { width: 4px; height: 18px; border-radius: 3px; background: var(--theme); }
.slide-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 11px; }
.slide-card { min-width: 0; cursor: pointer; }
.slide-img { height: 125px; overflow: hidden; border-radius: 7px; background: #eef2f7; }
.slide-img img { width: 100%; height: 100%; object-fit: cover; display: block; transition: .25s; }
.slide-card:hover .slide-img img { transform: scale(1.05); }
.slide-card h3 { margin: 8px 0 4px; color: #253449; font-size: 13px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.slide-card:hover h3 { color: var(--theme); }
.slide-card p { display: none; }
.slide-card span { color: #94a3b8; font-size: 10px; }

.listing-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 12px; }
.listing-card { display: flex; gap: 10px; padding: 9px; border: 1px solid #e4ebf3; border-radius: 8px; cursor: pointer; transition: .2s; }
.listing-card:hover { border-color: var(--theme-accent); box-shadow: 0 4px 12px color-mix(in srgb,var(--theme) 12%,transparent); }
.listing-no { align-self: flex-start; color: var(--theme); font-size: 12px; font-weight: 900; }
.listing-card img { width: 108px; height: 76px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.listing-card > div { min-width: 0; }
.listing-card h3 { margin: 0 0 5px; color: #253449; font-size: 13px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.listing-card p { margin: 0 0 5px; color: #64748b; font-size: 11px; line-height: 1.5; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.event-grid { display: grid; grid-template-columns: repeat(auto-fit,minmax(230px,1fr)); gap: 11px; }
.event-card { position: relative; height: 180px; overflow: hidden; border-radius: 9px; cursor: pointer; }
.event-card img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .3s; }
.event-card:hover img { transform: scale(1.05); }
.event-overlay { position: absolute; inset: 0; padding: 13px; display: flex; flex-direction: column; justify-content: flex-end; color: #fff; background: linear-gradient(180deg,transparent 30%,rgba(8,22,40,.9)); }
.event-overlay span { align-self: flex-start; padding: 2px 6px; border-radius: 4px; background: var(--theme); font-size: 9px; font-weight: 700; }
.event-overlay h3 { margin: 5px 0 4px; font-size: 14px; line-height: 1.4; }
.event-overlay p { margin: 0; color: rgba(255,255,255,.72); font-size: 10px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.theme-side > section { margin-bottom: 13px; border-radius: 10px; overflow: hidden; }
.panel-title { margin-bottom: 10px; color: #fff; font-size: 13px; font-weight: 800; }
.data-panel { padding: 14px; color: #fff; background: linear-gradient(155deg,var(--theme),#0c223c); }
.donut { width: 122px; height: 122px; margin: 15px auto; border-radius: 50%; display: grid; place-items: center; background: conic-gradient(#fff var(--p),rgba(255,255,255,.16) 0); }
.donut > div { width: 88px; height: 88px; border-radius: 50%; display: grid; place-items: center; align-content: center; background: #102a45; }
.donut strong { font-size: 25px; line-height: 1.1; }
.donut span { color: rgba(255,255,255,.64); font-size: 10px; }
.data-row { display: flex; justify-content: space-between; padding: 7px 0; border-top: 1px solid rgba(255,255,255,.12); font-size: 11px; }
.data-row span { color: rgba(255,255,255,.66); } .data-row b { color: #fff; }
.tag-panel { padding: 13px; background: #fff; border: 1px solid #dbe4ef; }
.tag-panel .panel-title, .timeline-panel .panel-title { color: #172b45; }
.tag-cloud { display: flex; flex-wrap: wrap; gap: 7px; }
.tag-cloud button { border: 1px solid color-mix(in srgb,var(--theme) 24%,#e2e8f0); padding: 5px 9px; border-radius: 999px; cursor: pointer; }
.tag-cloud em { margin-left: 3px; opacity: .62; font-style: normal; font-size: 9px; }
.timeline-panel { padding: 13px; background: #fff; border: 1px solid #dbe4ef; }
.time-list { display: flex; flex-direction: column; }
.time-list button { position: relative; display: flex; gap: 9px; padding: 7px 0 9px; border: none; background: transparent; text-align: left; cursor: pointer; }
.time-list button:not(:last-child)::after { content:''; position: absolute; left: 4px; top: 17px; bottom: -4px; width: 1px; background: #dbe4ef; }
.time-list i { position: relative; z-index: 1; flex-shrink: 0; width: 9px; height: 9px; margin-top: 4px; border: 2px solid var(--theme); border-radius: 50%; background: #fff; }
.time-list strong { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; color: #334155; font-size: 11px; line-height: 1.45; }
.time-list span { display: block; margin-top: 3px; color: #94a3b8; font-size: 9px; }
.visual-panel { min-height: 170px; padding: 15px; display: flex; flex-direction: column; justify-content: flex-end; background-size: cover; background-position: center; color: #fff; cursor: pointer; }
.visual-panel span { color: #fde68a; font-size: 10px; font-weight: 700; }
.visual-panel h3 { margin: 5px 0; font-size: 14px; line-height: 1.45; }
.visual-panel p { margin: 0; color: rgba(255,255,255,.7); font-size: 10px; }

@media (max-width: 1100px) { .theme-shell { grid-template-columns: 1fr; } .theme-side { display: grid; grid-template-columns: repeat(2,1fr); gap: 13px; } .theme-side > section { margin-bottom: 0; } }
@media (max-width: 760px) {
  .theme-hero { padding: 20px; } .hero-pattern { display: none; }
  .lead-story { grid-template-columns: 1fr; } .lead-image { min-height: 210px; }
  .slide-grid, .listing-grid { grid-template-columns: 1fr; } .slide-img { height: 175px; }
  .theme-side { display: block; } .theme-side > section { margin-bottom: 13px; }
}
</style>
