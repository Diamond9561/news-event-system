<template>
  <div class="editor-workbench">
    <el-alert
      v-if="errorMessage"
      :title="`加载失败：${errorMessage}`"
      type="error"
      show-icon
      :closable="false"
      class="error-alert"
    />

    <div class="workbench-head">
      <div>
        <h2>采编工作台</h2>
        <p>管理自己的稿件、查看待修改内容，并支持批量导入新闻草稿。</p>
      </div>
      <div class="workbench-actions">
        <el-button type="primary" @click="router.push('/admin/news?create=1')">新建新闻</el-button>
        <el-button @click="importVisible = true">批量导入</el-button>
      </div>
    </div>

    <el-row :gutter="16" class="stat-row" v-loading="statsLoading">
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">草稿</div>
          <div class="stat-value">{{ stats.draftCount ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card pending">
          <div class="stat-label">待审</div>
          <div class="stat-value">{{ stats.pendingCount ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card rejected">
          <div class="stat-label">被驳回</div>
          <div class="stat-value">{{ stats.rejectedCount ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card published">
          <div class="stat-label">已发布</div>
          <div class="stat-value">{{ stats.publishedCount ?? 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="reject-card">
      <template #header>
        <div class="card-head">
          <span>待修改列表</span>
          <el-button link type="primary" @click="router.push('/admin/news')">查看全部新闻</el-button>
        </div>
      </template>

      <el-table v-loading="listLoading" :data="rejectedList" border stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="标题" min-width="280"><template #default="{ row }"><ExpandableText :text="row.title" :lines="2" /></template></el-table-column>
        <el-table-column prop="categoryName" label="分类" width="90" />
        <el-table-column prop="sourceName" label="信源" width="120" />
        <el-table-column label="最近修改" width="160">
          <template #default="{ row }">{{ formatTime(row.updateTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" plain @click="router.push(`/admin/news?edit=${row.id}`)">
              修改并重提
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :description="listLoading ? '正在加载...' : '暂无待修改稿件'" />
        </template>
      </el-table>
    </el-card>

    <NewsImportDialog v-model="importVisible" @imported="handleImported" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getNewsPage } from '@/api/news'
import { getEditorStats } from '@/api/editor'
import { useUserStore } from '@/stores/user'
import NewsImportDialog from '@/components/NewsImportDialog.vue'
import ExpandableText from '@/components/ExpandableText.vue'

const router = useRouter()
const userStore = useUserStore()

const statsLoading = ref(false)
const listLoading = ref(false)
const errorMessage = ref('')
const importVisible = ref(false)
const rejectedList = ref([])

const stats = reactive({
  draftCount: 0,
  pendingCount: 0,
  rejectedCount: 0,
  publishedCount: 0,
  offlineCount: 0,
})

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchStats() {
  statsLoading.value = true
  errorMessage.value = ''
  try {
    const res = await getEditorStats()
    Object.assign(stats, res.result || {})
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '请求失败'
  } finally {
    statsLoading.value = false
  }
}

async function fetchRejected() {
  listLoading.value = true
  try {
    const res = await getNewsPage({ pageNum: 1, pageSize: 200, status: 'rejected' })
    const records = res.result?.records || []
    rejectedList.value = records.filter(
      (item) => Number(item.createBy) === Number(userStore.userInfo?.id)
    )
  } catch (e) {
    rejectedList.value = []
  } finally {
    listLoading.value = false
  }
}

function handleImported() {
  fetchStats()
  fetchRejected()
}

onMounted(() => {
  fetchStats()
  fetchRejected()
})
</script>

<style scoped>
.editor-workbench {
  min-height: 360px;
}

.error-alert {
  margin-bottom: 16px;
}

.workbench-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.workbench-head h2 {
  margin: 0 0 6px;
  color: #1f4e79;
  font-size: 20px;
}

.workbench-head p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.workbench-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.stat-card {
  margin-bottom: 16px;
  border-radius: 8px;
  border-left: 4px solid #1f4e79;
}

.stat-card.pending {
  border-left-color: #bf8f00;
}

.stat-card.rejected {
  border-left-color: #c00000;
}

.stat-card.published {
  border-left-color: #548235;
}

.stat-label {
  margin-bottom: 8px;
  color: #909399;
  font-size: 13px;
}

.stat-value {
  color: #1f4e79;
  font-size: 28px;
  font-weight: 700;
}

.reject-card {
  border-radius: 8px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #1f4e79;
  font-weight: 600;
}

@media (max-width: 760px) {
  .workbench-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
