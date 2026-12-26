<template>
  <FrontLayout>
    <div v-loading="loading" class="detail-page">
      <el-result v-if="errorMessage && !loading" icon="error" title="新闻加载失败" :sub-title="errorMessage">
        <template #extra><el-button type="primary" @click="router.push('/news')">返回新闻列表</el-button><el-button @click="fetchDetail">重新加载</el-button></template>
      </el-result>
      <el-empty v-else-if="notFound && !loading" description="新闻不存在或尚未发布"><el-button type="primary" @click="router.push('/news')">返回新闻列表</el-button></el-empty>

      <template v-else-if="news">
        <div class="breadcrumb">
          <button @click="router.push('/')">首页</button><span>/</span>
          <button @click="router.push('/news')">新闻资讯</button><span>/</span>
          <button v-if="news.categoryId" @click="router.push(`/category/${news.categoryId}`)">{{ news.categoryName }}</button>
          <span>/</span><em>正文</em>
        </div>

        <div class="article-shell">
          <main class="article-main">
            <article class="article-card">
              <header class="article-head" :style="themeStyle">
                <div class="article-labels">
                  <span class="category-label">{{ news.categoryName || '新闻' }}</span>
                  <span v-if="news.region" class="region-label">{{ news.region }}</span>
                  <el-tag v-if="news.status !== 'published'" type="warning" size="small" effect="plain">{{ statusText(news.status) }}</el-tag>
                </div>
                <h1>{{ news.title }}</h1>
                <div class="article-meta">
                  <span>来源：{{ news.sourceName || '-' }}</span>
                  <span>{{ formatTime(news.publishTime) }}</span>
                  <span>{{ formatCompact(news.viewCount) }} 阅读</span>
                  <span>{{ news.commentCount || 0 }} 评论</span>
                  <span v-if="news.imageCredit">{{ news.imageCredit }}</span>
                </div>
              </header>

              <figure class="article-figure">
                <button type="button" class="article-image-button" aria-label="放大查看新闻封面图" @click="openImageLightbox('cover')">
                  <img :src="versionedImage(news.coverImage || FALLBACK_IMAGE)" :alt="news.imageCaption || news.title" @error="imageFallback" />
                  <span class="image-zoom-hint">点击放大</span>
                </button>
                <figcaption>{{ news.imageCaption || '新闻配图' }}<span>{{ news.imageCredit || '图片来源' }}</span></figcaption>
              </figure>

              <div class="interaction-bar">
                <button class="like-btn" :class="{ active: likeState.liked }" @click="toggleNewsLike">
                  <svg viewBox="0 0 24 24"><path d="M2 20h4V9H2v11zm20-9.5c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32a1.5 1.5 0 0 0-.44-1.06L13.17 1.5 6.59 8.09A1.99 1.99 0 0 0 6 9.5v9c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z" fill="currentColor"/></svg>
                  {{ likeState.liked ? '已点赞' : '点赞' }} <b>{{ likeState.count }}</b>
                </button>
                <button @click="scrollToComments">写评论 <b>{{ news.commentCount || 0 }}</b></button>
                <button @click="copyLink">复制链接</button>
                <button @click="nativeShare">分享</button>
                <button @click="openReport('NEWS', news.id, news.title)">举报</button>
                <button v-if="userStore.isLoggedIn" :class="{ active: newsFollow.followed }" @click="toggleNewsFollow">{{ newsFollow.followed ? '已关注' : '关注新闻' }}</button>
                <button v-else @click="goLogin">登录后关注</button>
              </div>

              <div class="article-content">
                <div class="summary-box">
                  <span class="summary-mark">摘要</span>
                  <p>{{ news.summary || '暂无摘要' }}</p>
                </div>

                <section class="key-points">
                  <h3><span style="background:var(--theme)"></span>要点摘录</h3>
                  <ul v-if="keyPointsList.length"><li v-for="(point, idx) in keyPointsList" :key="idx"><b>{{ String(idx + 1).padStart(2, '0') }}</b><span>{{ point }}</span></li></ul>
                  <p v-else>暂无要点摘录</p>
                </section>

                <section class="content-body">
                  <h3><span style="background:var(--theme)"></span>详细介绍</h3>
                  <template v-if="contentParagraphs.length">
                    <template v-for="(paragraph, idx) in contentParagraphs" :key="idx">
                      <p>{{ paragraph }}</p>
                      <figure v-if="idx === Math.min(1, contentParagraphs.length - 1)" class="content-figure">
                        <button type="button" class="content-image-button" aria-label="放大查看新闻正文配图" @click="openImageLightbox('content')">
                          <img :src="versionedImage(news.contentImage || FALLBACK_IMAGE)" :alt="news.contentImageCaption || news.title" @error="imageFallback" />
                          <span class="image-zoom-hint">点击放大</span>
                        </button>
                        <figcaption>{{ news.contentImageCaption || '正文配图' }}<span>{{ news.contentImageCredit || '图片来源' }}</span></figcaption>
                      </figure>
                    </template>
                  </template>
                  <p v-else>暂无详细介绍</p>
                </section>

                <div v-if="news.tags?.length" class="article-tags">
                  <span>相关标签</span>
                  <button v-for="tag in news.tags" :key="tag.id" @click="router.push({ path:'/news', query:{ tagId:tag.id } })">#{{ tag.tagName }}</button>
                </div>

                <div class="article-foot">
                  <div v-if="news.eventId"><span>所属事件</span><button @click="router.push(`/events/${news.eventId}`)">{{ news.eventName || '查看事件' }} →</button></div>
                  <div v-if="news.sourceUrl"><span>原文链接</span><a :href="news.sourceUrl" target="_blank" rel="noopener noreferrer">{{ news.sourceUrl }}</a></div>
                </div>
              </div>
            </article>

            <section v-if="attachments.length" class="attachment-section">
              <div class="section-head"><div><span class="section-line" style="background:var(--theme)"></span><h2>新闻附件</h2></div><small>共 {{ attachments.length }} 个文件</small></div>
              <div class="attachment-grid">
                <a v-for="file in attachments" :key="file.id" :href="file.fileUrl" class="attachment-card">
                  <span class="file-icon">{{ file.fileName.split('.').pop()?.toUpperCase() || 'FILE' }}</span>
                  <div><strong>{{ file.fileName }}</strong><small>{{ formatFileSize(file.fileSize) }} · {{ formatTime(file.createTime) }}</small></div>
                  <em>下载 ↓</em>
                </a>
              </div>
            </section>

            <section id="comments" class="comment-section">
              <div class="section-head"><div><span class="section-line" style="background:var(--theme)"></span><h2>评论区</h2></div><small>{{ comments.length }} 条已审核评论</small></div>
              <div class="comment-editor">
                <div v-if="replyTarget" class="reply-tip">正在回复 <b>@{{ replyTarget.userName }}</b><button @click="replyTarget = null">取消</button></div>
                <textarea v-model="commentText" maxlength="1000" :placeholder="userStore.isLoggedIn ? (replyTarget ? `回复 @${replyTarget.userName}` : '围绕事实理性讨论，提交后进入审核...') : '登录后发表评论'" :disabled="!userStore.isLoggedIn"></textarea>
                <div class="editor-foot"><span>{{ commentText.length }}/1000 · 提交后进入审核</span><el-button v-if="userStore.isLoggedIn" type="primary" :loading="commentPosting" :disabled="!commentText.trim()" @click="submitComment">发表评论</el-button><el-button v-else type="primary" @click="goLogin">登录后评论</el-button></div>
              </div>

              <el-empty v-if="!comments.length" description="还没有已审核评论，来发表第一条观点" :image-size="70" />
              <div v-else class="comment-list">
                <article v-for="comment in comments" :key="comment.id" class="comment-item" :class="{ highlighted: highlightCommentId === comment.id }" :data-comment-id="comment.id">
                  <div class="avatar">{{ (comment.userName || '读').slice(0, 1) }}</div>
                  <div class="comment-main">
                    <div class="comment-head"><div><strong>{{ comment.userName }}</strong><span v-if="comment.auditStatus && comment.auditStatus !== 'approved'" class="comment-audit-state">{{ comment.auditStatus === 'pending' ? '待审核预览' : '已驳回预览' }}</span><span>{{ formatTime(comment.createTime) }}</span></div><button v-if="canDelete(comment)" @click="removeComment(comment.id)">删除</button></div>
                    <p>{{ comment.content }}</p>
                    <div class="comment-actions">
                      <button :class="{ active: comment.liked }" @click="toggleCommentLike(comment)">赞 {{ comment.likeCount || 0 }}</button>
                      <button @click="setReply(comment)">回复 {{ comment.replyCount || 0 }}</button>
                      <button @click="openReport('COMMENT', comment.id, `评论：${comment.content.slice(0, 20)}`)">举报</button>
                    </div>
                    <div v-if="comment.children?.length" class="reply-list">
                      <div v-for="reply in comment.children" :key="reply.id" class="reply-item" :class="{ highlighted: highlightCommentId === reply.id }" :data-comment-id="reply.id">
                        <div class="avatar small">{{ (reply.userName || '用').slice(0, 1) }}</div>
                        <div class="reply-main">
                          <div class="comment-head"><div><strong>{{ reply.userName }}</strong><span v-if="reply.replyToUserName"> 回复 @{{ reply.replyToUserName }}</span><span v-if="reply.auditStatus && reply.auditStatus !== 'approved'" class="comment-audit-state">审核预览</span><span>{{ formatTime(reply.createTime) }}</span></div><button v-if="canDelete(reply)" @click="removeComment(reply.id)">删除</button></div>
                          <p>{{ reply.content }}</p>
                          <div class="comment-actions"><button :class="{ active: reply.liked }" @click="toggleCommentLike(reply)">赞 {{ reply.likeCount || 0 }}</button><button @click="setReply(reply)">回复</button></div>
                        </div>
                      </div>
                    </div>
                  </div>
                </article>
              </div>
            </section>

            <section v-if="news.relatedNews?.length" class="related-section">
              <div class="section-head"><div><span class="section-line" style="background:var(--theme)"></span><h2>相关推荐</h2></div><small>基于分类与事件关联</small></div>
              <div class="related-grid">
                <article v-for="item in news.relatedNews" :key="item.id" class="related-card" @click="router.push(`/news/${item.id}`)">
                  <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
                  <div><span>{{ item.categoryName || '新闻' }}</span><h3>{{ item.title }}</h3><p>{{ item.summary || '暂无摘要' }}</p><small>{{ item.sourceName || '-' }} · {{ formatTime(item.publishTime) }}</small></div>
                </article>
              </div>
            </section>
          </main>

          <aside class="article-side">
            <section class="side-card dark">
              <span class="side-eyebrow">阅读数据</span>
              <div class="big-number">{{ formatCompact(news.viewCount) }}</div>
              <p>累计阅读量</p>
              <div class="side-stats"><div><b>{{ likeState.count }}</b><span>点赞</span></div><div><b>{{ news.commentCount || 0 }}</b><span>评论</span></div><div><b>{{ attachments.length }}</b><span>附件</span></div></div>
            </section>

            <section class="side-card">
              <h3>分享与传播</h3>
              <div class="share-grid"><button @click="copyLink">复制链接</button><button @click="nativeShare">系统分享</button></div>
              <button class="report-link" @click="openReport('NEWS', news.id, news.title)">发现内容问题？提交举报</button>
            </section>

            <section v-if="attachments.length" class="side-card">
              <h3>资料下载</h3>
              <a v-for="file in attachments" :key="file.id" :href="file.fileUrl" class="side-file">📎 {{ file.fileName }}</a>
            </section>

            <section v-if="news.eventId" class="side-event" @click="router.push(`/events/${news.eventId}`)">
              <span>关联事件</span><h3>{{ news.eventName }}</h3><p>查看事件时间线、关联主体与研判报告 →</p>
            </section>
          </aside>
        </div>

        <el-dialog v-model="reportVisible" title="提交举报" width="480px">
          <el-form label-width="82px">
            <el-form-item label="举报对象"><el-input :model-value="reportForm.targetTitle" disabled /></el-form-item>
            <el-form-item label="问题类型"><el-select v-model="reportForm.reasonType" style="width:100%"><el-option label="内容不实" value="FALSE" /><el-option label="侵权抄袭" value="COPY" /><el-option label="不当内容" value="ABUSE" /><el-option label="其他" value="OTHER" /></el-select></el-form-item>
            <el-form-item label="情况说明"><el-input v-model="reportForm.description" type="textarea" :rows="4" maxlength="1000" placeholder="请说明需要核查的具体问题" /></el-form-item>
          </el-form>
          <template #footer><el-button @click="reportVisible=false">取消</el-button><el-button type="danger" :loading="reportSubmitting" @click="submitReportForm">提交举报</el-button></template>
        </el-dialog>

        <ImageLightbox
          :visible="lightboxVisible"
          :images="newsImages"
          :initial-index="lightboxIndex"
          @update:visible="lightboxVisible = $event"
        />
      </template>
    </div>
  </FrontLayout>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FrontLayout from '@/components/FrontLayout.vue'
