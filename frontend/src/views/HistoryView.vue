<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { deviceApi, monitoringApi } from '../api'
import LineChart from '../components/LineChart.vue'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import { useQueryState } from '../composables/useQueryState'
import { buildMetricOption, buildMetricTrendSummary, metricDefinitions, metricByKey } from '../utils/metrics'
import { deviceStatusMap, dictLabel, formatNumber, formatTime, toLocalIso } from '../utils/dict'

const route = useRoute()
const devices = ref([])
const stationFilter = ref(null)
const deviceId = ref(null)
const rangeType = ref('24')
const dateRange = ref([])
const metric = ref('soc')
const rows = ref([])
const loading = ref(true)
const tablePage = reactive({ pageNum: 1, pageSize: 10 })
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const showData = computed(() => hasUsableData(rows.value.length))
let searchTimer
let lastQueryKey = null
let devicesRequestId = 0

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
const rangeLabel = computed(() => rangeType.value === 'custom' ? '自定义区间' : `最近 ${rangeType.value} 小时`)
const chartTitle = computed(() => `${selectedDevice.value?.deviceName || '当前电池组'} ${metricInfo.value.label} 变化趋势（${rangeLabel.value}）`)
const chartSummary = computed(() => buildMetricTrendSummary(rows.value, metric.value, { rangeLabel: rangeLabel.value }))
const pagedRows = computed(() => {
  const start = (tablePage.pageNum - 1) * tablePage.pageSize
  return rows.value.slice(start, start + tablePage.pageSize)
})
const summary = computed(() => {
  if (!rows.value.length) return null
  let min = Infinity
  let max = -Infinity
  let latest = null
  let count = 0
  for (const row of rows.value) {
    const value = Number(row[metric.value])
    if (!Number.isFinite(value)) continue
    min = Math.min(min, value)
    max = Math.max(max, value)
    latest = value
    count += 1
  }
  if (latest === null) return null
  const info = metricInfo.value
  return {
    latest: `${formatNumber(latest, info.digits)} ${info.unit}`,
    min: `${formatNumber(min, info.digits)} ${info.unit}`,
    max: `${formatNumber(max, info.digits)} ${info.unit}`,
    count
  }
})

async function loadDevices() {
  const current = ++devicesRequestId
  const result = await deviceApi.page({ pageNum: 1, pageSize: 500, deviceType: 'BATTERY' }, { silent: true })
  if (current !== devicesRequestId) return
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
    lastQueryKey = null
    return
  }
  const requestId = beginRequest()
  const { start, end } = resolveRange()
  const requestedDeviceId = deviceId.value
  const queryKey = JSON.stringify([requestedDeviceId, start.getTime(), end.getTime()])
  if (queryKey !== lastQueryKey) {
    rows.value = []
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const result = await monitoringApi.history(requestedDeviceId, {
      startTime: toLocalIso(start),
      endTime: toLocalIso(end)
    }, { silent: true })
    if (!isCurrentRequest(requestId)) return
    rows.value = result
    tablePage.pageNum = 1
    markSuccess(new Date(), requestId)
  } catch (error) {
    markFailure(error, requestId)
  } finally {
    if (isCurrentRequest(requestId)) loading.value = false
  }
}

