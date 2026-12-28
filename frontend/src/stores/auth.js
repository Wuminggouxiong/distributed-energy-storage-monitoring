import { computed, reactive } from 'vue'
import { authApi } from '../api'

const STORAGE_KEY = 'dess_lms_auth'

function readStoredAuth() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null')
  } catch {
    return null
  }
}

const stored = readStoredAuth()
const state = reactive({
  token: stored?.token || '',
  user: stored?.user || null
})

function persist() {
  if (state.token) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ token: state.token, user: state.user }))
  } else {
    localStorage.removeItem(STORAGE_KEY)
  }
}

export function getAuthState() {
  return state
}

export function clearAuth() {
  state.token = ''
  state.user = null
  persist()
}

export function useAuth() {
  const token = computed(() => state.token)
  const user = computed(() => state.user)
  const roles = computed(() => state.user?.roles || [])

  function hasAnyRole(expected) {
    if (!expected || expected.length === 0) return true
    return expected.some((role) => roles.value.includes(role))
  }

  async function login(form) {
    const result = await authApi.login(form)
    state.token = result.token
    state.user = result.user
    persist()
    return result
  }

  async function logout() {
    try {
      if (state.token) await authApi.logout()
    } finally {
      clearAuth()
    }
  }

  async function refreshProfile() {
    if (!state.token) return null
    const profile = await authApi.me()
    state.user = profile
    persist()
    return profile
  }

  function updateUser(user) {
    state.user = user
    persist()
  }

  return { token, user, roles, hasAnyRole, login, logout, refreshProfile, updateUser }
}

window.addEventListener('auth-expired', () => {
  clearAuth()
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
})
