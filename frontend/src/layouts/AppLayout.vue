<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi, monitoringApi } from '../api'
import { useAuth } from '../stores/auth'
import { roleNameMap } from '../utils/dict'
import SideNav from '../components/SideNav.vue'

const route = useRoute()
const router = useRouter()
const { user, roles, logout, refreshProfile, updateUser } = useAuth()

const mobileOpen = ref(false)
const profileVisible = ref(false)
const profileTab = ref('profile')
const profileSaving = ref(false)
const passwordSaving = ref(false)
const simulationRunning = ref(false)
let statusTimer

const profileForm = reactive({ realName: '', phone: '', email: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const pageTitle = computed(() => route.meta.title || '运行总览')
const sectionTitle = computed(() => route.meta.section || '储能运行管理')
const avatarText = computed(() => (user.value?.realName || user.value?.username || 'U').slice(0, 1))
const roleText = computed(() => (roles.value || []).map((role) => roleNameMap[role] || role).join(' / '))
const todayText = computed(() => new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'short'
}).format(new Date()))

async function pollSimulation() {
  try {
    const status = await monitoringApi.status()
    simulationRunning.value = status.running
  } catch {
    // The global interceptor already presents the connection error.
  }
}

async function handleCommand(command) {
  if (command === 'profile') {
    profileTab.value = 'profile'
    profileForm.realName = user.value?.realName || ''
    profileForm.phone = user.value?.phone || ''
    profileForm.email = user.value?.email || ''
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    profileVisible.value = true
  } else if (command === 'logout') {
    await logout()
    router.push('/login')
  }
}

async function saveProfile() {
  if (!profileForm.realName.trim()) {
    ElMessage.warning('姓名不能为空')
    return
  }
  profileSaving.value = true
  try {
    const updated = await authApi.updateProfile(profileForm)
    updateUser(updated)
    ElMessage.success('个人信息已更新')
  } finally {
    profileSaving.value = false
  }
}

async function savePassword() {
  if (!passwordForm.oldPassword || passwordForm.newPassword.length < 6) {
    ElMessage.warning('请输入原密码，新密码长度至少 6 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  passwordSaving.value = true
  try {
    await authApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码已修改，请妥善保管')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } finally {
    passwordSaving.value = false
  }
}

onMounted(() => {
  refreshProfile().catch(() => {})
  pollSimulation()
  statusTimer = window.setInterval(pollSimulation, 10000)
})

onBeforeUnmount(() => {
  window.clearInterval(statusTimer)
})
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark" aria-hidden="true"><el-icon><Lightning /></el-icon></div>
        <div>
          <div class="brand-name">ESS Insight</div>
          <div class="brand-sub">储能运行与寿命管理</div>
        </div>
      </div>
      <div class="side-menu-wrap">
        <SideNav />
      </div>
      <div class="sidebar-foot">
        <strong>演示环境</strong>
        <span>模拟数据 · 非生产接入</span>
      </div>
    </aside>

    <el-drawer
      v-model="mobileOpen"
      direction="ltr"
      size="256px"
      :with-header="false"
      class="mobile-drawer"
    >
      <div class="brand">
        <div class="brand-mark" aria-hidden="true"><el-icon><Lightning /></el-icon></div>
        <div>
          <div class="brand-name">ESS Insight</div>
          <div class="brand-sub">储能运行与寿命管理</div>
        </div>
      </div>
      <div class="side-menu-wrap">
        <SideNav @select="mobileOpen = false" />
      </div>
    </el-drawer>

    <div class="main-shell">
      <header class="topbar">
        <div class="topbar-left">
          <button class="mobile-menu-btn" aria-label="打开导航" @click="mobileOpen = true">
            <el-icon><Menu /></el-icon>
          </button>
          <div>
            <span class="topbar-section">{{ sectionTitle }}</span>
            <h1 class="topbar-title">{{ pageTitle }}</h1>
          </div>
        </div>
        <div class="topbar-right">
          <div
            class="live-indicator"
            :aria-label="simulationRunning ? '模拟采集运行中' : '模拟采集已暂停'"
          >
            <span class="live-dot" :class="{ running: simulationRunning }" aria-hidden="true" />
            <span class="live-label">{{ simulationRunning ? '模拟采集运行中' : '模拟采集已暂停' }}</span>
            <span class="live-compact">{{ simulationRunning ? '采集中' : '已暂停' }}</span>
          </div>
          <span class="topbar-date">{{ todayText }}</span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-chip" type="button" aria-label="打开个人中心菜单">
              <span class="user-avatar">{{ avatarText }}</span>
              <span class="user-meta">
                <strong>{{ user?.realName || user?.username }}</strong>
                <span>{{ roleText }}</span>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>个人中心
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page-content">
        <router-view />
      </main>
    </div>

    <el-dialog v-model="profileVisible" title="个人中心" width="520px" destroy-on-close>
      <el-tabs v-model="profileTab">
        <el-tab-pane label="基本信息" name="profile">
          <el-form label-width="76px">
            <el-form-item label="用户名">
              <el-input :model-value="user?.username" disabled />
            </el-form-item>
            <el-form-item label="姓名">
              <el-input v-model="profileForm.realName" maxlength="64" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="profileForm.phone" maxlength="32" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="profileForm.email" maxlength="128" />
            </el-form-item>
          </el-form>
          <div style="text-align: right">
            <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存信息</el-button>
          </div>
        </el-tab-pane>
        <el-tab-pane label="修改密码" name="password">
          <el-form label-width="86px">
            <el-form-item label="原密码">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="passwordForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认新密码">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
            </el-form-item>
          </el-form>
          <div style="text-align: right">
            <el-button type="primary" :loading="passwordSaving" @click="savePassword">修改密码</el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>
