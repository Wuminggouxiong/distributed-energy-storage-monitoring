<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, ArrowUp, Check, Refresh, Search, View } from '@element-plus/icons-vue'
import { alarmApi, stationApi } from '../api'
import { useAuth } from '../stores/auth'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import DetailErrorState from '../components/DetailErrorState.vue'
import { useQueryState } from '../composables/useQueryState'
import { useDetailDrawer } from '../composables/useDetailDrawer'
import {
  alarmLevelMap, alarmStatusMap, alarmTypeMap, dictLabel, dictTag, formatNumber, formatTime
} from '../utils/dict'

const router = useRouter()
const { hasAnyRole } = useAuth()
const canHandle = hasAnyRole(['ADMIN', 'OPERATOR'])

const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const rows = ref([])
const showData = computed(() => hasUsableData(rows.value.length))
const total = ref(0)
const stations = ref([])
const stats = ref({ total: 0, pending: 0, processing: 0, resolved: 0, ignored: 0, critical: 0, warning: 0, info: 0 })
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', stationId: null, alarmType: '', alarmLevel: '', alarmStatus: '' })
const appliedFilters = reactive({ keyword: '', stationId: null, alarmType: '', alarmLevel: '', alarmStatus: '' })
const filtersExpanded = ref(false)
let lastQueryKey = null
let stationRequestId = 0

const secondaryFilterCount = computed(() =>
  [appliedFilters.stationId, appliedFilters.alarmType, appliedFilters.alarmLevel].filter(Boolean).length
)
const activeFilterTags = computed(() => {
  const tags = []
  const keyword = appliedFilters.keyword.trim()
  if (keyword) tags.push({ key: 'keyword', label: `关键词：${keyword}` })
  if (appliedFilters.stationId) {
    const station = stations.value.find((item) => item.id === appliedFilters.stationId)
    tags.push({ key: 'station', label: `电站：${station?.stationName || appliedFilters.stationId}` })
  }
  if (appliedFilters.alarmType) tags.push({ key: 'type', label: `类型：${dictLabel(alarmTypeMap, appliedFilters.alarmType)}` })
  if (appliedFilters.alarmLevel) tags.push({ key: 'level', label: `等级：${dictLabel(alarmLevelMap, appliedFilters.alarmLevel)}` })
  if (appliedFilters.alarmStatus) tags.push({ key: 'status', label: `状态：${dictLabel(alarmStatusMap, appliedFilters.alarmStatus)}` })
  return tags
})

const {
  visible: drawerVisible, loading: drawerLoading, detail: selectedAlarm, error: drawerError,
  open: openAlarmDrawer, retry: retryAlarmDrawer, close: closeAlarmDrawer
} = useDetailDrawer()

const handleVisible = ref(false)
const handling = ref(false)
const handleForm = reactive({ alarmStatus: 'RESOLVED', note: '' })

async function loadStations() {
  const current = ++stationRequestId
  const result = await stationApi.page({ pageNum: 1, pageSize: 100 }, { silent: true })
  if (current !== stationRequestId) return
  stations.value = result.records
}

async function loadData() {
  const requestId = beginRequest()
  const queryKey = JSON.stringify([page.pageNum, page.pageSize, filters.keyword, filters.stationId, filters.alarmType, filters.alarmLevel, filters.alarmStatus])
  Object.assign(appliedFilters, {
    keyword: filters.keyword,
    stationId: filters.stationId,
    alarmType: filters.alarmType,
    alarmLevel: filters.alarmLevel,
    alarmStatus: filters.alarmStatus
  })
  if (queryKey !== lastQueryKey) {
    rows.value = []
    total.value = 0
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const [result, statistics] = await Promise.all([
      alarmApi.page({
        pageNum: page.pageNum,
        pageSize: page.pageSize,
        keyword: filters.keyword || undefined,
        stationId: filters.stationId || undefined,
        alarmType: filters.alarmType || undefined,
        alarmLevel: filters.alarmLevel || undefined,
        alarmStatus: filters.alarmStatus || undefined
      }, { silent: true }),
      alarmApi.statistics({ silent: true })
    ])
    if (!isCurrentRequest(requestId)) return
    rows.value = result.records
    total.value = result.total
    stats.value = statistics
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
    await loadStations()
    await loadData()
  } catch (error) {
    markFailure(error)
  } finally {
    loading.value = false
  }
}

