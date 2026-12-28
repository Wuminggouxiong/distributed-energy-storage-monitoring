import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout', null, { silent: true }),
  me: () => http.get('/auth/me'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data)
}

export const dashboardApi = {
  overview: (config = {}) => http.get('/dashboard/overview', config)
}

export const stationApi = {
  page: (params, config = {}) => http.get('/stations', { ...config, params }),
  detail: (id, config = {}) => http.get(`/stations/${id}`, config),
  devices: (id, config = {}) => http.get(`/stations/${id}/devices`, config),
  create: (data) => http.post('/stations', data),
  update: (id, data) => http.put(`/stations/${id}`, data),
  remove: (id) => http.delete(`/stations/${id}`)
}

export const deviceApi = {
  page: (params, config = {}) => http.get('/devices', { ...config, params }),
  detail: (id, config = {}) => http.get(`/devices/${id}`, config),
  create: (data) => http.post('/devices', data),
  update: (id, data) => http.put(`/devices/${id}`, data),
  updateStatus: (id, status) => http.put(`/devices/${id}/status`, { status }),
  remove: (id) => http.delete(`/devices/${id}`)
}

export const monitoringApi = {
  overview: (params, config = {}) => http.get('/monitoring/overview', { ...config, params }),
  latest: (deviceId, config = {}) => http.get(`/monitoring/devices/${deviceId}/latest`, config),
  history: (deviceId, params, config = {}) => http.get(`/monitoring/devices/${deviceId}/history`, { ...config, params }),
  status: (config = {}) => http.get('/monitoring/simulation/status', config),
  start: () => http.post('/monitoring/simulation/start'),
  stop: () => http.post('/monitoring/simulation/stop'),
  collect: () => http.post('/monitoring/simulation/collect'),
  injectAnomaly: (deviceId, faultType) =>
    http.post(`/monitoring/simulation/anomaly/${deviceId}`, null, { params: { faultType } })
}

export const alarmApi = {
  page: (params, config = {}) => http.get('/alarms', { ...config, params }),
  detail: (id, config = {}) => http.get(`/alarms/${id}`, config),
  statistics: (config = {}) => http.get('/alarms/statistics', config),
  handle: (id, data) => http.put(`/alarms/${id}/handle`, data)
}

export const assessmentApi = {
  page: (params, config = {}) => http.get('/assessments', { ...config, params }),
  report: (deviceId, config = {}) => http.get(`/assessments/devices/${deviceId}/report`, config),
  evaluate: (deviceId) => http.post(`/assessments/devices/${deviceId}`)
}

export const orderApi = {
  page: (params, config = {}) => http.get('/orders', { ...config, params }),
  detail: (id, config = {}) => http.get(`/orders/${id}`, config),
  create: (data) => http.post('/orders', data),
  assign: (id, assigneeId) => http.put(`/orders/${id}/assign`, { assigneeId }),
  updateStatus: (id, data) => http.put(`/orders/${id}/status`, data),
  addRecord: (id, data) => http.post(`/orders/${id}/records`, data),
  assignees: (config = {}) => http.get('/users/assignees', config)
}

export const userApi = {
  page: (params, config = {}) => http.get('/users', { ...config, params }),
  roles: (config = {}) => http.get('/roles', config),
  create: (data) => http.post('/users', data),
  update: (id, data) => http.put(`/users/${id}`, data),
  updateStatus: (id, status) => http.put(`/users/${id}/status`, { status }),
  resetPassword: (id, newPassword) => http.put(`/users/${id}/password`, { newPassword }),
  remove: (id) => http.delete(`/users/${id}`)
}
