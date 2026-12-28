import { createRouter, createWebHistory } from 'vue-router'
import { getAuthState, useAuth } from '../stores/auth'
import AppLayout from '../layouts/AppLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: AppLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/DashboardView.vue'),
        meta: { title: '运行总览', section: '首页仪表盘' }
      },
      {
        path: 'stations',
        name: 'stations',
        component: () => import('../views/StationsView.vue'),
        meta: { title: '电站管理', section: '基础档案' }
      },
      {
        path: 'devices',
        name: 'devices',
        component: () => import('../views/DevicesView.vue'),
        meta: { title: '设备管理', section: '基础档案' }
      },
      {
        path: 'monitoring',
        name: 'monitoring',
        component: () => import('../views/MonitoringView.vue'),
        meta: { title: '实时监测', section: '运行监测' }
      },
      {
        path: 'monitoring/history',
        name: 'monitoring-history',
        component: () => import('../views/HistoryView.vue'),
        meta: { title: '历史数据', section: '运行监测' }
      },
      {
        path: 'alarms',
        name: 'alarms',
        component: () => import('../views/AlarmsView.vue'),
        meta: { title: '告警管理', section: '异常与处置' }
      },
      {
        path: 'assessment',
        name: 'assessment',
        component: () => import('../views/AssessmentView.vue'),
        meta: { title: '寿命评估', section: '健康度与剩余寿命' }
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('../views/OrdersView.vue'),
        meta: { title: '运维工单', section: '异常与处置' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('../views/UsersView.vue'),
        meta: { title: '用户与权限', section: '系统管理', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const { hasAnyRole } = useAuth()
  const auth = getAuthState()
  if (to.meta.public) {
    return auth.token && to.path === '/login' ? '/dashboard' : true
  }
  if (!auth.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.roles && !hasAnyRole(to.meta.roles)) {
    return '/dashboard'
  }
  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '运行总览'} · 储能电站运行监测与寿命评估管理系统`
})

export default router