import ImageLightbox from '@/components/ImageLightbox.vue'
import { getNewsDetail } from '@/api/news'
import { addFollow, checkFollow, removeFollow } from '@/api/follow'
import { createComment, deleteComment, getComments, getLikeState, submitReport, toggleLike } from '@/api/v14'
import { useUserStore } from '@/stores/user'
import { FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'
import { categoryTheme, formatCompact, formatDateTime } from '@/utils/categoryTheme'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const notFound = ref(false)
const errorMessage = ref('')
const news = ref(null)
const attachments = ref([])
const comments = ref([])
const commentText = ref('')
const commentPosting = ref(false)
const replyTarget = ref(null)
const highlightCommentId = ref(Number(route.query.commentId) || null)
const likeState = reactive({ liked: false, count: 0 })
const newsFollow = reactive({ followed: false, id: null })
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const lightboxVisible = ref(false)
const lightboxIndex = ref(0)
const reportForm = reactive({ targetType: '', targetId: null, targetTitle: '', reasonType: 'FALSE', description: '' })
let detailRequestId = 0

const categoryCodeByName = { 时政:'politics', 外交:'diplomacy', 国际:'international', 经济:'economy', 科技:'technology', 社会:'society', 文化:'culture', 体育:'sports', 生态:'ecology' }
const themeStyle = computed(() => { const t = categoryTheme(categoryCodeByName[news.value?.categoryName] || 'news'); return { '--theme': t.primary, '--theme-soft': t.soft, '--theme-accent': t.accent } })
const keyPointsList = computed(() => String(news.value?.keyPoints || '').split(/\r?\n+/).map((s) => s.replace(/^[-*•\d.、)\s]+/, '').trim()).filter(Boolean))
const contentParagraphs = computed(() => String(news.value?.content || '').split(/\r?\n+/).map((s) => s.trim()).filter(Boolean))
const newsImages = computed(() => {
  const current = news.value
  if (!current) return []
  const items = []
  if (current.coverImage) items.push({ key: 'cover', src: versionedImage(current.coverImage), alt: current.imageCaption || current.title, caption: current.imageCaption || '新闻封面', credit: current.imageCredit || '图片来源' })
  if (current.contentImage) items.push({ key: 'content', src: versionedImage(current.contentImage), alt: current.contentImageCaption || current.title, caption: current.contentImageCaption || '正文配图', credit: current.contentImageCredit || '图片来源' })
  return items
})

