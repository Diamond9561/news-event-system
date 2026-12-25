import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { roleHome } from '@/utils/roleHome'
import HomeView from '@/views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return new Promise((resolve) => window.setTimeout(() => resolve(savedPosition), 450))
    }
    if (to.hash) return { el: to.hash, top: 84 }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/news',
      name: 'news-list',
      component: () => import('@/views/front/NewsList.vue'),
    },
    {
      path: '/category/:id',
      name: 'category-theme',
      component: () => import('@/views/front/CategoryThemeView.vue'),
    },
    {
      path: '/news/:id',
      name: 'news-detail',
      component: () => import('@/views/front/NewsDetail.vue'),
    },
    {
      path: '/events',
      name: 'event-list',
      component: () => import('@/views/front/EventList.vue'),
    },
    {
      path: '/events/:id',
      name: 'event-detail',
      component: () => import('@/views/front/EventDetail.vue'),
    },
    {
      path: '/favorites',
      name: 'my-favorites',
      component: () => import('@/views/front/MyFavorites.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('@/views/front/ProfileView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/admin',
      component: () => import('@/components/AdminLayout.vue'),
      meta: { requiresAuth: true, roles: ['EDITOR', 'REVIEWER', 'ADMIN', 'ANALYST'] },
      children: [
        {
          path: '',
          redirect: '/admin/news',
        },
        {
          path: 'editor',
          name: 'admin-editor',
          component: () => import('@/views/admin/EditorWorkbench.vue'),
          meta: { requiresAuth: true, roles: ['EDITOR'] },
        },
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: () => import('@/views/admin/AdminDashboard.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'news',
          name: 'admin-news',
          component: () => import('@/views/admin/AdminNews.vue'),
          meta: { requiresAuth: true, roles: ['EDITOR'] },
        },
        {
          path: 'review',
          name: 'admin-review',
          component: () => import('@/views/admin/AdminReview.vue'),
          meta: { requiresAuth: true, roles: ['REVIEWER'] },
        },
        {
          path: 'events',
          name: 'admin-events',
          component: () => import('@/views/admin/AdminEvents.vue'),
          meta: { requiresAuth: true, roles: ['EDITOR'] },
        },
        {
          path: 'sources',
          name: 'admin-sources',
          component: () => import('@/views/admin/AdminSources.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'tags',
          name: 'admin-tags',
          component: () => import('@/views/admin/AdminTags.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'categories',
          name: 'admin-categories',
          component: () => import('@/views/admin/AdminCategories.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'users',
          name: 'admin-users',
          component: () => import('@/views/admin/AdminUsers.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'logs',
          name: 'admin-logs',
          component: () => import('@/views/admin/AdminLogs.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'analytics',
          name: 'admin-analytics',
          component: () => import('@/views/admin/AdminAnalytics.vue'),
          meta: { requiresAuth: true, roles: ['ANALYST'] },
        },
        {
          path: 'operations',
          name: 'admin-operations',
          component: () => import('@/views/admin/AdminOperations.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN', 'REVIEWER'] },
        },
        {
          path: 'access',
          name: 'admin-access',
          component: () => import('@/views/admin/AdminAccess.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
        {
          path: 'ai-stats',
          name: 'admin-ai-stats',
          component: () => import('@/views/admin/AdminAiStats.vue'),
          meta: { requiresAuth: true, roles: ['ADMIN'] },
        },
      ],
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

router.beforeEach((to) => {
  const userStore = useUserStore()

  if (to.meta.public) {
    if (to.name === 'login' && userStore.isLoggedIn) {
      return { path: roleHome(userStore.roleCode) }
    }
    return true
  }

  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  // 后台根路径按角色分流
  if (to.path === '/admin') {
    return { path: roleHome(userStore.roleCode) }
  }

  if (to.meta.roles?.length) {
    if (!to.meta.roles.includes(userStore.roleCode)) {
      if (to.path.startsWith('/admin')) {
        return { path: roleHome(userStore.roleCode) }
      }
      return { path: roleHome(userStore.roleCode) }
    }
  }

  return true
})

export default router
