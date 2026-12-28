import { ref } from 'vue'

export function useDetailDrawer() {
  const visible = ref(false)
  const loading = ref(false)
  const detail = ref(null)
  const error = ref('')
  let requestId = 0
  let lastId = null
  let lastLoader = null

  async function load(id, loader) {
    const current = ++requestId
    visible.value = true
    loading.value = true
    detail.value = null
    error.value = ''
    lastId = id
    lastLoader = loader
    try {
      const result = await loader(id)
      if (current !== requestId) return false
      detail.value = result
      return true
    } catch (reason) {
      if (current !== requestId) return false
      detail.value = null
      error.value = reason?.message || '详情加载失败，请稍后重试'
      return false
    } finally {
      if (current === requestId) loading.value = false
    }
  }

  function open(id, loader) {
    return load(id, loader)
  }

  function retry() {
    if (lastId === null || !lastLoader) return Promise.resolve(false)
    return load(lastId, lastLoader)
  }

  function close() {
    requestId += 1
    visible.value = false
    loading.value = false
    detail.value = null
    error.value = ''
    lastId = null
    lastLoader = null
  }

  return { visible, loading, detail, error, open, retry, close }
}
