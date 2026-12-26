<template>
  <div class="admin-page">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="事件名称">
          <el-input
            v-model="query.keyword"
            placeholder="输入事件名称"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="地区">
          <el-input
            v-model="query.region"
            placeholder="如：中东、欧洲"
            clearable
            style="width: 150px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px">
            <el-option v-for="item in EVENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
        <el-form-item style="margin-left: auto">
          <el-button type="primary" @click="openCreate">新增事件</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <el-card shadow="never">
      <el-table v-loading="loading" :data="list" border stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="事件名称" min-width="260"><template #default="{ row }"><button type="button" class="plain-title-link" @click="openEventDetail(row)">{{ row.eventName }}</button></template></el-table-column>
        <el-table-column prop="eventType" label="类型" width="110" />
        <el-table-column prop="region" label="地区" width="100" />
        <el-table-column label="关注级别" width="110">
          <template #default="{ row }">
            <el-tag :type="focusTagType(row.focusLevel)" size="small" effect="plain">
              {{ focusText(row.focusLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="eventStatusMeta(row.status).tagType" size="small" effect="plain">
              {{ eventStatusMeta(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="160">
          <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" width="160">
          <template #default="{ row }">{{ formatTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" type="danger" plain @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :description="loading ? '正在加载...' : '暂无事件数据'" />
        </template>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑事件' : '新增事件'"
      width="760px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="事件名称" prop="eventName">
          <el-input v-model="form.eventName" placeholder="请输入事件名称" />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="事件类型" prop="eventType">
              <el-input v-model="form.eventType" placeholder="如：安全、经济" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="地区" prop="region">
              <el-input v-model="form.region" placeholder="如：中东、欧洲" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="事件背景" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="8"
            placeholder="说明事件背景、影响范围和关注重点"
          />
        </el-form-item>

        <el-form-item label="最新进展" prop="latestProgress">
          <el-input
            v-model="form.latestProgress"
            type="textarea"
            :rows="5"
            placeholder="概述事件最新进展"
          />
        </el-form-item>

        <el-form-item label="事件封面" prop="coverImage">
          <el-select v-model="form.coverImage" placeholder="选择事件封面图" style="width: 100%">
            <el-option
              v-for="item in demoImages"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <div v-if="form.coverImage" class="image-preview">
          <img :src="versionedImage(form.coverImage)" alt="事件封面预览" @error="imageFallback" />
          <span>事件封面预览</span>
        </div>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="图注" prop="imageCaption">
              <el-input v-model="form.imageCaption" placeholder="描述照片的实际画面" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图片署名" prop="imageCredit">
              <el-input v-model="form.imageCredit" placeholder="如：Pexels · 摄影：作者" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="关注级别" prop="focusLevel">
              <el-select v-model="form.focusLevel" style="width: 100%">
                <el-option label="普通关注" value="normal" />
                <el-option label="重点关注" value="watch" />
                <el-option label="高度关注" value="high" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option v-for="item in EVENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker
                v-model="form.startTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker
                v-model="form.endTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选填"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" :title="detailEvent?.eventName || '事件详情'" size="78%" class="admin-drawer-below-topbar" @closed="handleDetailClosed">
      <div v-if="detailEvent" v-loading="detailLoading" class="event-detail-drawer">
        <div class="detail-hero">
          <img :src="versionedImage(detailEvent.coverImage || FALLBACK_IMAGE)" :alt="detailEvent.imageCaption || detailEvent.eventName" @error="imageFallback" />
          <div class="detail-hero-copy">
            <div class="detail-tags">
              <el-tag :type="focusTagType(detailEvent.focusLevel)" effect="plain">{{ focusText(detailEvent.focusLevel) }}</el-tag>
              <el-tag :type="eventStatusMeta(detailEvent.status).tagType" effect="plain">{{ eventStatusMeta(detailEvent.status).label }}</el-tag>
              <el-tag type="info" effect="plain">{{ detailEvent.eventType || '综合' }}</el-tag>
            </div>
            <h2>{{ detailEvent.eventName }}</h2>
            <div class="detail-facts">
              <span><b>地区</b>{{ detailEvent.region || '全球' }}</span>
              <span><b>开始</b>{{ formatTime(detailEvent.startTime) }}</span>
              <span><b>结束</b>{{ formatTime(detailEvent.endTime) }}</span>
              <span><b>更新</b>{{ formatTime(detailEvent.updateTime || detailEvent.latestUpdateTime) }}</span>
            </div>
            <p v-if="detailEvent.imageCaption" class="detail-caption">{{ detailEvent.imageCaption }} · {{ detailEvent.imageCredit || '图片来源' }}</p>
          </div>
        </div>

        <section class="detail-section">
          <h3>事件背景</h3>
          <div class="detail-paragraphs"><p v-for="(item, index) in detailBackgroundParagraphs" :key="index">{{ item }}</p><p v-if="!detailBackgroundParagraphs.length">暂无事件背景</p></div>
        </section>
        <section class="detail-section">
          <h3>最新进展</h3>
          <div class="detail-paragraphs"><p v-for="(item, index) in detailProgressParagraphs" :key="index">{{ item }}</p><p v-if="!detailProgressParagraphs.length">暂无最新进展</p></div>
        </section>

        <section class="detail-section">
          <div class="section-title-row"><h3>关联新闻</h3><small>{{ detailEvent.newsList?.length || 0 }} 条已发布报道</small></div>
          <el-empty v-if="!detailEvent.newsList?.length" description="暂无关联新闻" :image-size="55" />
          <div v-else class="related-news-grid">
            <button v-for="item in detailEvent.newsList" :key="item.id" type="button" @click="goRelatedNews(item.id)">
              <img :src="versionedImage(item.coverImage || FALLBACK_IMAGE)" :alt="item.title" @error="imageFallback" />
              <div><span>{{ item.categoryName || '新闻' }} · {{ formatTime(item.publishTime) }}</span><strong>{{ item.title }}</strong><p>{{ item.summary || '点击查看完整新闻' }}</p></div>
            </button>
          </div>
        </section>

        <div class="detail-two-columns">
          <section class="detail-section">
            <div class="section-title-row"><h3>事件时间线</h3><small>{{ detailTimeline.length }} 个节点</small></div>
            <el-empty v-if="!detailTimeline.length" description="暂无时间线节点" :image-size="55" />
            <div v-else class="event-detail-timeline">
              <article v-for="(node, index) in detailTimeline" :key="node.id || index">
                <span class="timeline-dot">{{ String(index + 1).padStart(2, '0') }}</span>
                <div><small>{{ formatTime(node.eventTime || node.publishTime) }} · {{ timelineTypeText(node.nodeType) }}</small><strong>{{ node.title || node.newsTitle }}</strong><p>{{ node.description || node.summary || '暂无节点说明' }}</p><button v-if="node.relatedNewsId || node.newsId" type="button" @click="goRelatedNews(node.relatedNewsId || node.newsId)">查看关联新闻 →</button></div>
              </article>
            </div>
          </section>
          <section class="detail-section">
            <div class="section-title-row"><h3>关联主体</h3><small>{{ detailEvent.participants?.length || 0 }} 个</small></div>
            <el-empty v-if="!detailEvent.participants?.length" description="暂无关联主体" :image-size="55" />
            <div v-else class="participant-detail-list">
              <article v-for="item in detailEvent.participants" :key="item.id">
                <span>{{ participantTypeText(item.participantType || item.type) }}</span>
                <div><strong>{{ item.participantName || item.name }}</strong><small>{{ item.roleDesc || item.role || '相关主体' }}</small><p>{{ item.stance || '暂无公开立场说明' }}</p></div>
              </article>
            </div>
          </section>
        </div>
      </div>
      <template #footer><div v-if="detailEvent" class="detail-drawer-footer"><el-button @click="detailVisible=false">关闭</el-button><el-button type="primary" @click="editEventFromDetail">编辑事件</el-button></div></template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEventList, getEventDetail, createEvent, updateEvent, deleteEvent } from '@/api/event'
import { DEMO_IMAGES, FALLBACK_IMAGE, imageFallback, versionedImage } from '@/utils/demoImages'
import { EVENT_STATUS_OPTIONS, eventStatusMeta } from '@/utils/eventStatus'

const demoImages = DEMO_IMAGES
const route = useRoute()
const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const list = ref([])

const query = reactive({
  keyword: typeof route.query.keyword === 'string' ? route.query.keyword : '',
  region: typeof route.query.region === 'string' ? route.query.region : '',
  status: typeof route.query.status === 'string' ? route.query.status : '',
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailEvent = ref(null)
const detailBackgroundParagraphs = computed(() => splitParagraphs(detailEvent.value?.description))
const detailProgressParagraphs = computed(() => splitParagraphs(detailEvent.value?.latestProgress))
const detailTimeline = computed(() => {
  if (detailEvent.value?.timeline?.length) return detailEvent.value.timeline
  return (detailEvent.value?.newsList || []).map((item) => ({
    id: 'news-' + item.id, newsId: item.id, title: item.title, description: item.summary,
    eventTime: item.publishTime, nodeType: 'progress', relatedNewsId: item.id,
  }))
})

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  eventName: '',
  eventType: '',
  region: '',
  description: '',
  latestProgress: '',
  coverImage: '',
  imageCaption: '',
  imageCredit: '',
  focusLevel: 'normal',
  status: 'tracking',
  startTime: '',
  endTime: '',
})

const rules = {
  eventName: [{ required: true, message: '请输入事件名称', trigger: 'blur' }],
}

const focusMap = {
  normal: { text: '普通关注', type: 'info' },
  watch: { text: '重点关注', type: 'warning' },
  high: { text: '高度关注', type: 'danger' },
}

function focusText(level) {
  return focusMap[level]?.text || level
}

function focusTagType(level) {
  return focusMap[level]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function splitParagraphs(value) {
  return String(value || '').split(/\r?\n+\s*/).map((item) => item.trim()).filter(Boolean)
}

function timelineTypeText(type) {
  return { background: '背景', progress: '进展', response: '响应', impact: '影响' }[type] || '进展'
}

function participantTypeText(type) {
  return { country: '国家', org: '机构', person: '人物' }[type] || '主体'
}

function syncEventQuery(detailId = null) {
  const params = {}
  if (query.keyword.trim()) params.keyword = query.keyword.trim()
  if (query.region.trim()) params.region = query.region.trim()
  if (query.status) params.status = query.status
  if (detailId) params.detail = detailId
  router.replace({ path: '/admin/events', query: params })
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getEventList({
      keyword: query.keyword.trim() || undefined,
      region: query.region.trim() || undefined,
      status: query.status || undefined,
    })
    list.value = res.result || []
  } catch (e) {
    list.value = []
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  syncEventQuery()
  fetchList()
}

function handleReset() {
  query.keyword = ''
  query.region = ''
  query.status = ''
  syncEventQuery()
  fetchList()
}

function resetForm() {
  form.eventName = ''
  form.eventType = ''
  form.region = ''
  form.description = ''
  form.latestProgress = ''
  form.coverImage = ''
  form.imageCaption = ''
  form.imageCredit = ''
  form.focusLevel = 'normal'
  form.status = 'tracking'
  form.startTime = ''
  form.endTime = ''
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.eventName = row.eventName || ''
  form.eventType = row.eventType || ''
  form.region = row.region || ''
  form.description = row.description || ''
  form.latestProgress = row.latestProgress || ''
  form.coverImage = row.coverImage || ''
  form.imageCaption = row.imageCaption || ''
  form.imageCredit = row.imageCredit || ''
  form.focusLevel = row.focusLevel || 'normal'
  form.status = row.status || 'tracking'
  form.startTime = row.startTime ? String(row.startTime).replace('T', ' ').slice(0, 19) : ''
  form.endTime = row.endTime ? String(row.endTime).replace('T', ' ').slice(0, 19) : ''
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      eventName: form.eventName.trim(),
      eventType: form.eventType.trim(),
      region: form.region.trim(),
      description: form.description.trim(),
      latestProgress: form.latestProgress.trim(),
      coverImage: form.coverImage,
      imageCaption: form.imageCaption,
      imageCredit: form.imageCredit,
      focusLevel: form.focusLevel,
      status: form.status,
      startTime: form.startTime || null,
      endTime: form.endTime || null,
    }
    if (editingId.value) {
      await updateEvent(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createEvent(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    // 错误提示由 Axios 拦截器统一处理
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除事件《${row.eventName}》？删除后不可恢复。`, '删除事件', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteEvent(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    // 错误提示由 Axios 拦截器统一处理
  }
}

async function openEventDetail(row) {
  if (!row?.id) return
  detailEvent.value = { ...row }
  detailVisible.value = true
  detailLoading.value = true
  syncEventQuery(row.id)
  try {
    const res = await getEventDetail(row.id)
    detailEvent.value = { ...row, ...(res.result || {}) }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '事件详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

function goRelatedNews(newsId) {
  if (newsId) router.push(`/news/${newsId}`)
}

function editEventFromDetail() {
  if (!detailEvent.value) return
  const row = detailEvent.value
  detailVisible.value = false
  openEdit(row)
}

function handleDetailClosed() {
  if (String(route.query.detail || '')) syncEventQuery()
}

onMounted(async () => {
  await fetchList()
  const detailId = Number(route.query.detail)
  if (Number.isFinite(detailId) && detailId > 0) {
    const row = list.value.find((item) => Number(item.id) === detailId) || { id: detailId, eventName: '事件详情' }
    await openEventDetail(row)
  }
})
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.error-alert {
  margin-bottom: 16px;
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
  height: 130px;
  object-fit: cover;
  border-radius: 6px;
  background: #eef3f9;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 6px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
}
.plain-title-link { max-width: 100%; padding: 0 0 2px; border: 0; background-color: transparent; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; font: inherit; font-weight: inherit; line-height: 1.55; text-align: left; cursor: pointer; transition: color .18s, background-size .18s; }
.plain-title-link:hover { color: #475569; background-size: 100% 1px; }
:global(.admin-drawer-below-topbar) { top: 64px !important; height: calc(100% - 64px) !important; }
.event-detail-drawer { min-height: 300px; padding: 0 4px 10px; color: #334155; }
.detail-hero { display: grid; grid-template-columns: minmax(260px, 38%) minmax(0, 1fr); gap: 18px; padding: 14px; border: 1px solid #dbe4ef; border-radius: 12px; background: #f8fafc; }
.detail-hero img { width: 100%; height: 220px; border-radius: 9px; object-fit: cover; background: #e2e8f0; }
.detail-hero-copy { display: flex; flex-direction: column; justify-content: center; }
.detail-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.detail-hero h2 { margin: 10px 0 11px; color: #172b45; font-size: 24px; line-height: 1.4; }
.detail-facts { display: flex; flex-wrap: wrap; gap: 7px 16px; color: #475569; font-size: 12px; }
.detail-facts b { margin-right: 5px; color: #94a3b8; font-weight: 500; }
.detail-caption { margin: 11px 0 0; color: #94a3b8; font-size: 11px; }
.detail-section { margin-top: 15px; padding: 15px 16px; border: 1px solid #dbe4ef; border-radius: 11px; background: #fff; }
.detail-section h3 { margin: 0 0 10px; padding-left: 9px; border-left: 3px solid #2563eb; color: #1e3a5f; font-size: 16px; }
.detail-paragraphs p { margin: 0 0 10px; color: #42526b; font-size: 14px; line-height: 1.9; text-indent: 2em; }
.detail-paragraphs p:last-child { margin-bottom: 0; }
.section-title-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 10px; }
.section-title-row h3 { margin: 0; }
.section-title-row small { color: #94a3b8; font-size: 11px; }
.related-news-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 10px; }
.related-news-grid button { display: flex; gap: 10px; padding: 9px; border: 1px solid #dbe4ef; border-radius: 9px; background: #fbfdff; text-align: left; cursor: pointer; }
.related-news-grid button:hover { border-color: #94a3b8; background: #f8fafc; }
.related-news-grid img { flex-shrink: 0; width: 124px; height: 78px; border-radius: 7px; object-fit: cover; background: #e2e8f0; }
.related-news-grid button > div { min-width: 0; }
.related-news-grid span { color: #94a3b8; font-size: 10px; }
.related-news-grid strong { display: block; margin: 3px 0; color: #334155; font-size: 13px; line-height: 1.5; }
.related-news-grid p { margin: 0; color: #64748b; font-size: 11px; line-height: 1.5; }
.detail-two-columns { display: grid; grid-template-columns: minmax(0,1.45fr) minmax(280px,.75fr); gap: 14px; }
.event-detail-timeline article { display: grid; grid-template-columns: 34px minmax(0,1fr); gap: 9px; padding-bottom: 12px; }
.timeline-dot { width: 30px; height: 30px; border-radius: 9px; display: grid; place-items: center; color: #fff; background: #2563eb; font-size: 10px; font-weight: 800; }
.event-detail-timeline small { color: #94a3b8; font-size: 10px; }
.event-detail-timeline strong { display: block; margin-top: 2px; color: #334155; font-size: 13px; }
.event-detail-timeline p { margin: 4px 0; color: #64748b; font-size: 12px; line-height: 1.65; }
.event-detail-timeline button { padding: 0; border: 0; background: transparent; color: #475569; font-size: 11px; cursor: pointer; }
.event-detail-timeline button:hover { text-decoration: underline; }
.participant-detail-list { display: flex; flex-direction: column; gap: 8px; }
.participant-detail-list article { display: flex; gap: 9px; padding: 10px; border: 1px solid #e2e8f0; border-radius: 9px; background: #f8fafc; }
.participant-detail-list article > span { flex-shrink: 0; height: 22px; padding: 3px 6px; border-radius: 5px; background: #e2e8f0; color: #475569; font-size: 10px; }
.participant-detail-list strong { display: block; color: #334155; font-size: 12px; }
.participant-detail-list small { display: block; margin-top: 2px; color: #64748b; font-size: 10px; }
.participant-detail-list p { margin: 5px 0 0; color: #64748b; font-size: 11px; line-height: 1.6; }
.detail-drawer-footer { display: flex; justify-content: flex-end; gap: 8px; }
@media (max-width: 900px) { .detail-hero, .detail-two-columns { grid-template-columns: 1fr; } .related-news-grid { grid-template-columns: 1fr; } }
</style>
