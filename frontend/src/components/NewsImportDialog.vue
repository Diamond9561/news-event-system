<template>
  <el-dialog
    :model-value="modelValue"
    title="批量导入新闻（CSV）"
    width="880px"
    destroy-on-close
    @update:model-value="handleVisibleChange"
  >
    <div class="import-actions">
      <el-button :loading="templateLoading" @click="downloadTemplate">下载 CSV 模板</el-button>
      <el-upload
        v-model:file-list="fileList"
        :auto-upload="false"
        :limit="1"
        accept=".csv,text/csv"
        :on-change="handleFileChange"
        :on-remove="handleRemove"
        :on-exceed="handleExceed"
      >
        <el-button type="primary" plain>选择 CSV 文件</el-button>
      </el-upload>
      <span v-if="file" class="file-name">{{ file.name }}</span>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="import-tip"
      title="导入说明"
      description="请先下载模板；详细介绍用 || 分隔段落，要点摘录用 | 分隔，标签用 | 分隔。导入新闻默认为草稿，重复的原文链接会被跳过，缺少必填项或引用不存在的分类/信源/事件会标记为失败。"
    />

    <el-alert
      v-if="errorMessage"
      :title="errorMessage"
      type="error"
      show-icon
      :closable="false"
      class="import-error"
    />

    <div v-if="report" class="report-summary">
      <div class="summary-item">
        <span>总行数</span>
        <strong>{{ report.totalRows }}</strong>
      </div>
      <div class="summary-item">
        <span>校验通过</span>
        <strong>{{ report.validCount }}</strong>
      </div>
      <div class="summary-item">
        <span>重复</span>
        <strong>{{ report.duplicateCount }}</strong>
      </div>
      <div class="summary-item">
        <span>无效</span>
        <strong>{{ report.invalidCount }}</strong>
      </div>
      <div class="summary-item success">
        <span>已导入</span>
        <strong>{{ report.importedCount }}</strong>
      </div>
    </div>

    <el-table
      v-if="report"
      :data="report.rows"
      border
      stripe
      max-height="350"
      class="import-table"
      @row-click="toggleRowExpanded"
    >
      <el-table-column prop="rowNumber" label="行号" width="70" />
      <el-table-column label="标题" min-width="190"><template #default="{ row }"><ExpandableText :text="row.title" :lines="2" /></template></el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small" effect="plain">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="说明" min-width="250">
        <template #default="{ row }">
          <div class="import-message-cell" :class="{ expanded: isRowExpanded(row) }" @click.stop="toggleRowExpanded(row)">
            <span :class="{ clamped: !isRowExpanded(row) }">{{ row.message || '—' }}</span>
            <button v-if="String(row.message || '').length > 34" type="button">{{ isRowExpanded(row) ? '收起 ▴' : '展开全文 ▾' }}</button>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="原文链接" min-width="250"><template #default="{ row }"><a :href="row.sourceUrl" target="_blank" rel="noopener noreferrer" class="import-url">{{ row.sourceUrl }}</a></template></el-table-column>
    </el-table>

    <template #footer>
      <el-button @click="handleVisibleChange(false)">关闭</el-button>
      <el-button :disabled="!file" :loading="previewLoading" @click="handlePreview">
        预览校验
      </el-button>
      <el-button
        type="primary"
        :disabled="!canImport"
        :loading="importLoading"
        @click="handleImport"
      >
        导入有效行
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { previewNewsImport, commitNewsImport } from '@/api/editor'
import ExpandableText from '@/components/ExpandableText.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'imported'])

const fileList = ref([])
const file = ref(null)
const report = ref(null)
const mode = ref('preview')
const previewLoading = ref(false)
const importLoading = ref(false)
const templateLoading = ref(false)
const errorMessage = ref('')
const expandedRowKeys = ref(new Set())

function rowKey(row) { return `${row.rowNumber ?? ''}-${row.title ?? ''}-${row.sourceUrl ?? ''}` }
function isRowExpanded(row) { return expandedRowKeys.value.has(rowKey(row)) }
function toggleRowExpanded(row) {
  const next = new Set(expandedRowKeys.value)
  const key = rowKey(row)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  expandedRowKeys.value = next
}

