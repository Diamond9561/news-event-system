<template>
  <div class="admin-layout">
    <aside class="sidebar" :class="{ collapsed: collapsed }" :style="{ width: collapsed ? '68px' : '232px' }">
      <div class="sidebar-brand" @click="router.push('/')">
        <span class="brand-badge">N</span>
        <div v-if="!collapsed"><strong>新闻事件管理系统</strong><small>后台管理 · v1.5.2</small></div>
      </div>

      <el-menu :default-active="activeMenu" class="sidebar-menu" :collapse="collapsed" background-color="transparent" text-color="rgba(255,255,255,.78)" active-text-color="#ffffff" router>
        <template v-for="(item, dirIndex) in menuTree" :key="item.id || item.menuCode">
          <el-sub-menu v-if="item.children?.length" :index="`dir-${item.id || item.menuCode}`">
            <template #title><AdminMenuIcon :name="item.menuIcon || fallbackIcon(item.menuName)" :index="dirIndex" /><span class="menu-label">{{ item.menuName }}</span></template>
            <el-menu-item v-for="(child, childIndex) in visibleChildren(item)" :key="child.id || child.menuCode" :index="child.menuPath">
              <AdminMenuIcon :name="child.menuIcon || fallbackIcon(child.menuName)" :index="dirIndex * 3 + childIndex" /><span class="menu-label">{{ child.menuName }}</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else-if="item.menuPath" :index="item.menuPath">
            <AdminMenuIcon :name="item.menuIcon || fallbackIcon(item.menuName)" :index="dirIndex" /><template #title><span class="menu-label">{{ item.menuName }}</span></template>
          </el-menu-item>
        </template>
      </el-menu>

      <div class="sidebar-footer">
        <button class="front-btn" @click="router.push('/')"><span>←</span><em v-if="!collapsed">返回前台</em></button>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <div class="topbar-left">
          <button class="collapse-btn" @click="collapsed = !collapsed">☰</button>
          <div><h1>{{ pageTitle }}</h1><small>{{ pageSubtitle }}</small></div>
        </div>
        <div class="topbar-right">
          <div class="admin-identity">
            <span class="identity-avatar">{{ (userStore.userInfo?.realName || userStore.userInfo?.username || '管').slice(0, 1) }}</span>
            <div><strong>{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</strong><small>{{ roleName(userStore.roleCode) }}</small></div>
          </div>
          <PageBackButton compact fallback="/" />
          <el-button size="small" plain @click="router.push('/')">回到首页</el-button>
          <el-button size="small" type="primary" plain @click="router.push('/profile')">个人中心</el-button>
          <el-button size="small" @click="handleLogout">退出</el-button>
        </div>
      </header>

      <main class="admin-content"><router-view /></main>
    </div>
    <BackToTopButton />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getMyMenus } from '@/api/v14'
import AdminMenuIcon from '@/components/AdminMenuIcon.vue'
import PageBackButton from '@/components/PageBackButton.vue'
import BackToTopButton from '@/components/BackToTopButton.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const collapsed = ref(false)
const serverMenus = ref([])

const activeMenu = computed(() => route.path)
const titleMap = {
  '/admin/editor': '采编工作台', '/admin/news': '新闻管理', '/admin/review': '审核工作台',
  '/admin/events': '事件管理', '/admin/dashboard': '系统概览', '/admin/sources': '信源管理',
  '/admin/tags': '标签管理', '/admin/categories': '分类管理', '/admin/users': '用户管理',
  '/admin/logs': '操作日志', '/admin/analytics': '研判工作台', '/admin/operations': '运营管理',
  '/admin/access': '菜单与权限', '/admin/ai-stats': 'AI 调用统计',
}
const subtitleMap = {
  '/admin/editor': '稿件、导入与待修改内容', '/admin/news': '新闻编辑、附件与历史版本',
  '/admin/review': '稿件审核与 AI 辅助建议', '/admin/events': '事件、时间线与关联主体',
  '/admin/dashboard': '平台运行状态与核心指标', '/admin/operations': '公告、轮播、评论、举报与备份',
  '/admin/access': '数据库驱动的菜单与细粒度权限', '/admin/ai-stats': 'AI 调用次数、占比、成功率与耗时',
}
const pageTitle = computed(() => titleMap[route.path] || '后台管理')
const pageSubtitle = computed(() => subtitleMap[route.path] || '国际新闻事件管理系统')

