<template>
  <div class="admin-news">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="标题或摘要"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item label="分类">
          <el-select v-model="query.categoryId" clearable placeholder="全部" style="width: 150px">
            <el-option
              v-for="item in categories"
              :key="item.id"
              :label="item.categoryName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 150px">
            <el-option v-for="item in statusOptions" :key="item.dictValue" :label="item.dictLabel" :value="item.dictValue" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>

        <el-form-item style="margin-left: auto">
          <el-button type="primary" @click="openCreate">新增新闻</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="list" border stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="sourceName" label="信源" width="120" />
        <el-table-column prop="eventName" label="关联事件" width="160" show-overflow-tooltip />
        <el-table-column prop="region" label="地区" width="90" />

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="plain">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">
            {{ formatTime(row.publishTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-tooltip
                :disabled="canEdit(row)"
                content="仅草稿或已驳回状态的新闻可修改"
                placement="top"
              >
                <span>
                  <el-button size="small" :disabled="!canEdit(row)" @click="openEdit(row)">
                    编辑
                  </el-button>
                </span>
              </el-tooltip>

              <el-button
                v-if="row.status === 'draft' || row.status === 'rejected'"
                size="small"
                type="primary"
                plain
                @click="handleSubmit(row)"
              >
                提交审核
              </el-button>

              <el-button
                v-if="isOwnNews(row)"
                size="small"
                @click="openRecords(row.id)"
              >
                审核记录
              </el-button>
              <el-button size="small" @click="openVersions(row)">版本/附件</el-button>
              <el-button v-if="row.status === 'draft' || row.status === 'rejected'" size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="fetchList"
          @current-change="fetchList"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑新闻' : '新增新闻'"
      width="760px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
      >
        <div class="ai-editor-box">
          <div class="ai-editor-head">
            <div><AiBadge label="AI 编辑助手" /><span class="ai-editor-note">辅助生成内容，作者可继续编辑并人工核实</span></div>
            <span v-if="aiMode" class="ai-mode" :class="aiMode === 'MODEL' ? 'model' : 'local'">{{ aiMode === 'MODEL' ? 'AI 模型' : '本地模拟' }} · {{ aiModel }}</span>
          </div>
          <div class="ai-editor-actions">
            <el-button type="primary" plain size="small" :loading="aiSummaryLoading" @click="runAiSummary">AI 生成摘要</el-button>
            <el-button type="primary" plain size="small" :loading="aiPointsLoading" @click="runAiKeyPoints">AI 提取要点</el-button>
            <el-button type="primary" plain size="small" :loading="aiRecommendLoading" @click="runAiRecommend">AI 智能分类与标签推荐</el-button>
          </div>
          <div v-if="aiRecommendation" class="ai-recommend-box">
            <div class="recommend-row"><span>推荐分类</span><button class="recommend-chip category" :class="{ adopted: Number(form.categoryId) === Number(aiRecommendation.categoryId) }" @click="adoptCategory">{{ aiRecommendation.categoryName }}</button></div>
            <div class="recommend-row"><span>推荐标签</span><button v-for="tag in aiRecommendation.tags" :key="tag.tagId" class="recommend-chip" :class="{ adopted: form.tagIds.includes(tag.tagId) }" :title="tag.reason" @click="toggleRecommendedTag(tag)">{{ tag.tagName }} {{ form.tagIds.includes(tag.tagId) ? '✓' : '+' }}</button></div>
            <p class="recommend-reason">推荐理由：{{ aiRecommendation.reason }}</p>
          </div>
          <div v-if="aiError" class="ai-error"><span>{{ aiError }}</span><button @click="retryLastAi">重试</button></div>
          <div class="ai-disclaimer">AI 生成，请人工核实；AI 只辅助编辑判断，不替代人工审核。</div>
        </div>

        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入新闻标题" />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 260px">
            <el-option
              v-for="item in categories"
              :key="item.id"
              :label="item.categoryName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="3"
            placeholder="请输入摘要"
          />
        </el-form-item>

        <el-form-item label="详细介绍" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请输入 2-4 段详细介绍，段落之间用空行分隔"
          />
        </el-form-item>

        <el-form-item label="要点摘录" prop="keyPoints">
          <el-input
            v-model="form.keyPoints"
            type="textarea"
            :rows="3"
            placeholder="每行一条要点，建议 2-3 条"
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="信源" prop="sourceId">
              <el-select v-model="form.sourceId" placeholder="选择信源" style="width: 100%">
                <el-option
                  v-for="item in sources"
                  :key="item.id"
                  :label="item.sourceName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="地区" prop="region">
              <el-input v-model="form.region" placeholder="如：中东、欧洲、全球" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="原文链接" prop="sourceUrl">
          <el-input v-model="form.sourceUrl" placeholder="https://..." />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publishTime">
              <el-date-picker
                v-model="form.publishTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择发布时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="关联事件" prop="eventId">
              <el-select v-model="form.eventId" clearable placeholder="选填" style="width: 100%">
                <el-option
                  v-for="item in events"
                  :key="item.id"
                  :label="item.eventName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="封面图" prop="coverImage">
              <el-select v-model="form.coverImage" placeholder="选择封面图" style="width: 100%">
                <el-option
                  v-for="item in demoImages"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="正文配图" prop="contentImage">
              <el-select v-model="form.contentImage" placeholder="选择正文配图" style="width: 100%">
                <el-option
                  v-for="item in demoImages"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row v-if="form.coverImage || form.contentImage" :gutter="16">
          <el-col :span="12">
            <div v-if="form.coverImage" class="image-preview">
              <img :src="form.coverImage" alt="封面图预览" @error="imageFallback" />
              <span>封面图预览</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div v-if="form.contentImage" class="image-preview">
              <img :src="form.contentImage" alt="正文配图预览" @error="imageFallback" />
              <span>正文配图预览</span>
            </div>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="图注" prop="imageCaption">
              <el-input v-model="form.imageCaption" placeholder="统一标注示意图" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图片署名" prop="imageCredit">
              <el-input v-model="form.imageCredit" placeholder="AI 生成示意图" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="标签" prop="tagIds">
          <el-select v-model="form.tagIds" multiple placeholder="选择标签" style="width: 100%">
            <el-option
              v-for="item in tags"
              :key="item.id"
              :label="item.tagName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <div v-if="editingId" class="attachment-editor">
          <div class="attachment-head"><strong>新闻附件</strong><el-upload :show-file-list="false" :http-request="uploadAttachment"><el-button size="small" type="primary" plain>上传附件</el-button></el-upload></div>
          <div v-if="formAttachments.length" class="attachment-list">
            <div v-for="file in formAttachments" :key="file.id" class="attachment-row"><span>{{ file.fileName }} <small>{{ fileSize(file.fileSize) }}</small></span><el-button link type="danger" size="small" @click="removeAttachment(file)">删除</el-button></div>
          </div>
          <span v-else class="attachment-empty">暂未上传附件，单个文件不超过 20MB。</span>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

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

    <el-drawer v-model="versionsVisible" :title="`版本历史 · ${versionNewsTitle}`" size="540px">
      <div v-loading="versionsLoading">
        <el-empty v-if="!versionsLoading && !versions.length" description="暂无历史版本" />
        <el-timeline v-else>
          <el-timeline-item v-for="version in versions" :key="version.id" :timestamp="formatTime(version.createTime)" placement="top">
            <div class="version-card">
              <div class="version-head"><el-tag size="small" effect="plain">v{{ version.versionNo }}</el-tag><strong>{{ version.title }}</strong></div>
              <p>{{ version.summary || '暂无摘要' }}</p>
              <small>{{ version.changeNote }} · 状态 {{ statusText(version.status) }}</small>
              <el-button v-if="versionCanRollback" size="small" type="warning" plain @click="handleRollback(version)">回滚到此版本</el-button>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'
import { getNewsPage, getNewsDetail, createNews, updateNews, submitNews, deleteNews } from '@/api/news'
import { aiKeyPoints, aiRecommend, aiSummary } from '@/api/ai'
import { deleteNewsAttachment, getDicts, getNewsVersions, rollbackNewsVersion, uploadNewsAttachment } from '@/api/v14'
import AiBadge from '@/components/AiBadge.vue'
import { getSourceList } from '@/api/source'
import { getEventList } from '@/api/event'
import { getTagList } from '@/api/tag'
import { getCategoryList } from '@/api/category'
import { getReviewRecords } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { DEMO_IMAGES, imageFallback } from '@/utils/demoImages'

const userStore = useUserStore()
const route = useRoute()
const demoImages = DEMO_IMAGES

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const total = ref(0)

const sources = ref([])
const events = ref([])
const tags = ref([])
const categories = ref([])
const statusOptions = ref([
  { dictLabel:'草稿', dictValue:'draft' }, { dictLabel:'待审核', dictValue:'pending' },
  { dictLabel:'已发布', dictValue:'published' }, { dictLabel:'已驳回', dictValue:'rejected' }, { dictLabel:'已下线', dictValue:'offline' },
])

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  categoryId: '',
  status: '',
})

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const recordsVisible = ref(false)
const recordsLoading = ref(false)
const records = ref([])
const versionsVisible = ref(false)
const versionsLoading = ref(false)
const versions = ref([])
const versionNewsTitle = ref('')
const versionNewsStatus = ref('')
const versionNewsId = ref(null)
const formAttachments = ref([])
const aiSummaryLoading = ref(false)
const aiPointsLoading = ref(false)
const aiRecommendLoading = ref(false)
const aiMode = ref('')
const aiModel = ref('')
const aiError = ref('')
const aiRecommendation = ref(null)
const lastAiAction = ref('')

const form = reactive({
  title: '',
  summary: '',
  content: '',
  keyPoints: '',
  categoryId: null,
  coverImage: '',
  contentImage: '',
  imageCaption: '',
  imageCredit: 'AI 生成示意图',
  sourceId: null,
  sourceUrl: '',
  publishTime: '',
  eventId: null,
  region: '',
  tagIds: [],
})

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  sourceId: [{ required: true, message: '请选择信源', trigger: 'change' }],
  sourceUrl: [{ required: true, message: '请输入原文链接', trigger: 'blur' }],
}
const versionCanRollback = computed(() => versionNewsStatus.value === 'draft' || versionNewsStatus.value === 'rejected')

