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
        <el-table-column label="事件名称" min-width="240"><template #default="{ row }"><ExpandableText :text="row.eventName" :lines="2" /></template></el-table-column>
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
          <img :src="form.coverImage" alt="事件封面预览" @error="imageFallback" />
          <span>事件封面预览</span>
        </div>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="图注" prop="imageCaption">
              <el-input v-model="form.imageCaption" placeholder="统一标注示意图" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图片署名" prop="imageCredit">
              <el-input v-model="form.imageCredit" placeholder="如：新华社发、资料图片" />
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEventList, createEvent, updateEvent, deleteEvent } from '@/api/event'
import { DEMO_IMAGES, imageFallback } from '@/utils/demoImages'
import { EVENT_STATUS_OPTIONS, eventStatusMeta } from '@/utils/eventStatus'
import ExpandableText from '@/components/ExpandableText.vue'

const demoImages = DEMO_IMAGES
const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const list = ref([])

const query = reactive({
  keyword: '',
  region: '',
  status: '',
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
  imageCredit: '资料图片',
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
  fetchList()
}

function handleReset() {
  query.keyword = ''
  query.region = ''
  query.status = ''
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
  form.imageCredit = '资料图片'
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
  form.imageCredit = row.imageCredit || '资料图片'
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

onMounted(fetchList)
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
</style>
