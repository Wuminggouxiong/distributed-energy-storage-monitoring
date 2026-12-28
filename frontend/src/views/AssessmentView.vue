<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { DataAnalysis, Refresh, TrendCharts } from '@element-plus/icons-vue'
import { assessmentApi, deviceApi } from '../api'
import { useAuth } from '../stores/auth'
import LineChart from '../components/LineChart.vue'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import { useQueryState } from '../composables/useQueryState'
import { buildAssessmentTrendSummary } from '../utils/metrics'
import { chartTokens } from '../utils/chartTheme'
import {
  deviceStatusMap, dictLabel, dictTag, formatNumber, formatTime, predictionStatusMap
} from '../utils/dict'

const route = useRoute()
const router = useRouter()
const { hasAnyRole } = useAuth()
const canEvaluate = hasAnyRole(['ADMIN', 'OPERATOR'])

const devices = ref([])
const deviceId = ref(null)
const report = ref(null)
const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure } = useQueryState()
const evaluating = ref(false)
const tablePage = reactive({ pageNum: 1, pageSize: 8 })
let reportDeviceKey = null
let devicesRequestId = 0

const selectedDevice = computed(() => devices.value.find((item) => item.id === deviceId.value) || null)
const currentSoh = computed(() => report.value?.currentSoh === null || report.value?.currentSoh === undefined ? null : Number(report.value.currentSoh))
const distanceToLifeEnd = computed(() => currentSoh.value === null ? null : Math.abs(currentSoh.value - 80))
const statusInfo = computed(() => predictionStatusMap[report.value?.predictionStatus] || { label: report.value?.predictionStatus || '—', tag: 'info' })
const sohRingLabel = computed(() => currentSoh.value === null
  ? ''
  : `容量法评估 SOH ${formatNumber(currentSoh.value, 2)}%，${currentSoh.value <= 80 ? '低于' : '距'}寿命终点 ${formatNumber(distanceToLifeEnd.value, 2)} 个百分点`)
const trendTitle = computed(() => `${report.value?.device?.deviceName || '当前电池组'} 历史 SOH 衰减趋势`)
const trendSummary = computed(() => buildAssessmentTrendSummary(report.value, statusInfo.value?.label || ''))
const historyRows = computed(() => [...(report.value?.history || [])].reverse())
const pagedHistory = computed(() => {
  const start = (tablePage.pageNum - 1) * tablePage.pageSize
  return historyRows.value.slice(start, start + tablePage.pageSize)
})

