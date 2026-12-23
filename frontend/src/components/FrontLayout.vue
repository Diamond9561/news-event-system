<template>
  <div class="front-layout">
    <header class="top-bar">
      <div class="top-bar-inner">
        <div class="brand" @click="router.push('/')">
          <span class="brand-title">国际新闻事件管理系统</span>
          <span class="brand-sub">NEWS &amp; EVENTS</span>
        </div>

        <nav class="nav">
          <router-link to="/" class="nav-item" :class="{ active: route.path === '/' }">首页</router-link>
          <router-link to="/news" class="nav-item" :class="{ active: route.path.startsWith('/news') }">新闻</router-link>
          <router-link to="/events" class="nav-item" :class="{ active: route.path.startsWith('/events') }">事件</router-link>
          <router-link to="/favorites" class="nav-item" :class="{ active: route.path.startsWith('/favorites') }">我的收藏</router-link>
          <router-link
            v-if="userStore.isLoggedIn"
            to="/profile"
            class="nav-item"
            :class="{ active: route.path.startsWith('/profile') }"
          >
            个人中心
          </router-link>
        </nav>

        <div class="user-area">
          <template v-if="userStore.isLoggedIn">
            <el-button
              v-if="['EDITOR', 'REVIEWER', 'ADMIN', 'ANALYST'].includes(userStore.roleCode)"
              size="small"
              type="warning"
              plain
              @click="router.push('/admin')"
            >
              后台管理
            </el-button>
            <el-tag type="success" effect="plain" class="user-tag">
              {{ userStore.userInfo?.realName || userStore.userInfo?.username }}
            </el-tag>
            <el-tag type="info" effect="plain" class="user-tag">
              {{ userStore.roleCode }}
            </el-tag>
            <el-button size="small" @click="handleLogout">退出登录</el-button>
          </template>
          <template v-else>
            <el-button type="primary" size="small" @click="router.push('/login')">登录 / 注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main-content">
      <slot />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        国际新闻事件管理系统 · 课程项目演示 · Spring Boot 3 + Vue 3
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}
</script>

<style scoped>
.front-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  overflow-x: hidden;
}

.top-bar {
  height: 64px;
  background: #1f4e79;
  color: #ffffff;
  box-shadow: 0 2px 8px rgba(15, 40, 70, 0.12);
  position: sticky;
  top: 0;
  z-index: 100;
}

.top-bar-inner {
  max-width: 1200px;
  width: 100%;
  height: 100%;
  margin: 0 auto;
  padding: 0 16px;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.brand {
  display: flex;
  align-items: baseline;
  gap: 8px;
  cursor: pointer;
  flex-shrink: 0;
  white-space: nowrap;
}

.brand-title {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.brand-sub {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.65);
  letter-spacing: 1px;
  white-space: nowrap;
}

.nav {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
  margin-left: 8px;
}

.nav-item {
  color: rgba(255, 255, 255, 0.85);
  text-decoration: none;
  font-size: 14px;
  padding: 6px 12px;
  border-radius: 4px;
  white-space: nowrap;
  flex-shrink: 0;
  transition: background 0.2s, color 0.2s;
}

.nav-item:hover {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.12);
}

.nav-item.active {
  color: #ffffff;
  background: #2e75b6;
  font-weight: 600;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  white-space: nowrap;
}

.user-tag {
  white-space: nowrap;
}

.main-content {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  box-sizing: border-box;
}

.footer {
  border-top: 1px solid #e4e7ed;
  background: #ffffff;
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 16px 24px;
  text-align: center;
  font-size: 12px;
  color: #909399;
}
</style>