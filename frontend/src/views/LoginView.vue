<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuth } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const { login } = useAuth()

const form = reactive({ username: '', password: '' })
const loading = ref(false)

const demoAccounts = [
  { role: '管理员', username: 'admin', password: 'Admin@123' },
  { role: '运维人员', username: 'operator', password: 'Operator@123' },
  { role: '管理人员', username: 'manager', password: 'Manager@123' }
]

function fillAccount(account) {
  form.username = account.username
  form.password = account.password
}

async function submit() {
  if (!form.username.trim() || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await login(form)
    ElMessage.success('登录成功')
    router.replace(route.query.redirect || '/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-frame">
      <section class="login-brand">
        <div class="login-brand-head">
          <div class="brand-mark login-mark"><el-icon><Lightning /></el-icon></div>
          <div>
            <div class="login-eyebrow">ESS INSIGHT</div>
            <div class="login-brand-sub">分布式储能电站运行监测与寿命评估管理系统</div>
          </div>
        </div>

        <div class="login-statement">
          <span class="statement-index">NEUTRAL INSTRUMENT / MONITOR</span>
          <h1>让每座储能电站<br />运行有数可循</h1>
          <p>统一电站与设备档案，持续监测电池状态，并将异常发现、运维处置与寿命评估串联成完整业务闭环。</p>
        </div>

        <div class="login-signals">
          <div class="signal-item">
            <el-icon><Monitor /></el-icon>
            <div><strong>实时监测</strong><span>电压、电流、温度、SOC、SOH、功率</span></div>
          </div>
          <div class="signal-item">
            <el-icon><Bell /></el-icon>
            <div><strong>异常告警</strong><span>阈值可配置，重复异常自动合并</span></div>
          </div>
          <div class="signal-item">
            <el-icon><DataAnalysis /></el-icon>
            <div><strong>寿命评估</strong><span>容量法计算 SOH，线性回归估算 RUL</span></div>
          </div>
        </div>
        <div class="login-footnote">演示环境 · 运行数据由模拟采集器生成</div>
      </section>

      <section class="login-panel">
        <div class="login-form-wrap">
          <div class="login-heading">
            <span>系统登录</span>
            <h2>欢迎回来</h2>
            <p>请输入账号密码进入储能运行管理平台</p>
          </div>

          <el-form class="login-form" label-position="top" @submit.prevent="submit">
            <el-form-item label="用户名">
              <el-input v-model="form.username" size="large" placeholder="请输入用户名" autocomplete="username">
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                size="large"
                type="password"
                show-password
                placeholder="请输入密码"
                autocomplete="current-password"
                @keyup.enter="submit"
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-button class="login-submit" type="primary" size="large" :loading="loading" @click="submit">
              登录系统
            </el-button>
          </el-form>

          <div class="demo-accounts">
            <div class="demo-title">演示账号</div>
            <div class="demo-list">
              <button
                v-for="account in demoAccounts"
                :key="account.username"
                type="button"
                class="demo-account"
                @click="fillAccount(account)"
              >
                <span>{{ account.role }}</span>
                <code>{{ account.username }}</code>
              </button>
            </div>
            <p>点击角色自动填充演示账号。</p>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  place-items: center;
  padding: var(--ni-page-gutter);
  background: var(--ni-canvas);
}

.login-frame {
  display: grid;
  width: min(1120px, 100%);
  min-height: 650px;
  grid-template-columns: 1.05fr 0.95fr;
  overflow: hidden;
  border: 1px solid var(--ni-border-default);
  border-radius: var(--ni-radius-xl);
  background: var(--ni-surface-overlay);
  box-shadow: none;
}

.login-brand {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 42px 46px 34px;
  background: var(--ni-graphite-800);
  color: var(--ni-text-on-dark);
}

.login-brand-head {
  display: flex;
  align-items: center;
  gap: 13px;
}

.login-mark {
  width: 42px;
  height: 42px;
  font-size: 22px;
}

.login-eyebrow {
  color: var(--ni-text-on-dark);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-xs);
  font-weight: 600;
  letter-spacing: 0.08em;
}

.login-brand-sub {
  margin-top: 3px;
  color: var(--ni-text-on-dark-muted);
  font-size: var(--ni-text-sm);
}

.login-statement {
  margin-top: auto;
  padding: 54px 0 38px;
}

.statement-index {
  color: var(--ni-text-on-dark-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
  font-weight: 500;
  letter-spacing: 0.08em;
}

.login-statement h1 {
  margin-top: 13px;
  color: var(--ni-text-on-dark);
  font-family: var(--ni-font-data);
  font-size: 40px;
  font-weight: 620;
  line-height: 1.25;
}

.login-statement p {
  max-width: 430px;
  margin-top: 16px;
  color: var(--ni-text-on-dark-muted);
  font-size: var(--ni-text-base);
  line-height: 1.7;
}

.login-signals {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  padding-top: 20px;
  border-top: 1px solid rgb(255 255 255 / 10%);
}

.signal-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  min-width: 0;
}

.signal-item .el-icon {
  margin-top: 2px;
  color: var(--ni-text-on-dark-muted);
  font-size: 16px;
}

.signal-item strong {
  display: block;
  color: var(--ni-text-on-dark);
  font-size: var(--ni-text-xs);
}

.signal-item span {
  display: block;
  margin-top: 3px;
  color: var(--ni-text-on-dark-muted);
  font-size: var(--ni-text-2xs);
  line-height: 1.45;
}

.login-footnote {
  margin-top: 22px;
  color: var(--ni-text-on-dark-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
}

.login-panel {
  display: grid;
  place-items: center;
  padding: 46px 54px;
  background: var(--ni-surface-overlay);
}

.login-form-wrap {
  width: 100%;
  max-width: 370px;
}

.login-heading > span {
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
  font-weight: 600;
  letter-spacing: 0.08em;
}

.login-heading h2 {
  margin-top: 5px;
  color: var(--ni-text-primary);
  font-family: var(--ni-font-data);
  font-size: var(--ni-text-3xl);
  font-weight: 620;
}

.login-heading p {
  margin-top: 7px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-sm);
}

.login-form {
  margin-top: 28px;
}

.login-form :deep(.el-form-item__label) {
  color: var(--ni-text-secondary);
  font-weight: 600;
}

.login-submit {
  width: 100%;
  margin-top: 5px;
  font-weight: 600;
}

.demo-accounts {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid var(--ni-border-default);
}

.demo-title {
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-xs);
  font-weight: 650;
}