const canImport = computed(() =>
  Boolean(file.value && report.value && mode.value === 'preview' && report.value.validCount > 0)
)

const statusTextMap = {
  valid: '校验通过',
  duplicate: '重复',
  invalid: '无效',
  imported: '导入成功',
  failed: '导入失败',
}

const statusTagMap = {
  valid: 'success',
  duplicate: 'warning',
  invalid: 'danger',
  imported: 'success',
  failed: 'danger',
}

function statusText(status) {
  return statusTextMap[status] || status
}

function statusTagType(status) {
  return statusTagMap[status] || 'info'
}

function resetState() {
  fileList.value = []
  file.value = null
  report.value = null
  mode.value = 'preview'
  errorMessage.value = ''
  expandedRowKeys.value = new Set()
}

function handleVisibleChange(value) {
  emit('update:modelValue', value)
}

function handleFileChange(uploadFile) {
  const raw = uploadFile?.raw
  if (!raw) return
  if (!raw.name.toLowerCase().endsWith('.csv')) {
    ElMessage.error('请选择 .csv 文件')
    fileList.value = []
    file.value = null
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.error('CSV 文件不能超过 5MB')
    fileList.value = []
    file.value = null
    return
  }
  file.value = raw
  report.value = null
  mode.value = 'preview'
  errorMessage.value = ''
}

function handleRemove() {
  file.value = null
  report.value = null
  mode.value = 'preview'
  errorMessage.value = ''
}

function handleExceed() {
  ElMessage.warning('一次只能选择一个 CSV 文件，请先移除当前文件')
}

async function readError(e) {
  return e?.response?.data?.message || e?.message || '请求失败'
}

async function handlePreview() {
  if (!file.value) return
  previewLoading.value = true
  errorMessage.value = ''
  try {
    const res = await previewNewsImport(file.value)
    report.value = res.result
    mode.value = 'preview'
  } catch (e) {
    report.value = null
    errorMessage.value = await readError(e)
  } finally {
    previewLoading.value = false
  }
}

async function handleImport() {
  if (!file.value) return
  importLoading.value = true
  errorMessage.value = ''
  try {
    const res = await commitNewsImport(file.value)
    report.value = res.result
    mode.value = 'import'
    ElMessage.success(`导入完成，本次成功导入 ${res.result.importedCount} 条草稿`)
    emit('imported')
  } catch (e) {
    errorMessage.value = await readError(e)
  } finally {
    importLoading.value = false
  }
}

async function downloadTemplate() {
  templateLoading.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await fetch('/api/editor/news/import/template', {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    })
    if (!response.ok) {
      throw new Error(`下载失败（${response.status}）`)
    }
    const blob = await response.blob()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '新闻批量导入模板.csv'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
    ElMessage.success('模板已下载')
  } catch (e) {
    ElMessage.error(e.message || '模板下载失败')
  } finally {
    templateLoading.value = false
  }
}

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) resetState()
  }
)
</script>

<style scoped>
.import-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 14px;
}

.file-name {
  color: #606266;
  font-size: 13px;
}

.import-tip {
  margin-bottom: 14px;
}

.import-error {
  margin-bottom: 14px;
}

.report-summary {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 14px;
}

.summary-item {
  padding: 10px 12px;
  border-radius: 8px;
  background: #f5f8fc;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}

.summary-item strong {
  color: #1f4e79;
  font-size: 22px;
}

.summary-item.success strong {
  color: #548235;
}

.import-table {
  border-radius: 8px;
}
.import-message-cell { cursor: pointer; }
.import-message-cell span { display: block; white-space: pre-wrap; word-break: break-word; }
.import-message-cell span.clamped { display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; }
.import-message-cell button { margin-top: 3px; padding: 0; border: 0; background: transparent; color: #2563eb; font-size: 11px; font-weight: 600; cursor: pointer; }
.import-message-cell.expanded { padding: 5px 7px; border-radius: 6px; background: #eff6ff; }
.import-url { color: #2563eb; text-decoration: none; word-break: break-all; }
.import-url:hover { text-decoration: underline; }

@media (max-width: 760px) {
  .report-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