const trendOption = computed(() => {
  const history = report.value?.history || []
  const sohValues = history.map((item) => Number(item.soh)).filter((value) => Number.isFinite(value))
  const displayedValues = [...sohValues, 80]
  const yAxisMin = Math.min(75, Math.floor(Math.min(...displayedValues) - 3))
  const yAxisMax = Math.max(100, Math.ceil(Math.max(...displayedValues) + 2))
  const series = [
    {
      name: '容量法评估 SOH',
      type: 'line',
      showSymbol: true,
      symbolSize: 6,
      lineStyle: { color: chartTokens.ink, width: 2.2 },
      itemStyle: { color: chartTokens.ink, borderColor: chartTokens.surfaceOverlay, borderWidth: 1.5 },
      data: history.map((item) => [Number(item.cycleCount), Number(item.soh)])
    }
  ]
  const r = report.value
  if (r?.fittedIntercept !== null && r?.fittedIntercept !== undefined && r?.fittedSlope !== null && r?.fittedSlope !== undefined) {
    const intercept = Number(r.fittedIntercept)
    const slope = Number(r.fittedSlope)
    if (slope < 0) {
      const cycles = history.map((item) => Number(item.cycleCount))
      const end = Number(r.currentCycleCount) + Math.min(Number(r.rulCycles || (80 - intercept) / slope - Number(r.currentCycleCount)), 5000)
      const startCycle = Math.max(0, Math.min(...cycles, Number(r.currentCycleCount) - 30))
      series.push({
        name: '线性拟合（演示）',
        type: 'line',
        showSymbol: false,
        lineStyle: { color: chartTokens.estimate, width: 1.6, type: 'dashed' },
        data: [
          [startCycle, intercept + slope * startCycle],
          [Math.max(end, Number(r.currentCycleCount)), intercept + slope * Math.max(end, Number(r.currentCycleCount))]
        ]
      })
    }
  }
  series[0].markLine = {
    silent: true,
    symbol: 'none',
    lineStyle: { color: chartTokens.critical, type: 'dashed', width: 1.2 },
    label: { position: 'insideEndTop', formatter: '寿命终点 80%', color: chartTokens.critical, fontSize: 12 },
    data: [{ yAxis: 80 }]
  }
  return {
    color: [chartTokens.ink, chartTokens.estimate],
    tooltip: {
      trigger: 'item',
      backgroundColor: chartTokens.tooltipBg,
      borderWidth: 0,
      textStyle: { color: chartTokens.tooltipInk },
      formatter: (params) => {
        const value = params.value || []
        return `${params.seriesName}<br/>累计循环：${Number(value[0]).toFixed(1)} 次<br/>SOH：${Number(value[1]).toFixed(2)}%`
      }
    },
    legend: { right: 12, top: 4, textStyle: { color: chartTokens.secondary } },
    grid: { left: 58, right: 28, top: 42, bottom: 46 },
    xAxis: {
      type: 'value',
      name: '累计循环次数',
      nameLocation: 'middle',
      nameGap: 28,
      scale: true,
      axisLabel: { color: chartTokens.secondary, fontSize: 12 },
      axisLine: { lineStyle: { color: chartTokens.axis } },
      splitLine: { lineStyle: { color: chartTokens.grid } }
    },
    yAxis: {
      type: 'value',
      name: 'SOH (%)',
      min: yAxisMin,
      max: yAxisMax,
      scale: false,
      axisLabel: { color: chartTokens.secondary, fontSize: 12, formatter: '{value}%' },
      splitLine: { lineStyle: { color: chartTokens.grid } }
    },
    series
  }
})

function progressColor(percentage) {
  if (percentage <= 80) return chartTokens.critical
  if (percentage <= 90) return chartTokens.warning
  return chartTokens.ink
}

async function loadDevices() {
  const current = ++devicesRequestId
  const result = await deviceApi.page({ pageNum: 1, pageSize: 500, deviceType: 'BATTERY' }, { silent: true })
  if (current !== devicesRequestId) return
  devices.value = result.records
  const queryId = Number(route.query.deviceId)
  if (devices.value.some((item) => item.id === queryId)) {
    deviceId.value = queryId
  } else {
    deviceId.value = devices.value.find((item) => item.status === 'ONLINE')?.id || devices.value[0]?.id || null
  }
}

async function loadReport() {
  if (!deviceId.value) {
    report.value = null
    return
  }
  const requestId = beginRequest()
  const requestedDeviceId = deviceId.value
  if (reportDeviceKey !== requestedDeviceId) {
    report.value = null
    reportDeviceKey = requestedDeviceId
  }
  loading.value = true
  try {
    const result = await assessmentApi.report(requestedDeviceId, { silent: true })
    if (!isCurrentRequest(requestId)) return
    report.value = result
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
    if (deviceId.value) {
      await loadReport()
    } else {
      markSuccess()
    }
  } catch (error) {
    markFailure(error)
  } finally {
    loading.value = false
  }
}

async function runEvaluation() {
  if (!deviceId.value) return
  evaluating.value = true
  const requestId = beginRequest()
  const requestedDeviceId = deviceId.value
  try {
    const result = await assessmentApi.evaluate(requestedDeviceId)
    if (!isCurrentRequest(requestId)) return
    report.value = result
    reportDeviceKey = requestedDeviceId
    markSuccess(new Date(), requestId)
    ElMessage.success('寿命评估已完成，并已保存本次评估记录')
  } finally {
    evaluating.value = false
  }
}

