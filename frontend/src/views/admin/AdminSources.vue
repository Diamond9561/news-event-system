<template>
  <div class="admin-page">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="信源名称">
          <el-input
            v-model="query.keyword"
            placeholder="输入信源名称"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
        <el-form-item style="margin-left: auto">
          <el-button type="primary" @click="openCreate">新增信源</el-button>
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
        <el-table-column label="信源名称" min-width="200"><template #default="{ row }"><ExpandableText :text="row.sourceName" :lines="2" /></template></el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ sourceTypeText(row.sourceType) }}</template>
        </el-table-column>
        <el-table-column label="主页" min-width="240">
          <template #default="{ row }">
            <el-link
              v-if="row.homepage"
              :href="row.homepage"
              target="_blank"
              rel="noopener noreferrer"
              type="primary"
            >
              {{ row.homepage }}
            </el-link>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="信任级别" width="110">
          <template #default="{ row }">
            <el-tag :type="trustTagType(row.trustLevel)" size="small" effect="plain">
              {{ trustText(row.trustLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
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
          <el-empty :description="loading ? '正在加载...' : '暂无信源数据'" />
        </template>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑信源' : '新增信源'"
      width="620px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="信源名称" prop="sourceName">
          <el-input v-model="form.sourceName" placeholder="请输入信源名称" />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="类型" prop="sourceType">
              <el-select v-model="form.sourceType" clearable placeholder="选择类型" style="width: 100%">
                <el-option label="官方媒体" value="official" />
                <el-option label="媒体" value="media" />
                <el-option label="通讯社" value="agency" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="信任级别" prop="trustLevel">
              <el-select v-model="form.trustLevel" style="width: 100%">
                <el-option label="普通" value="normal" />
                <el-option label="关注" value="watch" />
                <el-option label="高" value="high" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="主页" prop="homepage">
          <el-input v-model="form.homepage" placeholder="选填，https://..." />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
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
import { getSourceList, createSource, updateSource, deleteSource } from '@/api/source'
import ExpandableText from '@/components/ExpandableText.vue'

const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const list = ref([])

const query = reactive({
  keyword: '',
  status: '',
})

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  sourceName: '',
  sourceType: '',
  homepage: '',
  trustLevel: 'normal',
  status: 1,
})

const rules = {
  sourceName: [{ required: true, message: '请输入信源名称', trigger: 'blur' }],
  homepage: [
    {
      validator: (rule, value, callback) => {
        if (!value) return callback()
        if (!/^https?:\/\/.+/.test(value)) {
          return callback(new Error('请输入 http:// 或 https:// 开头的地址'))
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

const sourceTypeMap = {
  official: '官方媒体',
  media: '媒体',
  agency: '通讯社',
}

const trustMap = {
  normal: { text: '普通', type: 'info' },
  watch: { text: '关注', type: 'warning' },
  high: { text: '高', type: 'danger' },
}

function sourceTypeText(type) {
  return sourceTypeMap[type] || type || '-'
}

function trustText(level) {
  return trustMap[level]?.text || level
}

function trustTagType(level) {
  return trustMap[level]?.type || 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getSourceList({
      keyword: query.keyword.trim() || undefined,
      status: query.status === '' ? undefined : query.status,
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
  query.status = ''
  fetchList()
}

function resetForm() {
  form.sourceName = ''
  form.sourceType = ''
  form.homepage = ''
  form.trustLevel = 'normal'
  form.status = 1
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.sourceName = row.sourceName || ''
  form.sourceType = row.sourceType || ''
  form.homepage = row.homepage || ''
  form.trustLevel = row.trustLevel || 'normal'
  form.status = row.status === 0 ? 0 : 1
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      sourceName: form.sourceName.trim(),
      sourceType: form.sourceType || null,
      homepage: form.homepage.trim() || null,
      trustLevel: form.trustLevel,
      status: form.status,
    }
    if (editingId.value) {
      await updateSource(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createSource(payload)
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
    await ElMessageBox.confirm(`确认删除信源《${row.sourceName}》？删除后不可恢复。`, '删除信源', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteSource(row.id)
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

.action-buttons {
  display: flex;
  align-items: center;
  gap: 6px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
}
</style>
