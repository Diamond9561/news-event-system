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
            <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="categoryName" label="分类" width="90" />
            <el-table-column prop="sourceName" label="信源" width="110" />
            <el-table-column prop="eventName" label="关联事件" width="150" show-overflow-tooltip />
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
            <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="categoryName" label="分类" width="90" />
            <el-table-column prop="sourceName" label="信源" width="110" />
            <el-table-column prop="eventName" label="关联事件" width="150" show-overflow-tooltip />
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
          <el-table v-loading="myRecordsLoading" :data="myRecords" border stripe>
            <el-table-column label="时间" width="170">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column prop="newsTitle" label="稿件" min-width="240" show-overflow-tooltip />
            <el-table-column label="动作" width="100">
              <template #default="{ row }">
                <el-tag :type="actionTagType(row.action)" size="small" effect="plain">
                  {{ actionText(row.action) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="comment" label="审核意见" min-width="220" show-overflow-tooltip />
            <template #empty>
              <el-empty :description="myRecordsLoading ? '正在加载...' : '暂无审核记录'" />
            </template>
          </el-table>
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

    <!-- 稿件详情核对 -->
    <el-drawer v-model="detailVisible" title="稿件详情与原文核对" size="640px">
      <div v-if="detailRow" class="detail-body">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="标题">{{ detailRow.title }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ detailRow.categoryName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="信源">{{ detailRow.sourceName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="原文链接">
            <el-link
              v-if="detailRow.sourceUrl"
              :href="detailRow.sourceUrl"
              target="_blank"
              rel="noopener noreferrer"
              type="primary"
            >
              {{ detailRow.sourceUrl }}
            </el-link>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="发布时间">{{ formatTime(detailRow.publishTime) }}</el-descriptions-item>
          <el-descriptions-item label="地区">{{ detailRow.region || '-' }}</el-descriptions-item>
          <el-descriptions-item label="所属事件">{{ detailRow.eventName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detailRow.status) }}</el-descriptions-item>
        </el-descriptions>

        <img
          v-if="detailRow.coverImage"
          class="detail-cover"
          :src="detailRow.coverImage || FALLBACK_IMAGE"
          :alt="detailRow.title"
          @error="imageFallback"
        />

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

        <div class="detail-block">
          <h4>摘要</h4>
          <p>{{ detailRow.summary || '暂无摘要' }}</p>
        </div>
        <div class="detail-block">
          <h4>要点摘录</h4>
          <p class="pre-line">{{ detailRow.keyPoints || '暂无要点摘录' }}</p>
        </div>
        <div class="detail-block">
          <h4>详细介绍</h4>
          <p v-for="(item, idx) in detailParagraphs" :key="idx">{{ item }}</p>
          <p v-if="!detailParagraphs.length">暂无详细介绍</p>
        </div>
      </div>
    </el-drawer>

    <!-- 审核记录抽屉 -->
    <el-drawer v-model="recordsVisible" title="审核记录" size="420px">
      <div v-loading="recordsLoading">
        <el-empty v-if="!recordsLoading && records.length === 0" description="暂无审核记录" />
        <el-timeline v-else>
          <el-timeline-item
            v-for="item in records"
            :key="item.id"
            :timestamp="formatTime(item.createTime)"
            placement="top"
          >
            <div class="record-item">
              <div class="record-head">
                <el-tag :type="actionTagType(item.action)" size="small" effect="plain">
                  {{ actionText(item.action) }}
                </el-tag>
                <span class="reviewer">{{ item.reviewerName || '-' }}</span>
              </div>
              <p class="record-comment">{{ item.comment || '无意见' }}</p>
            </div>
          </el-timeline-item>
        </el-timeline>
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
  getMyReviewRecords,
  approveNews,
  rejectNews,
  offlineNews,
  getReviewRecords,
} from '@/api/review'
import { getNewsPage } from '@/api/news'
import { aiReviewAssist } from '@/api/ai'
import AiBadge from '@/components/AiBadge.vue'
import { FALLBACK_IMAGE, imageFallback } from '@/utils/demoImages'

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

const detailVisible = ref(false)
const detailRow = ref(null)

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
  myRecordsLoading.value = true
  try {
    const res = await getMyReviewRecords()
    myRecords.value = res.result || []
  } catch (e) {
    myRecords.value = []
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    myRecordsLoading.value = false
  }
}

function handleTabChange(name) {
  errorMessage.value = ''
  if (name === 'pending') fetchPending()
  if (name === 'published') fetchPublished()
  if (name === 'myRecords') fetchMyRecords()
}

function refreshAll() {
  errorMessage.value = ''
  fetchStats()
  if (activeTab.value === 'pending') fetchPending()
  if (activeTab.value === 'published') fetchPublished()
  if (activeTab.value === 'myRecords') fetchMyRecords()
}

async function handleApprove(row) {
  await ElMessageBox.confirm(`确认通过《${row.title}》？`, '审核通过', { type: 'success' })
  await approveNews(row.id)
  ElMessage.success('审核通过')
  fetchPending()
  fetchStats()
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

function openDetail(row) {
  detailRow.value = row
  aiAssist.value = null
  aiAssistError.value = ''
  detailVisible.value = true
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
  rejectForm.comment = aiAssist.value.suggestedComment || ''
  currentRow.value = detailRow.value
  if (aiAssist.value.suggestion === 'pass') {
    ElMessage.success('审核意见已填入；该建议为通过，请人工核对后点击“通过”')
  } else {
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
