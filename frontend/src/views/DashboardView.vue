<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Monitor, Refresh } from '@element-plus/icons-vue'
import { dashboardApi, monitoringApi } from '../api'
import LineChart from '../components/LineChart.vue'
import {
  alarmLevelMap, alarmStatusMap, alarmTypeMap, dictLabel, dictTag,
  formatNumber, formatShortTime, formatTime, stationStatusMap, toLocalIso
} from '../utils/dict'

const router = useRouter()
const loading = ref(true)
const refreshing = ref(false)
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

const statCards = computed(() => [
  { label: '储能电站', value: overview.value.stationTotal, unit: '座', icon: 'OfficeBuilding', tone: 'primary' },
  { label: '设备总数', value: overview.value.deviceTotal, unit: '台', icon: 'Cpu', tone: 'primary' },
  { label: '在线设备', value: overview.value.onlineDeviceCount, unit: '台', icon: 'Connection', tone: 'success' },
  { label: '故障设备', value: overview.value.faultDeviceCount, unit: '台', icon: 'Warning', tone: 'danger' },
  { label: '待处理告警', value: overview.value.pendingAlarmCount, unit: '条', icon: 'Bell', tone: 'warning' },
  { label: '平均 SOH', value: formatNumber(overview.value.averageSoh, 2), unit: '%', icon: 'DataAnalysis', tone: 'primary' }
])

const batteryOptions = computed(() => monitors.value.filter((item) => item.deviceType === 'BATTERY' && item.latestData))

const trendOption = computed(() => ({
  color: ['#247a64', '#d0742d'],
  animationDuration: 500,
  tooltip: {
    trigger: 'axis',
    backgroundColor: '#17342d',
    borderWidth: 0,
    textStyle: { color: '#f3f8f6' },
    valueFormatter: (value) => `${Number(value).toFixed(2)}%`
  },
  legend: { right: 8, top: 4, itemWidth: 16, itemHeight: 3, textStyle: { color: '#62726c' } },
  grid: { left: 46, right: 24, top: 42, bottom: 36 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trendRows.value.map((row) => formatShortTime(row.collectTime)),
    axisLine: { lineStyle: { color: '#d7e0da' } },
    axisLabel: { color: '#77857f', fontSize: 11 },
    axisTick: { show: false }
  },
  yAxis: {
    type: 'value',
    min: 70,
    max: 100,
    axisLabel: { color: '#77857f', formatter: '{value}%' },
    splitLine: { lineStyle: { color: '#edf1ee' } }
  },
  series: [
    {
      name: 'SOC 剩余电量',
      type: 'line',
      smooth: false,
      showSymbol: false,
      lineStyle: { width: 2 },
      areaStyle: { color: 'rgba(36, 122, 100, 0.09)' },
      data: trendRows.value.map((row) => Number(row.soc))
    },
    {
      name: '监测 SOH',
      type: 'line',
      smooth: false,
      showSymbol: false,
      lineStyle: { width: 2 },
      data: trendRows.value.map((row) => Number(row.soh))
    }
  ]
}))

const stationOption = computed(() => {
  const colors = { RUNNING: '#27865d', MAINTENANCE: '#c5841b', OFFLINE: '#7f8c86' }
  return {
    color: overview.value.stationStatusDistribution.map((item) => colors[item.status] || '#8ba099'),
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 座（{d}%）' },
    legend: {
      bottom: 4,
      left: 'center',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: '#5f7069' }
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
          fill: '#172420',
          fontSize: 28,
          fontWeight: 700,
          textAlign: 'center'
        }
      },
      {
        type: 'text',
        left: 'center',
        top: '49%',
        style: { text: '电站总数', fill: '#74827d', fontSize: 11, textAlign: 'center' }
      }
    ]
  }
})

