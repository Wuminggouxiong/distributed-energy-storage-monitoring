<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { deviceApi, monitoringApi } from '../api'
import LineChart from '../components/LineChart.vue'
import { buildMetricOption, metricDefinitions, metricByKey } from '../utils/metrics'
import { deviceStatusMap, dictLabel, formatNumber, formatTime, toLocalIso } from '../utils/dict'

const route = useRoute()
const devices = ref([])
const stationFilter = ref(null)
const deviceId = ref(null)
const rangeType = ref('24')
const dateRange = ref([])
const metric = ref('soc')
const rows = ref([])
const loading = ref(false)
const tablePage = reactive({ pageNum: 1, pageSize: 10 })
let searchTimer

const stationOptions = computed(() => {
  const map = new Map()
  devices.value.forEach((device) => {
    if (!map.has(device.stationId)) map.set(device.stationId, device.stationName)
  })
  return Array.from(map, ([value, label]) => ({ value, label }))
})

const filteredDevices = computed(() =>
  devices.value.filter((device) => !stationFilter.value || device.stationId === stationFilter.value)
)
const selectedDevice = computed(() => devices.value.find((item) => item.id === deviceId.value) || null)
const metricInfo = computed(() => metricByKey(metric.value))
const chartOption = computed(() => buildMetricOption(rows.value, metric.value))
const pagedRows = computed(() => {
  const start = (tablePage.pageNum - 1) * tablePage.pageSize
  return rows.value.slice(start, start + tablePage.pageSize)
})
const summary = computed(() => {
  if (!rows.value.length) return null
  const values = rows.value.map((row) => Number(row[metric.value]))
  const min = Math.min(...values)
  const max = Math.max(...values)
  const latest = values[values.length - 1]
  const info = metricInfo.value
  return {
    latest: `${formatNumber(latest, info.digits)} ${info.unit}`,
    min: `${formatNumber(min, info.digits)} ${info.unit}`,
    max: `${formatNumber(max, info.digits)} ${info.unit}`,
    count: values.length
  }
})

async function loadDevices() {
  const result = await deviceApi.page({ pageNum: 1, pageSize: 500, deviceType: 'BATTERY' })
  devices.value = result.records
  const queryId = Number(route.query.deviceId)
  if (devices.value.some((item) => item.id === queryId)) {
    deviceId.value = queryId
    stationFilter.value = devices.value.find((item) => item.id === queryId)?.stationId || null
  } else {
    deviceId.value = devices.value.find((item) => item.status === 'ONLINE')?.id || devices.value[0]?.id || null
  }
}

function resolveRange() {
  if (rangeType.value === 'custom' && dateRange.value?.length === 2) {
    return { start: dateRange.value[0], end: dateRange.value[1] }
  }
  const hours = Number(rangeType.value) || 24
  const end = new Date()
  return { start: new Date(end.getTime() - hours * 3600 * 1000), end }
}

async function loadData() {
  if (!deviceId.value) {
    rows.value = []
    return
  }
  loading.value = true
  try {
    const { start, end } = resolveRange()
    rows.value = await monitoringApi.history(deviceId.value, {
      startTime: toLocalIso(start),
      endTime: toLocalIso(end),
      limit: 2000
    })
    tablePage.pageNum = 1
  } finally {
    loading.value = false
  }
}

function scheduleLoad() {
  window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(loadData, 80)
}

watch(stationFilter, () => {
  if (!filteredDevices.value.some((item) => item.id === deviceId.value)) {
    deviceId.value = filteredDevices.value[0]?.id || null
  }
})

watch([deviceId, rangeType, dateRange], ([, type], oldValues) => {
  if (type === 'custom' && !dateRange.value?.length) return
  scheduleLoad()
}, { deep: true })

watch(metric, () => {
  tablePage.pageNum = 1
})

onMounted(async () => {
  await loadDevices()
  await loadData()
})
</script>

