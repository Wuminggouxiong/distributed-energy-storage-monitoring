<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Monitor, Refresh } from '@element-plus/icons-vue'
import { dashboardApi, monitoringApi } from '../api'
import { buildMetricTrendSummary, buildTimeSeriesData, timeAxisLabel } from '../utils/metrics'
import { chartTokens } from '../utils/chartTheme'
import { useAuth } from '../stores/auth'
import LineChart from '../components/LineChart.vue'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import { useQueryState } from '../composables/useQueryState'
import {
  alarmLevelMap, alarmStatusMap, alarmTypeMap, dictLabel, dictTag,
  formatNumber, formatShortTime, formatTime, stationStatusMap, toLocalIso
} from '../utils/dict'

const router = useRouter()
const { roles } = useAuth()
const loading = ref(true)
const refreshing = ref(false)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure } = useQueryState()
const overview = ref({
  stationTotal: 0,
  deviceTotal: 0,
  onlineDeviceCount: 0,
  faultDeviceCount: 0,
  pendingAlarmCount: 0,
  averageSoh: 0,
  stationStatusDistribution: [],
  recentAlarms: [],
  healthRanking: []
})
const monitors = ref([])
const trendDeviceId = ref(null)
const trendRows = ref([])
let timer
let trendRequestId = 0

const roleKey = computed(() => {
  const currentRoles = roles.value || []
  if (currentRoles.includes('ADMIN')) return 'ADMIN'
  if (currentRoles.includes('OPERATOR')) return 'OPERATOR'
  return 'MANAGER'
})

const roleBrief = computed(() => {
  if (roleKey.value === 'OPERATOR') {
    return {
      title: '运行处置重点',
      description: '优先查看故障设备与待处理告警，再进入实时监测确认采样状态。'
    }
  }
  if (roleKey.value === 'MANAGER') {
    return {
      title: '健康与风险概览',
      description: '关注设备可用性、平均监测 SOH 与健康度变化，不直接执行运维写操作。'
    }
  }
  return {
    title: '储能运行全景',
    description: '聚合电站、设备、告警与健康度数据，优先识别异常并进入对应处置路径。'
  }
})

const statCards = computed(() => {
  const cards = [
    { key: 'stations', label: '储能电站', value: overview.value.stationTotal, unit: '座', icon: 'OfficeBuilding', tone: 'primary' },
    { key: 'devices', label: '设备总数', value: overview.value.deviceTotal, unit: '台', icon: 'Cpu', tone: 'primary' },
    { key: 'online', label: '在线设备', value: overview.value.onlineDeviceCount, unit: '台', icon: 'Connection', tone: 'success' },
    { key: 'fault', label: '故障设备', value: overview.value.faultDeviceCount, unit: '台', icon: 'Warning', tone: overview.value.faultDeviceCount > 0 ? 'danger' : 'success' },
    { key: 'alarms', label: '待处理告警', value: overview.value.pendingAlarmCount, unit: '条', icon: 'Bell', tone: overview.value.pendingAlarmCount > 0 ? 'warning' : 'primary' },
    { key: 'soh', label: '平均监测 SOH', value: formatNumber(overview.value.averageSoh, 2), unit: '%', icon: 'DataAnalysis', tone: 'primary' }
  ]
  const orderByRole = {
    OPERATOR: ['fault', 'alarms', 'online', 'soh', 'devices', 'stations'],
    MANAGER: ['soh', 'online', 'fault', 'alarms', 'devices', 'stations'],
    ADMIN: ['online', 'fault', 'alarms', 'soh', 'devices', 'stations']
  }
  return orderByRole[roleKey.value].map((key) => cards.find((card) => card.key === key)).filter(Boolean)
})

function healthScaleWidth(soh) {
  return Math.max(0, Math.min(100, ((Number(soh) - 80) / 20) * 100))
}

const batteryOptions = computed(() => monitors.value.filter((item) => item.deviceType === 'BATTERY' && item.latestData))
const trendDevice = computed(() => batteryOptions.value.find((item) => item.deviceId === trendDeviceId.value) || null)
const trendTitle = computed(() => `${trendDevice.value ? `${trendDevice.value.deviceName} ` : ''}近 24 小时 SOC 与监测 SOH 趋势`)
const trendSummary = computed(() => {
  if (!trendRows.value.length) return '暂无可用采样数据，无法生成趋势摘要。'
  return `${buildMetricTrendSummary(trendRows.value, 'soc', { compact: true, includeThreshold: false })} ${buildMetricTrendSummary(trendRows.value, 'soh', { compact: true })}`
})
const trendSnapshot = computed(() => {
  const row = [...trendRows.value].reverse().find((item) => Number.isFinite(Number(item.soh)))
  if (!row) return ''
  const current = Number(row.soh)
  const distance = Math.abs(current - 80)
  return `当前 ${formatNumber(current, 2)}% · ${current <= 80 ? '低于预警' : '距预警'} ${formatNumber(distance, 2)} 点`
})