const statusMap = {
  draft: { text: '草稿', type: 'info' },
  pending: { text: '待审核', type: 'warning' },
  published: { text: '已发布', type: 'success' },
  rejected: { text: '已驳回', type: 'danger' },
  offline: { text: '已下线', type: 'info' },
}

function statusText(status) {
  return statusMap[status]?.text || status
}

function statusTagType(status) {
  return statusMap[status]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function canEdit(row) {
  return row.status === 'draft' || row.status === 'rejected'
}

function isOwnNews(row) {
  return row.createBy != null && Number(row.createBy) === Number(userStore.userInfo?.id)
}

function actionText(action) {
  const map = { approve: '审核通过', reject: '审核驳回', offline: '下线' }
  return map[action] || action
}

function actionTagType(action) {
  const map = { approve: 'success', reject: 'danger', offline: 'warning' }
  return map[action] || 'info'
}

async function fetchOptions() {
  const [sourceRes, eventRes, tagRes, categoryRes, dictRes] = await Promise.all([
    getSourceList(),
    getEventList(),
    getTagList(),
    getCategoryList(),
    getDicts('news_status').catch(() => ({ result: [] })),
  ])
  sources.value = sourceRes.result || []
  events.value = eventRes.result || []
  tags.value = tagRes.result || []
  categories.value = categoryRes.result || []
  if (dictRes.result?.length) statusOptions.value = dictRes.result
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getNewsPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId === '' ? undefined : query.categoryId,
      status: query.status || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  query.keyword = ''
  query.categoryId = ''
  query.status = ''
  query.pageNum = 1
  fetchList()
}

function resetForm() {
  form.title = ''
  form.summary = ''
  form.content = ''
  form.keyPoints = ''
  form.categoryId = null
  form.coverImage = ''
  form.contentImage = ''
  form.imageCaption = ''
  form.imageCredit = 'AI 生成示意图'
  form.sourceId = null
  form.sourceUrl = ''
  form.publishTime = ''
  form.eventId = null
  form.region = ''
  form.tagIds = []
  formAttachments.value = []
  clearAiState()
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  if (!canEdit(row)) {
    ElMessage.warning('仅草稿或已驳回状态的新闻可修改')
    return
  }
  editingId.value = row.id
  form.title = row.title || ''
  form.summary = row.summary || ''
  form.content = row.content || ''
  form.keyPoints = row.keyPoints || ''
  form.categoryId = row.categoryId || null
  form.coverImage = row.coverImage || ''
  form.contentImage = row.contentImage || ''
  form.imageCaption = row.imageCaption || ''
  form.imageCredit = row.imageCredit || 'AI 生成示意图'
  form.sourceId = row.sourceId || null
  form.sourceUrl = row.sourceUrl || ''
  form.publishTime = row.publishTime ? String(row.publishTime).replace('T', ' ').slice(0, 19) : ''
  form.eventId = row.eventId || null
  form.region = row.region || ''
  form.tagIds = (row.tags || []).map(t => t.id)
  formAttachments.value = row.attachments || []
  clearAiState()
  dialogVisible.value = true
}

function clearAiState() {
  aiError.value = ''
  aiRecommendation.value = null
  aiMode.value = ''
  aiModel.value = ''
  lastAiAction.value = ''
}

function aiPayload() {
  return { title: form.title.trim(), content: form.content, summary: form.summary, keyPoints: form.keyPoints }
}

function setAiMeta(result) {
  aiMode.value = result?.mode || 'LOCAL_FALLBACK'
  aiModel.value = result?.model || 'local-v1'
}

async function runAiSummary() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiSummaryLoading.value = true; aiError.value = ''; lastAiAction.value = 'summary'
  try {
    const res = await aiSummary(aiPayload())
    const result = res.result || {}
    form.summary = result.summary || form.summary
    setAiMeta(result); ElMessage.success('AI 摘要已填入，可继续编辑')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 摘要生成失败'; ElMessage.error(aiError.value) }
  finally { aiSummaryLoading.value = false }
}

async function runAiKeyPoints() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiPointsLoading.value = true; aiError.value = ''; lastAiAction.value = 'points'
  try {
    const res = await aiKeyPoints(aiPayload())
    const result = res.result || {}
    form.keyPoints = (result.keyPoints || []).map((item, index) => `${index + 1}. ${item}`).join('\n')
    setAiMeta(result); ElMessage.success('已提取 3 条要点，可继续编辑')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 要点提取失败'; ElMessage.error(aiError.value) }
  finally { aiPointsLoading.value = false }
}

async function runAiRecommend() {
  if (!form.title.trim() && !form.content.trim()) return ElMessage.warning('请先填写标题或正文')
  aiRecommendLoading.value = true; aiError.value = ''; lastAiAction.value = 'recommend'
  try {
    const res = await aiRecommend({ title: form.title.trim(), content: form.content })
    aiRecommendation.value = res.result || null
    setAiMeta(res.result); ElMessage.success('已生成分类与标签建议，请点选采纳')
  } catch (e) { aiError.value = e.response?.data?.message || 'AI 分类标签推荐失败'; ElMessage.error(aiError.value) }
  finally { aiRecommendLoading.value = false }
}

function retryLastAi() {
  if (lastAiAction.value === 'summary') runAiSummary()
  else if (lastAiAction.value === 'points') runAiKeyPoints()
  else if (lastAiAction.value === 'recommend') runAiRecommend()
}

function adoptCategory() {
  if (aiRecommendation.value?.categoryId) {
    form.categoryId = aiRecommendation.value.categoryId
    ElMessage.success(`已采纳分类：${aiRecommendation.value.categoryName}`)
  }
}

function toggleRecommendedTag(tag) {
  const index = form.tagIds.indexOf(tag.tagId)
  if (index >= 0) form.tagIds.splice(index, 1)
  else form.tagIds.push(tag.tagId)
}

async function uploadAttachment(options) {
  if (!editingId.value) return ElMessage.warning('请先保存新闻再上传附件')
  try {
    const res = await uploadNewsAttachment(editingId.value, options.file)
    formAttachments.value.push(res.result)
    ElMessage.success('附件已上传')
    options.onSuccess?.(res)
  } catch (e) { options.onError?.(e); ElMessage.error(e.response?.data?.message || '附件上传失败') }
}

async function removeAttachment(file) {
  try { await deleteNewsAttachment(file.id); formAttachments.value = formAttachments.value.filter((item) => item.id !== file.id); ElMessage.success('附件已删除') }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}

function fileSize(size) { const n = Number(size) || 0; return n > 1048576 ? `${(n / 1048576).toFixed(1)} MB` : `${Math.max(1, Math.round(n / 1024))} KB` }

async function openVersions(row) {
  versionsVisible.value = true; versionsLoading.value = true; versions.value = []
  versionNewsTitle.value = row.title; versionNewsStatus.value = row.status; versionNewsId.value = row.id
  try { const res = await getNewsVersions(row.id); versions.value = res.result || [] }
  catch (e) { ElMessage.error(e.response?.data?.message || '版本历史加载失败') }
  finally { versionsLoading.value = false }
}

async function handleRollback(version) {
  await ElMessageBox.confirm(`确认将稿件回滚到 v${version.versionNo}？当前内容会自动保存为历史版本。`, '版本回滚', { type: 'warning' })
  try { await rollbackNewsVersion(versionNewsId.value, version.id); ElMessage.success('版本已回滚'); versionsVisible.value = false; fetchList() }
  catch (e) { ElMessage.error(e.response?.data?.message || '回滚失败') }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除草稿《${row.title}》？附件与历史版本会同步清理。`, '删除新闻', { type: 'warning' })
  try { await deleteNews(row.id); ElMessage.success('已删除'); fetchList() }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}

async function handleSave() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      summary: form.summary,
      content: form.content,
      keyPoints: form.keyPoints,
      categoryId: form.categoryId,
      coverImage: form.coverImage,
      contentImage: form.contentImage,
      imageCaption: form.imageCaption,
      imageCredit: form.imageCredit,
      sourceId: form.sourceId,
      sourceUrl: form.sourceUrl.trim(),
      publishTime: form.publishTime || null,
      eventId: form.eventId,
      region: form.region,
      tagIds: form.tagIds,
    }

    if (editingId.value) {
      await updateNews(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createNews(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } finally {
    saving.value = false
  }
}

async function handleSubmit(row) {
  await ElMessageBox.confirm(`确认提交《${row.title}》进入审核？`, '提交审核', {
    type: 'warning',
  })
  await submitNews(row.id)
  ElMessage.success('已提交审核')
  fetchList()
}

async function openRecords(newsId) {
  recordsVisible.value = true
  recordsLoading.value = true
  records.value = []
  try {
    const res = await getReviewRecords(newsId)
    records.value = res.result || []
  } finally {
    recordsLoading.value = false
  }
}

onMounted(async () => {
  await fetchOptions()
  await fetchList()
  if (route.query.create === '1') {
    openCreate()
  }
  const editId = Number(route.query.edit)
  if (Number.isFinite(editId) && editId > 0) {
    try {
      const res = await getNewsDetail(editId)
      if (res.result) openEdit(res.result)
    } catch (e) {
      // 错误提示由 Axios 拦截器统一处理
    }
  }
})
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.image-preview {
  margin-bottom: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}

.image-preview img {
  width: 100%;
  height: 110px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
}

.action-buttons {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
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

.ai-editor-box {
  margin-bottom: 17px;
  padding: 12px 13px;
  border-radius: 10px;
  border: 1px solid #d6d5fa;
  background: linear-gradient(135deg, #f4f3ff 0%, #eef6ff 55%, #fff5fb 100%);
}
.ai-editor-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 9px; }
.ai-editor-head > div { display: flex; align-items: center; gap: 8px; }
.ai-editor-note { color: #64748b; font-size: 11px; }
.ai-mode { padding: 3px 7px; border-radius: 5px; font-size: 10px; font-weight: 700; }
.ai-mode.model { color: #166534; background: #dcfce7; }
.ai-mode.local { color: #92400e; background: #fef3c7; }
.ai-editor-actions { display: flex; flex-wrap: wrap; gap: 7px; }
.ai-recommend-box { margin-top: 10px; padding: 9px 10px; border-radius: 8px; background: rgba(255,255,255,.8); border: 1px solid #ddd6fe; }
.recommend-row { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; margin-bottom: 6px; }
.recommend-row > span { width: 56px; color: #64748b; font-size: 11px; font-weight: 700; }
.recommend-chip { padding: 4px 9px; border: 1px solid #c7d2fe; border-radius: 999px; background: #fff; color: #4338ca; font-size: 11px; cursor: pointer; }
.recommend-chip:hover, .recommend-chip.adopted { border-color: #6366f1; background: #6366f1; color: #fff; }
.recommend-chip.category { font-weight: 700; }
.recommend-reason { margin: 5px 0 0; color: #64748b; font-size: 11px; line-height: 1.55; }
.ai-error { margin-top: 8px; padding: 6px 8px; border-radius: 6px; display: flex; justify-content: space-between; background: #fef2f2; color: #b91c1c; font-size: 11px; }
.ai-error button { border: none; background: transparent; color: #b91c1c; font-weight: 700; cursor: pointer; }
.ai-disclaimer { margin-top: 8px; color: #b45309; font-size: 10px; }
.attachment-editor { margin: 5px 0 0 90px; padding: 11px; border: 1px dashed #bfdbfe; border-radius: 8px; background: #f8fbff; }
.attachment-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 7px; color: #1f4e79; font-size: 12px; }
.attachment-list { display: flex; flex-direction: column; gap: 5px; }
.attachment-row { display: flex; align-items: center; justify-content: space-between; padding: 5px 7px; border-radius: 6px; background: #fff; border: 1px solid #dbe4ef; font-size: 11px; }
.attachment-row small { color: #94a3b8; }
.attachment-empty { color: #94a3b8; font-size: 11px; }
.version-card { padding: 10px 11px; border: 1px solid #dbe4ef; border-radius: 8px; background: #f8fafc; }
.version-head { display: flex; align-items: center; gap: 7px; }
.version-head strong { color: #334155; font-size: 13px; }
.version-card p { margin: 6px 0 4px; color: #64748b; font-size: 12px; line-height: 1.55; }
.version-card small { display: block; margin-bottom: 7px; color: #94a3b8; font-size: 10px; }
</style>