.demo-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 10px;
}

.demo-account {
  min-width: 0;
  padding: 9px 8px;
  border: 1px solid var(--ni-border-subtle);
  border-radius: var(--ni-radius-sm);
  background: var(--ni-surface-1);
  color: var(--ni-text-primary);
  text-align: left;
  cursor: pointer;
  transition:
    background-color var(--ni-duration-fast) var(--ni-ease-standard),
    border-color var(--ni-duration-fast) var(--ni-ease-standard);
}

.demo-account:hover {
  border-color: var(--ni-border-strong);
  background: var(--ni-action-soft);
}

.demo-account span {
  display: block;
  font-size: var(--ni-text-xs);
  font-weight: 600;
}

.demo-account code {
  display: block;
  margin-top: 3px;
  overflow: hidden;
  color: var(--ni-text-muted);
  font-family: var(--ni-font-mono);
  font-size: var(--ni-text-2xs);
  text-overflow: ellipsis;
}

.demo-accounts p {
  margin-top: 9px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-xs);
}

@media (max-width: 900px) {
  .login-frame {
    grid-template-columns: 1fr;
    min-height: auto;
  }

  .login-brand {
    padding: 28px 30px 26px;
  }

  .login-statement {
    padding: 34px 0 22px;
  }

  .login-statement h1 {
    font-size: 30px;
  }

  .login-signals,
  .login-footnote {
    display: none;
  }

  .login-panel {
    padding: 34px 30px 38px;
  }
}

@media (max-width: 520px) {
  .login-page {
    padding: 0;
    place-items: stretch;
  }

  .login-frame {
    border: 0;
    border-radius: 0;
  }

  .demo-list {
    grid-template-columns: 1fr;
  }
}
</style>
