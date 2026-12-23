<template>
  <div class="admin-page">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="用户名或真实姓名"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.roleId" clearable placeholder="全部" style="width: 150px">
            <el-option
              v-for="role in roles"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
        <el-form-item style="margin-left: auto">
          <el-button type="primary" @click="openCreate">新增用户</el-button>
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
        <el-table-column prop="username" label="用户名" min-width="130" />
        <el-table-column prop="realName" label="真实姓名" min-width="130" />
        <el-table-column label="角色" width="140">
          <template #default="{ row }">{{ row.roleName || row.roleCode || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small" effect="plain">
              {{ row.status === 1 ? '启用' : '禁用' }}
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
              <el-tooltip
                :disabled="row.id !== currentUserId"
                content="不能删除当前登录账号"
                placement="top"
              >
                <span>
                  <el-button
                    size="small"
                    type="danger"
                    plain
                    :disabled="row.id === currentUserId"
                    @click="handleDelete(row)"
                  >
                    删除
                  </el-button>
                </span>
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :description="loading ? '正在加载...' : '暂无用户数据'" />
        </template>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑用户' : '新增用户'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!editingId" placeholder="3-32 位用户名" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="editingId ? '不修改请留空' : '6-32 位密码'"
          />
        </el-form-item>

        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="选填" />
        </el-form-item>

        <el-form-item label="角色" prop="roleId">
          <el-select v-model="form.roleId" :disabled="editingSelf" placeholder="选择角色" style="width: 100%">
            <el-option
              v-for="role in roles"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" :disabled="editingSelf" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getUsers,
  getRoles,
  createUser,
  updateUser,
  deleteUser,
} from '@/api/users'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const currentUserId = computed(() => userStore.userInfo?.id)

const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const list = ref([])
const roles = ref([])

const query = reactive({
  keyword: '',
  roleId: '',
  status: '',
})

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref()

const form = reactive({
  username: '',
  password: '',
  realName: '',
  roleId: null,
  status: 1,
})

const editingSelf = computed(
  () => editingId.value != null && editingId.value === currentUserId.value
)

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度 3-32 位', trigger: 'blur' },
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (!editingId.value && !value) {
          return callback(new Error('请输入密码'))
        }
        if (value && (value.length < 6 || value.length > 32)) {
          return callback(new Error('密码长度 6-32 位'))
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }],
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchRoles() {
  try {
    const res = await getRoles()
    roles.value = res.result || []
  } catch (e) {
    errorMessage.value = e.response?.data?.message || e.message || '角色加载失败'
  }
}

async function fetchList() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getUsers({
      keyword: query.keyword.trim() || undefined,
      roleId: query.roleId === '' ? undefined : query.roleId,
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
  query.roleId = ''
  query.status = ''
  fetchList()
}

function resetForm() {
  form.username = ''
  form.password = ''
  form.realName = ''
  form.roleId = null
  form.status = 1
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.username = row.username || ''
  form.password = ''
  form.realName = row.realName || ''
  form.roleId = row.roleId || null
  form.status = row.status === 0 ? 0 : 1
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = {
      realName: form.realName.trim(),
      roleId: form.roleId,
      status: form.status,
    }
    if (editingId.value) {
      if (form.password) {
        payload.password = form.password
      }
      await updateUser(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      payload.username = form.username.trim()
      payload.password = form.password
      await createUser(payload)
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
    await ElMessageBox.confirm(`确认删除用户《${row.username}》？删除后不可恢复。`, '删除用户', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteUser(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    // 错误提示由 Axios 拦截器统一处理
  }
}

onMounted(async () => {
  await fetchRoles()
  await fetchList()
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

.action-buttons {
  display: flex;
  align-items: center;
  gap: 6px;
}

.action-buttons :deep(.el-button) {
  margin-left: 0;
}
</style>
