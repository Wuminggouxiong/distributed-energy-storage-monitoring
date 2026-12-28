import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

http.interceptors.request.use((config) => {
  try {
    const stored = JSON.parse(localStorage.getItem('dess_lms_auth') || 'null')
    if (stored?.token) {
      config.headers.Authorization = `Bearer ${stored.token}`
    }
  } catch {
    // Ignore malformed local storage and continue as an unauthenticated request.
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload.code === 'number') {
      if (payload.code === 200) return payload.data
      const message = payload.message || '请求失败'
      ElMessage.error(message)
      return Promise.reject(new Error(message))
    }
    return payload
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || (status ? `请求失败（${status}）` : '无法连接后端服务，请确认服务已启动')
    if (status === 401) {
      window.dispatchEvent(new CustomEvent('auth-expired'))
    } else if (!error.config?.silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export default http