function search() {
  page.pageNum = 1
  loadData()
}

function resetFilters() {
  Object.assign(filters, { keyword: '', stationId: null, alarmType: '', alarmLevel: '', alarmStatus: '' })
  filtersExpanded.value = false
  search()
}

function quickFilter(status) {
  filters.alarmStatus = status
  search()
}

async function viewAlarm(row) {
  await openAlarmDrawer(row.id, alarmApi.detail)
}

function openHandle(row) {
  selectedAlarm.value = row
  handleForm.alarmStatus = 'RESOLVED'
  handleForm.note = ''
  handleVisible.value = true
}

async function submitHandle() {
  if (!selectedAlarm.value) return
  if (handleForm.alarmStatus === 'IGNORED' && !handleForm.note.trim()) {
    ElMessage.warning('忽略告警时请填写原因')
    return
  }
  handling.value = true
  try {
    await alarmApi.handle(selectedAlarm.value.id, handleForm)
    ElMessage.success('告警处理结果已保存')
    handleVisible.value = false
    if (drawerVisible.value) {
      await retryAlarmDrawer()
    }
    loadData()
  } finally {
    handling.value = false
  }
}

function createOrder(row) {
  router.push({
    path: '/orders',
    query: {
      createAlarmId: row.id,
      deviceId: row.deviceId,
      title: `${row.deviceName}${alarmTypeMap[row.alarmType] || '异常'}处置`
    }
  })
}

