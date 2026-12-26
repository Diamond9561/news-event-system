<template>
  <div class="front-layout">
    <header class="top-bar">
      <div class="top-bar-inner">
        <div class="brand" @click="router.push('/')">
          <span class="brand-mark">N</span>
          <div class="brand-text">
            <strong>国际新闻事件管理系统</strong>
            <small>NEWS &amp; EVENTS</small>
          </div>
        </div>

        <nav class="nav" aria-label="主导航">
          <router-link to="/" class="nav-item" :class="{ active: route.path === '/' }">首页</router-link>
          <router-link
            v-for="category in navCategories"
            :key="category.id"
            :to="`/category/${category.id}`"
            class="nav-item"
            :class="{ active: route.path === `/category/${category.id}` }"
          >{{ category.categoryName }}</router-link>
          <router-link to="/events" class="nav-item" :class="{ active: route.path.startsWith('/events') }">事件追踪</router-link>
        </nav>

        <div class="user-area">
          <PageBackButton v-if="route.path !== '/'" compact :fallback="route.path.startsWith('/events') ? '/events' : '/'" />
          <template v-if="userStore.isLoggedIn">
            <button
              v-if="['EDITOR', 'REVIEWER', 'ADMIN', 'ANALYST'].includes(userStore.roleCode)"
              class="action-link action-link--admin"
              @click="router.push('/admin')"
            >后台管理</button>
            <button class="action-link" @click="router.push('/profile')">个人中心</button>
            <span class="identity">
              <b>{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</b>
              <em>{{ roleLabel(userStore.roleCode) }}</em>
            </span>
            <button class="action-link action-link--quit" @click="handleLogout">退出</button>
          </template>
          <template v-else>
            <button class="login-btn" @click="router.push('/login')">登录 / 注册</button>
          </template>
        </div>
      </div>
    </header>

    <main class="main-content">
      <slot />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-main">
          <div>
            <div class="footer-brand">国际新闻事件管理系统</div>
            <p>以中国主题为主、国际主题为辅，聚合新闻、事件、信源、标签与研判统计，服务课程演示与新闻追踪练习。</p>
          </div>
          <div class="friend-links">
            <strong>友情链接</strong>
            <div>
              <a href="https://www.news.cn/" target="_blank" rel="noopener noreferrer">新华网</a>
              <a href="https://www.cctv.com/" target="_blank" rel="noopener noreferrer">央视网</a>
              <a href="https://www.people.com.cn/" target="_blank" rel="noopener noreferrer">人民网</a>
              <a href="https://www.chinanews.com.cn/" target="_blank" rel="noopener noreferrer">中国新闻网</a>
              <a href="https://www.ce.cn/" target="_blank" rel="noopener noreferrer">中国经济网</a>
              <a href="https://www.gmw.cn/" target="_blank" rel="noopener noreferrer">光明网</a>
            </div>
          </div>
        </div>
        <div class="footer-bottom">
          <span>课程项目声明：页面内容为课程演示数据，配图为演示配图，不代表具体文章原文。</span>
          <span>Spring Boot 3 + Vue 3 · v1.5.2 · 课程项目演示</span>
        </div>
      </div>
    </footer>

    <BackToTopButton />
    <AiChatWidget />
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AiChatWidget from '@/components/AiChatWidget.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import BackToTopButton from '@/components/BackToTopButton.vue'
import { useUserStore } from '@/stores/user'
import { useCategoryStore } from '@/stores/category'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const categoryStore = useCategoryStore()

const fallbackCategories = [
  { id: 10, categoryName: '新闻资讯' }, { id: 1, categoryName: '时政' },
  { id: 2, categoryName: '外交' }, { id: 3, categoryName: '国际' },
  { id: 4, categoryName: '经济' }, { id: 5, categoryName: '科技' },
  { id: 6, categoryName: '社会' }, { id: 7, categoryName: '文化' },
  { id: 8, categoryName: '体育' }, { id: 9, categoryName: '生态' },
]

const navCategories = computed(() =>
  categoryStore.categories.length ? categoryStore.categories : fallbackCategories
)

const roleNames = {
  ADMIN: '管理员', EDITOR: '编辑', REVIEWER: '审核', ANALYST: '分析员', USER: '用户',
}

function roleLabel(code) {
  return roleNames[code] || code
}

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
  background: #f2f5f9;
  color: #1f2937;
}

