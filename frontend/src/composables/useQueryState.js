import { ref } from 'vue'

export function useQueryState() {
  const error = ref('')
  const lastSuccessAt = ref(null)
  let latestRequestId = 0

  function beginRequest() {
    latestRequestId += 1
    return latestRequestId
  }

  function isCurrentRequest(requestId) {
    return requestId === undefined || requestId === null || requestId === latestRequestId
  }

  function markSuccess(at = new Date(), requestId) {
    if (!isCurrentRequest(requestId)) return false
    const value = at instanceof Date ? at : new Date(at)
    if (!Number.isNaN(value.getTime())) {
      lastSuccessAt.value = value
    }
    error.value = ''
    return true
  }

  function markFailure(reason, requestId) {
    if (!isCurrentRequest(requestId)) return false
    error.value = reason?.message || (typeof reason === 'string' ? reason : '请求失败，请稍后重试')
    return true
  }

  function hasUsableData(count = 0) {
    return Boolean(lastSuccessAt.value && (!error.value || count > 0))
  }

  return { error, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData }
}