async function loadDashboard(showLoading = false) {
  if (showLoading) loading.value = true
  else refreshing.value = true
  try {
    const [data, monitorData] = await Promise.all([dashboardApi.overview(), monitoringApi.overview()])
    overview.value = data
    monitors.value = monitorData
    const available = batteryOptions.value
    if (!available.some((item) => item.deviceId === trendDeviceId.value)) {
      trendDeviceId.value = available.find((item) => item.deviceStatus === 'ONLINE')?.deviceId || available[0]?.deviceId || null
    }
    await loadTrend()
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

async function loadTrend() {
  if (!trendDeviceId.value) {
    trendRows.value = []
    return
  }
  const end = new Date()
  const start = new Date(end.getTime() - 24 * 3600 * 1000)
  trendRows.value = await monitoringApi.history(trendDeviceId.value, {
    startTime: toLocalIso(start),
    endTime: toLocalIso(end),
    limit: 600
  })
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
        <h2>储能运行全景</h2>
        <p>聚合电站、设备、告警与健康度数据，所有指标均来自后端实时查询与模拟采集结果。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="refreshing" @click="loadDashboard(false)">刷新数据</el-button>
        <el-button type="primary" :icon="Monitor" @click="router.push('/monitoring')">进入实时监测</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div v-for="card in statCards" :key="card.label" class="stat-card" :class="card.tone">
        <div class="stat-icon"><el-icon><component :is="card.icon" /></el-icon></div>
        <div class="stat-content">
          <span>{{ card.label }}</span>
          <strong>{{ card.value }}<small>{{ card.unit }}</small></strong>
        </div>
      </div>
    </div>

    <div class="dashboard-main-grid">
      <section class="surface-panel">
        <div class="panel-head">
          <div>
            <h3>运行趋势</h3>
            <small>选定电池组近 24 小时 SOC 与监测 SOH 变化</small>
          </div>
          <el-select v-model="trendDeviceId" placeholder="选择电池组" style="width: 210px" @change="loadTrend">
            <el-option
              v-for="item in batteryOptions"
              :key="item.deviceId"
              :label="`${item.deviceName} · ${item.deviceCode}`"
              :value="item.deviceId"
            />
          </el-select>
        </div>
        <div class="panel-body">
          <LineChart v-if="trendRows.length" :option="trendOption" height="286px" />
          <div v-else class="empty-block" style="min-height: 286px">
            <el-empty description="暂无可展示的运行趋势" :image-size="80" />
          </div>
        </div>
      </section>

      <section class="surface-panel">
        <div class="panel-head">
          <div>
            <h3>电站运行状态</h3>
            <small>按电站当前运行状态统计</small>
          </div>
        </div>
        <div class="panel-body">
          <LineChart v-if="overview.stationStatusDistribution.length" :option="stationOption" height="286px" />
          <div v-else class="empty-block" style="min-height: 286px">
            <el-empty description="暂无电站数据" :image-size="80" />
          </div>
        </div>
      </section>
    </div>

    <div class="dashboard-bottom-grid">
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
              <i :style="{ width: `${Math.max(0, Math.min(100, Number(item.soh)))}%` }" :class="{ low: Number(item.soh) < 90 }" />
            </span>
            <span class="ranking-value mono">{{ formatNumber(item.soh, 2) }}%</span>
          </button>
          <el-empty v-if="!overview.healthRanking.length" description="暂无健康度数据" :image-size="72" />
        </div>
      </section>

      <section class="surface-panel">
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
  padding: 15px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--shadow);
}

.stat-icon {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  place-items: center;
  border-radius: 7px;
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 19px;
}

.stat-card.success .stat-icon {
  background: #e7f4ec;
  color: var(--success);
}

.stat-card.danger .stat-icon {
  background: var(--danger-soft);
  color: var(--danger);
}

.stat-card.warning .stat-icon {
  background: var(--warning-soft);
  color: var(--warning);
}

.stat-content {
  min-width: 0;
}

.stat-content span {
  display: block;
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
}

.stat-content strong {
  display: block;
  margin-top: 2px;
  color: var(--ink);
  font-size: 24px;
  line-height: 1.25;
  font-variant-numeric: tabular-nums;
}

.stat-content small {
  margin-left: 3px;
  color: var(--muted);
  font-size: 11px;
  font-weight: 400;
}

.dashboard-main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(340px, 0.85fr);
  gap: 16px;
  margin-bottom: 16px;
}

.dashboard-bottom-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.25fr);
  gap: 16px;
}

.ranking-list {
  padding: 8px 16px 12px;
}

.ranking-row {
  display: grid;
  width: 100%;
  grid-template-columns: 28px minmax(130px, 1.2fr) minmax(80px, 1fr) 64px;
  align-items: center;
  gap: 10px;
  padding: 11px 4px;
  border: 0;
  border-bottom: 1px solid #edf1ee;
  background: transparent;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
}

.ranking-row:last-child {
  border-bottom: 0;
}

.ranking-row:hover {
  background: #f8faf8;
}

.ranking-index {
  color: #8a9993;
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 12px;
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
  font-size: 13px;
}

.ranking-info small {
  color: var(--muted);
  font-size: 11px;
}

.ranking-bar {
  height: 7px;
  overflow: hidden;
  border-radius: 4px;
  background: #eaf0ec;
}

.ranking-bar i {
  display: block;
  height: 100%;
  border-radius: 4px;
  background: #2f9070;
}

.ranking-bar i.low {
  background: #d19234;
}

.ranking-value {
  color: #30423b;
  font-size: 12px;
  text-align: right;
}

.recent-alarm-list {
  padding: 4px 16px 10px;
}

.recent-alarm {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: start;
  gap: 11px;
  padding: 12px 2px;
  border-bottom: 1px solid #edf1ee;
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
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-alarm-main span {
  margin-top: 2px;
  color: var(--muted);
  font-size: 12px;
}

.recent-alarm-meta {
  display: flex;
  align-items: flex-end;
  flex-direction: column;
  gap: 4px;
}

.recent-alarm-meta small {
  color: #87958f;
  font-size: 11px;
  white-space: nowrap;
}

@media (max-width: 1350px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1100px) {
  .dashboard-main-grid,
  .dashboard-bottom-grid {
    grid-template-columns: 1fr;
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
    font-size: 20px;
  }

  .ranking-row {
    grid-template-columns: 22px minmax(110px, 1fr) 56px;
  }

  .ranking-bar {
    display: none;
  }
}
</style>
