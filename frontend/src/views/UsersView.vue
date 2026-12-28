<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Key, Plus, Refresh, Search } from '@element-plus/icons-vue'
import { userApi } from '../api'
import { useAuth } from '../stores/auth'
import QueryStateBanner from '../components/QueryStateBanner.vue'
import { useQueryState } from '../composables/useQueryState'
import { formatTime, roleNameMap } from '../utils/dict'

const { user: currentUser } = useAuth()
const roles = ref([])
const loading = ref(true)
const { error: queryError, lastSuccessAt, beginRequest, isCurrentRequest, markSuccess, markFailure, hasUsableData } = useQueryState()
const rows = ref([])
const showData = computed(() => hasUsableData(rows.value.length))
const total = ref(0)
const page = reactive({ pageNum: 1, pageSize: 10 })
const filters = reactive({ keyword: '', status: '', roleCode: '' })
let lastQueryKey = null
let rolesRequestId = 0

const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  username: '',
  password: '',
  realName: '',
  phone: '',
  email: '',
  roleCodes: ['OPERATOR']
})
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度应为 3-32 位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度应为 6-64 位', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleCodes: [{ required: true, type: 'array', min: 1, message: '至少选择一个角色', trigger: 'change' }]
}

async function loadRoles() {
  const current = ++rolesRequestId
  const result = await userApi.roles({ silent: true })
  if (current !== rolesRequestId) return
  roles.value = result
}

