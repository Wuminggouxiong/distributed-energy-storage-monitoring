<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuth } from '../stores/auth'

const emit = defineEmits(['select'])
const route = useRoute()
const { hasAnyRole } = useAuth()

const items = [
  { path: '/dashboard', label: '运行总览', icon: 'Odometer' },
  { path: '/stations', label: '电站管理', icon: 'OfficeBuilding' },
  { path: '/devices', label: '设备管理', icon: 'Cpu' },
  {
    label: '运行监测',
    icon: 'Monitor',
    children: [
      { path: '/monitoring', label: '实时监测' },
      { path: '/monitoring/history', label: '历史数据' }
    ]
  },
  { path: '/alarms', label: '告警管理', icon: 'Bell' },
  { path: '/assessment', label: '寿命评估', icon: 'DataAnalysis' },
  { path: '/orders', label: '运维工单', icon: 'Tools' },
  { path: '/users', label: '用户与权限', icon: 'User', roles: ['ADMIN'] }
]

const visibleItems = computed(() => items.filter((item) => !item.roles || hasAnyRole(item.roles)))
const activePath = computed(() => {
  if (route.path.startsWith('/monitoring/history')) return '/monitoring/history'
  return route.path
})
</script>

<template>
  <el-menu
    class="side-menu"
    aria-label="主导航"
    :default-active="activePath"
    router
    @select="emit('select')"
  >
    <template v-for="item in visibleItems" :key="item.path || item.label">
      <el-sub-menu v-if="item.children" :index="item.label">
        <template #title>
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </template>
        <el-menu-item v-for="child in item.children" :key="child.path" :index="child.path">
          {{ child.label }}
        </el-menu-item>
      </el-sub-menu>
      <el-menu-item v-else :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </el-menu-item>
    </template>
  </el-menu>
</template>