function statusText(status) { return { draft:'草稿', pending:'待审核', published:'已发布', rejected:'已驳回', offline:'已下线' }[status] || status }
function formatTime(value) { return formatDateTime(value) }
function formatFileSize(size) { const n = Number(size) || 0; return n > 1024 * 1024 ? `${(n / 1048576).toFixed(1)} MB` : `${Math.max(1, Math.round(n / 1024))} KB` }
function openImageLightbox(key) { const index = newsImages.value.findIndex((item) => item.key === key); if (index < 0) return; lightboxIndex.value = index; lightboxVisible.value = true }
function goLogin() { router.push({ path:'/login', query:{ redirect:route.fullPath } }) }
function canDelete(comment) { return userStore.isLoggedIn && (Number(comment.userId) === Number(userStore.userInfo?.id) || ['ADMIN','REVIEWER'].includes(userStore.roleCode)) }

async function fetchDetail() {
  const requestId = ++detailRequestId
  const newsId = route.params.id
  loading.value = true; notFound.value = false; errorMessage.value = ''
  lightboxVisible.value = false
  news.value = null
  attachments.value = []
  comments.value = []
  replyTarget.value = null
  try {
    const res = await getNewsDetail(newsId)
    if (requestId !== detailRequestId || String(route.params.id) !== String(newsId)) return
    news.value = res.result || null
    if (!news.value) { notFound.value = true; return }
    attachments.value = news.value.attachments || []
    await Promise.all([
      fetchComments(newsId, requestId),
      fetchLike(newsId, requestId),
      checkNewsFollow(newsId, requestId),
    ])
  } catch (e) {
    if (requestId !== detailRequestId || String(route.params.id) !== String(newsId)) return
    if (e.response?.status === 404) notFound.value = true
    else errorMessage.value = e.response?.data?.message || e.message || '网络异常'
  } finally {
    if (requestId === detailRequestId) loading.value = false
  }
}

