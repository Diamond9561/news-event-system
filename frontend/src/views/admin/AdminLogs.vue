<template>
  <div class="admin-page">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="动作">
          <el-select v-model="query.action" clearable placeholder="全部" style="width: 160px">
            <el-option
              v-for="item in actionOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="操作人、对象或详情"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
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
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column label="动作" width="120">
          <template #default="{ row }">
            <el-tag :type="actionTagType(row.action)" size="small" effect="plain">
              {{ actionText(row.action) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="对象" min-width="260">
          <template #default="{ row }"><ExpandableText :text="objectText(row)" :lines="2" /></template>
        </el-table-column>
        <el-table-column label="详情" min-width="250"><template #default="{ row }"><ExpandableText :text="row.detail" :lines="2" /></template></el-table-column>
        <template #empty>
          <el-empty :description="loading ? '正在加载...' : '暂无操作日志'" />
        </template>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="handleSizeChange"
          @current-change="fetchLogs"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getLogs } from '@/api/logs'
import ExpandableText from '@/components/ExpandableText.vue'

const loading = ref(false)
const errorMessage = ref('')
const list = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  action: '',
  keyword: '',
})

const actionOptions = [
  { value: 'LOGIN', label: '登录' },
  { value: 'NEWS_SUBMIT', label: '提交审核' },
  { value: 'REVIEW_APPROVE', label: '审核通过' },
  { value: 'REVIEW_REJECT', label: '审核驳回' },
  { value: 'NEWS_PUBLISH', label: '发布' },
  { value: 'NEWS_OFFLINE', label: '下线' },
]

const actionMap = {
  LOGIN: { text: '登录', type: 'info' },
  NEWS_SUBMIT: { text: '提交审核', type: 'primary' },
  REVIEW_APPROVE: { text: '审核通过', type: 'success' },
  REVIEW_REJECT: { text: '审核驳回', type: 'danger' },
  NEWS_PUBLISH: { text: '发布', type: 'success' },
  NEWS_OFFLINE: { text: '下线', type: 'warning' },
}

function actionText(action) {
  return actionMap[action]?.text || action
}

function actionTagType(action) {
  return actionMap[action]?.type || 'info'
}

function objectText(row) {
  const typeMap = { NEWS: '新闻', USER: '用户' }
  const type = typeMap[row.targetType] || row.targetType || '对象'
  if (row.targetId && row.targetName) return `${type} #${row.targetId} ${row.targetName}`
  if (row.targetName) return `${type} ${row.targetName}`
  if (row.targetId) return `${type} #${row.targetId}`
  return '-'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

async function fetchLogs() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getLogs({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      action: query.action || undefined,
      keyword: query.keyword.trim() || undefined,
    })
    const data = res.result || {}
    list.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    list.value = []
    total.value = 0
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchLogs()
}

function handleReset() {
  query.action = ''
  query.keyword = ''
  query.pageNum = 1
  fetchLogs()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchLogs()
}

onMounted(fetchLogs)
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}

.error-alert {
  margin-bottom: 16px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