<template>
  <div class="page-wrap">
    <div class="page-intro">
      <div>
        <h2>历史运行数据</h2>
        <p>按设备与时间范围查询已持久化的运行数据，选择指标查看变化曲线，并在下方核对原始采样记录。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>

    <section class="surface-panel history-filter">
      <div class="filter-bar">
        <el-select v-model="stationFilter" clearable placeholder="全部电站" style="width: 180px">
          <el-option v-for="station in stationOptions" :key="station.value" :label="station.label" :value="station.value" />
        </el-select>
        <el-select v-model="deviceId" filterable placeholder="选择电池组" class="filter-keyword">
          <el-option
            v-for="device in filteredDevices"
            :key="device.id"
            :label="`${device.deviceName} · ${device.deviceCode}`"
            :value="device.id"
          />
        </el-select>
        <el-radio-group v-model="rangeType" size="default">
          <el-radio-button value="6">近 6 小时</el-radio-button>
          <el-radio-button value="24">近 24 小时</el-radio-button>
          <el-radio-button value="72">近 72 小时</el-radio-button>
          <el-radio-button value="custom">自定义</el-radio-button>
        </el-radio-group>
        <el-date-picker
          v-if="rangeType === 'custom'"
          v-model="dateRange"
          type="datetimerange"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          range-separator="至"
          style="width: 360px"
        />
        <el-button type="primary" plain :icon="Search" @click="loadData">查询</el-button>
      </div>
      <div v-if="selectedDevice" class="history-device-strip">
        <div>
          <strong>{{ selectedDevice.deviceName }}</strong>
          <span class="mono">{{ selectedDevice.deviceCode }}</span>
          <span>{{ selectedDevice.stationName }}</span>
          <el-tag size="small" :type="selectedDevice.status === 'ONLINE' ? 'success' : 'info'" effect="light">
            {{ dictLabel(deviceStatusMap, selectedDevice.status) }}
          </el-tag>
        </div>
        <div v-if="summary" class="history-summary">
          <span>采样点 <b>{{ summary.count }}</b></span>
          <span>最新 <b>{{ summary.latest }}</b></span>
          <span>最小 <b>{{ summary.min }}</b></span>
          <span>最大 <b>{{ summary.max }}</b></span>
        </div>
      </div>
    </section>

    <section class="surface-panel" style="margin-top: 16px">
      <div class="panel-head chart-head">
        <div>
          <h3>{{ metricInfo.label }}变化曲线</h3>
          <small>时间范围：{{ rangeType === 'custom' ? '自定义区间' : `最近 ${rangeType} 小时` }}</small>
        </div>
        <el-radio-group v-model="metric" size="small">
          <el-radio-button v-for="item in metricDefinitions" :key="item.key" :value="item.key">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
      </div>
      <div class="panel-body">
        <LineChart v-if="rows.length" :option="chartOption" :loading="loading" height="360px" />
        <div v-else class="empty-block" style="min-height: 360px">
          <el-empty description="所选时间范围内暂无运行数据" :image-size="84" />
        </div>
      </div>
    </section>

    <section class="surface-panel" style="margin-top: 16px">
      <div class="panel-head">
        <div>
          <h3>原始采样记录</h3>
          <small>共 {{ rows.length }} 条，按采集时间升序排列</small>
        </div>
      </div>
      <el-table v-loading="loading" :data="pagedRows" size="small">
        <el-table-column label="采集时间" width="168">
          <template #default="{ row }">{{ formatTime(row.collectTime) }}</template>
        </el-table-column>
        <el-table-column label="电压 (V)" align="right">
          <template #default="{ row }">{{ formatNumber(row.voltage, 2) }}</template>
        </el-table-column>
        <el-table-column label="电流 (A)" align="right">
          <template #default="{ row }">{{ formatNumber(row.current, 2) }}</template>
        </el-table-column>
        <el-table-column label="温度 (℃)" align="right">
          <template #default="{ row }">{{ formatNumber(row.temperature, 2) }}</template>
        </el-table-column>
        <el-table-column label="SOC (%)" align="right">
          <template #default="{ row }">{{ formatNumber(row.soc, 2) }}</template>
        </el-table-column>
        <el-table-column label="监测 SOH (%)" align="right">
          <template #default="{ row }">{{ formatNumber(row.soh, 2) }}</template>
        </el-table-column>
        <el-table-column label="功率 (kW)" align="right">
          <template #default="{ row }">{{ formatNumber(row.power, 2) }}</template>
        </el-table-column>
        <el-table-column label="累计循环" align="right">
          <template #default="{ row }">{{ formatNumber(row.cycleCount, 2) }}</template>
        </el-table-column>
      </el-table>
      <div class="table-pagination">
        <el-pagination
          v-model:current-page="tablePage.pageNum"
          v-model:page-size="tablePage.pageSize"
          :total="rows.length"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          size="small"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.history-filter .filter-bar {
  border-bottom: 0;
}

.history-device-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 18px;
  border-top: 1px solid var(--line);
  background: #f8faf8;
}

.history-device-strip > div:first-child {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.history-device-strip .mono {
  color: var(--muted);
  font-size: 12px;
}

.history-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: var(--muted);
  font-size: 12px;
}

.history-summary b {
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}

.chart-head {
  flex-wrap: wrap;
}

@media (max-width: 800px) {
  .history-device-strip {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