.top-bar {
  position: sticky;
  top: 0;
  z-index: 1200;
  width: 100%;
  min-height: 64px;
  color: #fff;
  background: linear-gradient(90deg, #0b2d57 0%, #164b83 52%, #0e3f71 100%);
  box-shadow: 0 3px 14px rgba(6, 31, 66, 0.22);
}

.top-bar-inner {
  width: 100%;
  height: 64px;
  padding: 0 22px;
  display: flex;
  align-items: center;
  gap: 18px;
  box-sizing: border-box;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  cursor: pointer;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #0b2d57;
  background: linear-gradient(145deg, #fff, #dbeafe);
  font-size: 20px;
  font-weight: 900;
  box-shadow: inset 0 -2px 0 rgba(29, 78, 216, 0.16);
}

.brand-text { display: flex; flex-direction: column; line-height: 1.15; white-space: nowrap; }
.brand-text strong { font-size: 16px; letter-spacing: 0.2px; }
.brand-text small { margin-top: 4px; color: rgba(255,255,255,.58); font-size: 9px; letter-spacing: 1.3px; }

.nav {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 2px;
  overflow-x: auto;
  scrollbar-width: none;
  padding: 4px 0;
}
.nav::-webkit-scrollbar { display: none; }

.nav-item {
  flex-shrink: 0;
  padding: 8px 9px;
  border-radius: 7px;
  color: rgba(255,255,255,.86);
  text-decoration: none;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
  word-break: keep-all;
  transition: background .18s, color .18s;
}
.nav-item:hover { color: #fff; background: rgba(255,255,255,.12); }
.nav-item.active { color: #fff; background: #d62828; font-weight: 700; box-shadow: 0 3px 9px rgba(214,40,40,.28); }

.user-area {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}
.action-link, .login-btn {
  border: 1px solid rgba(255,255,255,.24);
  background: rgba(255,255,255,.08);
  color: #fff;
  border-radius: 8px;
  padding: 7px 10px;
  font-size: 12px;
  cursor: pointer;
  transition: .18s;
}
.action-link:hover, .login-btn:hover { background: rgba(255,255,255,.18); }
.action-link--admin { border-color: rgba(253,224,71,.58); color: #fef08a; }
.action-link--quit { border-color: rgba(255,255,255,.18); color: rgba(255,255,255,.8); }
.login-btn { border: none; background: #d62828; font-weight: 700; padding: 8px 14px; }
.identity { display: flex; align-items: center; gap: 5px; padding: 0 4px; font-size: 12px; }
.identity b { max-width: 72px; overflow: hidden; text-overflow: ellipsis; }
.identity em { padding: 2px 5px; border-radius: 5px; background: rgba(255,255,255,.13); color: rgba(255,255,255,.8); font-style: normal; font-size: 10px; }

.main-content {
  flex: 1;
  width: 100%;
  max-width: 1880px;
  margin: 0 auto;
  padding: 18px 22px 28px;
  box-sizing: border-box;
}

.footer { background: #0b2340; color: rgba(255,255,255,.74); }
.footer-inner { width: 100%; max-width: 1880px; margin: 0 auto; padding: 24px 22px 18px; box-sizing: border-box; }
.footer-main { display: flex; justify-content: space-between; gap: 40px; padding-bottom: 18px; border-bottom: 1px solid rgba(255,255,255,.12); }
.footer-brand { margin-bottom: 7px; color: #fff; font-size: 17px; font-weight: 800; }
.footer-main p { max-width: 760px; margin: 0; color: rgba(255,255,255,.62); font-size: 12px; line-height: 1.8; }
.friend-links { flex-shrink: 0; }
.friend-links strong { display: block; margin-bottom: 9px; color: #fff; font-size: 13px; }
.friend-links div { display: flex; flex-wrap: wrap; gap: 8px 14px; }
.friend-links a { color: rgba(255,255,255,.7); text-decoration: none; font-size: 12px; }
.friend-links a:hover { color: #fff; text-decoration: underline; }
.footer-bottom { padding-top: 14px; display: flex; justify-content: space-between; gap: 20px; color: rgba(255,255,255,.45); font-size: 11px; line-height: 1.7; }

@media (max-width: 1460px) {
  .top-bar-inner { gap: 10px; padding: 0 14px; }
  .brand-text small { display: none; }
  .brand-text strong { font-size: 15px; }
  .nav-item { padding: 8px 7px; font-size: 12.5px; }
  .identity em { display: none; }
  .action-link { padding: 6px 8px; }
}

@media (max-width: 1180px) {
  .top-bar-inner { height: auto; min-height: 64px; flex-wrap: wrap; padding-top: 8px; padding-bottom: 6px; row-gap: 4px; }
  .nav { order: 3; flex-basis: 100%; }
  .user-area { margin-left: auto; }
  .brand-text small { display: block; }
}

@media (max-width: 720px) {
  .main-content { padding: 12px 12px 22px; }
  .top-bar-inner { padding-left: 12px; padding-right: 12px; }
  .brand-text strong { font-size: 14px; }
  .brand-mark { width: 30px; height: 30px; }
  .identity { display: none; }
  .action-link--admin { display: none; }
  .footer-main, .footer-bottom { flex-direction: column; gap: 14px; }
  .footer-inner { padding: 20px 14px 15px; }
}
</style>