const stationSummary = computed(() => {
  const distribution = overview.value.stationStatusDistribution || []
  if (!distribution.length) return '暂无电站状态数据，无法生成分布摘要。'
  const total = distribution.reduce((sum, item) => sum + (Number(item.count) || 0), 0)
  const parts = distribution.map((item) => {
    const count = Number(item.count) || 0
    const percent = total > 0 ? ((count / total) * 100).toFixed(1) : '0.0'
    return `${dictLabel(stationStatusMap, item.status)} ${count} 座（${percent}%）`
  })
  return `共 ${total} 座电站：${parts.join('、')}。`
})

const trendOption = computed(() => {
  const dense = trendRows.value.length > 1000
  return {
    color: [chartTokens.graphite, chartTokens.mutedNeutral],
    animationDuration: trendRows.value.length > 3000 ? 0 : 500,
    tooltip: {
      trigger: 'axis',
      backgroundColor: chartTokens.tooltipBg,
      borderWidth: 0,
      textStyle: { color: chartTokens.tooltipInk },
      formatter: (params) => {
        const points = Array.isArray(params) ? params.filter((item) => item.value?.[1] !== null) : []
        if (!points.length) return ''
        const timestamp = points[0].value[0]
        const lines = points.map((item) => `${item.marker || ''}${item.seriesName}：${Number(item.value[1]).toFixed(2)}%`)
        return `${formatTime(timestamp)}<br/>${lines.join('<br/>')}`
      }
    },
    legend: { right: 8, top: 4, itemWidth: 16, itemHeight: 3, textStyle: { color: chartTokens.secondary, fontSize: 12 } },
    grid: { left: 50, right: 26, top: 42, bottom: 36 },
    xAxis: {
      type: 'time',
      boundaryGap: false,
      axisLine: { lineStyle: { color: chartTokens.axis } },
      axisLabel: { color: chartTokens.secondary, fontSize: 12, hideOverlap: true, formatter: timeAxisLabel },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 100,
      scale: false,
      axisLabel: { color: chartTokens.secondary, fontSize: 12, formatter: '{value}%' },
      splitLine: { lineStyle: { color: chartTokens.grid } }
    },
    series: [
      {
        name: 'SOC 剩余电量',
        type: 'line',
        smooth: false,
        showSymbol: !dense,
        symbol: 'circle',
        symbolSize: 3,
        sampling: 'lttb',
        large: dense,
        connectNulls: false,
        lineStyle: { width: 2.2, color: chartTokens.graphite },
        itemStyle: { color: chartTokens.graphite, borderColor: chartTokens.surfaceOverlay, borderWidth: 1.5 },
        areaStyle: { color: 'rgba(47, 53, 51, 0.07)' },
        data: buildTimeSeriesData(trendRows.value, 'soc')
      },
      {
        name: '监测 SOH',
        type: 'line',
        smooth: false,
        showSymbol: !dense,
        symbol: 'circle',
        symbolSize: 3,
        sampling: 'lttb',
        large: dense,
        connectNulls: false,
        lineStyle: { width: 1.9, color: chartTokens.mutedNeutral, type: 'dashed' },
        itemStyle: { color: chartTokens.mutedNeutral },
        data: buildTimeSeriesData(trendRows.value, 'soh'),
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: { color: chartTokens.critical, type: 'dashed', width: 1.2 },
          label: {
            position: 'insideEndTop',
            formatter: '监测 SOH 预警 80%',
            color: chartTokens.critical,
            fontSize: 12,
            backgroundColor: 'rgba(240, 241, 240, 0.92)',
            padding: [2, 4],
            borderRadius: 2
          },
          data: [{ yAxis: 80 }]
        }
      }
    ]
  }
})

