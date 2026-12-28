<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { withNeutralChartTheme } from '../utils/chartTheme'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '300px' },
  loading: { type: Boolean, default: false },
  title: { type: String, default: '' },
  summary: { type: String, default: '' },
  showSummary: { type: Boolean, default: true }
})

const container = ref(null)
let chart
let observer

const accessibleLabel = computed(() => {
  const title = props.title || '数据图表'
  return props.summary ? `${title}。数据摘要：${props.summary}` : title
})

function render() {
  if (!chart || !props.option) return
  chart.setOption(withNeutralChartTheme(props.option), true)
}

onMounted(() => {
  chart = echarts.init(container.value, null, { renderer: 'canvas' })
  render()
  observer = new ResizeObserver(() => {
    window.requestAnimationFrame(() => chart?.resize({ animation: { duration: 0 } }))
  })
  observer.observe(container.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<template>
  <figure class="chart-figure">
    <div v-loading="loading" class="chart-wrap" :style="{ height }" :aria-busy="loading">
      <div ref="container" class="chart-wrap" :style="{ height }" role="img" :aria-label="accessibleLabel" />
    </div>
    <figcaption v-if="summary && showSummary" class="chart-summary" aria-hidden="true">
      <span class="chart-summary-label">数据摘要</span>{{ summary }}
    </figcaption>
  </figure>
</template>

<style scoped>
.chart-figure {
  min-width: 0;
  margin: 0;
}

.chart-summary {
  margin: 10px 0 0;
  padding-top: 8px;
  border-top: 1px solid var(--ni-border-default);
  color: var(--ni-text-secondary);
  font-size: var(--ni-text-xs);
  line-height: var(--ni-leading-relaxed);
  overflow-wrap: anywhere;
}

.chart-summary-label {
  margin-right: 6px;
  color: var(--ni-text-muted);
  font-weight: 600;
}
</style>