onMounted(async () => {
  try {
    await loadStations()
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
        <h2>异常告警管理</h2>
        <p>系统根据运行数据自动检测异常，并按“设备 + 告警类型 + 未关闭状态”合并重复告警，持续更新触发次数。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="告警列表刷新失败"
      @retry="retryLoad"
    />

    <div v-if="showData" class="summary-strip alarm-summary">
      <button type="button" class="summary-card" :class="stats.pending > 0 ? 'danger' : 'info'" @click="quickFilter('PENDING')">
        <div class="label">待处理告警</div>
        <div class="value">{{ stats.pending }}</div>
      </button>
      <button type="button" class="summary-card" :class="stats.processing > 0 ? 'warning' : 'info'" @click="quickFilter('PROCESSING')">
        <div class="label">处理中告警</div>
        <div class="value">{{ stats.processing }}</div>
      </button>
      <button type="button" class="summary-card" :class="stats.critical > 0 ? 'danger' : 'info'" @click="filters.alarmLevel = 'CRITICAL'; search()">
        <div class="label">严重级别告警</div>
        <div class="value">{{ stats.critical }}</div>
      </button>
      <button type="button" class="summary-card info" @click="quickFilter('')">
        <div class="label">告警记录总数</div>
        <div class="value">{{ stats.total }}</div>
      </button>
    </div>

    <section class="surface-panel">
      <div class="filter-bar alarms-filter-bar" :class="{ 'is-expanded': filtersExpanded }">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword alarm-filter-keyword"
          clearable
          placeholder="搜索设备名称、编号或告警内容"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.alarmStatus" class="alarm-filter-status" clearable placeholder="处理状态">
          <el-option v-for="(item, key) in alarmStatusMap" :key="key" :label="item.label" :value="key" />
        </el-select>
        <el-select v-model="filters.stationId" class="alarm-filter-secondary" clearable filterable placeholder="所属电站">
          <el-option v-for="station in stations" :key="station.id" :label="station.stationName" :value="station.id" />
        </el-select>
        <el-select v-model="filters.alarmType" class="alarm-filter-secondary" clearable placeholder="告警类型">
          <el-option v-for="(label, key) in alarmTypeMap" :key="key" :label="label" :value="key" />
        </el-select>
        <el-select v-model="filters.alarmLevel" class="alarm-filter-secondary" clearable placeholder="告警等级">
          <el-option v-for="(item, key) in alarmLevelMap" :key="key" :label="item.label" :value="key" />
        </el-select>
        <div class="alarm-filter-actions">
          <el-button type="primary" plain :icon="Search" @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
          <el-button
            class="mobile-filter-toggle"
            text
            :icon="filtersExpanded ? ArrowUp : ArrowDown"
            :aria-expanded="filtersExpanded"
            @click="filtersExpanded = !filtersExpanded"
          >
            {{ filtersExpanded ? '收起筛选' : '更多筛选' }}
            <span v-if="secondaryFilterCount" class="filter-count">{{ secondaryFilterCount }}</span>
          </el-button>
        </div>
        <div v-if="activeFilterTags.length" class="active-filter-row">
          <span class="active-filter-label">当前筛选</span>
          <el-tag
            v-for="tag in activeFilterTags"
            :key="tag.key"
            size="small"
            effect="plain"
            type="info"
            :title="tag.label"
          >
            {{ tag.label }}
          </el-tag>
        </div>
      </div>

      <div
        class="data-list-region"
        v-loading="loading"
        :element-loading-text="showData ? '正在刷新…' : '加载中…'"
        :element-loading-background="showData ? 'rgba(255, 255, 255, 0.62)' : 'rgba(255, 255, 255, 0.86)'"
        :aria-busy="loading"
      >
      <div v-if="showData" class="desktop-table-wrap">
      <el-table :data="rows" min-height="420">
        <el-table-column label="等级" width="82">
          <template #default="{ row }">
            <el-tag :type="dictTag(alarmLevelMap, row.alarmLevel)" effect="light">
              {{ dictLabel(alarmLevelMap, row.alarmLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="告警类型" width="112">
          <template #default="{ row }">{{ alarmTypeMap[row.alarmType] || row.alarmType }}</template>
        </el-table-column>
        <el-table-column label="设备 / 电站" min-width="185">
          <template #default="{ row }">
            <div class="cell-title">{{ row.deviceName }}</div>
            <div class="cell-sub">{{ row.deviceCode }} · {{ row.stationName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="告警内容" min-width="230">
          <template #default="{ row }">
            <div>{{ row.message }}</div>
            <div class="cell-sub">
              实际值 {{ formatNumber(row.actualValue, 2) }}
              <template v-if="row.thresholdValue !== null"> · 阈值 {{ formatNumber(row.thresholdValue, 2) }}</template>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="触发" width="82" align="center">
          <template #default="{ row }">
            <div class="trigger-count">{{ row.triggerCount }} 次</div>
            <div class="cell-sub">首次 {{ formatTime(row.firstTriggeredAt).slice(5, 16) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="最近触发" width="155">
          <template #default="{ row }">{{ formatTime(row.lastTriggeredAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="dictTag(alarmStatusMap, row.alarmStatus)" effect="plain">
              {{ dictLabel(alarmStatusMap, row.alarmStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="195" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="viewAlarm(row)">详情</el-button>
            <el-button
              v-if="canHandle && ['PENDING', 'PROCESSING'].includes(row.alarmStatus)"
              link
              type="success"
              :icon="Check"
              @click="openHandle(row)"
            >处理</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>

      <div v-if="showData" class="mobile-record-list">
        <article v-for="row in rows" :key="row.id" class="mobile-record-card">
          <div class="mobile-record-head">
            <div>
              <strong>{{ alarmTypeMap[row.alarmType] || row.alarmType }} · {{ row.deviceName }}</strong>
              <span class="mono">{{ row.deviceCode }} · {{ row.stationName }}</span>
            </div>
            <el-tag :type="dictTag(alarmLevelMap, row.alarmLevel)" effect="light" size="small">
              {{ dictLabel(alarmLevelMap, row.alarmLevel) }}
            </el-tag>
          </div>
          <div class="mobile-record-meta">
            <span>{{ row.message }}</span>
            <span>触发 {{ row.triggerCount }} 次 · 最近 {{ formatTime(row.lastTriggeredAt) }}</span>
          </div>
          <div class="mobile-record-foot">
            <el-tag :type="dictTag(alarmStatusMap, row.alarmStatus)" effect="plain" size="small">
              {{ dictLabel(alarmStatusMap, row.alarmStatus) }}
            </el-tag>
            <div>
              <el-button link type="primary" :icon="View" @click="viewAlarm(row)">详情</el-button>
              <el-button
                v-if="canHandle && ['PENDING', 'PROCESSING'].includes(row.alarmStatus)"
                link
                type="success"
                :icon="Check"
                @click="openHandle(row)"
              >处理</el-button>
            </div>
          </div>
        </article>
        <el-empty v-if="!loading && !rows.length" description="暂无告警数据" :image-size="72" />
      </div>

      <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
        <el-empty description="告警数据暂不可用，请重新请求" :image-size="76" />
      </div>

      <div v-if="showData" class="table-pagination">
        <el-pagination
          v-model:current-page="page.pageNum"
          v-model:page-size="page.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="search"
        />
      </div>
      </div>
    </section>

    <el-dialog v-model="handleVisible" title="处理告警" width="min(520px, 93vw)" destroy-on-close>
      <template v-if="selectedAlarm">
        <div class="handle-summary">
          <div><strong>{{ selectedAlarm.deviceName }}</strong> · {{ alarmTypeMap[selectedAlarm.alarmType] || selectedAlarm.alarmType }}</div>
          <p>{{ selectedAlarm.message }}</p>
        </div>
        <el-form label-position="top">
          <el-form-item label="处理结果">
            <el-radio-group v-model="handleForm.alarmStatus">
              <el-radio-button value="RESOLVED">已解决</el-radio-button>
              <el-radio-button value="IGNORED">忽略告警</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="处理说明">
            <el-input
              v-model="handleForm.note"
              type="textarea"
              :rows="4"
              maxlength="500"
              show-word-limit
              placeholder="填写现场排查结果、处置措施或忽略原因"
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="handling" @click="submitHandle">保存处理结果</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawerVisible" size="min(620px, 96vw)" title="告警详情" @closed="closeAlarmDrawer">
      <div v-loading="drawerLoading" style="min-height: 320px">
        <DetailErrorState v-if="drawerError && !drawerLoading" :error="drawerError" @retry="retryAlarmDrawer" />
        <template v-else-if="selectedAlarm">
          <div class="alarm-detail-banner" :class="selectedAlarm.alarmLevel.toLowerCase()">
            <div>
              <span>{{ alarmTypeMap[selectedAlarm.alarmType] || selectedAlarm.alarmType }}</span>
              <h3>{{ selectedAlarm.message }}</h3>
            </div>
            <el-tag :type="dictTag(alarmLevelMap, selectedAlarm.alarmLevel)" effect="dark">
              {{ dictLabel(alarmLevelMap, selectedAlarm.alarmLevel) }}
            </el-tag>
          </div>
          <div class="detail-grid" style="margin-top: 20px">
            <div class="detail-item"><label>设备名称</label><div>{{ selectedAlarm.deviceName }}</div></div>
            <div class="detail-item"><label>设备编号</label><div class="mono">{{ selectedAlarm.deviceCode }}</div></div>
            <div class="detail-item"><label>所属电站</label><div>{{ selectedAlarm.stationName }}</div></div>
            <div class="detail-item"><label>处理状态</label>
              <div><el-tag :type="dictTag(alarmStatusMap, selectedAlarm.alarmStatus)" effect="light">{{ dictLabel(alarmStatusMap, selectedAlarm.alarmStatus) }}</el-tag></div>
            </div>
            <div class="detail-item"><label>实际值</label><div class="number">{{ formatNumber(selectedAlarm.actualValue, 3) }}</div></div>
            <div class="detail-item"><label>预设阈值</label><div class="number">{{ formatNumber(selectedAlarm.thresholdValue, 3) }}</div></div>
            <div class="detail-item"><label>首次触发</label><div>{{ formatTime(selectedAlarm.firstTriggeredAt) }}</div></div>
            <div class="detail-item"><label>最近触发</label><div>{{ formatTime(selectedAlarm.lastTriggeredAt) }}</div></div>
            <div class="detail-item"><label>累计触发次数</label><div>{{ selectedAlarm.triggerCount }} 次</div></div>
            <div class="detail-item"><label>处理人</label><div>{{ selectedAlarm.handlerName || '—' }}</div></div>
            <div class="detail-item"><label>处理时间</label><div>{{ formatTime(selectedAlarm.handledAt) }}</div></div>
            <div class="detail-item" style="grid-column: 1 / -1">
              <label>处理说明</label><div>{{ selectedAlarm.handleNote || '—' }}</div>
            </div>
          </div>
          <div v-if="canHandle && ['PENDING', 'PROCESSING'].includes(selectedAlarm.alarmStatus)" class="drawer-actions">
            <el-button type="primary" :icon="Check" @click="openHandle(selectedAlarm)">处理告警</el-button>
            <el-button type="warning" plain @click="createOrder(selectedAlarm)">创建运维工单</el-button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.alarm-summary .summary-card {
  display: block;
  width: 100%;
  color: var(--ni-text-primary);
  text-align: left;
  cursor: pointer;
}

.alarm-summary .summary-card:hover {
  border-color: var(--ni-border-strong);
  background: var(--ni-surface-2);
  box-shadow: none;
}

.alarm-filter-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.alarm-filter-actions .el-button + .el-button {
  margin-left: 0;
}

.mobile-filter-toggle,
.active-filter-row {
  display: none;
}

.filter-count {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  margin-left: 4px;
  place-items: center;
  border-radius: var(--ni-radius-pill);
  background: var(--ni-action-soft);
  color: var(--ni-action-ink);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
  font-weight: 600;
  line-height: 1;
}

.trigger-count {
  font-weight: 600;
  font-variant-numeric: tabular-nums lining-nums;
}

.handle-summary {
  margin-bottom: 16px;
  padding: 12px 14px;
  border: 1px solid var(--ni-warning);
  border-radius: var(--ni-radius-md);
  background: var(--ni-warning-soft);
}

.handle-summary p {
  margin-top: 3px;
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-xs);
}

.alarm-detail-banner {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 16px;
  border: 1px solid var(--ni-warning);
  border-radius: var(--ni-radius-md);
  background: var(--ni-warning-soft);
}

.alarm-detail-banner.critical {
  border-color: var(--ni-critical-border);
  background: var(--ni-critical-soft);
}

.alarm-detail-banner span {
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.alarm-detail-banner h3 {
  margin-top: 4px;
  color: var(--ni-text-primary);
  font-size: var(--ni-text-md);
  font-weight: 650;
  line-height: 1.55;
}

.drawer-actions {
  display: flex;
  gap: 8px;
  margin-top: 24px;
  padding-top: 18px;
  border-top: 1px solid var(--ni-border-default);
}

@media (max-width: 640px) {
  .alarm-summary {
    gap: 8px;
    margin-bottom: 12px;
  }

  .alarm-summary .summary-card {
    padding: 9px 10px;
  }

  .alarm-summary .summary-card .label {
    font-size: var(--ni-text-2xs);
  }

  .alarm-summary .summary-card .value {
    margin-top: 1px;
    font-family: var(--ni-font-data);
    font-size: var(--ni-text-xl);
    font-weight: 600;
  }

  .alarms-filter-bar {
    align-items: stretch;
    flex-direction: column;
    gap: 8px;
    padding: 12px;
  }

  .alarms-filter-bar :deep(.el-input),
  .alarms-filter-bar :deep(.el-select) {
    width: 100%;
  }

  .alarms-filter-bar:not(.is-expanded) :deep(.alarm-filter-secondary) {
    display: none;
  }

  .alarm-filter-actions {
    display: flex;
    flex-wrap: wrap;
    width: 100%;
    gap: 8px;
  }

  .alarm-filter-actions .el-button {
    width: auto;
    margin-left: 0;
    padding-right: 8px;
    padding-left: 8px;
  }

  .mobile-filter-toggle {
    display: inline-flex;
  }

  .active-filter-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 6px;
    padding-top: 2px;
  }

  .active-filter-label {
    color: var(--ni-text-muted);
    font-size: var(--ni-text-xs);
  }

  .active-filter-row :deep(.el-tag) {
    max-width: 100%;
  }

  .active-filter-row :deep(.el-tag__content) {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