const stationOption = computed(() => {
  const colors = {
    RUNNING: chartTokens.mutedNeutral,
    MAINTENANCE: chartTokens.warning,
    OFFLINE: chartTokens.axis
  }
  return {
    color: overview.value.stationStatusDistribution.map((item) => colors[item.status] || chartTokens.axis),
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 座（{d}%）' },
    legend: {
      bottom: 4,
      left: 'center',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: chartTokens.secondary }
    },
    series: [
      {
        type: 'pie',
        radius: ['54%', '74%'],
        center: ['50%', '44%'],
        padAngle: 2,
        itemStyle: { borderRadius: 3 },
        label: { show: false },
        data: overview.value.stationStatusDistribution.map((item) => ({
          name: dictLabel(stationStatusMap, item.status),
          value: item.count
        }))
      }
    ],
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '36%',
        style: {
          text: `${overview.value.stationTotal}`,
          fill: chartTokens.graphite,
          fontSize: 28,
          fontWeight: 700,
          textAlign: 'center'
        }
      },
      {
        type: 'text',
        left: 'center',
        top: '49%',
        style: { text: '电站总数', fill: chartTokens.mutedNeutral, fontSize: 11, textAlign: 'center' }
      }
    ]
  }
})

async function loadDashboard(showLoading = false) {
  if (showLoading) loading.value = true
  else refreshing.value = true
  const requestId = beginRequest()
  try {
    const [data, monitorData] = await Promise.all([
      dashboardApi.overview({ silent: true }),
      monitoringApi.overview({}, { silent: true })
    ])
    if (!isCurrentRequest(requestId)) return
    overview.value = data
    monitors.value = monitorData
    const available = batteryOptions.value
    if (!available.some((item) => item.deviceId === trendDeviceId.value)) {
      trendDeviceId.value = available.find((item) => item.deviceStatus === 'ONLINE')?.deviceId || available[0]?.deviceId || null
    }
    markSuccess(new Date(), requestId)
    await loadTrend(requestId)
  } catch (error) {
    markFailure(error, requestId)
  } finally {
    if (isCurrentRequest(requestId)) {
      loading.value = false
      refreshing.value = false
    }
  }
}

async function loadTrend(requestId) {
  const currentTrendRequest = ++trendRequestId
  if (requestId && !isCurrentRequest(requestId)) return
  if (!trendDeviceId.value) {
    trendRows.value = []
    return
  }
  const end = new Date()
  const start = new Date(end.getTime() - 24 * 3600 * 1000)
  const nextRows = await monitoringApi.history(trendDeviceId.value, {
    startTime: toLocalIso(start),
    endTime: toLocalIso(end)
  }, { silent: true })
  if (currentTrendRequest !== trendRequestId) return
  if (requestId && !isCurrentRequest(requestId)) return
  trendRows.value = nextRows
}

function goAssessment(deviceId) {
  router.push({ path: '/assessment', query: { deviceId } })
}

onMounted(async () => {
  await loadDashboard(true)
  timer = window.setInterval(() => loadDashboard(false), 10000)
})

onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <div class="page-wrap dashboard-page" v-loading="loading">
    <div class="page-intro">
      <div>
        <h2>{{ roleBrief.title }}</h2>
        <p>{{ roleBrief.description }}</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="refreshing" @click="loadDashboard(false)">刷新数据</el-button>
        <el-button type="primary" :icon="Monitor" @click="router.push('/monitoring')">进入实时监测</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="lastSuccessAt"
      :loading="refreshing"
      title="运行总览刷新失败"
      @retry="loadDashboard(false)"
    />
    <div v-if="!lastSuccessAt && !loading" class="surface-panel empty-block">
      <el-empty description="运行总览数据暂不可用，请重新请求" :image-size="76" />
    </div>

    <div v-if="lastSuccessAt" class="stat-grid">
      <div v-for="card in statCards" :key="card.key" class="stat-card" :class="card.tone">
        <div class="stat-icon"><el-icon><component :is="card.icon" /></el-icon></div>
        <div class="stat-content">
          <span>{{ card.label }}</span>
          <strong>{{ card.value }}<small>{{ card.unit }}</small></strong>
        </div>
      </div>
    </div>

    <div v-if="lastSuccessAt" class="dashboard-main-grid">
      <section class="surface-panel">
        <div class="panel-head">
          <div>
            <h3>运行趋势</h3>
            <small>选定电池组近 24 小时 SOC 与监测 SOH 变化{{ trendSnapshot ? `；${trendSnapshot}` : '' }}</small>
          </div>
          <el-select v-model="trendDeviceId" placeholder="选择电池组" style="width: 210px" @change="loadTrend().catch((error) => markFailure(error))">
            <el-option
              v-for="item in batteryOptions"
              :key="item.deviceId"
              :label="`${item.deviceName} · ${item.deviceCode}`"
              :value="item.deviceId"
            />
          </el-select>
        </div>
        <div class="panel-body">
          <LineChart v-if="trendRows.length" :option="trendOption" :title="trendTitle" :summary="trendSummary" :show-summary="false" height="286px" />
          <div v-else class="empty-block" style="min-height: 286px">
            <el-empty description="暂无可展示的运行趋势" :image-size="80" />
          </div>
        </div>
      </section>

      <section class="surface-panel alarm-priority-panel">
        <div class="panel-head">
          <div>
            <h3>最近告警</h3>
            <small>最新触发或持续中的设备异常</small>
          </div>
          <el-button link type="primary" @click="router.push('/alarms')">全部告警</el-button>
        </div>
        <div class="recent-alarm-list">
          <div v-for="alarm in overview.recentAlarms" :key="alarm.id" class="recent-alarm">
            <el-tag :type="dictTag(alarmLevelMap, alarm.alarmLevel)" size="small" effect="light">
              {{ dictLabel(alarmLevelMap, alarm.alarmLevel) }}
            </el-tag>
            <div class="recent-alarm-main">
              <strong>{{ alarmTypeMap[alarm.alarmType] || alarm.alarmType }} · {{ alarm.deviceName }}</strong>
              <span>{{ alarm.message }}</span>
            </div>
            <div class="recent-alarm-meta">
              <el-tag :type="dictTag(alarmStatusMap, alarm.alarmStatus)" size="small" effect="plain">
                {{ dictLabel(alarmStatusMap, alarm.alarmStatus) }}
              </el-tag>
              <small>{{ formatShortTime(alarm.lastTriggeredAt) }}</small>
            </div>
          </div>
          <div v-if="!overview.recentAlarms.length" class="empty-block" style="min-height: 190px">
            <el-empty description="当前没有告警记录" :image-size="72" />
          </div>
        </div>
      </section>
    </div>

    <div v-if="lastSuccessAt" class="dashboard-bottom-grid">
      <section class="surface-panel">
        <div class="panel-head">
          <div>
            <h3>设备健康度排名</h3>
            <small>按最新监测 SOH 从低到高排列，优先关注健康度偏低设备</small>
          </div>
          <el-button link type="primary" @click="router.push('/assessment')">查看评估</el-button>
        </div>
        <div class="ranking-list">
          <button
            v-for="(item, index) in overview.healthRanking"
            :key="item.deviceId"
            class="ranking-row"
            type="button"
            @click="goAssessment(item.deviceId)"
          >
            <span class="ranking-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <span class="ranking-info">
              <strong>{{ item.deviceName }}</strong>
              <small>{{ item.deviceCode }} · {{ item.stationName }}</small>
            </span>
            <span class="ranking-bar">
              <i :style="{ width: `${healthScaleWidth(item.soh)}%` }" :class="{ low: Number(item.soh) < 90 }" />
            </span>
            <span class="ranking-value mono">{{ formatNumber(item.soh, 2) }}%</span>
          </button>
          <el-empty v-if="!overview.healthRanking.length" description="暂无健康度数据" :image-size="72" />
        </div>
      </section>

      <section class="surface-panel station-status-panel">
        <div class="panel-head">
          <div>
            <h3>电站运行状态</h3>
            <small>按电站当前运行状态统计</small>
          </div>
        </div>
        <div class="panel-body station-status-body">
          <LineChart
            v-if="overview.stationStatusDistribution.length"
            :option="stationOption"
            title="电站运行状态分布"
            :summary="stationSummary"
            :show-summary="false"
            height="266px"
          />
          <div v-else class="empty-block" style="min-height: 266px">
            <el-empty description="暂无电站数据" :image-size="80" />
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 12px;
  padding: 14px 15px;
  border: 1px solid var(--ni-border-subtle);
  border-radius: var(--ni-radius-md);
  background: var(--ni-surface-1);
  box-shadow: none;
}

.stat-icon {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  border-radius: var(--ni-radius-sm);
  background: var(--ni-action-soft);
  color: var(--ni-action-ink);
  font-size: 18px;
}

.stat-card.success .stat-icon {
  background: var(--ni-state-normal-soft);
  color: var(--ni-state-normal-ink);
}