function isCurrentDetail(newsId, requestId) {
  return requestId === detailRequestId && String(route.params.id) === String(newsId)
}

async function fetchComments(newsId = route.params.id, requestId = detailRequestId) {
  let nextComments = []
  try { const res = await getComments(newsId); nextComments = res.result || [] } catch (e) { nextComments = [] }
  if (!isCurrentDetail(newsId, requestId)) return
  comments.value = nextComments
  if (highlightCommentId.value) {
    await nextTick()
    const target = document.querySelector(`[data-comment-id="${highlightCommentId.value}"]`)
    if (target) target.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

async function fetchLike(newsId = route.params.id, requestId = detailRequestId) {
  try { const res = await getLikeState('NEWS', newsId); if (isCurrentDetail(newsId, requestId)) Object.assign(likeState, res.result || { liked:false, count:0 }) }
  catch (e) { if (isCurrentDetail(newsId, requestId)) Object.assign(likeState, { liked:false, count: news.value?.likeCount || 0 }) }
}

async function checkNewsFollow(newsId = route.params.id, requestId = detailRequestId) {
  if (!userStore.isLoggedIn) return
  try {
    const res = await checkFollow('NEWS', newsId)
    if (!isCurrentDetail(newsId, requestId)) return
    newsFollow.followed = Boolean(res.result?.followed); newsFollow.id = res.result?.id || null
  } catch (e) {
    if (isCurrentDetail(newsId, requestId)) { newsFollow.followed = false; newsFollow.id = null }
  }
}

async function toggleNewsLike() {
  if (!userStore.isLoggedIn) { goLogin(); return }
  try { const res = await toggleLike({ targetType:'NEWS', targetId:Number(route.params.id) }); Object.assign(likeState, res.result || {}); ElMessage.success(likeState.liked ? '已点赞' : '已取消点赞') }
  catch (e) { ElMessage.error(e.response?.data?.message || '点赞失败') }
}

async function toggleCommentLike(comment) {
  if (!userStore.isLoggedIn) { goLogin(); return }
  try {
    const res = await toggleLike({ targetType:'COMMENT', targetId:comment.id })
    comment.liked = Boolean(res.result?.liked)
    comment.likeCount = Number(res.result?.count || 0)
  } catch (e) { ElMessage.error(e.response?.data?.message || '操作失败') }
}

async function toggleNewsFollow() {
  try {
    if (newsFollow.followed && newsFollow.id) { await removeFollow(newsFollow.id); newsFollow.followed = false; newsFollow.id = null; ElMessage.success('已取消关注') }
    else { await addFollow('NEWS', news.value.id, false); await checkNewsFollow(); ElMessage.success('已关注新闻') }
  } catch (e) { ElMessage.error(e.response?.data?.message || '关注失败') }
}

function setReply(comment) { replyTarget.value = comment }
function scrollToComments() { document.querySelector('#comments')?.scrollIntoView({ behavior:'smooth' }) }

async function submitComment() {
  const content = commentText.value.trim()
  if (!content) return
  commentPosting.value = true
  try {
    await createComment(route.params.id, { content, parentId: replyTarget.value?.id || null, replyToUserId: replyTarget.value?.userId || null })
    commentText.value = ''; replyTarget.value = null
    ElMessage.success('评论已提交，审核通过后公开展示')
    await fetchComments()
  } catch (e) { ElMessage.error(e.response?.data?.message || '评论提交失败') }
  finally { commentPosting.value = false }
}

async function removeComment(id) {
  try { await deleteComment(id); ElMessage.success('评论已删除'); await fetchComments() }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}

async function copyLink() {
  try { await navigator.clipboard.writeText(window.location.href); ElMessage.success('链接已复制') }
  catch (e) { ElMessage.warning('复制失败，请手动复制地址栏链接') }
}

async function nativeShare() {
  if (navigator.share) {
    try { await navigator.share({ title:news.value.title, text:news.value.summary || '', url:window.location.href }); return } catch (e) { if (e.name === 'AbortError') return }
  }
  copyLink()
}

function openReport(type, id, title) {
  if (!userStore.isLoggedIn) { goLogin(); return }
  Object.assign(reportForm, { targetType:type, targetId:id, targetTitle:title, reasonType:'FALSE', description:'' })
  reportVisible.value = true
}

async function submitReportForm() {
  reportSubmitting.value = true
  try {
    await submitReport({ targetType:reportForm.targetType, targetId:reportForm.targetId, reasonType:reportForm.reasonType, description:reportForm.description.trim() })
    reportVisible.value = false; ElMessage.success('举报已提交，处理结果会通知你')
  } catch (e) { ElMessage.error(e.response?.data?.message || '举报提交失败') }
  finally { reportSubmitting.value = false }
}

watch(() => route.params.id, fetchDetail, { immediate: true })
</script>

<style scoped>
.detail-page { min-height: 500px; --theme:#1f5fa8; --theme-soft:#eef4fb; --theme-accent:#3b82f6; }
.breadcrumb { margin-bottom: 11px; display: flex; align-items: center; flex-wrap: wrap; gap: 6px; color: #94a3b8; font-size: 11px; }
.breadcrumb button { border: none; background: transparent; color: #475569; font-size: 11px; cursor: pointer; padding: 0; }
.breadcrumb button:hover { color: var(--theme); }
.breadcrumb em { color: #64748b; font-style: normal; }
.article-shell { display: grid; grid-template-columns: minmax(0,1fr) 310px; gap: 16px; align-items: start; }
.article-main { min-width: 0; }
.article-main > section, .article-card { margin-bottom: 15px; }
.article-card { overflow: hidden; background: #fff; border: 1px solid #dbe4ef; border-radius: 12px; }
.article-head { padding: 25px 29px 21px; background: linear-gradient(135deg,var(--theme-soft),#fff 72%); border-top: 4px solid var(--theme); }
.article-labels { display: flex; align-items: center; gap: 8px; }
.category-label { padding: 4px 9px; border-radius: 4px; background: var(--theme); color: #fff; font-size: 11px; font-weight: 700; }
.region-label { padding: 3px 8px; border-radius: 4px; border: 1px solid color-mix(in srgb,var(--theme) 28%,#dbe4ef); color: var(--theme); font-size: 11px; }
.article-head h1 { margin: 15px 0 14px; color: #12233c; font-size: clamp(27px, 3vw, 38px); line-height: 1.34; letter-spacing: -.4px; }
.article-meta { display: flex; flex-wrap: wrap; gap: 7px 16px; color: #7b8798; font-size: 11px; }
.article-figure { margin: 0; padding: 0 29px; }
.article-image-button, .content-image-button { position: relative; width: 100%; padding: 0; display: block; overflow: hidden; border: 0; border-radius: 8px; background: #eef2f7; cursor: zoom-in; }
.article-image-button:focus-visible, .content-image-button:focus-visible { outline: 3px solid rgba(37, 99, 235, .45); outline-offset: 3px; }
.article-figure img, .content-figure img { transition: transform .28s ease; }
.article-image-button:hover img, .content-image-button:hover img { transform: scale(1.018); }
.image-zoom-hint { position: absolute; right: 11px; bottom: 11px; padding: 5px 9px; border: 1px solid rgba(255, 255, 255, .34); border-radius: 999px; color: #fff; background: rgba(15, 23, 42, .66); backdrop-filter: blur(5px); font-size: 11px; line-height: 1; opacity: .9; transition: opacity .18s, background .18s; }
.article-image-button:hover .image-zoom-hint, .content-image-button:hover .image-zoom-hint { background: rgba(15, 23, 42, .86); opacity: 1; }
.article-figure img { width: 100%; max-height: 540px; object-fit: cover; display: block; border-radius: 8px; background: #eef2f7; }
.article-figure figcaption, .content-figure figcaption { padding: 8px 2px 0; display: flex; justify-content: space-between; gap: 12px; color: #7b8798; font-size: 11px; }
.article-figure figcaption span, .content-figure figcaption span { color: #a0aaba; }
.interaction-bar { margin: 17px 29px 0; padding: 10px 0; display: flex; flex-wrap: wrap; gap: 8px; border-top: 1px solid #e8edf4; border-bottom: 1px solid #e8edf4; }
.interaction-bar button { display: inline-flex; align-items: center; gap: 5px; padding: 6px 10px; border: 1px solid #dbe4ef; border-radius: 7px; background: #fff; color: #64748b; font-size: 11px; cursor: pointer; }
.interaction-bar button:hover, .interaction-bar button.active { color: var(--theme); border-color: color-mix(in srgb,var(--theme) 42%,#dbe4ef); background: var(--theme-soft); }
.like-btn svg { width: 15px; height: 15px; }
.like-btn.active { color: #c81e1e !important; background: #fff0f0 !important; border-color: #fca5a5 !important; }
.interaction-bar b { font-weight: 800; }
.article-content { padding: 22px 29px 27px; }
.summary-box { position: relative; padding: 17px 18px 16px 72px; border-radius: 8px; background: var(--theme-soft); border-left: 4px solid var(--theme); }
.summary-mark { position: absolute; left: 17px; top: 17px; color: var(--theme); font-size: 13px; font-weight: 900; letter-spacing: 1px; }
.summary-box p { margin: 0; color: #334155; font-size: 15px; line-height: 1.85; font-weight: 500; }
.key-points, .content-body { margin-top: 24px; }
.key-points h3, .content-body h3 { display: flex; align-items: center; gap: 8px; margin: 0 0 13px; color: #172b45; font-size: 19px; }
.key-points h3 span, .content-body h3 span { width: 4px; height: 19px; border-radius: 3px; }
.key-points ul { margin: 0; padding: 0; list-style: none; display: grid; gap: 9px; }
.key-points li { display: flex; gap: 11px; padding: 11px 13px; border-radius: 8px; background: #f8fafc; border: 1px solid #e4ebf3; }
.key-points li b { flex-shrink: 0; color: var(--theme); font-size: 12px; font-variant-numeric: tabular-nums; }
.key-points li span { color: #42526b; font-size: 13px; line-height: 1.65; }
.content-body > p { margin: 0 0 15px; color: #334155; font-size: 16px; line-height: 2; text-indent: 2em; }
.content-figure { margin: 22px 0; }
.content-figure img { width: 100%; border-radius: 8px; display: block; max-height: 470px; object-fit: cover; }
.article-tags { margin-top: 24px; padding-top: 17px; border-top: 1px dashed #dbe4ef; display: flex; flex-wrap: wrap; align-items: center; gap: 7px; }
.article-tags > span { color: #64748b; font-size: 11px; font-weight: 700; }
.article-tags button { border: none; border-radius: 999px; padding: 5px 9px; background: var(--theme-soft); color: var(--theme); font-size: 11px; cursor: pointer; }
.article-foot { margin-top: 20px; padding: 13px; border-radius: 8px; background: #f8fafc; display: grid; gap: 8px; }
.article-foot > div { display: flex; gap: 10px; font-size: 11px; }
.article-foot span { width: 60px; flex-shrink: 0; color: #94a3b8; }
.article-foot button { border: none; background: transparent; color: var(--theme); cursor: pointer; padding: 0; }
.article-foot a { color: var(--theme); text-decoration: none; word-break: break-all; }

.attachment-section, .comment-section, .related-section { padding: 16px 18px; background: #fff; border: 1px solid #dbe4ef; border-radius: 11px; }
.section-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.section-head > div { display: flex; align-items: center; gap: 8px; }
.section-head h2 { margin: 0; color: #172b45; font-size: 18px; }
.section-head small { color: #94a3b8; font-size: 10px; }
.section-line { width: 4px; height: 18px; border-radius: 3px; }
.attachment-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 9px; }
.attachment-card { display: flex; align-items: center; gap: 10px; padding: 10px; border: 1px solid #dbe4ef; border-radius: 8px; text-decoration: none; color: inherit; }
.attachment-card:hover { border-color: var(--theme-accent); background: var(--theme-soft); }
.file-icon { width: 38px; height: 38px; border-radius: 8px; display: grid; place-items: center; background: #e2e8f0; color: #475569; font-size: 9px; font-weight: 800; }
.attachment-card > div { min-width: 0; flex: 1; }
.attachment-file strong { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #334155; font-size: 12px; }
.attachment-card small { color: #94a3b8; font-size: 10px; }
.attachment-card em { color: var(--theme); font-size: 11px; font-style: normal; font-weight: 700; }

.comment-editor { margin-bottom: 17px; padding: 11px; border: 1px solid #dbe4ef; border-radius: 9px; background: #f8fafc; }
.reply-tip { margin-bottom: 7px; padding: 5px 8px; border-radius: 6px; background: #eef2ff; color: #4338ca; font-size: 11px; }
.reply-tip button { margin-left: 7px; border: none; background: transparent; color: #dc2626; cursor: pointer; font-size: 10px; }
.comment-editor textarea { width: 100%; min-height: 82px; padding: 9px; box-sizing: border-box; border: 1px solid #cbd5e1; border-radius: 7px; resize: vertical; outline: none; font: inherit; font-size: 13px; line-height: 1.6; }
.comment-editor textarea:focus { border-color: var(--theme-accent); background: #fff; }
.editor-foot { margin-top: 7px; display: flex; align-items: center; justify-content: space-between; color: #94a3b8; font-size: 10px; }
.comment-list { display: flex; flex-direction: column; }
.comment-item { display: flex; gap: 10px; padding: 13px 0; border-top: 1px solid #edf1f6; }
.comment-item.highlighted, .reply-item.highlighted { margin: 0 -8px; padding: 10px 8px; border-radius: 8px; background: #fff7ed; box-shadow: inset 3px 0 0 #f97316; }
.avatar { flex-shrink: 0; width: 32px; height: 32px; border-radius: 9px; display: grid; place-items: center; background: linear-gradient(135deg,var(--theme),#0f172a); color: #fff; font-size: 12px; font-weight: 800; }
.avatar.small { width: 25px; height: 25px; border-radius: 7px; font-size: 10px; }
.comment-main, .reply-main { min-width: 0; flex: 1; }
.comment-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.comment-head > div { display: flex; align-items: center; gap: 7px; }
.comment-head strong { color: #334155; font-size: 12px; }
.comment-head span { color: #94a3b8; font-size: 10px; }
.comment-head .comment-audit-state { padding: 2px 6px; border-radius: 5px; background: #fff7ed; color: #c2410c; font-weight: 700; }
.comment-head button { border: none; background: transparent; color: #dc2626; font-size: 10px; cursor: pointer; }
.comment-main > p, .reply-main > p { margin: 5px 0 6px; color: #42526b; font-size: 13px; line-height: 1.7; }
.comment-actions { display: flex; gap: 11px; }
.comment-actions button { border: none; background: transparent; color: #94a3b8; font-size: 10px; cursor: pointer; padding: 0; }
.comment-actions button:hover, .comment-actions button.active { color: var(--theme); }
.reply-list { margin-top: 10px; padding: 9px 10px; border-radius: 8px; background: #f8fafc; display: flex; flex-direction: column; gap: 10px; }
.reply-item { display: flex; gap: 8px; }

.related-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 10px; }
.related-card { display: flex; gap: 9px; cursor: pointer; }
.related-card img { width: 105px; height: 72px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.related-card > div { min-width: 0; }
.related-card span { color: var(--theme); font-size: 9px; font-weight: 700; }
.related-card h3 { margin: 3px 0; color: #334155; font-size: 12px; line-height: 1.45; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.related-card p { display: none; }
.related-card small { color: #94a3b8; font-size: 9px; }

.article-side > section { margin-bottom: 13px; border-radius: 10px; overflow: hidden; }
.side-card { padding: 14px; background: #fff; border: 1px solid #dbe4ef; }
.side-card h3 { margin: 0 0 10px; color: #172b45; font-size: 14px; }
.side-card.dark { color: #fff; background: linear-gradient(155deg,var(--theme),#0b2139); }
.side-eyebrow { color: rgba(255,255,255,.6); font-size: 10px; letter-spacing: 1px; }
.big-number { margin-top: 3px; font-size: 35px; font-weight: 900; line-height: 1.2; }
.side-card.dark p { margin: 0; color: rgba(255,255,255,.56); font-size: 10px; }
.side-stats { margin-top: 13px; padding-top: 11px; display: grid; grid-template-columns: repeat(3,1fr); border-top: 1px solid rgba(255,255,255,.13); }
.side-stats div { text-align: center; } .side-stats b { display: block; font-size: 18px; } .side-stats span { color: rgba(255,255,255,.58); font-size: 9px; }
.share-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.share-grid button { padding: 8px; border: 1px solid #dbe4ef; border-radius: 7px; background: #f8fafc; color: #475569; font-size: 11px; cursor: pointer; }
.share-grid button:hover { border-color: var(--theme-accent); color: var(--theme); }
.report-link { width: 100%; margin-top: 9px; padding: 6px; border: none; background: transparent; color: #b45309; font-size: 10px; cursor: pointer; }
.side-file { display: block; padding: 7px 0; border-top: 1px dashed #e2e8f0; color: #475569; text-decoration: none; font-size: 11px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.side-file:hover { color: var(--theme); }
.side-event { padding: 15px; color: #fff; background: linear-gradient(150deg,#1e293b,#334155); cursor: pointer; }
.side-event span { color: #93c5fd; font-size: 10px; font-weight: 700; }
.side-event h3 { margin: 6px 0; font-size: 15px; line-height: 1.45; }
.side-event p { margin: 0; color: rgba(255,255,255,.62); font-size: 10px; line-height: 1.55; }

@media (max-width: 1080px) { .article-shell { grid-template-columns: 1fr; } .article-side { display: grid; grid-template-columns: repeat(2,1fr); gap: 13px; } .article-side > section { margin-bottom: 0; } }
@media (max-width: 760px) {
  .article-head { padding: 19px 17px; } .article-head h1 { font-size: 25px; }
  .article-figure { padding: 0 17px; } .article-content { padding: 18px 17px 22px; }
  .interaction-bar { margin: 14px 17px 0; }
  .summary-box { padding: 52px 14px 14px; } .summary-mark { left: 14px; top: 14px; }
  .attachment-grid, .related-grid { grid-template-columns: 1fr; }
  .article-side { display: block; } .article-side > section { margin-bottom: 13px; }
}
</style>