const fallbackMenus = computed(() => {
  const role = userStore.roleCode
  if (role === 'EDITOR') return [
    { menuName:'内容采编', menuIcon:'EditPen', children:[
      { menuName:'采编工作台', menuPath:'/admin/editor', menuIcon:'HomeFilled' }, { menuName:'新闻管理', menuPath:'/admin/news', menuIcon:'Document' }, { menuName:'事件管理', menuPath:'/admin/events', menuIcon:'Collection' },
    ]},
  ]
  if (role === 'REVIEWER') return [
    { menuName:'审核与运营', menuIcon:'CircleCheck', children:[
      { menuName:'审核工作台', menuPath:'/admin/review', menuIcon:'CircleCheck' }, { menuName:'运营管理', menuPath:'/admin/operations', menuIcon:'Bell' },
    ]},
  ]
  if (role === 'ANALYST') return [{ menuName:'研判分析', menuIcon:'DataLine', children:[{ menuName:'研判工作台', menuPath:'/admin/analytics', menuIcon:'DataAnalysis' }] }]
  return [
    { menuName:'审核与运营', menuIcon:'CircleCheck', children:[{ menuName:'运营管理', menuPath:'/admin/operations', menuIcon:'Bell' }] },
    { menuName:'系统管理', menuIcon:'Setting', children:[
      { menuName:'系统概览', menuPath:'/admin/dashboard', menuIcon:'Odometer' }, { menuName:'用户管理', menuPath:'/admin/users', menuIcon:'User' },
      { menuName:'信源管理', menuPath:'/admin/sources', menuIcon:'Connection' }, { menuName:'标签管理', menuPath:'/admin/tags', menuIcon:'PriceTag' },
      { menuName:'分类管理', menuPath:'/admin/categories', menuIcon:'Grid' }, { menuName:'操作日志', menuPath:'/admin/logs', menuIcon:'Tickets' },
      { menuName:'菜单与权限', menuPath:'/admin/access', menuIcon:'Lock' }, { menuName:'AI 调用统计', menuPath:'/admin/ai-stats', menuIcon:'MagicStick' },
    ]},
  ]
})

const menuTree = computed(() => (serverMenus.value.length ? serverMenus.value : fallbackMenus.value))

function visibleChildren(item) {
  return (item.children || []).filter((child) => child.menuPath || child.children?.length)
}
function fallbackIcon(name) {
  const text = String(name || '')
  if (text.includes('审核')) return 'CircleCheck'
  if (text.includes('事件')) return 'Collection'
  if (text.includes('图') || text.includes('数据')) return 'DataLine'
  if (text.includes('用户')) return 'User'
  if (text.includes('权') || text.includes('角色')) return 'Lock'
  if (text.includes('设置') || text.includes('系统')) return 'Setting'
  if (text.includes('公告') || text.includes('运营')) return 'Bell'
  return 'Document'
}
function roleName(code) { return { ADMIN:'系统管理员', EDITOR:'新闻编辑', REVIEWER:'审核编辑', ANALYST:'研判分析员' }[code] || code }
function handleLogout() { userStore.logout(); ElMessage.success('已退出登录'); router.push('/login') }

onMounted(async () => {
  try {
    const res = await getMyMenus()
    serverMenus.value = res.result || []
  } catch (e) { serverMenus.value = [] }
})
</script>

