<template>
  <div class="admin-review">
    <div class="review-head">
      <div>
        <h2>审核工作台</h2>
        <p>核对稿件内容与原文链接，完成通过、驳回与下线处理。审核编辑不能修改新闻正文。</p>
      </div>
      <el-button :loading="statsLoading" @click="refreshAll">刷新</el-button>
    </div>

    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <div class="review-stats">
      <div class="stat-card">
        <span>待审核</span>
        <strong>{{ stats.pendingCount ?? 0 }}</strong>
      </div>
      <div class="stat-card">
        <span>已发布</span>
        <strong>{{ stats.publishedCount ?? 0 }}</strong>
      </div>
      <div class="stat-card success">
        <span>我的通过</span>
        <strong>{{ stats.myApproveCount ?? 0 }}</strong>
      </div>
      <div class="stat-card danger">
        <span>我的驳回</span>
        <strong>{{ stats.myRejectCount ?? 0 }}</strong>
      </div>
      <div class="stat-card warning">
        <span>我的下线</span>
        <strong>{{ stats.myOfflineCount ?? 0 }}</strong>
      </div>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="待审核" name="pending">
        <el-card shadow="never">
          <el-table v-loading="pendingLoading" :data="pendingList" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="标题" min-width="260"><template #default="{ row }"><button type="button" class="review-title-link" @click="openDetail(row)">{{ row.title }}</button></template></el-table-column>
            <el-table-column prop="categoryName" label="分类" width="90" />
            <el-table-column prop="sourceName" label="信源" width="110" />
            <el-table-column label="关联事件" width="170"><template #default="{ row }"><ExpandableText :text="row.eventName || '未关联事件'" :lines="1" :threshold="14" /></template></el-table-column>
            <el-table-column prop="region" label="地区" width="80" />
            <el-table-column label="操作" width="310" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="success" plain @click="handleApprove(row)">通过</el-button>
                <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
                <el-button size="small" @click="openDetail(row)">详情核对</el-button>
                <el-button size="small" @click="openRecords(row.id)">审核记录</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="已发布新闻" name="published">
        <el-card shadow="never">
          <el-table v-loading="publishedLoading" :data="publishedList" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="标题" min-width="260"><template #default="{ row }"><button type="button" class="review-title-link" @click="openDetail(row)">{{ row.title }}</button></template></el-table-column>
            <el-table-column prop="categoryName" label="分类" width="90" />
            <el-table-column prop="sourceName" label="信源" width="110" />
            <el-table-column label="关联事件" width="170"><template #default="{ row }"><ExpandableText :text="row.eventName || '未关联事件'" :lines="1" :threshold="14" /></template></el-table-column>
            <el-table-column label="发布时间" width="160">
              <template #default="{ row }">{{ formatTime(row.publishTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="250" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="warning" plain @click="handleOffline(row)">下线</el-button>
                <el-button size="small" @click="openDetail(row)">详情核对</el-button>
                <el-button size="small" @click="openRecords(row.id)">审核记录</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="我的审核记录" name="myRecords">
        <el-card shadow="never">
          <div class="records-filter">
            <el-radio-group v-model="myRecordFilter.action" size="small" @change="loadMyRecords(1)">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="approve">审核通过</el-radio-button>
              <el-radio-button value="reject">审核驳回</el-radio-button>
              <el-radio-button value="offline">下线</el-radio-button>
            </el-radio-group>
            <span class="records-total">共 {{ myRecordPage.total }} 条 · 与顶部“我的通过/驳回/下线”统计一致</span>
            <el-button size="small" @click="loadMyRecords(myRecordPage.pageNum)">刷新</el-button>
          </div>
          <div v-loading="myRecordsLoading" class="my-records-timeline">
            <ReviewTimeline :records="myRecords" show-news-title clickable-news @news-click="openRecordNews" />
          </div>
          <div class="records-pagination">
            <el-pagination v-model:current-page="myRecordPage.pageNum" :page-size="myRecordPage.pageSize" :total="myRecordPage.total" layout="total, prev, pager, next" background @current-change="loadMyRecords" />
          </div>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectVisible" title="驳回新闻" width="480px" destroy-on-close>
      <p class="reject-title">新闻：{{ currentRow?.title }}</p>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-position="top">
        <el-form-item label="驳回意见" prop="comment">
          <el-input
            v-model="rejectForm.comment"
            type="textarea"
            :rows="3"
            placeholder="请输入驳回原因（必填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejectLoading" @click="handleReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 稿件详情与原文对照核对 -->
    <el-drawer v-model="detailVisible" title="稿件详情与原文对照核对" size="92%" class="admin-drawer-below-topbar">
      <div v-if="detailRow" v-loading="detailLoading" class="detail-body">
        <section class="comparison-checklist">
          <div class="checklist-title"><strong>发布前核对清单</strong><span>请逐项确认后再通过或驳回</span></div>
          <div v-for="check in comparisonChecks" :key="check.key" class="check-item" :class="{ passed: check.passed, warning: !check.passed }">
            <span class="check-mark">{{ check.passed ? '✓' : '!' }}</span>
            <div><strong>{{ check.label }}</strong><small>{{ check.detail }}</small></div>
          </div>
        </section>

        <div class="compare-grid">
          <section class="compare-column manuscript-column">
            <div class="column-head"><span class="column-index">01</span><div><h3>稿件内容</h3><small>编辑提交的待审版本</small></div></div>
            <h2>{{ detailRow.title }}</h2>
            <div class="manuscript-meta"><el-tag size="small" effect="plain">{{ detailRow.categoryName || '-' }}</el-tag><span>{{ detailRow.sourceName || '-' }}</span><span>{{ formatTime(detailRow.publishTime || detailRow.submitTime) }}</span><span>{{ detailRow.region || '-' }}</span></div>
            <img v-if="detailRow.coverImage" class="detail-cover" :src="versionedImage(detailRow.coverImage || FALLBACK_IMAGE)" :alt="detailRow.title" @error="imageFallback" />
            <div v-if="detailRow.imageCaption" class="image-caption">{{ detailRow.imageCaption }} · {{ detailRow.imageCredit || '图片来源' }}</div>
            <div class="detail-block"><h4>摘要</h4><p>{{ detailRow.summary || '暂无摘要' }}</p></div>
            <div class="detail-block"><h4>要点摘录</h4><p class="pre-line">{{ detailRow.keyPoints || '暂无要点摘录' }}</p></div>
            <div class="detail-block"><h4>正文内容</h4><p v-for="(item, idx) in detailParagraphs" :key="idx">{{ item }}</p><p v-if="!detailParagraphs.length">暂无详细介绍</p></div>
          </section>

          <section class="compare-column original-column">
            <div class="column-head"><span class="column-index">02</span><div><h3>原文信息</h3><small>用于与左侧稿件逐项比对</small></div></div>
            <dl class="original-facts">
              <div><dt>信源</dt><dd>{{ detailRow.sourceName || '-' }}</dd></div>
              <div><dt>原文标题</dt><dd>{{ detailRow.title }}</dd></div>
              <div><dt>发布时间</dt><dd>{{ formatTime(detailRow.publishTime) }}</dd></div>
              <div><dt>所属事件</dt><dd>{{ detailRow.eventName || '未关联事件' }}</dd></div>
            </dl>
            <div class="original-link-box"><span>原文链接</span><el-link v-if="detailRow.sourceUrl" :href="detailRow.sourceUrl" target="_blank" rel="noopener noreferrer" type="primary">{{ detailRow.sourceUrl }}</el-link><em v-else>未提供</em><small v-if="String(detailRow.sourceUrl || '').includes('#demo-')">当前为演示定位链接，发布前请核对权威来源</small></div>
            <div class="original-summary-box"><span>原文摘要/核对摘录</span><p>{{ detailRow.summary || '暂无摘要' }}</p></div>
            <div class="original-tip"><strong>核对提示</strong><p>重点核对标题表述、数字口径、发布时间、配图内容和来源链接。带“!”的项目需要人工确认后再处理。</p></div>

            <section class="review-history-section">
              <div class="column-head"><span class="column-index">03</span><div><h3>此前审核历史</h3><small>提交、驳回、修改重提与通过记录</small></div></div>
              <div v-loading="detailRecordsLoading"><ReviewTimeline :records="detailRecords" compact /></div>
            </section>

            <section class="ai-review-box">
          <div class="ai-review-head">
            <div><AiBadge label="AI 审核辅助" /><span>风险、一致性、敏感词与存疑点</span></div>
            <el-button type="primary" size="small" :loading="aiAssistLoading" @click="runAiReview">{{ aiAssist ? '重新分析' : 'AI 生成建议' }}</el-button>
          </div>
          <div v-if="aiAssistError" class="ai-review-error"><span>{{ aiAssistError }}</span><button @click="runAiReview">重试</button></div>
          <template v-if="aiAssist">
            <div class="ai-review-meta">
              <span class="ai-mode" :class="aiAssist.mode === 'MODEL' ? 'model' : 'local'">{{ aiAssist.mode === 'MODEL' ? 'AI 模型' : '本地模拟' }} · {{ aiAssist.model }}</span>
              <el-tag size="small" :type="riskTag(aiAssist.riskLevel)">风险等级：{{ riskText(aiAssist.riskLevel) }}</el-tag>
              <el-tag size="small" type="info" effect="plain">建议：{{ suggestionText(aiAssist.suggestion) }}</el-tag>
            </div>
            <div class="ai-info-grid">
              <div><label>敏感词</label><p>{{ aiAssist.sensitiveWords?.length ? aiAssist.sensitiveWords.join('、') : '未命中词库' }}</p></div>
              <div><label>一致性判断</label><p>{{ aiAssist.consistency }}</p></div>
            </div>
            <div class="ai-doubts"><label>存疑点</label><ul><li v-for="(item, index) in aiAssist.doubts" :key="index">{{ item }}</li></ul></div>
            <div class="ai-suggestion"><label>建议审核意见</label><p>{{ aiAssist.suggestedComment }}</p></div>
            <div class="ai-adopt-row"><el-button type="primary" plain size="small" @click="adoptAiOpinion">一键采纳审核意见</el-button><span>AI 生成，请人工核实；AI 只辅助审核编辑决策</span></div>
          </template>
          <p v-else-if="!aiAssistLoading" class="ai-empty-note">点击“AI 生成建议”，可查看风险等级、敏感词命中、内容一致性、存疑点及通过/驳回建议。</p>
            </section>
          </section>
        </div>

      </div>
      <template #footer>
        <div v-if="detailRow?.status === 'pending'" class="drawer-audit-footer">
          <el-input v-model="approveComment" placeholder="通过意见（选填，默认记录为“审核通过”）" maxlength="300" class="approve-comment-input" />
          <el-button type="danger" plain :loading="rejectLoading" @click="openReject(detailRow)">驳回并填写意见</el-button>
          <el-button type="success" :loading="approveLoading" @click="approveFromDrawer">通过并发布</el-button>
        </div>
        <div v-else-if="detailRow?.status === 'published'" class="drawer-audit-footer drawer-readonly-footer">
          <span>稿件当前已发布，如需撤回请填写下线原因并确认。</span>
          <el-button type="warning" plain @click="offlineFromDrawer">下线该稿件</el-button>
        </div>
        <div v-else-if="detailRow" class="drawer-readonly-note">当前状态：{{ statusText(detailRow.status) }}，此状态仅支持查看详情与历史记录。</div>
      </template>
    </el-drawer>

    <!-- 审核记录抽屉 -->
    <el-drawer v-model="recordsVisible" title="审核记录" size="420px" class="admin-drawer-below-topbar">
      <div v-loading="recordsLoading">
        <ReviewTimeline :records="records" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getNewsDetail } from '@/api/news'
