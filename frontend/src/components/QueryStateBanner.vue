<script setup>
import { computed } from 'vue'
import { Refresh, WarningFilled } from '@element-plus/icons-vue'
import { formatTime } from '../utils/dict'

const props = defineProps({
  error: { type: String, default: '' },
  lastSuccessAt: { type: [Date, String, Number], default: null },
  title: { type: String, default: '数据刷新失败' },
  loading: { type: Boolean, default: false }
})
const emit = defineEmits(['retry'])

const freshnessText = computed(() => {
  if (!props.lastSuccessAt) return '当前尚无成功获取的数据'
  return `当前保留 ${formatTime(props.lastSuccessAt)} 的最后成功数据`
})
</script>

<template>
  <div v-if="error" class="query-state-banner" role="alert" aria-live="polite">
    <span class="query-state-icon"><el-icon><WarningFilled /></el-icon></span>
    <div class="query-state-copy">
      <strong>{{ title }}</strong>
      <p>{{ error }}。{{ freshnessText }}。</p>
    </div>
    <el-button :icon="Refresh" :loading="loading" @click="emit('retry')">重新请求</el-button>
  </div>
</template>

<style scoped>
.query-state-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding: 12px 14px;
  border: 1px solid var(--ni-critical-border);
  border-radius: var(--ni-radius-md);
  background: var(--ni-critical-soft);
  box-shadow: none;
}

.query-state-icon {
  display: grid;
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  place-items: center;
  border-radius: var(--ni-radius-sm);
  background: var(--ni-surface-overlay);
  color: var(--ni-critical-ink);
  font-size: 17px;
}

.query-state-copy {
  min-width: 0;
  flex: 1;
}

.query-state-copy strong {
  display: block;
  color: var(--ni-critical-ink-strong);
  font-size: var(--ni-text-sm);
  font-weight: 650;
}

.query-state-copy p {
  margin-top: 2px;
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-xs);
  line-height: var(--ni-leading-normal);
}

@media (max-width: 640px) {
  .query-state-banner {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .query-state-banner .el-button {
    margin-left: 42px;
  }
}
</style>
