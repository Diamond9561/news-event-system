<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="sidebar-brand" @click="router.push('/')">
        <div class="brand-title">国际新闻事件管理系统</div>
        <div class="brand-sub">后台管理</div>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        background-color="#1f4e79"
        text-color="rgba(255,255,255,0.85)"
        active-text-color="#ffffff"
        router
      >
        <el-menu-item v-if="hasRole(['EDITOR'])" index="/admin/editor">
          采编工作台
        </el-menu-item>

        <el-menu-item v-if="hasRole(['EDITOR'])" index="/admin/news">
          新闻管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['EDITOR'])" index="/admin/events">
          事件管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['REVIEWER'])" index="/admin/review">
          审核工作台
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/dashboard">
          系统概览
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/users">
          用户管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/sources">
          信源管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/tags">
          标签管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/categories">
          分类管理
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ADMIN'])" index="/admin/logs">
          操作日志
        </el-menu-item>

        <el-menu-item v-if="hasRole(['ANALYST'])" index="/admin/analytics">
          研判工作台
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <el-button size="small" class="back-front-btn" @click="router.push('/')">
          返回前台
        </el-button>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <div class="page-title">{{ pageTitle }}</div>

        <div class="topbar-right">
          <el-tag type="success" effect="plain">
            {{ userStore.userInfo?.realName || userStore.userInfo?.username }}
          </el-tag>
          <el-tag type="info" effect="plain">{{ userStore.roleCode }}</el-tag>
          <el-button size="small" type="primary" plain @click="router.push('/profile')">
            个人中心
          </el-button>
          <el-button size="small" @click="handleLogout">退出登录</el-button>
        </div>
      </header>

      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const titleMap = {
  '/admin/editor': '采编工作台',
  '/admin/news': '新闻管理',
  '/admin/review': '审核工作台',
  '/admin/events': '事件管理',
  '/admin/dashboard': '系统概览',
  '/admin/sources': '信源管理',
  '/admin/tags': '标签管理',
  '/admin/categories': '分类管理',
  '/admin/users': '用户管理',
  '/admin/logs': '操作日志',
  '/admin/analytics': '研判工作台',
}

const pageTitle = computed(() => titleMap[route.path] || '后台管理')

function hasRole(roles) {
  return roles.includes(userStore.roleCode)
}

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
  display: flex;
  background: #f5f7fa;
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #1f4e79;
  color: #ffffff;
  display: flex;
  flex-direction: column;
}

.sidebar-brand {
  padding: 18px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
  cursor: pointer;
}

.brand-title {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.4;
}

.brand-sub {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.65);
}

.sidebar-menu {
  border-right: none;
  flex: 1;
}

.sidebar-menu :deep(.el-menu-item) {
  height: 46px;
  line-height: 46px;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: #2e75b6 !important;
  font-weight: 600;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
}

.back-front-btn {
  width: 100%;
}

.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-topbar {
  height: 56px;
  background: #ffffff;
  border-bottom: 1px solid #e4e7ed;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f4e79;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.admin-content {
  flex: 1;
  padding: 20px 24px;
  overflow-x: auto;
}
</style>