<script setup>
import { Refresh, WarningFilled } from '@element-plus/icons-vue'

defineProps({
  error: { type: String, default: '详情加载失败，请稍后重试' },
  loading: { type: Boolean, default: false }
})
const emit = defineEmits(['retry'])
</script>

<template>
  <div class="detail-error-state" role="alert">
    <span class="detail-error-icon"><el-icon><WarningFilled /></el-icon></span>
    <h3>详情加载失败</h3>
    <p>{{ error }}</p>
    <el-button type="primary" plain :icon="Refresh" :loading="loading" @click="emit('retry')">
      重新加载
    </el-button>
  </div>
</template>

<style scoped>
.detail-error-state {
  display: flex;
  min-height: 320px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  padding: 24px;
  text-align: center;
}

.detail-error-icon {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border-radius: var(--ni-radius-md);
  background: var(--ni-critical-soft);
  color: var(--ni-critical-ink);
  font-size: var(--ni-text-xl);
}

.detail-error-state h3 {
  margin-top: 12px;
  color: var(--ni-text-primary);
  font-size: var(--ni-text-md);
  font-weight: 650;
}

.detail-error-state p {
  max-width: 360px;
  margin-top: 5px;
  color: var(--ni-text-muted);
  font-size: var(--ni-text-sm);
  line-height: var(--ni-leading-relaxed);
}

.detail-error-state .el-button {
  margin-top: 16px;
}
</style>
