<template>
  <div class="front-layout">
    <header class="top-bar" :class="{ 'top-bar--logged-in': userStore.isLoggedIn }">
      <div class="top-bar-inner">
        <div class="brand" @click="router.push('/')">
          <span class="brand-title">国际新闻事件管理系统</span>
          <span class="brand-sub">NEWS &amp; EVENTS</span>
        </div>

        <nav class="nav">
          <router-link to="/" class="nav-item" :class="{ active: route.path === '/' }">首页</router-link>
          <router-link
            v-for="category in navCategories"
            :key="category.id"
            :to="`/category/${category.id}`"
            class="nav-item"
            :class="{ active: route.path === `/category/${category.id}` }"
          >
            {{ category.categoryName }}
          </router-link>
          <router-link to="/events" class="nav-item" :class="{ active: route.path.startsWith('/events') }">事件追踪</router-link>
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
            <el-button size="small" @click="router.push('/profile')">个人中心</el-button>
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
        <div class="footer-title">国际新闻事件管理系统</div>
        <div class="footer-line">系统说明：以中国主题为主、国际主题为辅，聚合新闻、事件、信源、标签与研判统计，服务课程演示与新闻追踪练习。</div>
        <div class="footer-line">课程项目声明：页面内容为课程演示数据，配图均为 AI 生成示意图，原文链接指向信源主页或演示定位地址，不代表具体文章原文。</div>
        <div class="footer-copy">Spring Boot 3 + Vue 3 · v1.3.1 · 课程项目演示</div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useCategoryStore } from '@/stores/category'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const categoryStore = useCategoryStore()

const fallbackCategories = [
  { id: 10, categoryName: '新闻资讯' },
  { id: 1, categoryName: '时政' },
  { id: 2, categoryName: '外交' },
  { id: 3, categoryName: '国际' },
  { id: 4, categoryName: '经济' },
  { id: 5, categoryName: '科技' },
  { id: 6, categoryName: '社会' },
  { id: 7, categoryName: '文化' },
  { id: 8, categoryName: '体育' },
  { id: 9, categoryName: '生态' },
]

const navCategories = computed(() =>
  categoryStore.categories.length ? categoryStore.categories : fallbackCategories
)

onMounted(() => {
  categoryStore.fetchCategories().catch(() => {})
})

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
  gap: 4px;
  flex: 1;
  min-width: 0;
  margin-left: 8px;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav::-webkit-scrollbar {
  display: none;
}

.nav-item {
  color: rgba(255, 255, 255, 0.85);
  text-decoration: none;
  font-size: 13px;
  padding: 6px 8px;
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

@media (max-width: 1500px) {
  .top-bar--logged-in {
    height: auto;
    min-height: 64px;
  }

  .top-bar--logged-in .top-bar-inner {
    flex-wrap: wrap;
    padding-top: 8px;
    padding-bottom: 8px;
    row-gap: 6px;
  }

  .top-bar--logged-in .nav {
    order: 3;
    flex-basis: 100%;
    margin-left: 0;
  }
}

@media (max-width: 1080px) {
  .brand-sub {
    display: none;
  }

  .top-bar-inner {
    gap: 8px;
  }

  .user-tag {
    display: none;
  }
}

@media (max-width: 760px) {
  .top-bar {
    height: auto;
    min-height: 64px;
  }

  .top-bar-inner {
    flex-wrap: wrap;
    padding: 8px 16px;
  }

  .nav {
    order: 3;
    flex-basis: 100%;
    margin-left: 0;
  }

  .main-content {
    padding: 16px;
  }
}

.footer {
  border-top: 1px solid #e4e7ed;
  background: #ffffff;
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 24px;
  text-align: center;
  font-size: 12px;
  color: #909399;
  line-height: 1.8;
}

.footer-title {
  margin-bottom: 4px;
  color: #1f4e79;
  font-size: 14px;
  font-weight: 600;
}

.footer-copy {
  margin-top: 6px;
  color: #b0b7c3;
}
</style>