import {
  getPendingList,
  getReviewStats,
  getMyReviewRecordsPage,
  approveNews,
  rejectNews,
  offlineNews,
  getReviewRecords,
} from '@/api/review'
import { getNewsPage } from '@/api/news'
import { aiReviewAssist } from '@/api/ai'
import AiBadge from '@/components/AiBadge.vue'
import ReviewTimeline from '@/components/ReviewTimeline.vue'
import ExpandableText from '@/components/ExpandableText.vue'
import { FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'

const route = useRoute()
const activeTab = ref('pending')

const statsLoading = ref(false)
const errorMessage = ref('')
const stats = reactive({
  pendingCount: 0,
  publishedCount: 0,
  myApproveCount: 0,
  myRejectCount: 0,
  myOfflineCount: 0,
  myTotalCount: 0,
})

const pendingLoading = ref(false)
const pendingList = ref([])

const publishedLoading = ref(false)
const publishedList = ref([])

const myRecordsLoading = ref(false)
const myRecords = ref([])
const myRecordFilter = reactive({ action: '' })
const myRecordPage = reactive({ pageNum: 1, pageSize: 10, total: 0 })

const detailVisible = ref(false)
const detailRow = ref(null)
const detailLoading = ref(false)
const detailRecords = ref([])
const detailRecordsLoading = ref(false)
const approveComment = ref('')
const approveLoading = ref(false)

const rejectVisible = ref(false)
const rejectLoading = ref(false)
const currentRow = ref(null)
const rejectFormRef = ref()
const rejectForm = reactive({ comment: '' })

const rejectRules = {
  comment: [{ required: true, message: '请填写驳回意见', trigger: 'blur' }],
}

const recordsVisible = ref(false)
const recordsLoading = ref(false)
const records = ref([])
const aiAssistLoading = ref(false)
const aiAssist = ref(null)
const aiAssistError = ref('')

const detailParagraphs = computed(() =>
  String(detailRow.value?.content || '')
    .split(/\r?\n\s*\r?\n/)
    .map((item) => item.trim())
    .filter(Boolean)
)

const comparisonChecks = computed(() => {
  const row = detailRow.value || {}
  const content = `${row.title || ''} ${row.summary || ''} ${row.content || ''} ${row.keyPoints || ''}`
  const titleTokens = String(row.title || '').replace(/[，。、“”：“”（）()：:\-—\d\s]/g, '').match(/[\u4e00-\u9fa5]{2,6}/g) || []
  const titlePassed = Boolean(row.title && row.summary && (titleTokens.length === 0 || titleTokens.some((token) => content.includes(token))))
  const numbers = String(row.title || '').match(/\d+(?:\.\d+)?%?/g) || []
  const dataPassed = numbers.length === 0 || numbers.every((value) => content.includes(value))
  const url = String(row.sourceUrl || '')
  const linkPassed = /^https?:\/\//i.test(url) && !url.includes('#demo-')
  const imagePassed = Boolean(row.coverImage && row.imageCaption)
  return [
    { key: 'title', label: '标题与摘要/正文主题一致', passed: titlePassed, detail: titlePassed ? '稿件标题核心词已出现在摘要或正文中' : '标题核心词与摘要/正文关联不足，请人工核对' },
    { key: 'data', label: '关键数字与数据口径可对上', passed: dataPassed, detail: numbers.length ? (dataPassed ? `标题数字 ${numbers.join('、')} 已在正文中找到` : `标题数字 ${numbers.join('、')} 未能在正文中完整核对`) : '标题未包含明确数字，仍需人工核对正文数据' },
    { key: 'link', label: '原文链接有效可核对', passed: linkPassed, detail: linkPassed ? '链接格式有效，可打开原文核对' : (url ? '当前为演示定位链接，发布前需核对权威来源' : '未填写原文链接') },
    { key: 'image', label: '配图与图注信息完整', passed: imagePassed, detail: imagePassed ? `已配置配图，图注：${String(row.imageCaption).slice(0, 32)}` : '缺少封面图或图注，请核对配图是否相符' },
  ]
})

const statusMap = {
  draft: '草稿',
  pending: '待审核',
  published: '已发布',
  rejected: '已驳回',
  offline: '已下线',
}

function statusText(status) {
  return statusMap[status] || status
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

function actionText(action) {
  const map = { approve: '审核通过', reject: '审核驳回', offline: '下线' }
  return map[action] || action
}

function actionTagType(action) {
  const map = { approve: 'success', reject: 'danger', offline: 'warning' }
  return map[action] || 'info'
}

async function fetchStats() {
  statsLoading.value = true
  try {
    const res = await getReviewStats()
    Object.assign(stats, res.result || {})
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    statsLoading.value = false
  }
}

async function fetchPending() {
  pendingLoading.value = true
  try {
    const res = await getPendingList()
    pendingList.value = res.result || []
  } catch (e) {
    pendingList.value = []
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    pendingLoading.value = false
  }
}

async function fetchPublished() {
  publishedLoading.value = true
  try {
    const res = await getNewsPage({ pageNum: 1, pageSize: 100, status: 'published' })
    publishedList.value = res.result?.records || []
  } catch (e) {
    publishedList.value = []
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    publishedLoading.value = false
  }
}

async function fetchMyRecords() {
  return loadMyRecords(1)
}

async function loadMyRecords(page = 1) {
  myRecordPage.pageNum = page
  myRecordsLoading.value = true
  try {
    const res = await getMyReviewRecordsPage({
      pageNum: myRecordPage.pageNum,
      pageSize: myRecordPage.pageSize,
      action: myRecordFilter.action || undefined,
    })
    myRecords.value = res.result?.records || []
    myRecordPage.total = Number(res.result?.total || 0)
  } catch (e) {
    myRecords.value = []
    myRecordPage.total = 0
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    myRecordsLoading.value = false
  }
}

function handleTabChange(name) {
  errorMessage.value = ''
  if (name === 'pending') fetchPending()
  if (name === 'published') fetchPublished()
  if (name === 'myRecords') loadMyRecords(1)
}

function refreshAll() {
  errorMessage.value = ''
  fetchStats()
  if (activeTab.value === 'pending') fetchPending()
  if (activeTab.value === 'published') fetchPublished()
  if (activeTab.value === 'myRecords') loadMyRecords(myRecordPage.pageNum)
}

async function handleApprove(row) {
  await ElMessageBox.confirm(`确认通过《${row.title}》？`, '审核通过', { type: 'success' })
  approveLoading.value = true
  try {
    await approveNews(row.id, { comment: '审核通过' })
    ElMessage.success('审核通过')
    fetchPending()
    fetchPublished()
    fetchStats()
  } finally { approveLoading.value = false }
}

async function approveFromDrawer() {
  if (!detailRow.value) return
  const comment = approveComment.value.trim() || '审核通过'
  await ElMessageBox.confirm(`确认通过《${detailRow.value.title}》并发布？`, '通过并发布', { type: 'success' })
  approveLoading.value = true
  try {
    await approveNews(detailRow.value.id, { comment })
    ElMessage.success('审核通过并发布')
    detailVisible.value = false
    approveComment.value = ''
    fetchStats(); fetchPending(); fetchPublished()
  } finally { approveLoading.value = false }
}

function openReject(row) {
  currentRow.value = row
  rejectForm.comment = ''
  rejectVisible.value = true
}

async function handleReject() {
  await rejectFormRef.value.validate()
  rejectLoading.value = true
  try {
    await rejectNews(currentRow.value.id, { comment: rejectForm.comment.trim() })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    detailVisible.value = false
    fetchPending()
    fetchStats()
  } finally {
    rejectLoading.value = false
  }
}

async function handleOffline(row) {
  await ElMessageBox.confirm(`确认下线《${row.title}》？`, '下线新闻', { type: 'warning' })
  await offlineNews(row.id, { comment: '审核台下线' })
  ElMessage.success('已下线')
  fetchPublished()
  fetchStats()
}

async function offlineFromDrawer() {
  if (!detailRow.value) return
  try {
    await handleOffline(detailRow.value)
    detailVisible.value = false
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.response?.data?.message || '下线失败')
  }
}

async function openDetail(row) {
  if (!row) return
  const newsId = row.newsId || row.id
  detailRow.value = { ...row, id: newsId }
  aiAssist.value = null
  aiAssistError.value = ''
  approveComment.value = ''
  detailVisible.value = true
  detailLoading.value = true
  try {
    const [detailRes] = await Promise.all([
      getNewsDetail(newsId),
      loadDetailRecords(newsId),
    ])
    if (detailRes.result) detailRow.value = { ...row, ...detailRes.result, id: newsId }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '稿件详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

function openRecordNews(record) {
  if (!record?.newsId) return
  openDetail({ id: record.newsId, newsId: record.newsId, title: record.newsTitle })
}

async function loadDetailRecords(newsId) {
  detailRecordsLoading.value = true
  detailRecords.value = []
  try { const res = await getReviewRecords(newsId); detailRecords.value = res.result || [] }
  catch (e) { detailRecords.value = [] }
  finally { detailRecordsLoading.value = false }
}

function riskText(level) { return { low:'低风险', medium:'中风险', high:'高风险' }[level] || level }
function riskTag(level) { return { low:'success', medium:'warning', high:'danger' }[level] || 'info' }
function suggestionText(value) { return { pass:'建议通过', reject:'建议驳回', manual_review:'建议人工复核' }[value] || value }

async function runAiReview() {
  if (!detailRow.value?.id) return
  aiAssistLoading.value = true; aiAssistError.value = ''
  try {
    const res = await aiReviewAssist(detailRow.value.id)
    aiAssist.value = res.result || null
  } catch (e) { aiAssistError.value = e.response?.data?.message || 'AI 审核辅助生成失败'; ElMessage.error(aiAssistError.value) }
  finally { aiAssistLoading.value = false }
}

function adoptAiOpinion() {
  if (!aiAssist.value) return
  currentRow.value = detailRow.value
  if (aiAssist.value.suggestion === 'pass') {
    approveComment.value = aiAssist.value.suggestedComment || ''
    ElMessage.success('审核意见已填入底部通过意见框，请人工核对后点击“通过并发布”')
  } else {
    rejectForm.comment = aiAssist.value.suggestedComment || ''
    detailVisible.value = false
    rejectVisible.value = true
    ElMessage.success('AI 建议已填入驳回意见，可修改后确认')
  }
}

async function openRecords(newsId) {
  recordsVisible.value = true
  recordsLoading.value = true
  try {
    const res = await getReviewRecords(newsId)
    records.value = res.result || []
  } finally {
    recordsLoading.value = false
  }
}

onMounted(async () => {
  fetchStats()
  await fetchPending()
  const newsId = Number(route.query.newsId)
  if (Number.isFinite(newsId) && newsId > 0) {
    try {
      const res = await getNewsDetail(newsId)
      if (res.result) openDetail(res.result)
    } catch (e) {
      // 详情加载失败由拦截器提示
    }
  }
})
</script>

<style scoped>
.admin-review {
  min-height: 360px;
}

.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.review-head h2 {
  margin: 0 0 6px;
  color: #1f4e79;
  font-size: 20px;
}

.review-head p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.error-alert {
  margin-bottom: 16px;
}

.review-stats {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px;
  border-radius: 8px;
  background: #f5f8fc;
  border-left: 4px solid #1f4e79;
  color: #909399;
  font-size: 13px;
}

.stat-card strong {
  color: #1f4e79;
  font-size: 26px;
}

.stat-card.success {
  border-left-color: #548235;
}

.stat-card.danger {
  border-left-color: #c00000;
}

.stat-card.warning {
  border-left-color: #bf8f00;
}

.reject-title {
  font-size: 14px;
  color: #303133;
  margin-bottom: 12px;
}

.record-item {
  padding-bottom: 4px;
}

.record-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.reviewer {
  font-size: 13px;
  color: #606266;
}

.record-comment {
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
}

.detail-body {
  padding-right: 4px;
}

.detail-cover {
  display: block;
  width: 100%;
  max-height: 280px;
  object-fit: cover;
  border-radius: 8px;
  margin: 18px 0;
  background: #eef3f9;
}

.detail-block {
  margin-top: 18px;
}

.detail-block h4 {
  margin: 0 0 8px;
  color: #1f4e79;
  font-size: 14px;
}

.detail-block p {
  margin: 0 0 10px;
  color: #303133;
  font-size: 14px;
  line-height: 1.8;
}

.pre-line {
  white-space: pre-line;
}

.comparison-checklist { display: grid; grid-template-columns: 145px repeat(4,minmax(0,1fr)); gap: 8px; margin-bottom: 14px; padding: 11px 12px; border-radius: 10px; background: linear-gradient(120deg,#eff6ff,#f5f3ff); border: 1px solid #d7e4fa; }
.checklist-title { display: flex; flex-direction: column; justify-content: center; padding-right: 8px; border-right: 1px solid #d7e4fa; }
.checklist-title strong { color: #1e3a5f; font-size: 12px; } .checklist-title span { margin-top: 3px; color: #7b8ca3; font-size: 9px; }
.check-item { display: flex; gap: 7px; padding: 7px 8px; border-radius: 7px; background: #fff; border: 1px solid #dce7f3; }
.check-item.passed { border-color: #bbf7d0; background: #f0fdf4; }
.check-item.warning { border-color: #fecaca; background: #fff5f5; }
.check-mark { flex-shrink: 0; width: 20px; height: 20px; border-radius: 6px; display: grid; place-items: center; background: #22c55e; color: #fff; font-size: 11px; font-weight: 900; }
.check-item.warning .check-mark { background: #ef4444; }
.check-item strong { display: block; color: #334155; font-size: 10px; line-height: 1.35; } .check-item small { display: block; margin-top: 2px; color: #7b8798; font-size: 8px; line-height: 1.4; }

.compare-grid { display: grid; grid-template-columns: minmax(0,1fr) minmax(0,1fr); gap: 13px; align-items: start; }
.compare-column { min-width: 0; padding: 14px; border-radius: 10px; background: #fff; border: 1px solid #dbe4ef; }
.manuscript-column { border-top: 3px solid #2563eb; }
.original-column { border-top: 3px solid #7c3aed; background: #fcfbff; }
.column-head { display: flex; align-items: center; gap: 9px; margin-bottom: 11px; }
.column-index { width: 28px; height: 28px; border-radius: 8px; display: grid; place-items: center; background: #e0ecff; color: #1d4ed8; font-size: 11px; font-weight: 900; }
.original-column .column-index,.review-history-section .column-index { background: #ede9fe; color: #6d28d9; }
.column-head h3 { margin: 0; color: #17324f; font-size: 14px; } .column-head small { color: #94a3b8; font-size: 9px; }
.manuscript-column h2 { margin: 4px 0 9px; color: #14243b; font-size: 20px; line-height: 1.45; }
.manuscript-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 10px; margin-bottom: 11px; color: #7b8798; font-size: 10px; }
.compare-column .detail-cover { width: 100%; max-height: 210px; margin: 0 0 4px; border-radius: 7px; object-fit: cover; }
.image-caption { margin-bottom: 7px; color: #94a3b8; font-size: 9px; }
.compare-column .detail-block { margin-top: 13px; padding-top: 10px; border-top: 1px dashed #e2e8f0; }
.compare-column .detail-block h4 { margin-bottom: 5px; color: #1f4e79; font-size: 12px; }
.compare-column .detail-block p { margin: 0 0 7px; color: #42526b; font-size: 12px; line-height: 1.75; }
.original-facts { margin: 0; display: grid; gap: 6px; }
.original-facts > div { display: grid; grid-template-columns: 76px 1fr; gap: 8px; padding: 7px 8px; border-radius: 6px; background: #fff; border: 1px solid #e8e5f5; }
.original-facts dt { color: #8c86a8; font-size: 10px; } .original-facts dd { margin: 0; color: #334155; font-size: 11px; line-height: 1.5; word-break: break-word; }
.original-link-box,.original-summary-box,.original-tip { margin-top: 9px; padding: 9px 10px; border-radius: 7px; background: #fff; border: 1px solid #e4dff5; }
.original-link-box > span,.original-summary-box > span { display: block; margin-bottom: 4px; color: #7c3aed; font-size: 9px; font-weight: 800; letter-spacing: .4px; }
.original-link-box .el-link { font-size: 11px; word-break: break-all; text-align: left; } .original-link-box em { color: #94a3b8; font-style: normal; font-size: 11px; }
.original-link-box small { display: block; margin-top: 5px; color: #b45309; font-size: 9px; }
.original-summary-box p { margin: 0; color: #475569; font-size: 11px; line-height: 1.7; }
.original-tip { background: #fffbeb; border-color: #fde68a; } .original-tip strong { color: #92400e; font-size: 10px; } .original-tip p { margin: 4px 0 0; color: #785b23; font-size: 10px; line-height: 1.6; }
.original-column .ai-review-box { margin-top: 11px; }
.review-history-section { margin-top: 14px; padding: 14px; border-radius: 10px; background: #fff; border: 1px solid #dbe4ef; }
.drawer-audit-footer { display: flex; align-items: center; gap: 9px; padding: 3px 1px; }
.review-title-link { max-width: 100%; padding: 0 0 2px; border: 0; background-color: transparent; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; font: inherit; font-weight: inherit; line-height: 1.5; text-align: left; cursor: pointer; transition: color .18s, background-size .18s; }
.review-title-link:hover { color: #475569; background-size: 100% 1px; }
:global(.admin-drawer-below-topbar) { top: 64px !important; height: calc(100% - 64px) !important; }
.drawer-readonly-footer { justify-content: flex-end; }
.drawer-readonly-footer span { margin-right: auto; color: #64748b; font-size: 12px; }
.drawer-readonly-note { padding: 8px 10px; border-radius: 7px; background: #f1f5f9; color: #64748b; font-size: 12px; text-align: center; }
.approve-comment-input { flex: 1; min-width: 220px; }

.records-filter { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.records-total { color: #7b8798; font-size: 11px; } .records-filter .el-button { margin-left: auto; }
.my-records-timeline { min-height: 130px; padding: 4px 3px; }
.records-pagination { margin-top: 12px; display: flex; justify-content: flex-end; }

.ai-review-box {
  margin: 18px 0 4px;
  padding: 13px;
  border-radius: 10px;
  border: 1px solid #d6d5fa;
  background: linear-gradient(135deg,#f4f3ff,#eef6ff 58%,#fff7fb);
}
.ai-review-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.ai-review-head > div { display: flex; align-items: center; gap: 8px; }
.ai-review-head > div > span { color: #64748b; font-size: 11px; }
.ai-review-error { margin-top: 9px; padding: 7px 9px; border-radius: 6px; display: flex; justify-content: space-between; background: #fef2f2; color: #b91c1c; font-size: 11px; }
.ai-review-error button { border: none; background: transparent; color: #b91c1c; font-weight: 700; cursor: pointer; }
.ai-review-meta { margin-top: 11px; display: flex; flex-wrap: wrap; align-items: center; gap: 7px; }
.ai-mode { padding: 3px 7px; border-radius: 5px; font-size: 10px; font-weight: 700; }
.ai-mode.model { color: #166534; background: #dcfce7; } .ai-mode.local { color: #92400e; background: #fef3c7; }
.ai-info-grid { margin-top: 10px; display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.ai-info-grid > div, .ai-doubts, .ai-suggestion { padding: 9px; border-radius: 7px; background: rgba(255,255,255,.8); border: 1px solid #e5e0fb; }
.ai-info-grid label, .ai-doubts label, .ai-suggestion label { display: block; margin-bottom: 4px; color: #6d28d9; font-size: 10px; font-weight: 800; }
.ai-info-grid p, .ai-suggestion p { margin: 0; color: #42526b; font-size: 12px; line-height: 1.65; }
.ai-doubts { margin-top: 8px; }
.ai-doubts ul { margin: 0; padding-left: 17px; color: #42526b; font-size: 12px; line-height: 1.7; }
.ai-suggestion { margin-top: 8px; }
.ai-adopt-row { margin-top: 10px; display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.ai-adopt-row span { color: #b45309; font-size: 10px; text-align: right; }
.ai-empty-note { margin: 10px 0 0; color: #7c8798; font-size: 11px; line-height: 1.65; }

@media (max-width: 1000px) {
  .comparison-checklist { grid-template-columns: repeat(2,minmax(0,1fr)); }
  .checklist-title { grid-column: 1 / -1; border-right: none; border-bottom: 1px solid #d7e4fa; padding: 0 0 7px; }
  .compare-grid { grid-template-columns: 1fr; }
  .review-stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .review-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .review-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