.stat-card.danger .stat-icon {
  background: var(--ni-critical-soft);
  color: var(--ni-critical-ink);
}

.stat-card.warning .stat-icon {
  background: var(--ni-warning-soft);
  color: var(--ni-warning-ink);
}

.stat-card.danger {
  border-color: var(--ni-critical-border);
  background: var(--ni-critical-soft);
}

.stat-card.warning {
  border-color: var(--ni-warning-border);
  background: var(--ni-warning-soft);
}

.stat-card.danger .stat-content strong {
  color: var(--ni-critical-ink-strong);
}

.stat-card.warning .stat-content strong {
  color: var(--ni-warning-ink-strong);
}

.stat-content {
  min-width: 0;
}

.stat-content span {
  display: block;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
  white-space: nowrap;
}

.stat-content strong {
  display: block;
  margin-top: 2px;
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: 31px;
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 620;
  line-height: 1.05;
}

.stat-content small {
  margin-left: 5px;
  color: var(--ni-text-muted);
  font-family: var(--ni-font-ui);
  font-size: var(--ni-text-xs);
  font-weight: 500;
}

.dashboard-main-grid {
  display: grid;
  min-width: 0;
  grid-template-columns: minmax(0, 1.55fr) minmax(340px, 0.85fr);
  gap: var(--ni-space-4);
  margin-bottom: 16px;
}

.dashboard-bottom-grid {
  display: grid;
  min-width: 0;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.25fr);
  gap: var(--ni-space-4);
}

.dashboard-main-grid > *,
.dashboard-bottom-grid > * {
  min-width: 0;
}

.ranking-list {
  padding: 6px 16px 10px;
}

.ranking-row {
  display: grid;
  width: 100%;
  grid-template-columns: 28px minmax(130px, 1.2fr) minmax(80px, 1fr) 64px;
  align-items: center;
  gap: 10px;
  min-height: 54px;
  padding: 10px 6px;
  border: 0;
  border-bottom: 1px solid var(--ni-border-subtle);
  background: transparent;
  color: var(--ni-text-primary);
  text-align: left;
  cursor: pointer;
}

.ranking-row:last-child {
  border-bottom: 0;
}

.ranking-row:hover {
  background: var(--ni-hover-surface);
}

.ranking-index {
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
}

.ranking-info {
  min-width: 0;
}

.ranking-info strong,
.ranking-info small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ranking-info strong {
  color: var(--ni-text-primary);
  font-size: var(--ni-text-sm);
  font-weight: 650;
}

.ranking-info small {
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
}

.ranking-bar {
  height: 5px;
  overflow: hidden;
  border-radius: var(--ni-radius-pill);
  background: var(--ni-gray-line);
}

.ranking-bar i {
  display: block;
  height: 100%;
  border-radius: var(--ni-radius-pill);
  background: var(--ni-action);
}

.ranking-bar i.low {
  background: var(--ni-warning);
}

.ranking-value {
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-md);
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 600;
  text-align: right;
}

.recent-alarm-list {
  padding: 2px 16px 10px;
}

.recent-alarm {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: start;
  gap: 11px;
  padding: 13px 2px;
  border-bottom: 1px solid var(--ni-border-subtle);
}

.recent-alarm:last-child {
  border-bottom: 0;
}

.recent-alarm-main {
  min-width: 0;
}

.recent-alarm-main strong,
.recent-alarm-main span {
  display: block;
}

.recent-alarm-main strong {
  overflow: hidden;
  color: var(--ni-text-primary);
  font-size: var(--ni-text-sm);
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-alarm-main span {
  margin-top: 2px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.recent-alarm-meta {
  display: flex;
  align-items: flex-end;
  flex-direction: column;
  gap: 4px;
}

.recent-alarm-meta small {
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
  white-space: nowrap;
}

.station-status-body {
  padding-top: 10px;
  padding-bottom: 10px;
}

@media (max-width: 1350px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1100px) {
  .dashboard-main-grid,
  .dashboard-bottom-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr 1fr;
  }

  .stat-card {
    padding: 12px;
  }

  .stat-icon {
    width: 32px;
    height: 32px;
    flex-basis: 32px;
    font-size: 16px;
  }

  .stat-content strong {
    font-size: 26px;
  }

  .ranking-row {
    grid-template-columns: 22px minmax(110px, 1fr) 56px;
  }

  .ranking-bar {
    display: none;
  }
}
</style>
