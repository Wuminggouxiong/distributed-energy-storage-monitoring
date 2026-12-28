import { formatShortTime } from './dict'

export const metricDefinitions = [
  { key: 'voltage', label: '电压', unit: 'V', digits: 2, color: '#247a64', area: 'rgba(36, 122, 100, 0.10)' },
  { key: 'current', label: '电流', unit: 'A', digits: 2, color: '#367b8a', area: 'rgba(54, 123, 138, 0.10)' },
  { key: 'temperature', label: '温度', unit: '℃', digits: 2, color: '#d0742d', area: 'rgba(208, 116, 45, 0.11)', warning: 45 },
  { key: 'soc', label: 'SOC', unit: '%', digits: 2, color: '#28866b', area: 'rgba(40, 134, 107, 0.10)', warning: 15 },
  { key: 'soh', label: 'SOH', unit: '%', digits: 2, color: '#b3812e', area: 'rgba(179, 129, 46, 0.10)', warning: 80 },
  { key: 'power', label: '功率', unit: 'kW', digits: 2, color: '#8f5f40', area: 'rgba(143, 95, 64, 0.10)' }
]

export function metricByKey(key) {
  return metricDefinitions.find((item) => item.key === key) || metricDefinitions[0]
}

export function buildMetricOption(rows, metricKey) {
  const metric = metricByKey(metricKey)
  const series = {
    name: metric.label,
    type: 'line',
    smooth: false,
    showSymbol: false,
    connectNulls: false,
    lineStyle: { width: 2.2, color: metric.color },
    itemStyle: { color: metric.color },
    areaStyle: { color: metric.area },
    data: rows.map((row) => Number(row[metric.key]))
  }
  if (metric.warning) {
    series.markLine = {
      silent: true,
      symbol: 'none',
      lineStyle: { color: '#c4423a', type: 'dashed', width: 1 },
      label: {
        color: '#a43831',
        fontSize: 11,
        formatter: metric.key === 'soh' ? '寿命终点 80%' : `预警阈值 ${metric.warning}${metric.unit}`
      },
      data: [{ yAxis: metric.warning }]
    }
  }
  return {
    animationDuration: 350,
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#17342d',
      borderWidth: 0,
      textStyle: { color: '#f2f8f5' },
      valueFormatter: (value) => `${Number(value).toFixed(metric.digits)} ${metric.unit}`
    },
    grid: { left: 58, right: 24, top: 28, bottom: 40 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: rows.map((row) => formatShortTime(row.collectTime)),
      axisLine: { lineStyle: { color: '#d7e0da' } },
      axisTick: { show: false },
      axisLabel: { color: '#77857f', fontSize: 11, hideOverlap: true }
    },
    yAxis: {
      type: 'value',
      scale: true,
      axisLabel: { color: '#77857f', formatter: `{value} ${metric.unit}` },
      splitLine: { lineStyle: { color: '#edf1ee' } }
    },
    series: [series]
  }
}
