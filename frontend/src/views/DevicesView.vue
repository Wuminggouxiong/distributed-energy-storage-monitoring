<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import { deviceApi, stationApi } from '../api'
import { useAuth } from '../stores/auth'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import DetailErrorState from '../components/DetailErrorState.vue'
import { useQueryState } from '../composables/useQueryState'
import { useDetailDrawer } from '../composables/useDetailDrawer'
import {
  deviceStatusMap, deviceTypeMap, dictLabel, dictTag, formatNumber, formatTime
} from '../utils/dict'

const router = useRouter()
const { hasAnyRole } = useAuth()
const isAdmin = hasAnyRole(['ADMIN'])
const canChangeStatus = hasAnyRole(['ADMIN', 'OPERATOR'])

const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const rows = ref([])
const showData = computed(() => hasUsableData(rows.value.length))
const total = ref(0)
const stations = ref([])
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', stationId: null, deviceType: '', status: '' })
let lastQueryKey = null
let stationRequestId = 0

const dialogVisible = ref(false)
const dialogTitle = ref('新增设备')
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  stationId: null,
  deviceCode: '',
  deviceName: '',
  deviceType: 'BATTERY',
  model: '',
  ratedCapacity: null,
  commissionedAt: '',
  status: 'ONLINE'
})
const rules = {
  stationId: [{ required: true, message: '请选择所属电站', trigger: 'change' }],
  deviceCode: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  model: [{ required: true, message: '请输入设备型号', trigger: 'blur' }],
  commissionedAt: [{ required: true, message: '请选择投运时间', trigger: 'change' }],
  status: [{ required: true, message: '请选择运行状态', trigger: 'change' }]
}

const {
  visible: drawerVisible, loading: drawerLoading, detail: selectedDevice, error: drawerError,
  open: openDeviceDrawer, retry: retryDeviceDrawer, close: closeDeviceDrawer
} = useDetailDrawer()

const statusVisible = ref(false)
const statusSaving = ref(false)
const statusTarget = ref(null)
const nextStatus = ref('ONLINE')

watch(() => form.deviceType, (type) => {
  if (type === 'BMS') form.ratedCapacity = null
})

async function loadStations() {
  const current = ++stationRequestId
  const result = await stationApi.page({ pageNum: 1, pageSize: 100 }, { silent: true })
  if (current !== stationRequestId) return
  stations.value = result.records
}

