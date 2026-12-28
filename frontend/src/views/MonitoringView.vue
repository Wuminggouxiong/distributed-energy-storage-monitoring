<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, VideoPause, VideoPlay } from '@element-plus/icons-vue'
import { monitoringApi, stationApi } from '../api'
import { useAuth } from '../stores/auth'
import LineChart from '../components/LineChart.vue'
import { buildMetricOption, metricDefinitions, metricByKey } from '../utils/metrics'
import {
  deviceStatusMap, dictLabel, dictTag, formatNumber, formatShortTime, formatTime, toLocalIso
} from '../utils/dict'

const route = useRoute()
const router = useRouter()
const { hasAnyRole } = useAuth()
const isAdmin = hasAnyRole(['ADMIN'])
const canOperate = hasAnyRole(['ADMIN', 'OPERATOR'])

const initialLoading = ref(true)
const refreshing = ref(false)
const collecting = ref(false)
const monitors = ref([])
const stations = ref([])
const stationFilter = ref(null)
const selectedId = ref(null)
const historyRows = ref([])
const historyLoading = ref(false)
const metric = ref('soc')
const simulation = ref({ running: false, intervalMs: 5000, tickCount: 0, lastCollectTime: null })
let timer

const batteryDevices = computed(() => monitors.value.filter((item) => item.deviceType === 'BATTERY'))
const selected = computed(() => batteryDevices.value.find((item) => item.deviceId === selectedId.value) || null)
const latest = computed(() => selected.value?.latestData || null)
const metricInfo = computed(() => metricByKey(metric.value))
const chartOption = computed(() => buildMetricOption(historyRows.value, metric.value))

const metricCards = computed(() => {
  if (!latest.value) return []
  const d = latest.value
  return [
    { label: 'SOC 剩余电量', value: formatNumber(d.soc, 1), unit: '%', note: d.soc <= 15 ? '低于预警阈值' : '当前电量状态', tone: d.soc <= 15 ? 'danger' : '' },
    { label: '监测 SOH', value: formatNumber(d.soh, 2), unit: '%', note: '模拟监测值，非容量评估结论', tone: d.soh <= 80 ? 'danger' : '' },
    { label: '电池温度', value: formatNumber(d.temperature, 1), unit: '℃', note: d.temperature >= 45 ? '温度超过预警阈值' : '温度处于正常范围', tone: d.temperature >= 45 ? 'danger' : '' },
    { label: '端电压', value: formatNumber(d.voltage, 2), unit: 'V', note: '充放电端电压', tone: '' },
    { label: '电流', value: formatNumber(d.current, 1), unit: 'A', note: d.current < 0 ? '负值表示充电' : '正值表示放电', tone: '' },
    { label: '功率', value: formatNumber(d.power, 2), unit: 'kW', note: `累计循环 ${formatNumber(d.cycleCount, 2)} 次`, tone: '' }
  ]
})

async function loadStatus() {
  simulation.value = await monitoringApi.status()
}

async function loadStations() {
  const result = await stationApi.page({ pageNum: 1, pageSize: 100 })
  stations.value = result.records
}

async function loadOverview(showLoading = false) {
  if (showLoading) initialLoading.value = true
  else refreshing.value = true
  try {
    const data = await monitoringApi.overview({ stationId: stationFilter.value || undefined })
    monitors.value = data
    const ids = batteryDevices.value.map((item) => item.deviceId)
    if (!ids.includes(selectedId.value)) {
      const queryId = Number(route.query.deviceId)
      selectedId.value = ids.includes(queryId) ? queryId : (batteryDevices.value.find((item) => item.deviceStatus === 'ONLINE')?.deviceId || ids[0] || null)
    }
    await loadHistory()
  } finally {
    initialLoading.value = false
    refreshing.value = false
  }
}

function recentWindow() {
  const end = new Date()
  const start = new Date(end.getTime() - 30 * 60 * 1000)
  return { startTime: toLocalIso(start), endTime: toLocalIso(end), limit: 500 }
}

