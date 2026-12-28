<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import { deviceApi, orderApi } from '../api'
import { useAuth } from '../stores/auth'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import DetailErrorState from '../components/DetailErrorState.vue'
import { useQueryState } from '../composables/useQueryState'
import { useDetailDrawer } from '../composables/useDetailDrawer'
import {
  dictLabel, dictTag, formatTime, orderPriorityMap, orderStatusMap
} from '../utils/dict'

const route = useRoute()
const router = useRouter()
const { hasAnyRole, user } = useAuth()
const isAdmin = hasAnyRole(['ADMIN'])
const canOperate = hasAnyRole(['ADMIN', 'OPERATOR'])

const actionLabels = {
  CREATE: '创建工单',
  CLAIM: '领取工单',
  ASSIGN: '分配工单',
  PROCESSING: '开始处理',
  COMPLETED: '完成工单',
  CANCELLED: '取消工单',
  CHECK: '现场检查',
  REPAIR: '维修处理',
  REPLACE: '部件更换',
  TEST: '复测验证',
  NOTE: '处理备注'
}
const recordActions = [
  { value: 'CHECK', label: '现场检查' },
  { value: 'REPAIR', label: '维修处理' },
  { value: 'REPLACE', label: '部件更换' },
  { value: 'TEST', label: '复测验证' },
  { value: 'NOTE', label: '处理备注' }
]

const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const rows = ref([])
const showData = computed(() => hasUsableData(rows.value.length))
const total = ref(0)
const devices = ref([])
const assignees = ref([])
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', status: '', priority: '' })
let lastQueryKey = null
let baseRequestId = 0

const createVisible = ref(false)
const createSaving = ref(false)
const createFormRef = ref()
const createForm = reactive({
  deviceId: null,
  alarmId: null,
  title: '',
  description: '',
  priority: 'MEDIUM',
  assigneeId: null
})
const createRules = {
  deviceId: [{ required: true, message: '请选择关联设备', trigger: 'change' }],
  title: [{ required: true, message: '请输入工单标题', trigger: 'blur' }],
  description: [{ required: true, message: '请输入问题描述', trigger: 'blur' }],
  priority: [{ required: true, message: '请选择优先级', trigger: 'change' }]
}

const {
  visible: drawerVisible, loading: drawerLoading, detail: selectedOrder, error: drawerError,
  open: openOrderDrawer, retry: retryOrderDrawer, close: closeOrderDrawer
} = useDetailDrawer()
const assignSelect = ref(null)
const assignSaving = ref(false)
const recordSaving = ref(false)
const recordForm = reactive({ actionType: 'CHECK', content: '' })

const actionVisible = ref(false)
const actionSaving = ref(false)
const actionForm = reactive({ targetStatus: '', note: '' })
const actionTitle = computed(() => {
  if (actionForm.targetStatus === 'PROCESSING') return '开始处理工单'
  if (actionForm.targetStatus === 'COMPLETED') return '完成工单'
  if (actionForm.targetStatus === 'CANCELLED') return '取消工单'
  return '更新工单状态'
})
const canActOnSelected = computed(() => {
  if (!canOperate || !selectedOrder.value) return false
  if (isAdmin) return true
  return selectedOrder.value.assigneeId === user.value?.id
})
const selectedTerminal = computed(() => ['COMPLETED', 'CANCELLED'].includes(selectedOrder.value?.status))
const canClaimSelected = computed(() =>
  !isAdmin && canOperate && selectedOrder.value && !selectedTerminal.value
  && selectedOrder.value.status === 'PENDING' && !selectedOrder.value.assigneeId
)
const canAssignSelected = computed(() => isAdmin && selectedOrder.value && !selectedTerminal.value)

async function loadBaseData() {
  const current = ++baseRequestId
  const deviceResult = await deviceApi.page({ pageNum: 1, pageSize: 500 }, { silent: true })
  if (current !== baseRequestId) return
  devices.value = deviceResult.records
  if (isAdmin) {
    const nextAssignees = await orderApi.assignees({ silent: true })
    if (current !== baseRequestId) return
    assignees.value = nextAssignees
  } else {
    assignees.value = []
  }
}