async function loadData() {
  const requestId = beginRequest()
  const queryKey = JSON.stringify([page.pageNum, page.pageSize, filters.keyword, filters.stationId, filters.deviceType, filters.status])
  if (queryKey !== lastQueryKey) {
    rows.value = []
    total.value = 0
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const result = await deviceApi.page({
      pageNum: page.pageNum,
      pageSize: page.pageSize,
      keyword: filters.keyword || undefined,
      stationId: filters.stationId || undefined,
      deviceType: filters.deviceType || undefined,
      status: filters.status || undefined
    }, { silent: true })
    if (!isCurrentRequest(requestId)) return
    rows.value = result.records
    total.value = result.total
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
  Object.assign(filters, { keyword: '', stationId: null, deviceType: '', status: '' })
  search()
}

function resetForm() {
  Object.assign(form, {
    stationId: null,
    deviceCode: '',
    deviceName: '',
    deviceType: 'BATTERY',
    model: '',
    ratedCapacity: null,
    commissionedAt: '',
    status: 'ONLINE'
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增设备'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑设备'
  Object.assign(form, {
    stationId: row.stationId,
    deviceCode: row.deviceCode,
    deviceName: row.deviceName,
    deviceType: row.deviceType,
    model: row.model,
    ratedCapacity: row.ratedCapacity === null ? null : Number(row.ratedCapacity),
    commissionedAt: row.commissionedAt,
    status: row.status
  })
  dialogVisible.value = true
}

async function submitForm() {
  await formRef.value.validate()
  if (form.deviceType === 'BATTERY' && (!form.ratedCapacity || form.ratedCapacity <= 0)) {
    ElMessage.warning('电池组必须填写大于 0 的额定容量')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await deviceApi.update(editingId.value, form)
      ElMessage.success('设备信息已更新')
    } else {
      await deviceApi.create(form)
      ElMessage.success('设备已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function viewDevice(row) {
  await openDeviceDrawer(row.id, deviceApi.detail)
}

function openStatus(row) {
  statusTarget.value = row
  nextStatus.value = row.status
  statusVisible.value = true
}

async function saveStatus() {
  statusSaving.value = true
  try {
    await deviceApi.updateStatus(statusTarget.value.id, nextStatus.value)
    ElMessage.success('设备状态已更新')
    statusVisible.value = false
    loadData()
  } finally {
    statusSaving.value = false
  }
}

async function removeDevice(row) {
  await ElMessageBox.confirm(
    `确定删除设备“${row.deviceName}”吗？历史运行数据和告警记录会保留。`,
    '删除设备',
    { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  )
  await deviceApi.remove(row.id)
  ElMessage.success('设备已删除')
  if (rows.value.length === 1 && page.pageNum > 1) page.pageNum -= 1
  loadData()
}

function capacityUnit(type) {
  if (type === 'BATTERY') return 'Ah'
  if (type === 'PCS') return 'kW'
  return ''
}

function goMonitoring(deviceId) {
  router.push({ path: '/monitoring', query: { deviceId } })
}

function goAssessment(deviceId) {
  router.push({ path: '/assessment', query: { deviceId } })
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
        <h2>储能设备档案</h2>
        <p>统一管理电池组、BMS 与 PCS 的档案信息，设备实时运行数据与基础档案独立存储。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button v-if="isAdmin" type="primary" :icon="Plus" @click="openCreate">新增设备</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="设备列表刷新失败"
      @retry="retryLoad"
    />

    <section class="surface-panel">
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          clearable
          placeholder="搜索设备名称、编号或型号"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.stationId" clearable filterable placeholder="所属电站">
          <el-option v-for="station in stations" :key="station.id" :label="station.stationName" :value="station.id" />
        </el-select>
        <el-select v-model="filters.deviceType" clearable placeholder="设备类型">
          <el-option
            v-for="(item, key) in deviceTypeMap"
            :key="key"
            :label="item.label"
            :value="key"
          />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="运行状态">
          <el-option
            v-for="(item, key) in deviceStatusMap"
            :key="key"
            :label="item.label"
            :value="key"
          />
        </el-select>
        <el-button type="primary" plain :icon="Search" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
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
        <el-table-column label="设备" min-width="185">
          <template #default="{ row }">
            <div class="cell-title">{{ row.deviceName }}</div>
            <div class="cell-sub mono">{{ row.deviceCode }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="stationName" label="所属电站" min-width="130" show-overflow-tooltip />
        <el-table-column label="类型" width="82">
          <template #default="{ row }">
            <el-tag :type="dictTag(deviceTypeMap, row.deviceType)" effect="plain">
              {{ dictLabel(deviceTypeMap, row.deviceType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
        <el-table-column label="额定容量" width="100" align="right">
          <template #default="{ row }">
            <template v-if="row.ratedCapacity !== null">
              {{ formatNumber(row.ratedCapacity, 0) }} <span class="muted">{{ capacityUnit(row.deviceType) }}</span>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="最新 SOC / 监测 SOH" width="150">
          <template #default="{ row }">
            <template v-if="row.latestData">
              <div class="mono">{{ formatNumber(row.latestData.soc, 1) }}% / {{ formatNumber(row.latestData.soh, 2) }}%</div>
              <div class="cell-sub">{{ formatTime(row.latestData.collectTime) }}</div>
            </template>
            <span v-else class="muted">暂无监测数据</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="94">
          <template #default="{ row }">
            <el-tag :type="dictTag(deviceStatusMap, row.status)" effect="light">
              {{ dictLabel(deviceStatusMap, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="viewDevice(row)">详情</el-button>
            <el-button v-if="isAdmin" link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="canChangeStatus" link type="warning" @click="openStatus(row)">改状态</el-button>
            <el-button v-if="isAdmin" link type="danger" :icon="Delete" @click="removeDevice(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>

      <div v-if="showData" class="mobile-record-list">
        <article v-for="row in rows" :key="row.id" class="mobile-record-card">
          <div class="mobile-record-head">
            <div>
              <strong>{{ row.deviceName }}</strong>
              <span class="mono">{{ row.deviceCode }}</span>
            </div>
            <el-tag :type="dictTag(deviceStatusMap, row.status)" effect="light" size="small">
              {{ dictLabel(deviceStatusMap, row.status) }}
            </el-tag>
          </div>
          <div class="mobile-record-meta">
            <span>{{ row.stationName }}</span>
            <span>{{ dictLabel(deviceTypeMap, row.deviceType) }} · {{ row.model }}</span>
            <span v-if="row.ratedCapacity !== null">额定{{ row.deviceType === 'PCS' ? '功率' : '容量' }}：{{ formatNumber(row.ratedCapacity, 0) }} {{ capacityUnit(row.deviceType) }}</span>
          </div>
          <div v-if="row.latestData" class="mobile-record-metrics">
            <span>SOC <b>{{ formatNumber(row.latestData.soc, 1) }}%</b></span>
            <span>监测 SOH <b>{{ formatNumber(row.latestData.soh, 2) }}%</b></span>
            <span>温度 <b>{{ formatNumber(row.latestData.temperature, 1) }}℃</b></span>
          </div>
          <div class="mobile-record-foot">
            <span class="muted">{{ formatTime(row.latestData?.collectTime || row.updatedAt) }}</span>
            <div>
              <el-button link type="primary" :icon="View" @click="viewDevice(row)">详情</el-button>
              <el-button v-if="isAdmin" link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="canChangeStatus" link type="warning" @click="openStatus(row)">改状态</el-button>
              <el-button v-if="isAdmin" link type="danger" :icon="Delete" @click="removeDevice(row)">删除</el-button>
            </div>
          </div>
        </article>
        <el-empty v-if="!loading && !rows.length" description="暂无设备数据" :image-size="72" />
      </div>

      <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
        <el-empty description="设备数据暂不可用，请重新请求" :image-size="76" />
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="min(680px, 94vw)" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="所属电站" prop="stationId">
              <el-select v-model="form.stationId" filterable style="width: 100%" placeholder="请选择">
                <el-option v-for="station in stations" :key="station.id" :label="station.stationName" :value="station.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="设备类型" prop="deviceType">
              <el-select v-model="form.deviceType" style="width: 100%">
                <el-option
                  v-for="(item, key) in deviceTypeMap"
                  :key="key"
                  :label="item.label"
                  :value="key"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="设备名称" prop="deviceName">
              <el-input v-model="form.deviceName" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="设备编号" prop="deviceCode">
              <el-input v-model="form.deviceCode" maxlength="64" placeholder="例如：HD-BAT-001" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="设备型号" prop="model">
              <el-input v-model="form.model" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item :label="`额定${form.deviceType === 'PCS' ? '功率' : '容量'}`">
              <el-input-number
                v-model="form.ratedCapacity"
                :disabled="form.deviceType === 'BMS'"
                :min="0.01"
                :precision="2"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="投运时间" prop="commissionedAt">
              <el-date-picker v-model="form.commissionedAt" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="运行状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option
                  v-for="(item, key) in deviceStatusMap"
                  :key="key"
                  :label="item.label"
                  :value="key"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="statusVisible" title="更新设备状态" width="min(420px, 92vw)">
      <p class="muted" style="margin-bottom: 14px">
        {{ statusTarget?.deviceName }}（{{ statusTarget?.deviceCode }}）
      </p>
      <el-radio-group v-model="nextStatus">
        <el-radio-button v-for="(item, key) in deviceStatusMap" :key="key" :value="key">
          {{ item.label }}
        </el-radio-button>
      </el-radio-group>
      <p v-if="nextStatus === 'OFFLINE' || nextStatus === 'FAULT'" class="muted" style="margin-top: 14px; font-size: 12px">
        切换为{{ dictLabel(deviceStatusMap, nextStatus) }}状态后，将停止生成正常运行数据并自动创建对应告警。
      </p>
      <template #footer>
        <el-button @click="statusVisible = false">取消</el-button>
        <el-button type="primary" :loading="statusSaving" @click="saveStatus">确认更新</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawerVisible" size="min(720px, 96vw)" title="设备详情" @closed="closeDeviceDrawer">
      <div v-loading="drawerLoading" style="min-height: 360px">
        <DetailErrorState v-if="drawerError && !drawerLoading" :error="drawerError" @retry="retryDeviceDrawer" />
        <template v-else-if="selectedDevice">
          <div class="detail-grid">
            <div class="detail-item"><label>设备名称</label><div>{{ selectedDevice.deviceName }}</div></div>
            <div class="detail-item"><label>设备编号</label><div class="mono">{{ selectedDevice.deviceCode }}</div></div>
            <div class="detail-item"><label>所属电站</label><div>{{ selectedDevice.stationName }}</div></div>
            <div class="detail-item"><label>设备类型</label><div>{{ dictLabel(deviceTypeMap, selectedDevice.deviceType) }}</div></div>
            <div class="detail-item"><label>设备型号</label><div>{{ selectedDevice.model }}</div></div>
            <div class="detail-item"><label>额定容量 / 功率</label>
              <div>
                <template v-if="selectedDevice.ratedCapacity !== null">
                  {{ formatNumber(selectedDevice.ratedCapacity, 2) }} {{ capacityUnit(selectedDevice.deviceType) }}
                </template>
                <template v-else>—</template>
              </div>
            </div>
            <div class="detail-item"><label>投运时间</label><div>{{ selectedDevice.commissionedAt }}</div></div>
            <div class="detail-item"><label>运行状态</label>
              <div>
                <el-tag :type="dictTag(deviceStatusMap, selectedDevice.status)" effect="light">
                  {{ dictLabel(deviceStatusMap, selectedDevice.status) }}
                </el-tag>
              </div>
            </div>
          </div>

          <div v-if="selectedDevice.deviceType === 'BATTERY'" class="drawer-section">
            <div class="drawer-section-title">最新运行数据</div>
            <div v-if="selectedDevice.latestData" class="metric-grid">
              <div class="metric-tile"><div class="metric-label">SOC 剩余电量</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.soc, 1) }}<span class="metric-unit">%</span></div></div>
              <div class="metric-tile"><div class="metric-label">监测 SOH</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.soh, 2) }}<span class="metric-unit">%</span></div></div>
              <div class="metric-tile"><div class="metric-label">温度</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.temperature, 1) }}<span class="metric-unit">℃</span></div></div>
              <div class="metric-tile"><div class="metric-label">电压</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.voltage, 1) }}<span class="metric-unit">V</span></div></div>
              <div class="metric-tile"><div class="metric-label">电流</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.current, 1) }}<span class="metric-unit">A</span></div></div>
              <div class="metric-tile"><div class="metric-label">功率</div><div class="metric-value">{{ formatNumber(selectedDevice.latestData.power, 2) }}<span class="metric-unit">kW</span></div></div>
            </div>
            <el-empty v-else description="该设备暂无运行数据" :image-size="70" />
            <div class="muted" style="margin-top: 10px; font-size: 12px">
              采集时间：{{ formatTime(selectedDevice.latestData?.collectTime) }} · 累计循环 {{ formatNumber(selectedDevice.latestData?.cycleCount, 2) }} 次
            </div>
            <div style="margin-top: 16px; display: flex; gap: 8px; flex-wrap: wrap">
              <el-button type="primary" plain @click="goMonitoring(selectedDevice.id)">查看实时监测</el-button>
              <el-button plain @click="goAssessment(selectedDevice.id)">查看寿命评估</el-button>
            </div>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>