async function loadHistory() {
  if (!selectedId.value) {
    historyRows.value = []
    return
  }
  historyLoading.value = true
  try {
    historyRows.value = await monitoringApi.history(selectedId.value, recentWindow())
  } finally {
    historyLoading.value = false
  }
}

async function selectDevice(id) {
  if (selectedId.value === id) return
  selectedId.value = id
  router.replace({ path: '/monitoring', query: { deviceId: id } })
  await loadHistory()
}

async function silentRefresh() {
  const data = await monitoringApi.overview({ stationId: stationFilter.value || undefined })
  monitors.value = data
  await loadHistory()
  await loadStatus()
}

async function startSimulation() {
  simulation.value = await monitoringApi.start()
  ElMessage.success('模拟采集已启动')
}

async function stopSimulation() {
  simulation.value = await monitoringApi.stop()
  ElMessage.info('模拟采集已暂停')
}

async function collectNow() {
  collecting.value = true
  try {
    const result = await monitoringApi.collect()
    ElMessage.success(`采集完成：本轮生成 ${result.collected} 台设备的运行数据`)
    await silentRefresh()
  } finally {
    collecting.value = false
  }
}

async function injectAnomaly(faultType) {
  if (!selectedId.value) return
  await monitoringApi.injectAnomaly(selectedId.value, faultType)
  const labels = { HIGH_TEMPERATURE: '高温异常', LOW_SOC: '低 SOC', LOW_SOH: '低 SOH' }
  ElMessage.success(`${labels[faultType]}已注入，正在触发采集与告警检测`)
  await collectNow()
}

function exportHint() {
  ElMessage.info('历史数据可在“历史数据”页面按时间范围查询')
  router.push({ path: '/monitoring/history', query: { deviceId: selectedId.value } })
}

watch(stationFilter, () => loadOverview(false))

onMounted(async () => {
  await Promise.all([loadStations(), loadStatus(), loadOverview(true)])
  timer = window.setInterval(async () => {
    try {
      const data = await monitoringApi.overview({ stationId: stationFilter.value || undefined })
      monitors.value = data
      await loadHistory()
    } catch {
      // Global interceptor reports connectivity failures.
    }
  }, 5000)
})

onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <div class="page-wrap" v-loading="initialLoading">
    <div class="page-intro">
      <div>
        <h2>电池组实时监测</h2>
        <p>模拟采集器每 5 秒为在线电池组生成一组具有关联性的运行数据；离线或故障设备不生成正常运行数据。</p>
      </div>
      <div class="page-actions">
        <div class="sim-state" :class="{ running: simulation.running }">
          <span class="status-dot" />
          {{ simulation.running ? '采集运行中' : '采集已暂停' }}
          <small>最近采集 {{ formatTime(simulation.lastCollectTime) }}</small>
        </div>
        <el-button v-if="isAdmin" :icon="simulation.running ? VideoPause : VideoPlay" @click="simulation.running ? stopSimulation() : startSimulation()">
          {{ simulation.running ? '暂停采集' : '启动采集' }}
        </el-button>
        <el-button v-if="canOperate" type="primary" plain :loading="collecting" :icon="Refresh" @click="collectNow">立即采集</el-button>
      </div>
    </div>

    <div class="monitor-toolbar surface-panel">
      <div class="toolbar-left">
        <span class="toolbar-label">电站筛选</span>
        <el-select v-model="stationFilter" clearable placeholder="全部电站" style="width: 210px">
          <el-option v-for="station in stations" :key="station.id" :label="station.stationName" :value="station.id" />
        </el-select>
        <span class="muted">共 {{ batteryDevices.length }} 个电池组</span>
      </div>
      <div class="toolbar-right">
        <el-button :icon="Refresh" :loading="refreshing" @click="silentRefresh">刷新</el-button>
        <el-button @click="exportHint">历史查询</el-button>
      </div>
    </div>

    <div class="monitor-layout">
      <aside class="surface-panel device-list-panel">
        <div class="panel-head">
          <div>
            <h3>设备列表</h3>
            <small>选择电池组查看趋势</small>
          </div>
        </div>
        <div class="device-list">
          <button
            v-for="device in batteryDevices"
            :key="device.deviceId"
            type="button"
            class="device-row"
            :class="{ active: selectedId === device.deviceId }"
            @click="selectDevice(device.deviceId)"
          >
            <div class="device-row-head">
              <div>
                <strong>{{ device.deviceName }}</strong>
                <small class="mono">{{ device.deviceCode }}</small>
              </div>
              <el-tag :type="dictTag(deviceStatusMap, device.deviceStatus)" size="small" effect="light">
                {{ dictLabel(deviceStatusMap, device.deviceStatus) }}
              </el-tag>
            </div>
            <div class="device-row-station">{{ device.stationName }}</div>
            <template v-if="device.latestData">
              <div class="device-row-metrics">
                <span>SOC <b>{{ formatNumber(device.latestData.soc, 1) }}%</b></span>
                <span>SOH <b>{{ formatNumber(device.latestData.soh, 1) }}%</b></span>
                <span>温度 <b>{{ formatNumber(device.latestData.temperature, 1) }}℃</b></span>
              </div>
              <div class="soc-track"><i :style="{ width: `${Number(device.latestData.soc)}%` }" /></div>
            </template>
            <div v-else class="device-no-data">暂无运行数据</div>
          </button>
          <el-empty v-if="!batteryDevices.length" description="当前筛选下没有电池组" :image-size="70" />
        </div>
      </aside>

      <section class="monitor-main">
        <div v-if="selected" class="surface-panel selected-head">
          <div class="selected-info">
            <div class="selected-kicker">{{ selected.stationName }}</div>
            <h3>{{ selected.deviceName }} <span class="mono">{{ selected.deviceCode }}</span></h3>
            <div class="muted">设备型号 {{ selected.model }} · 最新数据 {{ formatTime(latest?.collectTime) }}</div>
          </div>
          <div v-if="canOperate && selected.deviceStatus === 'ONLINE'" class="selected-actions">
            <el-dropdown trigger="click" @command="injectAnomaly">
              <el-button type="warning" plain>
                模拟异常 <el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="HIGH_TEMPERATURE">高温异常</el-dropdown-item>
                  <el-dropdown-item command="LOW_SOC">低 SOC 异常</el-dropdown-item>
                  <el-dropdown-item command="LOW_SOH">低 SOH 异常</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <template v-if="selected">
          <div v-if="latest" class="monitor-cards">
            <div v-for="card in metricCards" :key="card.label" class="monitor-card" :class="card.tone">
              <div class="monitor-card-label">{{ card.label }}</div>
              <div class="monitor-card-value">{{ card.value }}<small>{{ card.unit }}</small></div>
              <div class="monitor-card-note">{{ card.note }}</div>
            </div>
          </div>

          <div class="surface-panel">
            <div class="panel-head chart-head">
              <div>
                <h3>实时趋势</h3>
                <small>最近 30 分钟 · {{ historyRows.length }} 个采样点</small>
              </div>
              <el-radio-group v-model="metric" size="small">
                <el-radio-button v-for="item in metricDefinitions" :key="item.key" :value="item.key">
                  {{ item.label }}
                </el-radio-button>
              </el-radio-group>
            </div>
            <div class="panel-body">
              <LineChart v-if="historyRows.length" :option="chartOption" :loading="historyLoading" height="340px" />
              <div v-else class="empty-block" style="min-height: 340px">
                <el-empty :description="selected.deviceStatus === 'ONLINE' ? '正在等待采集数据' : '设备当前不在线，暂无新增运行数据'" :image-size="84" />
              </div>
            </div>
          </div>
        </template>

        <div v-else class="surface-panel empty-block" style="min-height: 440px">
          <el-empty description="请选择一个电池组查看实时运行状态" />
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.sim-state {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 6px 11px;
  border: 1px solid var(--line);
  border-radius: 6px;
  background: #fff;
  color: var(--muted);
  font-size: 12px;
}

