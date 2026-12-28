import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout', null, { silent: true }),
  me: () => http.get('/auth/me'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data)
}

export const dashboardApi = {
  overview: () => http.get('/dashboard/overview')
}

export const stationApi = {
  page: (params) => http.get('/stations', { params }),
  detail: (id) => http.get(`/stations/${id}`),
  devices: (id) => http.get(`/stations/${id}/devices`),
  create: (data) => http.post('/stations', data),
  update: (id, data) => http.put(`/stations/${id}`, data),
  remove: (id) => http.delete(`/stations/${id}`)
}

export const deviceApi = {
  page: (params) => http.get('/devices', { params }),
  detail: (id) => http.get(`/devices/${id}`),
  create: (data) => http.post('/devices', data),
  update: (id, data) => http.put(`/devices/${id}`, data),
  updateStatus: (id, status) => http.put(`/devices/${id}/status`, { status }),
  remove: (id) => http.delete(`/devices/${id}`)
}

export const monitoringApi = {
  overview: (params) => http.get('/monitoring/overview', { params }),
  latest: (deviceId) => http.get(`/monitoring/devices/${deviceId}/latest`),
  history: (deviceId, params) => http.get(`/monitoring/devices/${deviceId}/history`, { params }),
  status: () => http.get('/monitoring/simulation/status'),
  start: () => http.post('/monitoring/simulation/start'),
  stop: () => http.post('/monitoring/simulation/stop'),
  collect: () => http.post('/monitoring/simulation/collect'),
  injectAnomaly: (deviceId, faultType) =>
    http.post(`/monitoring/simulation/anomaly/${deviceId}`, null, { params: { faultType } })
}

export const alarmApi = {
  page: (params) => http.get('/alarms', { params }),
  detail: (id) => http.get(`/alarms/${id}`),
  statistics: () => http.get('/alarms/statistics'),
  handle: (id, data) => http.put(`/alarms/${id}/handle`, data)
}

export const assessmentApi = {
  page: (params) => http.get('/assessments', { params }),
  report: (deviceId) => http.get(`/assessments/devices/${deviceId}/report`),
  evaluate: (deviceId) => http.post(`/assessments/devices/${deviceId}`)
}

export const orderApi = {
  page: (params) => http.get('/orders', { params }),
  detail: (id) => http.get(`/orders/${id}`),
  create: (data) => http.post('/orders', data),
  assign: (id, assigneeId) => http.put(`/orders/${id}/assign`, { assigneeId }),
  updateStatus: (id, data) => http.put(`/orders/${id}/status`, data),
  addRecord: (id, data) => http.post(`/orders/${id}/records`, data),
  assignees: () => http.get('/users/assignees')
}

export const userApi = {
  page: (params) => http.get('/users', { params }),
  roles: () => http.get('/roles'),
  create: (data) => http.post('/users', data),
  update: (id, data) => http.put(`/users/${id}`, data),
  updateStatus: (id, status) => http.put(`/users/${id}/status`, { status }),
  resetPassword: (id, newPassword) => http.put(`/users/${id}/password`, { newPassword }),
  remove: (id) => http.delete(`/users/${id}`)
}