async function loadData() {
  const requestId = beginRequest()
  const queryKey = JSON.stringify([page.pageNum, page.pageSize, filters.keyword, filters.status, filters.roleCode])
  if (queryKey !== lastQueryKey) {
    rows.value = []
    total.value = 0
    lastQueryKey = queryKey
  }
  loading.value = true
  try {
    const result = await userApi.page({
      pageNum: page.pageNum,
      pageSize: page.pageSize,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      roleCode: filters.roleCode || undefined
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
    if (!roles.value.length) await loadRoles()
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
  Object.assign(filters, { keyword: '', status: '', roleCode: '' })
  search()
}

function resetForm() {
  Object.assign(form, {
    username: '',
    password: '',
    realName: '',
    phone: '',
    email: '',
    roleCodes: ['OPERATOR']
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增用户'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑用户'
  Object.assign(form, {
    username: row.username,
    password: '',
    realName: row.realName,
    phone: row.phone || '',
    email: row.email || '',
    roleCodes: [...row.roles]
  })
  dialogVisible.value = true
}

async function submitForm() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await userApi.update(editingId.value, {
        realName: form.realName,
        phone: form.phone,
        email: form.email,
        roleCodes: form.roleCodes
      })
      ElMessage.success('用户信息已更新')
    } else {
      await userApi.create(form)
      ElMessage.success('用户已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const target = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await ElMessageBox.confirm(
    `确定将用户“${row.realName}”设为${target === 'ENABLED' ? '启用' : '禁用'}状态吗？`,
    '更新账号状态',
    { type: 'warning' }
  )
  await userApi.updateStatus(row.id, target)
  ElMessage.success('账号状态已更新')
  loadData()
}

async function resetPassword(row) {
  const { value } = await ElMessageBox.prompt(
    `为用户“${row.username}”设置新密码（6-64 位）`,
    '重置密码',
    {
      inputType: 'password',
      confirmButtonText: '确认重置',
      cancelButtonText: '取消',
      inputPattern: /^.{6,64}$/,
      inputErrorMessage: '密码长度应为 6-64 位'
    }
  )
  await userApi.resetPassword(row.id, value)
  ElMessage.success('密码已重置')
}

async function removeUser(row) {
  await ElMessageBox.confirm(
    `确定删除用户“${row.realName}（${row.username}）”吗？`,
    '删除用户',
    { type: 'warning', confirmButtonText: '确认删除' }
  )
  await userApi.remove(row.id)
  ElMessage.success('用户已删除')
  if (rows.value.length === 1 && page.pageNum > 1) page.pageNum -= 1
  loadData()
}

onMounted(async () => {
  try {
    await loadRoles()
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
        <h2>用户与角色权限</h2>
        <p>管理员可维护系统账号并分配管理员、运维人员、管理人员角色；不同角色只能访问其被授权的功能。</p>
      </div>
      <div class="page-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
      </div>
    </div>
    <QueryStateBanner
      :error="queryError"
      :last-success-at="showData ? lastSuccessAt : null"
      :loading="loading"
      title="用户列表刷新失败"
      @retry="retryLoad"
    />

    <section class="surface-panel">
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          clearable
          placeholder="搜索用户名、姓名或手机号"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filters.roleCode" clearable placeholder="角色">
          <el-option v-for="role in roles" :key="role.roleCode" :label="role.roleName" :value="role.roleCode" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="账号状态">
          <el-option label="启用" value="ENABLED" />
          <el-option label="禁用" value="DISABLED" />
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
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <div class="cell-title">{{ row.realName }}</div>
            <div class="cell-sub mono">{{ row.username }}</div>
          </template>
        </el-table-column>
        <el-table-column label="角色" min-width="180">
          <template #default="{ row }">
            <el-tag
              v-for="role in row.roles"
              :key="role"
              :type="role === 'ADMIN' ? 'info' : role === 'OPERATOR' ? 'primary' : 'success'"
              size="small"
              effect="light"
              style="margin-right: 5px"
            >
              {{ roleNameMap[role] || role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" min-width="190">
          <template #default="{ row }">
            <div>{{ row.phone || '—' }}</div>
            <div class="cell-sub">{{ row.email || '未填写邮箱' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'" effect="plain">
              {{ row.status === 'ENABLED' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="165">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="285" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" :icon="Key" @click="resetPassword(row)">重置密码</el-button>
            <el-button
              link
              :type="row.status === 'ENABLED' ? 'info' : 'success'"
              :disabled="row.id === currentUser?.id"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'ENABLED' ? '禁用' : '启用' }}
            </el-button>
            <el-button
              link
              type="danger"
              :icon="Delete"
              :disabled="row.id === currentUser?.id"
              @click="removeUser(row)"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>

      <div v-if="showData" class="mobile-record-list">
        <article v-for="row in rows" :key="row.id" class="mobile-record-card">
          <div class="mobile-record-head">
            <div>
              <strong>{{ row.realName }}</strong>
              <span class="mono">{{ row.username }}</span>
            </div>
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 'ENABLED' ? '启用' : '禁用' }}
            </el-tag>
          </div>
          <div class="mobile-record-metrics">
            <el-tag
              v-for="role in row.roles"
              :key="role"
              :type="role === 'ADMIN' ? 'info' : role === 'OPERATOR' ? 'primary' : 'success'"
              size="small"
              effect="light"
            >
              {{ roleNameMap[role] || role }}
            </el-tag>
          </div>
          <div class="mobile-record-meta">
            <span>{{ row.phone || '未填写手机号' }} · {{ row.email || '未填写邮箱' }}</span>
            <span>创建于 {{ formatTime(row.createdAt) }}</span>
          </div>
          <div class="mobile-record-foot">
            <div>
              <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" :icon="Key" @click="resetPassword(row)">重置密码</el-button>
              <el-button
                link
                :type="row.status === 'ENABLED' ? 'info' : 'success'"
                :disabled="row.id === currentUser?.id"
                @click="toggleStatus(row)"
              >{{ row.status === 'ENABLED' ? '禁用' : '启用' }}</el-button>
              <el-button
                link
                type="danger"
                :icon="Delete"
                :disabled="row.id === currentUser?.id"
                @click="removeUser(row)"
              >删除</el-button>
            </div>
          </div>
        </article>
        <el-empty v-if="!loading && !rows.length" description="暂无用户数据" :image-size="72" />
      </div>

      <div v-if="!showData && !loading" class="empty-block" style="min-height: 320px">
        <el-empty description="用户数据暂不可用，请重新请求" :image-size="76" />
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="min(560px, 94vw)" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="84px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!editingId" maxlength="32" placeholder="3-32 位登录账号" />
        </el-form-item>
        <el-form-item v-if="!editingId" label="初始密码" prop="password">
          <el-input v-model="form.password" type="password" show-password maxlength="64" placeholder="6-64 位" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="32" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" maxlength="128" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCodes">
          <el-checkbox-group v-model="form.roleCodes">
            <el-checkbox v-for="role in roles" :key="role.roleCode" :value="role.roleCode">
              {{ role.roleName }}
            </el-checkbox>
          </el-checkbox-group>
          <div class="muted" style="width: 100%; font-size: 12px; margin-top: 4px">
            管理员可管理基础档案与用户；运维人员可处理告警和工单；管理人员仅查看。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
