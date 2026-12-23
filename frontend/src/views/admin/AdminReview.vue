<template>
  <div class="admin-review">
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="待审核" name="pending">
        <el-card shadow="never">
          <el-table v-loading="pendingLoading" :data="pendingList" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
            <el-table-column prop="sourceName" label="信源" width="120" />
            <el-table-column prop="eventName" label="关联事件" width="160" show-overflow-tooltip />
            <el-table-column prop="region" label="地区" width="90" />
            <el-table-column label="操作" width="260" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="success" plain @click="handleApprove(row)">通过</el-button>
                <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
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
            <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
            <el-table-column prop="sourceName" label="信源" width="120" />
            <el-table-column prop="eventName" label="关联事件" width="160" show-overflow-tooltip />
            <el-table-column label="发布时间" width="160">
              <template #default="{ row }">{{ formatTime(row.publishTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="warning" plain @click="handleOffline(row)">下线</el-button>
                <el-button size="small" @click="openRecords(row.id)">审核记录</el-button>
              </template>
            </el-table-column>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getPendingList,
  approveNews,
  rejectNews,
  offlineNews,
  getReviewRecords,
} from '@/api/review'
import { getNewsPage } from '@/api/news'

const activeTab = ref('pending')

const pendingLoading = ref(false)
const pendingList = ref([])

const publishedLoading = ref(false)
const publishedList = ref([])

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

async function fetchPending() {
  pendingLoading.value = true
  try {
    const res = await getPendingList()
    pendingList.value = res.result || []
  } finally {
    pendingLoading.value = false
  }
}

async function fetchPublished() {
  publishedLoading.value = true
  try {
    const res = await getNewsPage({ pageNum: 1, pageSize: 100, status: 'published' })
    publishedList.value = res.result?.records || []
  } finally {
    publishedLoading.value = false
  }
}

function handleTabChange(name) {
  if (name === 'pending') fetchPending()
  if (name === 'published') fetchPublished()
}

async function handleApprove(row) {
  await ElMessageBox.confirm(`确认通过《${row.title}》？`, '审核通过', { type: 'success' })
  await approveNews(row.id)
  ElMessage.success('审核通过')
  fetchPending()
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
  } finally {
    rejectLoading.value = false
  }
}

async function handleOffline(row) {
  await ElMessageBox.confirm(`确认下线《${row.title}》？`, '下线新闻', { type: 'warning' })
  await offlineNews(row.id, { comment: '审核台下线' })
  ElMessage.success('已下线')
  fetchPublished()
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

onMounted(fetchPending)
</script>

<style scoped>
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
</style>