async function loadData() {
  const requestId = beginRequest()
  const queryKey = JSON.stringify([page.pageNum, page.pageSize, filters.keyword, filters.status, filters.priority])
  if (queryKey !== lastQueryKey) {
    rows.value = []
    total.value = 0
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const result = await orderApi.page({
      pageNum: page.pageNum,
      pageSize: page.pageSize,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      priority: filters.priority || undefined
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
    if (!devices.value.length) await loadBaseData()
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
  Object.assign(filters, { keyword: '', status: '', priority: '' })
  search()
}

function resetCreateForm() {
  Object.assign(createForm, {
    deviceId: null,
    alarmId: null,
    title: '',
    description: '',
    priority: 'MEDIUM',
    assigneeId: null
  })
  createFormRef.value?.clearValidate()
}

function openCreate() {
  resetCreateForm()
  createVisible.value = true
}

function openCreateFromQuery() {
  const alarmId = Number(route.query.createAlarmId)
  if (!alarmId) return
  resetCreateForm()
  createForm.alarmId = alarmId
  createForm.deviceId = Number(route.query.deviceId) || null
  createForm.title = route.query.title || '告警关联运维工单'
  createForm.description = `关联告警 #${alarmId}，请根据告警内容开展现场检查，并持续记录处理过程与结果。`
  createForm.priority = Number(route.query.deviceId) ? 'HIGH' : 'MEDIUM'
  createVisible.value = true
  router.replace({ path: '/orders' })
}

async function submitCreate() {
  await createFormRef.value.validate()
  createSaving.value = true
  try {
    const created = await orderApi.create(createForm)
    ElMessage.success('运维工单已创建')
    createVisible.value = false
    await loadData()
    await openDetail(created.id)
  } finally {
    createSaving.value = false
  }
}

function syncOrderDetailState() {
  assignSelect.value = selectedOrder.value?.assigneeId || null
  recordForm.actionType = 'CHECK'
  recordForm.content = ''
}

async function openDetail(id) {
  const loaded = await openOrderDrawer(id, orderApi.detail)
  if (loaded) syncOrderDetailState()
}

async function retryDetail() {
  const loaded = await retryOrderDrawer()
  if (loaded) syncOrderDetailState()
}

async function assignOrder() {
  if (!assignSelect.value) {
    ElMessage.warning('请选择运维人员')
    return
  }
  const targetId = selectedOrder.value.id
  assignSaving.value = true
  try {
    const result = await orderApi.assign(targetId, assignSelect.value)
    ElMessage.success('工单已分配')
    await loadData()
    if (selectedOrder.value?.id === targetId) {
      selectedOrder.value = result
      assignSelect.value = result.assigneeId
    }
  } finally {
    assignSaving.value = false
  }
}

async function claimOrder() {
  if (!selectedOrder.value || !user.value?.id) return
  const targetId = selectedOrder.value.id
  assignSaving.value = true
  try {
    const result = await orderApi.assign(targetId, user.value.id)
    ElMessage.success('工单已领取，可以开始处理')
    await loadData()
    if (selectedOrder.value?.id === targetId) {
      selectedOrder.value = result
      assignSelect.value = result.assigneeId
    }
  } finally {
    assignSaving.value = false
  }
}

function openAction(order, status) {
  actionForm.targetStatus = status
  actionForm.note = status === 'PROCESSING' ? '已开始现场处理。' : ''
  actionVisible.value = true
}

async function submitAction() {
  if (actionForm.targetStatus === 'COMPLETED' && !actionForm.note.trim()) {
    ElMessage.warning('完成工单时请填写维修结果')
    return
  }
  if (actionForm.targetStatus === 'CANCELLED' && !actionForm.note.trim()) {
    ElMessage.warning('取消工单时请填写原因')
    return
  }
  const targetId = selectedOrder.value.id
  actionSaving.value = true
  try {
    const result = await orderApi.updateStatus(targetId, actionForm)
    ElMessage.success('工单状态已更新')
    actionVisible.value = false
    await loadData()
    if (selectedOrder.value?.id === targetId) selectedOrder.value = result
  } finally {
    actionSaving.value = false
  }
}

async function addRecord() {
  if (!recordForm.content.trim()) {
    ElMessage.warning('请填写处理记录')
    return
  }
  const targetId = selectedOrder.value.id
  recordSaving.value = true
  try {
    const result = await orderApi.addRecord(targetId, recordForm)
    recordForm.content = ''
    ElMessage.success('处理记录已保存')
    await loadData()
    if (selectedOrder.value?.id === targetId) selectedOrder.value = result
  } finally {
    recordSaving.value = false
  }
}

function timelineType(action) {
  if (action === 'COMPLETED') return 'success'
  if (action === 'CANCELLED') return 'danger'
  if (action === 'PROCESSING' || action === 'REPAIR' || action === 'REPLACE') return 'warning'
  return 'primary'
}

onMounted(async () => {
  try {
    await loadBaseData()
    await loadData()
    openCreateFromQuery()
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
        <h2>运维工单管理</h2>
        <p>围绕告警处置与设备维护建立工单，记录分配、排查、维修与完成的全过程，并在工单完成后自动关闭关联告警。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button v-if="canOperate" type="primary" :icon="Plus" @click="openCreate">创建工单</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="工单列表刷新失败"
      @retry="retryLoad"
    />

    <section class="surface-panel">
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          clearable
          placeholder="搜索工单号、标题或设备名称"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.status" clearable placeholder="工单状态">
          <el-option v-for="(item, key) in orderStatusMap" :key="key" :label="item.label" :value="key" />
        </el-select>
        <el-select v-model="filters.priority" clearable placeholder="优先级">
          <el-option v-for="(item, key) in orderPriorityMap" :key="key" :label="item.label" :value="key" />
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
        <el-table-column label="工单" min-width="235">
          <template #default="{ row }">
            <div class="cell-title">{{ row.title }}</div>
            <div class="cell-sub mono">{{ row.orderNo }}</div>
          </template>
        </el-table-column>
        <el-table-column label="关联设备" min-width="180">
          <template #default="{ row }">
            <div>{{ row.deviceName }}</div>
            <div class="cell-sub">{{ row.deviceCode }} · {{ row.stationName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="85">
          <template #default="{ row }">
            <el-tag :type="dictTag(orderPriorityMap, row.priority)" effect="light">
              {{ dictLabel(orderPriorityMap, row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <el-tag :type="dictTag(orderStatusMap, row.status)" effect="plain">
              {{ dictLabel(orderStatusMap, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理人员" width="105">
          <template #default="{ row }">
            {{ row.assigneeName || '未分配' }}
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="158">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="95" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="openDetail(row.id)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>

      <div v-if="showData" class="mobile-record-list">
        <article v-for="row in rows" :key="row.id" class="mobile-record-card">
          <div class="mobile-record-head">
            <div>
              <strong>{{ row.title }}</strong>
              <span class="mono">{{ row.orderNo }}</span>
            </div>
            <el-tag :type="dictTag(orderStatusMap, row.status)" effect="plain" size="small">
              {{ dictLabel(orderStatusMap, row.status) }}
            </el-tag>
          </div>
          <div class="mobile-record-meta">
            <span>{{ row.deviceName }} · {{ row.stationName }}</span>
            <span>处理人：{{ row.assigneeName || '未分配' }}</span>
            <span>创建：{{ formatTime(row.createdAt) }}</span>
          </div>
          <div class="mobile-record-foot">
            <el-tag :type="dictTag(orderPriorityMap, row.priority)" effect="light" size="small">
              {{ dictLabel(orderPriorityMap, row.priority) }}优先级
            </el-tag>
            <el-button type="primary" plain size="small" :icon="View" @click="openDetail(row.id)">详情</el-button>
          </div>
        </article>
        <el-empty v-if="!loading && !rows.length" description="暂无运维工单" :image-size="72" />
      </div>

      <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
        <el-empty description="运维工单数据暂不可用，请重新请求" :image-size="76" />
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

    <el-dialog v-model="createVisible" title="创建运维工单" width="min(660px, 94vw)" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="92px">
        <el-form-item label="关联设备" prop="deviceId">
          <el-select v-model="createForm.deviceId" filterable style="width: 100%" placeholder="请选择设备">
            <el-option
              v-for="device in devices"
              :key="device.id"
              :label="`${device.stationName} · ${device.deviceName}（${device.deviceCode}）`"
              :value="device.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="工单标题" prop="title">
          <el-input v-model="createForm.title" maxlength="128" />
        </el-form-item>
        <el-form-item label="问题描述" prop="description">
          <el-input v-model="createForm.description" type="textarea" :rows="4" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :xs="24" :sm="isAdmin ? 12 : 24">
            <el-form-item label="优先级" prop="priority">
              <el-select v-model="createForm.priority" style="width: 100%">
                <el-option v-for="(item, key) in orderPriorityMap" :key="key" :label="item.label" :value="key" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="isAdmin" :xs="24" :sm="12">
            <el-form-item label="处理人员">
              <el-select v-model="createForm.assigneeId" clearable style="width: 100%" placeholder="可稍后分配">
                <el-option
                  v-for="person in assignees"
                  :key="person.id"
                  :label="`${person.realName}（${person.roleNames}）`"
                  :value="person.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          v-if="!isAdmin"
          title="工单创建后为未分配状态，请在工单详情中领取后再处理"
          type="info"
          :closable="false"
          show-icon
        />
        <el-alert v-if="createForm.alarmId" :title="`本工单关联告警 #${createForm.alarmId}`" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="createSaving" @click="submitCreate">创建工单</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawerVisible" size="min(720px, 96vw)" title="工单详情" @closed="closeOrderDrawer">
      <div v-loading="drawerLoading" style="min-height: 380px">
        <DetailErrorState v-if="drawerError && !drawerLoading" :error="drawerError" @retry="retryDetail" />
        <template v-else-if="selectedOrder">
          <div class="order-head">
            <div>
              <span class="mono">{{ selectedOrder.orderNo }}</span>
              <h3>{{ selectedOrder.title }}</h3>
            </div>
            <div class="order-head-tags">
              <el-tag :type="dictTag(orderPriorityMap, selectedOrder.priority)" effect="light">
                {{ dictLabel(orderPriorityMap, selectedOrder.priority) }}优先级
              </el-tag>
              <el-tag :type="dictTag(orderStatusMap, selectedOrder.status)" effect="dark">
                {{ dictLabel(orderStatusMap, selectedOrder.status) }}
              </el-tag>
            </div>
          </div>

          <div class="detail-grid" style="margin-top: 18px">
            <div class="detail-item"><label>关联设备</label><div>{{ selectedOrder.deviceName }}（{{ selectedOrder.deviceCode }}）</div></div>
            <div class="detail-item"><label>所属电站</label><div>{{ selectedOrder.stationName }}</div></div>
            <div class="detail-item"><label>处理人员</label><div>{{ selectedOrder.assigneeName || '尚未分配' }}</div></div>
            <div class="detail-item"><label>创建人</label><div>{{ selectedOrder.creatorName }}</div></div>
            <div class="detail-item"><label>关联告警</label><div>{{ selectedOrder.alarmId ? `#${selectedOrder.alarmId}` : '无' }}</div></div>
            <div class="detail-item"><label>完成时间</label><div>{{ formatTime(selectedOrder.completedAt) }}</div></div>
            <div class="detail-item" style="grid-column: 1 / -1"><label>问题描述</label><div>{{ selectedOrder.description }}</div></div>
          </div>

          <template v-if="canActOnSelected && !selectedTerminal">
            <div class="soft-divider" />
            <div class="order-control-row">
              <div v-if="canAssignSelected" class="assign-box">
                <span class="control-label">分配运维人员</span>
                <div>
                  <el-select v-model="assignSelect" style="width: 210px" placeholder="选择人员">
                    <el-option
                      v-for="person in assignees"
                      :key="person.id"
                      :label="`${person.realName}（${person.roleNames}）`"
                      :value="person.id"
                    />
                  </el-select>
                  <el-button :loading="assignSaving" @click="assignOrder">分配</el-button>
                </div>
              </div>
              <div class="transition-box">
                <el-button v-if="selectedOrder.status === 'PENDING'" type="primary" @click="openAction(selectedOrder, 'PROCESSING')">开始处理</el-button>
                <el-button v-if="selectedOrder.status === 'PROCESSING'" type="success" @click="openAction(selectedOrder, 'COMPLETED')">完成工单</el-button>
                <el-button type="danger" plain @click="openAction(selectedOrder, 'CANCELLED')">取消工单</el-button>
              </div>
            </div>
          </template>
          <template v-else-if="canClaimSelected">
            <div class="soft-divider" />
            <div class="claim-row">
              <div>
                <span class="control-label">该工单尚未分配，领取后仅你可进行处理</span>
                <el-button type="primary" :loading="assignSaving" @click="claimOrder">领取工单</el-button>
              </div>
            </div>
          </template>
          <div v-else-if="canOperate && !isAdmin && !selectedTerminal" class="order-readonly-note">
            {{ selectedOrder.assigneeName ? `该工单已分配给 ${selectedOrder.assigneeName}，你不能处理或重新分配。` : '该工单当前状态不能领取，请联系管理员重新分配后再处理。' }}
          </div>

          <div class="drawer-section">
            <div class="drawer-section-title">处理记录</div>
            <el-timeline v-if="selectedOrder.records?.length">
              <el-timeline-item
                v-for="record in selectedOrder.records"
                :key="record.id"
                :timestamp="formatTime(record.createdAt)"
                :type="timelineType(record.actionType)"
                placement="top"
              >
                <div class="timeline-title">
                  <strong>{{ actionLabels[record.actionType] || record.actionType }}</strong>
                  <span>{{ record.operatorName }}</span>
                </div>
                <div class="timeline-content">{{ record.content }}</div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无处理记录" :image-size="68" />
          </div>

          <div v-if="canActOnSelected && !selectedTerminal" class="record-form">
            <div class="drawer-section-title">追加处理记录</div>
            <div class="record-form-row">
              <el-select v-model="recordForm.actionType" style="width: 140px">
                <el-option v-for="item in recordActions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-input
                v-model="recordForm.content"
                type="textarea"
                :rows="2"
                maxlength="1000"
                placeholder="填写现场检查、维修、更换或复测情况"
              />
            </div>
            <div style="text-align: right; margin-top: 8px">
              <el-button type="primary" plain :loading="recordSaving" @click="addRecord">保存记录</el-button>
            </div>
          </div>
        </template>
      </div>
    </el-drawer>

    <el-dialog v-model="actionVisible" :title="actionTitle" width="min(500px, 93vw)">
      <el-form label-position="top">
        <el-form-item :label="actionForm.targetStatus === 'COMPLETED' ? '维修结果与说明' : '说明'">
          <el-input
            v-model="actionForm.note"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            :placeholder="actionForm.targetStatus === 'COMPLETED' ? '填写故障原因、维修措施与复测结果' : '填写本次状态变更说明'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actionVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionSaving" @click="submitAction">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.order-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 16px;
  border: 1px solid var(--ni-border-default);
  border-radius: var(--ni-radius-md);
  background: var(--ni-surface-2);
}

.order-head .mono {
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.order-head h3 {
  margin-top: 4px;
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-lg);
  font-weight: 620;
}

.order-head-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.order-control-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.claim-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
}

.order-readonly-note {
  margin-top: 16px;
  padding: 10px 12px;
  border: 1px solid var(--ni-warning);
  border-radius: var(--ni-radius-sm);
  background: var(--ni-warning-soft);
  color: var(--ni-warning-ink);
  font-size: var(--ni-text-xs);
}

.control-label {
  display: block;
  margin-bottom: 6px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.assign-box > div,
.transition-box {
  display: flex;
  gap: 8px;
}

.timeline-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.timeline-title span {
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

.timeline-content {
  margin-top: 4px;
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-sm);
  line-height: var(--ni-leading-relaxed);
}

.record-form {
  margin-top: 20px;
  padding: 16px;
  border: 1px solid var(--ni-border-subtle);
  border-radius: var(--ni-radius-md);
  background: var(--ni-surface-2);
}

.record-form-row {
  display: grid;
  grid-template-columns: 140px minmax(0, 1fr);
  align-items: start;
  gap: 10px;
}

@media (max-width: 620px) {
  .record-form-row {
    grid-template-columns: 1fr;
  }
}
</style>
