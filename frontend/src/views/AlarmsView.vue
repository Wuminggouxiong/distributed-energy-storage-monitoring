<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Check, Refresh, Search, View } from '@element-plus/icons-vue'
import { alarmApi, stationApi } from '../api'
import { useAuth } from '../stores/auth'
import {
  alarmLevelMap, alarmStatusMap, alarmTypeMap, dictLabel, dictTag, formatNumber, formatTime
} from '../utils/dict'

const router = useRouter()
const { hasAnyRole } = useAuth()
const canHandle = hasAnyRole(['ADMIN', 'OPERATOR'])

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const stations = ref([])
const stats = ref({ total: 0, pending: 0, processing: 0, resolved: 0, ignored: 0, critical: 0, warning: 0, info: 0 })
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', stationId: null, alarmType: '', alarmLevel: '', alarmStatus: '' })

const drawerVisible = ref(false)
const drawerLoading = ref(false)
const selectedAlarm = ref(null)

const handleVisible = ref(false)
const handling = ref(false)
const handleForm = reactive({ alarmStatus: 'RESOLVED', note: '' })

async function loadStations() {
  const result = await stationApi.page({ pageNum: 1, pageSize: 100 })
  stations.value = result.records
}

async function loadData() {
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
      }),
      alarmApi.statistics()
    ])
    rows.value = result.records
    total.value = result.total
    stats.value = statistics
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
  search()
}

function quickFilter(status) {
  filters.alarmStatus = status
  search()
}

async function viewAlarm(row) {
  drawerVisible.value = true
  drawerLoading.value = true
  try {
    selectedAlarm.value = await alarmApi.detail(row.id)
  } finally {
    drawerLoading.value = false
  }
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
      selectedAlarm.value = await alarmApi.detail(selectedAlarm.value.id)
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
  await loadStations()
  loadData()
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
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
      </div>
    </div>

    <div class="summary-strip alarm-summary">
      <button type="button" class="summary-card danger" @click="quickFilter('PENDING')">
        <div class="label">待处理告警</div>
        <div class="value">{{ stats.pending }}</div>
      </button>
      <button type="button" class="summary-card warning" @click="quickFilter('PROCESSING')">
        <div class="label">处理中告警</div>
        <div class="value">{{ stats.processing }}</div>
      </button>
      <button type="button" class="summary-card danger" @click="filters.alarmLevel = 'CRITICAL'; search()">
        <div class="label">严重级别告警</div>
        <div class="value">{{ stats.critical }}</div>
      </button>
      <button type="button" class="summary-card info" @click="quickFilter('')">
        <div class="label">告警记录总数</div>
        <div class="value">{{ stats.total }}</div>
      </button>
    </div>

    <section class="surface-panel">
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          clearable
          placeholder="搜索设备名称、编号或告警内容"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.stationId" clearable filterable placeholder="所属电站">
          <el-option v-for="station in stations" :key="station.id" :label="station.stationName" :value="station.id" />
        </el-select>
        <el-select v-model="filters.alarmType" clearable placeholder="告警类型">
          <el-option v-for="(label, key) in alarmTypeMap" :key="key" :label="label" :value="key" />
        </el-select>
        <el-select v-model="filters.alarmLevel" clearable placeholder="告警等级">
          <el-option v-for="(item, key) in alarmLevelMap" :key="key" :label="item.label" :value="key" />
        </el-select>
        <el-select v-model="filters.alarmStatus" clearable placeholder="处理状态">
          <el-option v-for="(item, key) in alarmStatusMap" :key="key" :label="item.label" :value="key" />
        </el-select>
        <el-button type="primary" plain :icon="Search" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" min-height="420">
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

      <div class="table-pagination">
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

    <el-drawer v-model="drawerVisible" size="min(620px, 96vw)" title="告警详情">
      <div v-loading="drawerLoading" style="min-height: 320px">
        <template v-if="selectedAlarm">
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
  color: var(--ink);
  text-align: left;
  cursor: pointer;
}

.alarm-summary .summary-card:hover {
  border-color: #b7c9bf;
  box-shadow: var(--shadow);
}

.trigger-count {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.handle-summary {
  margin-bottom: 18px;
  padding: 13px 14px;
  border-left: 3px solid var(--warning);
  border-radius: 4px;
  background: #faf7f0;
}

.handle-summary p {
  margin-top: 3px;
  color: var(--muted);
  font-size: 12px;
}

.alarm-detail-banner {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 16px;
  border-left: 3px solid var(--warning);
  border-radius: 6px;
  background: #faf6ee;
}

.alarm-detail-banner.critical {
  border-left-color: var(--danger);
  background: #fdf2f1;
}

.alarm-detail-banner span {
  color: var(--muted);
  font-size: 12px;
}

.alarm-detail-banner h3 {
  margin-top: 4px;
  font-size: 15px;
  line-height: 1.55;
}

.drawer-actions {
  display: flex;
  gap: 8px;
  margin-top: 24px;
  padding-top: 18px;
  border-top: 1px solid var(--line);
}
</style>