async function retryLoad() {
  loading.value = true
  try {
    if (!devices.value.length) await loadDevices()
    await loadData()
  } catch (error) {
    markFailure(error)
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
  try {
    await loadDevices()
    await loadData()
  } catch (error) {
    markFailure(error)
  } finally {
    loading.value = false
  }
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
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="历史数据查询失败"
      @retry="retryLoad"
    />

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
          <small>时间范围：{{ rangeLabel }}</small>
        </div>
        <el-radio-group v-model="metric" size="small">
          <el-radio-button v-for="item in metricDefinitions" :key="item.key" :value="item.key">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>
      </div>
      <div
        class="panel-body"
        v-loading="loading && !rows.length"
        :element-loading-text="showData ? '正在加载趋势数据…' : '正在加载历史数据…'"
        element-loading-background="rgba(255, 255, 255, 0.86)"
        :aria-busy="loading && !rows.length"
      >
        <LineChart
          v-if="rows.length"
          :option="chartOption"
          :title="chartTitle"
          :summary="chartSummary"
          :loading="loading"
          height="360px"
        />
        <div v-else-if="showData && !loading" class="empty-block" style="min-height: 360px">
          <el-empty description="所选时间范围内暂无运行数据" :image-size="84" />
        </div>
        <div v-else-if="!showData && !loading" class="empty-block" style="min-height: 360px">
          <el-empty description="历史数据暂不可用，请重新请求" :image-size="84" />
        </div>
        <div v-else class="empty-block" style="min-height: 360px" />
      </div>
    </section>

    <section class="surface-panel" style="margin-top: 16px">
      <div class="panel-head">
        <div>
          <h3>原始采样记录</h3>
          <small v-if="showData">共 {{ rows.length }} 条，按采集时间升序排列</small>
          <small v-else-if="loading">正在加载采样记录…</small>
          <small v-else>采样记录暂不可用</small>
        </div>
      </div>
      <div
        class="data-list-region"
        v-loading="loading"
        :element-loading-text="showData ? '正在刷新数据…' : '正在加载历史数据…'"
        :element-loading-background="showData ? 'rgba(255, 255, 255, 0.62)' : 'rgba(255, 255, 255, 0.86)'"
        :aria-busy="loading"
      >
        <div v-if="showData" class="desktop-table-wrap">
          <el-table :data="pagedRows" size="small">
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
        </div>

        <div v-if="showData" class="mobile-record-list history-record-list">
          <article
            v-for="(row, index) in pagedRows"
            :key="row.id || index"
            class="mobile-record-card history-record-card"
          >
            <div class="mobile-record-head">
              <div>
                <strong>{{ formatTime(row.collectTime) }}</strong>
              </div>
            </div>
            <div class="history-card-primary">
              <div><span>SOC</span><b>{{ formatNumber(row.soc, 2) }}%</b></div>
              <div><span>监测 SOH</span><b>{{ formatNumber(row.soh, 2) }}%</b></div>
              <div><span>温度</span><b>{{ formatNumber(row.temperature, 2) }} ℃</b></div>
            </div>
            <div class="mobile-record-metrics history-card-secondary">
              <span>电压 <b>{{ formatNumber(row.voltage, 2) }} V</b></span>
              <span>电流 <b>{{ formatNumber(row.current, 2) }} A</b></span>
              <span>功率 <b>{{ formatNumber(row.power, 2) }} kW</b></span>
              <span>累计循环 <b>{{ formatNumber(row.cycleCount, 2) }}</b></span>
            </div>
          </article>
          <el-empty v-if="!loading && !pagedRows.length" description="暂无原始采样记录" :image-size="72" />
        </div>

        <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
          <el-empty description="历史数据暂不可用，请重新请求" :image-size="76" />
        </div>

        <div v-if="showData" class="table-pagination">
          <el-pagination
            v-model:current-page="tablePage.pageNum"
            v-model:page-size="tablePage.pageSize"
            :total="rows.length"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next"
            size="small"
          />
        </div>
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
  border-top: 1px solid var(--ni-border-default);
  background: var(--ni-surface-2);
}

.history-device-strip > div:first-child {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.history-device-strip .mono {
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.history-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-xs);
}

.history-summary b {
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-base);
  font-variant-numeric: tabular-nums lining-nums;
}

.chart-head {
  flex-wrap: wrap;
}

.history-record-card .mobile-record-head strong {
  font-size: var(--ni-text-sm);
  font-variant-numeric: tabular-nums lining-nums;
}

.history-card-primary {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--ni-border-default);
}

.history-card-primary > div {
  min-width: 0;
}

.history-card-primary span {
  display: block;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.history-card-primary b {
  display: block;
  margin-top: 2px;
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-md);
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 600;
  white-space: nowrap;
}

.history-card-secondary {
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px solid var(--ni-border-default);
}

@media (max-width: 800px) {
  .history-device-strip {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