<style scoped>
.admin-layout { min-height: 100vh; display: flex; background: #eef2f7; }
.sidebar {
  position: sticky; top: 0; height: 100vh; flex-shrink: 0; display: flex; flex-direction: column;
  color: #fff; background: linear-gradient(180deg,#0a294d 0%,#0d365f 58%,#0a2848 100%);
  box-shadow: 4px 0 18px rgba(8,31,60,.16); transition: width .2s ease; overflow: hidden; z-index: 20;
}
.sidebar-brand { height: 64px; padding: 0 15px; display: flex; align-items: center; gap: 10px; border-bottom: 1px solid rgba(255,255,255,.1); cursor: pointer; white-space: nowrap; }
.brand-badge { flex-shrink: 0; width: 34px; height: 34px; border-radius: 10px; display: grid; place-items: center; color: #0a294d; background: #fff; font-size: 19px; font-weight: 900; }
.sidebar-brand strong { display: block; font-size: 14px; }
.sidebar-brand small { display: block; margin-top: 3px; color: rgba(255,255,255,.52); font-size: 9px; letter-spacing: 1px; }
.sidebar-menu { flex: 1; border-right: none; overflow-y: auto; overflow-x: hidden; padding-top: 6px; }
.sidebar-menu :deep(.el-menu-item), .sidebar-menu :deep(.el-sub-menu__title) { height: 46px; line-height: 46px; font-size: 12px; display: flex; align-items: center; gap: 12px; padding-right: 18px !important; }
.sidebar-menu > :deep(.el-menu-item), .sidebar-menu :deep(.el-sub-menu__title) { padding-left: 18px !important; }
.sidebar-menu :deep(.el-sub-menu .el-menu-item) { min-width: 0; padding-left: 42px !important; }
.sidebar-menu :deep(.el-menu-item .el-menu-tooltip__trigger), .sidebar-menu :deep(.el-sub-menu__title .el-menu-tooltip__trigger) { display: flex; align-items: center; gap: 12px; width: 100%; }
.sidebar-menu :deep(.menu-label) { display: inline-flex; align-items: center; min-width: 0; line-height: 1.25; letter-spacing: .2px; }
.sidebar-menu :deep(.el-sub-menu__icon-arrow) { right: 16px; }
.sidebar-menu :deep(.el-menu-item:hover), .sidebar-menu :deep(.el-sub-menu__title:hover) { background: rgba(96,165,250,.11) !important; color: #fff !important; }
.sidebar-menu :deep(.el-menu-item.is-active) { margin: 2px 8px; border-radius: 7px; background: linear-gradient(90deg,#2563eb,#7c3aed) !important; font-weight: 700; }
.sidebar-menu :deep(.el-sub-menu .el-menu) { background: rgba(0,0,0,.12) !important; padding: 2px 0 5px; }
.sidebar.collapsed .sidebar-menu :deep(.el-menu-item), .sidebar.collapsed .sidebar-menu :deep(.el-sub-menu__title) { justify-content: center; padding-left: 0 !important; padding-right: 0 !important; gap: 0; }
.sidebar.collapsed .sidebar-menu :deep(.menu-label) { display: none; }
.menu-mark { display: none; }
.sidebar-footer { padding: 11px; border-top: 1px solid rgba(255,255,255,.1); }
.front-btn { width: 100%; height: 36px; border: 1px solid rgba(255,255,255,.18); border-radius: 8px; background: rgba(255,255,255,.07); color: rgba(255,255,255,.8); display: flex; align-items: center; justify-content: center; gap: 6px; cursor: pointer; }
.front-btn:hover { background: rgba(255,255,255,.14); color: #fff; }
.front-btn em { font-style: normal; font-size: 11px; }
.admin-main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.admin-topbar { position: sticky; top: 0; z-index: 3000; height: 64px; padding: 0 20px; display: flex; align-items: center; justify-content: space-between; gap: 16px; background: #fff; border-bottom: 1px solid #dbe4ef; box-shadow: 0 2px 8px rgba(15,23,42,.04); }
.topbar-left { display: flex; align-items: center; gap: 11px; min-width: 0; }
.collapse-btn { width: 32px; height: 32px; border: 1px solid #dbe4ef; border-radius: 8px; background: #f8fafc; color: #475569; cursor: pointer; }
.topbar-left h1 { margin: 0; color: #16365b; font-size: 16px; }
.topbar-left small { display: block; margin-top: 2px; color: #94a3b8; font-size: 9px; }
.topbar-right { display: flex; align-items: center; gap: 8px; }
.admin-identity { display: flex; align-items: center; gap: 8px; padding-right: 9px; margin-right: 3px; border-right: 1px solid #e2e8f0; }
.identity-avatar { width: 31px; height: 31px; border-radius: 9px; display: grid; place-items: center; color: #fff; background: linear-gradient(135deg,#2563eb,#7c3aed); font-size: 12px; font-weight: 800; }
.admin-identity strong { display: block; color: #334155; font-size: 11px; }
.admin-identity small { display: block; color: #94a3b8; font-size: 9px; }
.admin-content { flex: 1; padding: 18px 20px 26px; overflow-x: auto; }
@media (max-width: 760px) { .admin-identity { display: none; } .admin-topbar { padding: 0 12px; } .admin-content { padding: 12px; } }
</style>
