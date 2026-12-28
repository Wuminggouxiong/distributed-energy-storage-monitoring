<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import { stationApi } from '../api'
import { useAuth } from '../stores/auth'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import DetailErrorState from '../components/DetailErrorState.vue'
import { useQueryState } from '../composables/useQueryState'
import { useDetailDrawer } from '../composables/useDetailDrawer'
import {
  deviceStatusMap, dictLabel, dictTag, formatNumber, formatTime, stationStatusMap
} from '../utils/dict'

const { hasAnyRole } = useAuth()
const isAdmin = hasAnyRole(['ADMIN'])
const regions = ['华东', '华北', '华南', '华中', '西南', '西北', '东北']

const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const rows = ref([])
const showData = computed(() => hasUsableData(rows.value.length))
const total = ref(0)
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', region: '', status: '' })
let lastQueryKey = null

const dialogVisible = ref(false)
const dialogTitle = ref('新增电站')
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  stationName: '',
  stationCode: '',
  region: '',
  address: '',
  installedCapacityMw: null,
  commissionDate: '',
  status: 'RUNNING'
})
const rules = {
  stationName: [{ required: true, message: '请输入电站名称', trigger: 'blur' }],
  stationCode: [{ required: true, message: '请输入电站编号', trigger: 'blur' }],
  region: [{ required: true, message: '请选择所在地区', trigger: 'change' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  installedCapacityMw: [{ required: true, message: '请输入装机容量', trigger: 'blur' }],
  commissionDate: [{ required: true, message: '请选择建设时间', trigger: 'change' }],
  status: [{ required: true, message: '请选择运行状态', trigger: 'change' }]
}

const {
  visible: drawerVisible, loading: drawerLoading, detail: stationDetail, error: drawerError,
  open: openStationDrawer, retry: retryStationDrawer, close: closeStationDrawer
} = useDetailDrawer()
const selectedStation = computed(() => stationDetail.value?.station || null)
const stationDevices = computed(() => stationDetail.value?.devices || [])

async function loadData() {
  const requestId = beginRequest()
  const queryKey = JSON.stringify([page.pageNum, page.pageSize, filters.keyword, filters.region, filters.status])
  if (queryKey !== lastQueryKey) {
    rows.value = []
    total.value = 0
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const result = await stationApi.page({
      pageNum: page.pageNum,
      pageSize: page.pageSize,
      keyword: filters.keyword || undefined,
      region: filters.region || undefined,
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

function search() {
  page.pageNum = 1
  loadData()
}

function resetFilters() {
  filters.keyword = ''
  filters.region = ''
  filters.status = ''
  search()
}

function resetForm() {
  Object.assign(form, {
    stationName: '',
    stationCode: '',
    region: '',
    address: '',
    installedCapacityMw: null,
    commissionDate: '',
    status: 'RUNNING'
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增电站'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑电站'
  Object.assign(form, {
    stationName: row.stationName,
    stationCode: row.stationCode,
    region: row.region,
    address: row.address,
    installedCapacityMw: Number(row.installedCapacityMw),
    commissionDate: row.commissionDate,
    status: row.status
  })
  dialogVisible.value = true
}

async function submitForm() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await stationApi.update(editingId.value, form)
      ElMessage.success('电站信息已更新')
    } else {
      await stationApi.create(form)
      ElMessage.success('电站已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function viewStation(row) {
  await openStationDrawer(row.id, async (id) => {
    const [station, devices] = await Promise.all([stationApi.detail(id), stationApi.devices(id)])
    return { station, devices }
  })
}

async function removeStation(row) {
  await ElMessageBox.confirm(
    `确定删除电站“${row.stationName}”吗？仅当电站下没有设备档案时才允许删除。`,
    '删除电站',
    { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  )
  await stationApi.remove(row.id)
  ElMessage.success('电站已删除')
  if (rows.value.length === 1 && page.pageNum > 1) page.pageNum -= 1
  loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="page-wrap">
    <div class="page-intro">
      <div>
        <h2>储能电站档案</h2>
        <p>维护电站基础信息、装机容量与运行状态，并查看每座电站下属设备。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button v-if="isAdmin" type="primary" :icon="Plus" @click="openCreate">新增电站</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="电站列表刷新失败"
      @retry="loadData"
    />

    <section class="surface-panel">
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          clearable
          placeholder="搜索电站名称或编号"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.region" clearable placeholder="所在地区">
          <el-option v-for="region in regions" :key="region" :label="region" :value="region" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="运行状态">
          <el-option
            v-for="(item, key) in stationStatusMap"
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
        <el-table-column label="电站" min-width="180">
          <template #default="{ row }">
            <div class="cell-title">{{ row.stationName }}</div>
            <div class="cell-sub mono">{{ row.stationCode }}</div>
          </template>
        </el-table-column>
        <el-table-column label="地区 / 地址" min-width="180">
          <template #default="{ row }">
            <div>{{ row.region }}</div>
            <div class="cell-sub">{{ row.address }}</div>
          </template>
        </el-table-column>
        <el-table-column label="装机容量" width="105" align="right">
          <template #default="{ row }">
            <span class="number">{{ formatNumber(row.installedCapacityMw, 1) }}</span>
            <span class="muted"> MW</span>
          </template>
        </el-table-column>
        <el-table-column label="设备概况" width="115">
          <template #default="{ row }">
            <div>{{ row.deviceCount }} 台设备</div>
            <div class="cell-sub">在线 {{ row.onlineDeviceCount }} 台</div>
          </template>
        </el-table-column>
        <el-table-column prop="commissionDate" label="建设时间" width="105" />
        <el-table-column label="运行状态" width="90">
          <template #default="{ row }">
            <el-tag :type="dictTag(stationStatusMap, row.status)" effect="light">
              {{ dictLabel(stationStatusMap, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="150">
          <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="viewStation(row)">详情</el-button>
            <el-button v-if="isAdmin" link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" :icon="Delete" @click="removeStation(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>

      <div v-if="showData" class="mobile-record-list">
        <article v-for="row in rows" :key="row.id" class="mobile-record-card">
          <div class="mobile-record-head">
            <div>
              <strong>{{ row.stationName }}</strong>
              <span class="mono">{{ row.stationCode }}</span>
            </div>
            <el-tag :type="dictTag(stationStatusMap, row.status)" effect="light" size="small">
              {{ dictLabel(stationStatusMap, row.status) }}
            </el-tag>
          </div>
          <div class="mobile-record-meta">
            <span>{{ row.region }} · {{ row.address }}</span>
            <span>装机容量：{{ formatNumber(row.installedCapacityMw, 1) }} MW</span>
            <span>设备：{{ row.deviceCount }} 台，在线 {{ row.onlineDeviceCount }} 台</span>
          </div>
          <div class="mobile-record-foot">
            <span class="muted">更新于 {{ formatTime(row.updatedAt) }}</span>
            <div>
              <el-button link type="primary" :icon="View" @click="viewStation(row)">详情</el-button>
              <el-button v-if="isAdmin" link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="isAdmin" link type="danger" :icon="Delete" @click="removeStation(row)">删除</el-button>
            </div>
          </div>
        </article>
        <el-empty v-if="!loading && !rows.length" description="暂无电站数据" :image-size="72" />
      </div>

      <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
        <el-empty description="电站数据暂不可用，请重新请求" :image-size="76" />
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="min(640px, 94vw)" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12">
            <el-form-item label="电站名称" prop="stationName">
              <el-input v-model="form.stationName" maxlength="128" placeholder="例如：华东滨江储能站" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="电站编号" prop="stationCode">
              <el-input v-model="form.stationCode" maxlength="64" placeholder="例如：HD-BJ-001" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="所在地区" prop="region">
              <el-select v-model="form.region" style="width: 100%" placeholder="请选择">
                <el-option v-for="region in regions" :key="region" :label="region" :value="region" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="装机容量" prop="installedCapacityMw">
              <el-input-number v-model="form.installedCapacityMw" :min="0.01" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="详细地址" prop="address">
              <el-input v-model="form.address" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="建设时间" prop="commissionDate">
              <el-date-picker v-model="form.commissionDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="运行状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option
                  v-for="(item, key) in stationStatusMap"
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

    <el-drawer v-model="drawerVisible" size="min(760px, 96vw)" title="电站详情" @closed="closeStationDrawer">
      <div v-loading="drawerLoading" style="min-height: 360px">
        <DetailErrorState v-if="drawerError && !drawerLoading" :error="drawerError" @retry="retryStationDrawer" />
        <template v-else-if="selectedStation">
          <div class="detail-grid">
            <div class="detail-item"><label>电站名称</label><div>{{ selectedStation.stationName }}</div></div>
            <div class="detail-item"><label>电站编号</label><div class="mono">{{ selectedStation.stationCode }}</div></div>
            <div class="detail-item"><label>所在地区</label><div>{{ selectedStation.region }}</div></div>
            <div class="detail-item"><label>运行状态</label>
              <div>
                <el-tag :type="dictTag(stationStatusMap, selectedStation.status)" effect="light">
                  {{ dictLabel(stationStatusMap, selectedStation.status) }}
                </el-tag>
              </div>
            </div>
            <div class="detail-item"><label>装机容量</label><div>{{ formatNumber(selectedStation.installedCapacityMw, 2) }} MW</div></div>
            <div class="detail-item"><label>建设时间</label><div>{{ selectedStation.commissionDate }}</div></div>
            <div class="detail-item" style="grid-column: 1 / -1"><label>详细地址</label><div>{{ selectedStation.address }}</div></div>
          </div>

          <div class="drawer-section">
            <div class="drawer-section-title">所属设备（{{ stationDevices.length }}）</div>
            <el-table :data="stationDevices" size="small" border>
              <el-table-column label="设备" min-width="160">
                <template #default="{ row }">
                  <div class="cell-title">{{ row.deviceName }}</div>
                  <div class="cell-sub mono">{{ row.deviceCode }}</div>
                </template>
              </el-table-column>
              <el-table-column label="类型" width="78">
                <template #default="{ row }">
                  {{ row.deviceType === 'BATTERY' ? '电池组' : row.deviceType }}
                </template>
              </el-table-column>
              <el-table-column label="状态" width="88">
                <template #default="{ row }">
                  <el-tag :type="dictTag(deviceStatusMap, row.status)" size="small">
                    {{ dictLabel(deviceStatusMap, row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="SOC / 监测 SOH" width="135">
                <template #default="{ row }">
                  <template v-if="row.latestData">
                    {{ formatNumber(row.latestData.soc, 1) }}% / {{ formatNumber(row.latestData.soh, 2) }}%
                  </template>
                  <span v-else class="muted">—</span>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!stationDevices.length" description="该电站下暂无设备" :image-size="70" />
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>
