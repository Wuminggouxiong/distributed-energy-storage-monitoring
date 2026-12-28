export const deviceTypeMap = {
  BATTERY: { label: '电池组', tag: 'primary' },
  BMS: { label: 'BMS', tag: 'info' },
  PCS: { label: 'PCS', tag: 'warning' }
}

export const deviceStatusMap = {
  ONLINE: { label: '在线', tag: 'success', color: '#59615e' },
  OFFLINE: { label: '离线', tag: 'info', color: '#6f7874' },
  FAULT: { label: '故障', tag: 'danger', color: '#b9413d' },
  MAINTENANCE: { label: '维护中', tag: 'warning', color: '#a86917' }
}

export const stationStatusMap = {
  RUNNING: { label: '运行中', tag: 'success', color: '#59615e' },
  MAINTENANCE: { label: '维护中', tag: 'warning', color: '#a86917' },
  OFFLINE: { label: '停运', tag: 'info', color: '#6f7874' }
}

export const alarmTypeMap = {
  HIGH_TEMPERATURE: '温度过高',
  VOLTAGE_ABNORMAL: '电压异常',
  LOW_SOC: 'SOC 过低',
  LOW_SOH: '监测 SOH 过低',
  DEVICE_OFFLINE: '设备离线',
  DEVICE_FAULT: '设备故障'
}

export const alarmLevelMap = {
  INFO: { label: '提示', tag: 'info' },
  WARNING: { label: '一般', tag: 'warning' },
  CRITICAL: { label: '严重', tag: 'danger' }
}

export const alarmStatusMap = {
  PENDING: { label: '待处理', tag: 'danger' },
  PROCESSING: { label: '处理中', tag: 'warning' },
  RESOLVED: { label: '已解决', tag: 'success' },
  IGNORED: { label: '已忽略', tag: 'info' }
}

export const orderStatusMap = {
  PENDING: { label: '待处理', tag: 'danger' },
  PROCESSING: { label: '处理中', tag: 'warning' },
  COMPLETED: { label: '已完成', tag: 'success' },
  CANCELLED: { label: '已取消', tag: 'info' }
}

export const orderPriorityMap = {
  LOW: { label: '低', tag: 'info' },
  MEDIUM: { label: '中', tag: 'primary' },
  HIGH: { label: '高', tag: 'warning' },
  URGENT: { label: '紧急', tag: 'danger' }
}

export const predictionStatusMap = {
  OK: { label: '估算有效', tag: 'success' },
  INSUFFICIENT_DATA: { label: '历史数据不足', tag: 'info' },
  NOT_DECAYING: { label: '未体现衰减', tag: 'warning' },
  UNRELIABLE_TREND: { label: '趋势不可靠', tag: 'warning' },
  EXCESSIVE_RANGE: { label: '超出可信范围', tag: 'warning' },
  REACHED_END_OF_LIFE: { label: '已达寿命终点', tag: 'danger' },
  NO_ASSESSMENT: { label: '尚未评估', tag: 'info' },
  HISTORICAL_SEED: { label: '历史样本', tag: 'info' }
}

export const roleNameMap = {
  ADMIN: '管理员',
  OPERATOR: '运维人员',
  MANAGER: '管理人员'
}

export function dictLabel(map, value) {
  const item = map[value]
  return item?.label || item || value || '—'
}

export function dictTag(map, value) {
  return map[value]?.tag || 'info'
}

export function formatTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

export function formatShortTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatNumber(value, digits = 2) {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  return Number.isFinite(number) ? number.toFixed(digits) : '—'
}

export function toLocalIso(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}