function onDeviceChange(value) {
  router.replace({ path: '/assessment', query: { deviceId: value } })
  loadReport()
}

function goMonitoring() {
  router.push({ path: '/monitoring', query: { deviceId: deviceId.value } })
}

function goHistory() {
  router.push({ path: '/monitoring/history', query: { deviceId: deviceId.value } })
}

watch(() => route.query.deviceId, (value) => {
  const id = Number(value)
  if (id && id !== deviceId.value && devices.value.some((item) => item.id === id)) {
    deviceId.value = id
    loadReport()
  }
})

onMounted(async () => {
  try {
    await loadDevices()
    await loadReport()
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
        <h2>电池健康度与剩余寿命评估</h2>
        <p>SOH 由实际可用容量与额定容量计算；RUL 根据历史评估记录拟合线性衰减趋势，结果是演示用估算值。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadReport">刷新</el-button>
        <el-button v-if="canEvaluate" type="primary" :icon="DataAnalysis" :loading="evaluating" @click="runEvaluation">
          执行寿命评估
        </el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="report ? lastSuccessAt : null"
      :loading="loading"
      title="寿命评估数据刷新失败"
      @retry="retryLoad"
    />

    <div class="assessment-toolbar surface-panel">
      <div class="toolbar-group">
        <span class="muted">评估对象</span>
        <el-select v-model="deviceId" class="assessment-device-select" filterable @change="onDeviceChange">
          <el-option
            v-for="device in devices"
            :key="device.id"
            :label="`${device.deviceName} · ${device.deviceCode}`"
            :value="device.id"
          />
        </el-select>
        <template v-if="selectedDevice">
          <el-tag :type="dictTag(deviceStatusMap, selectedDevice.status)" effect="light">
            {{ dictLabel(deviceStatusMap, selectedDevice.status) }}
          </el-tag>
          <span class="muted">{{ selectedDevice.stationName }} · {{ selectedDevice.model }}</span>
        </template>
      </div>
      <div class="toolbar-group">
        <el-button size="small" @click="goMonitoring">实时监测</el-button>
        <el-button size="small" @click="goHistory">历史数据</el-button>
      </div>
    </div>

    <div
      class="assessment-report-region"
      v-loading="loading && !report"
      :element-loading-text="lastSuccessAt ? '正在加载评估报告…' : '加载中…'"
      element-loading-background="rgba(255, 255, 255, 0.78)"
      :aria-busy="loading && !report"
    >
    <template v-if="report">
      <div class="assessment-top">
        <section class="surface-panel report-card">
          <div class="panel-head">
            <div>
              <h3>健康状态评估</h3>
              <small>{{ report.device.deviceName }} · {{ report.device.deviceCode }}</small>
            </div>
            <el-tag :type="statusInfo.tag" effect="light">{{ statusInfo.label }}</el-tag>
          </div>
          <div v-if="currentSoh !== null" class="report-card-body">
            <div class="soh-ring" role="img" :aria-label="sohRingLabel">
              <el-progress
                type="circle"
                :percentage="Math.min(100, Math.max(0, currentSoh))"
                :width="142"
                :stroke-width="10"
                :color="progressColor"
              >
                <template #default>
                  <strong>{{ formatNumber(currentSoh, 2) }}%</strong>
                  <span>SOH</span>
                </template>
              </el-progress>
              <small>
                {{ currentSoh <= 80 ? `低于寿命终点 ${formatNumber(distanceToLifeEnd, 2)} 个百分点` : `距寿命终点 ${formatNumber(distanceToLifeEnd, 2)} 个百分点` }}
              </small>
            </div>
            <div class="report-metrics">
              <div class="report-metric">
                <span>实际可用容量</span>
                <strong>{{ formatNumber(report.actualCapacityAh, 2) }} <small>Ah</small></strong>
              </div>
              <div class="report-metric">
                <span>额定容量</span>
                <strong>{{ formatNumber(report.ratedCapacityAh, 2) }} <small>Ah</small></strong>
              </div>
              <div class="report-metric">
                <span>当前累计循环</span>
                <strong>{{ formatNumber(report.currentCycleCount, 2) }} <small>次</small></strong>
              </div>
              <div class="report-metric">
                <span>最近评估时间</span>
                <strong class="time-value">{{ formatTime(report.evaluatedAt) }}</strong>
              </div>
            </div>
          </div>
          <div v-else class="empty-block" style="min-height: 225px">
            <el-empty description="该电池组尚未执行容量法评估">
              <el-button v-if="canEvaluate" type="primary" @click="runEvaluation">立即评估</el-button>
            </el-empty>
          </div>
        </section>

        <section class="surface-panel prediction-card">
          <div class="panel-head">
            <div>
              <h3>剩余寿命预测</h3>
              <small>基于历史 SOH 与循环次数的线性回归</small>
            </div>
            <el-tag type="warning" effect="plain">估算值</el-tag>
          </div>
          <div class="panel-body">
            <div class="rul-numbers">
              <div>
                <span>预计剩余循环次数</span>
                <strong>{{ formatNumber(report.rulCycles, 0) }} <small>次</small></strong>
              </div>
              <div>
                <span>预计剩余使用天数</span>
                <strong>{{ formatNumber(report.rulDays, 0) }} <small>天</small></strong>
              </div>
            </div>
            <div class="prediction-detail">
              <div><span>拟合方程</span><b class="mono">SOH = {{ formatNumber(report.history?.at(-1)?.fittedIntercept, 4) }} + ({{ formatNumber(report.history?.at(-1)?.fittedSlope, 6) }}) × n</b></div>
              <div><span>拟合优度 R²</span><b class="mono">{{ formatNumber(report.history?.at(-1)?.fitRSquared, 4) }}</b></div>
              <div><span>预计终点循环</span><b class="mono">{{ formatNumber(report.predictedEndCycle, 0) }} 次</b></div>
              <div><span>平均每日循环</span><b class="mono">{{ formatNumber(report.averageDailyCycles, 2) }} 次/天</b></div>
            </div>
            <el-alert
              v-if="report.history?.length"
              :title="report.history.at(-1).note"
              :type="report.predictionStatus === 'OK' ? 'success' : 'warning'"
              :closable="false"
              show-icon
            />
          </div>
        </section>
      </div>

      <section class="surface-panel" style="margin-top: 16px">
        <div class="panel-head">
          <div>
            <h3>历史 SOH 衰减趋势</h3>
            <small>横轴为累计循环次数，纵轴为容量法计算的 SOH；历史记录共 {{ report.history.length }} 条</small>
          </div>
          <span class="model-badge"><el-icon><TrendCharts /></el-icon> 简化线性模型</span>
        </div>
        <div class="panel-body">
          <LineChart
            v-if="report.history.length"
            :option="trendOption"
            :title="trendTitle"
            :summary="trendSummary"
            height="330px"
          />
          <div v-else class="empty-block" style="min-height: 330px">
            <el-empty description="暂无历史评估记录，执行评估后可查看衰减趋势" :image-size="84" />
          </div>
        </div>
      </section>

      <el-alert
        class="model-note"
        title="模型说明"
        :description="report.modelDescription"
        type="info"
        :closable="false"
        show-icon
      />

      <section class="surface-panel" style="margin-top: 16px">
        <div class="panel-head">
          <div>
            <h3>评估记录</h3>
            <small>每次评估结果均独立保存，用于追溯健康度变化</small>
          </div>
        </div>
        <div
          class="data-list-region"
          v-loading="loading"
          element-loading-text="正在刷新评估记录…"
          element-loading-background="rgba(255, 255, 255, 0.62)"
          :aria-busy="loading"
        >
          <div class="desktop-table-wrap">
            <el-table :data="pagedHistory" size="small">
              <el-table-column label="评估时间" width="168">
                <template #default="{ row }">{{ formatTime(row.assessedAt) }}</template>
              </el-table-column>
              <el-table-column label="累计循环" width="105" align="right">
                <template #default="{ row }">{{ formatNumber(row.cycleCount, 2) }}</template>
              </el-table-column>
              <el-table-column label="实际 / 额定容量" width="160" align="right">
                <template #default="{ row }">{{ formatNumber(row.actualCapacityAh, 2) }} / {{ formatNumber(row.ratedCapacityAh, 2) }} Ah</template>
              </el-table-column>
              <el-table-column label="SOH" width="95" align="right">
                <template #default="{ row }"><b>{{ formatNumber(row.soh, 2) }}%</b></template>
              </el-table-column>
              <el-table-column label="预测状态" width="125">
                <template #default="{ row }">
                  <el-tag :type="predictionStatusMap[row.predictionStatus]?.tag || 'info'" size="small" effect="plain">
                    {{ predictionStatusMap[row.predictionStatus]?.label || row.predictionStatus }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="剩余循环 / 天数" width="150" align="right">
                <template #default="{ row }">
                  {{ formatNumber(row.rulCycles, 0) }} 次 / {{ formatNumber(row.rulDays, 0) }} 天
                </template>
              </el-table-column>
              <el-table-column prop="note" label="说明" min-width="240" show-overflow-tooltip />
            </el-table>
          </div>

          <div class="mobile-record-list assessment-history-list">
            <article
              v-for="(row, index) in pagedHistory"
              :key="row.id || index"
              class="mobile-record-card assessment-history-card"
            >
              <div class="mobile-record-head">
                <div>
                  <strong>{{ formatTime(row.assessedAt) }}</strong>
                </div>
                <el-tag :type="predictionStatusMap[row.predictionStatus]?.tag || 'info'" size="small" effect="plain">
                  {{ predictionStatusMap[row.predictionStatus]?.label || row.predictionStatus }}
                </el-tag>
              </div>
              <div class="assessment-card-grid">
                <div class="assessment-card-soh">
                  <span>容量法 SOH</span>
                  <b>{{ formatNumber(row.soh, 2) }}%</b>
                </div>
                <div>
                  <span>累计循环</span>
                  <b>{{ formatNumber(row.cycleCount, 2) }} 次</b>
                </div>
                <div>
                  <span>实际 / 额定容量</span>
                  <b>{{ formatNumber(row.actualCapacityAh, 2) }} / {{ formatNumber(row.ratedCapacityAh, 2) }} Ah</b>
                </div>
                <div>
                  <span>剩余循环 / 天数</span>
                  <b>{{ formatNumber(row.rulCycles, 0) }} 次 / {{ formatNumber(row.rulDays, 0) }} 天</b>
                </div>
              </div>
              <p v-if="row.note" class="assessment-card-note">{{ row.note }}</p>
            </article>
            <el-empty v-if="!historyRows.length" description="暂无评估记录" :image-size="72" />
          </div>

          <div class="table-pagination">
            <el-pagination
              v-model:current-page="tablePage.pageNum"
              v-model:page-size="tablePage.pageSize"
              :total="historyRows.length"
              :page-sizes="[8, 16, 32]"
              layout="total, sizes, prev, pager, next"
              size="small"
            />
          </div>
        </div>
      </section>
    </template>
    <div v-else-if="!loading" class="empty-block" style="min-height: 220px">
      <el-empty
        :description="lastSuccessAt ? '暂无可评估的电池组或报告' : '寿命评估数据暂不可用，请重新请求'"
        :image-size="76"
      />
    </div>
    </div>
  </div>
</template>

<style scoped>
.assessment-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
  padding: 12px 16px;
}

.toolbar-group {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.assessment-device-select {
  width: 290px;
  max-width: 100%;
}

.assessment-report-region {
  position: relative;
  min-height: 220px;
}

.assessment-top {
  display: grid;
  grid-template-columns: minmax(0, 1.22fr) minmax(360px, 0.78fr);
  align-items: start;
  gap: 16px;
}

.report-card-body {
  display: flex;
  align-items: center;
  gap: 26px;
  padding: 22px 24px 24px;
}

.soh-ring {
  flex: 0 0 auto;
  text-align: center;
}

.soh-ring :deep(.el-progress__text) {
  display: flex;
  align-items: center;
  flex-direction: column;
  line-height: 1.2;
}

.soh-ring :deep(.el-progress__text strong) {
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: 28px;
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 620;
}

.soh-ring :deep(.el-progress__text span) {
  margin-top: 2px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
  font-weight: 500;
}

.soh-ring > small {
  display: block;
  margin-top: 7px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.soh-ring :deep(.el-progress-circle__track) {
  stroke: var(--ni-gray-line);
}

.report-metrics {
  display: grid;
  flex: 1;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.report-metric {
  padding: 13px 14px;
  border: 1px solid var(--ni-border-subtle);
  border-radius: var(--ni-radius-md);
  background: var(--ni-surface-2);
}

.report-metric span {
  display: block;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.report-metric strong {
  display: block;
  margin-top: 4px;
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-2xl);
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 600;
}

.report-metric strong small {
  color: var(--ni-text-muted);
  font-family: var(--ni-font-ui);
  font-size: var(--ni-text-xs);
  font-weight: 500;
}

.report-metric .time-value {
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-xs);
  line-height: 1.5;
}

.rul-numbers {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.rul-numbers > div {
  padding: 14px;
  border: 1px solid var(--ni-estimate);
  border-radius: var(--ni-radius-md);
  background: var(--ni-estimate-soft);
}

.rul-numbers span {
  display: block;
  color: var(--ni-estimate-ink);
  font-size: var(--ni-text-xs);
}

.rul-numbers strong {
  display: block;
  margin-top: 4px;
  color: var(--ni-estimate-ink-strong);
  font-family: var(--ni-font-data);
  font-size: 31px;
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 620;
}

.rul-numbers small {
  font-family: var(--ni-font-ui);
  font-size: var(--ni-text-xs);
  font-weight: 500;
}

.prediction-detail {
  margin: 16px 0;
  border-top: 1px solid var(--ni-border-default);
}

.prediction-detail > div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px solid var(--ni-border-subtle);
  font-size: var(--ni-text-xs);
}

.prediction-detail span {
  color: var(--ni-text-muted);
}

.prediction-detail b {
  color: var(--ni-text-primary);
  font-weight: 600;
  text-align: right;
}

.model-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: var(--ni-radius-xs);
  background: var(--ni-action-soft);
  color: var(--ni-action-ink);
  font-size: var(--ni-text-xs);
}

.model-note {
  margin-top: 16px;
}

.assessment-history-card .mobile-record-head strong {
  font-size: var(--ni-text-sm);
  font-variant-numeric: tabular-nums lining-nums;
}

.assessment-card-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 12px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--ni-border-default);
}

.assessment-card-grid > div {
  min-width: 0;
}

.assessment-card-grid span {
  display: block;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.assessment-card-grid b {
  display: block;
  margin-top: 2px;
  color: var(--ni-text-primary);
  font-size: var(--ni-text-sm);
  font-weight: 600;
  line-height: 1.45;
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}

.assessment-card-grid .assessment-card-soh b {
  color: var(--ni-action-ink-strong);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-2xl);
  font-weight: 620;
  line-height: 1.3;
}

.assessment-card-note {
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px solid var(--ni-border-default);
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-xs);
  line-height: var(--ni-leading-normal);
}

@media (max-width: 1100px) {
  .assessment-top {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .assessment-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .toolbar-group {
    width: 100%;
  }

  .assessment-device-select {
    width: 100%;
  }

  .report-card-body {
    align-items: flex-start;
    flex-direction: column;
  }

  .report-metrics {
    width: 100%;
  }

  .rul-numbers {
    grid-template-columns: 1fr;
  }
}
</style>