.sim-state.running {
  border-color: #b7d9c8;
  background: #eff8f3;
  color: #246e4f;
}

.sim-state small {
  margin-left: 7px;
  color: #84938d;
  font-size: 11px;
}

.monitor-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
  padding: 12px 16px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.toolbar-label {
  color: #465750;
  font-size: 12px;
  font-weight: 600;
}

.monitor-layout {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr);
  align-items: start;
  gap: 16px;
}

.device-list-panel {
  overflow: hidden;
}

.device-list {
  max-height: calc(100vh - 245px);
  overflow-y: auto;
  padding: 8px;
}

.device-row {
  display: block;
  width: 100%;
  margin-bottom: 6px;
  padding: 12px;
  border: 1px solid transparent;
  border-radius: 7px;
  background: transparent;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
}

.device-row:hover {
  background: #f6f9f7;
}

.device-row.active {
  border-color: #a9cdc1;
  background: #edf6f2;
}

.device-row-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.device-row-head strong,
.device-row-head small {
  display: block;
}

.device-row-head strong {
  font-size: 13px;
}

.device-row-head small {
  margin-top: 2px;
  color: var(--muted);
  font-size: 11px;
}

.device-row-station {
  margin-top: 4px;
  color: var(--muted);
  font-size: 11px;
}

.device-row-metrics {
  display: flex;
  gap: 11px;
  margin-top: 10px;
  color: #71817b;
  font-size: 11px;
}

.device-row-metrics b {
  color: #2e433b;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.soc-track {
  height: 4px;
  margin-top: 8px;
  overflow: hidden;
  border-radius: 3px;
  background: #dce8e1;
}

.soc-track i {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: #2b8c6d;
}

.device-no-data {
  margin-top: 9px;
  color: #8d9b96;
  font-size: 11px;
}

.monitor-main {
  display: grid;
  min-width: 0;
  gap: 16px;
}

.selected-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
}

.selected-kicker {
  color: var(--primary);
  font-size: 11px;
  font-weight: 700;
}

.selected-info h3 {
  margin-top: 2px;
  font-size: 18px;
}

.selected-info h3 span {
  margin-left: 7px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 400;
}

.selected-info .muted {
  margin-top: 3px;
  font-size: 12px;
}

.monitor-cards {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 10px;
}

.monitor-card {
  min-width: 0;
  padding: 13px 12px;
  border: 1px solid var(--line);
  border-top: 2px solid var(--primary);
  border-radius: 7px;
  background: #fff;
}

.monitor-card.danger {
  border-top-color: var(--danger);
  background: #fffafa;
}

.monitor-card-label {
  color: var(--muted);
  font-size: 11px;
  white-space: nowrap;
}

.monitor-card-value {
  margin-top: 4px;
  color: var(--ink);
  font-size: 21px;
  font-weight: 700;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.monitor-card-value small {
  margin-left: 2px;
  color: var(--muted);
  font-size: 11px;
  font-weight: 400;
}

.monitor-card-note {
  margin-top: 3px;
  overflow: hidden;
  color: #7d8c86;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chart-head {
  flex-wrap: wrap;
}

@media (max-width: 1420px) {
  .monitor-cards {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1050px) {
  .monitor-layout {
    grid-template-columns: 1fr;
  }

  .device-list {
    display: grid;
    max-height: 290px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 4px;
  }

  .device-row {
    margin-bottom: 0;
  }
}

@media (max-width: 640px) {
  .monitor-toolbar,
  .selected-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .device-list {
    grid-template-columns: 1fr;
  }

  .monitor-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
