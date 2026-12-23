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
            <el-option label="草稿" value="draft" />
            <el-option label="待审核" value="pending" />
            <el-option label="已发布" value="published" />
            <el-option label="已驳回" value="rejected" />
            <el-option label="已下线" value="offline" />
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'
import { getNewsPage, getNewsDetail, createNews, updateNews, submitNews } from '@/api/news'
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
  const [sourceRes, eventRes, tagRes, categoryRes] = await Promise.all([
    getSourceList(),
    getEventList(),
    getTagList(),
    getCategoryList(),
  ])
  sources.value = sourceRes.result || []
  events.value = eventRes.result || []
  tags.value = tagRes.result || []
  categories.value = categoryRes.result || []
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
  dialogVisible.value = true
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
</style>