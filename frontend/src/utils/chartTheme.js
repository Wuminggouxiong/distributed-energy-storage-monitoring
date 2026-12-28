export const chartTokens = Object.freeze({
  graphite: '#2f3533',
  ink: '#3b423f',
  secondary: '#59615e',
  mutedNeutral: '#77807c',
  grid: '#dfe3e1',
  axis: '#cbd1ce',
  tooltipBg: '#1e2121',
  tooltipInk: '#eef0ef',
  estimate: '#bd6a36',
  critical: '#b9413d',
  warning: '#a86917',
  surface: '#f0f1f0',
  surfaceOverlay: '#ffffff'
})

export const neutralSeriesColors = Object.freeze([
  chartTokens.ink,
  chartTokens.mutedNeutral,
  chartTokens.estimate,
  chartTokens.critical,
  chartTokens.warning,
  chartTokens.secondary
])

const baseAxis = {
  axisLine: { lineStyle: { color: chartTokens.axis } },
  axisTick: { show: false },
  axisLabel: {
    color: chartTokens.secondary,
    fontSize: 12,
    fontFamily: 'IBM Plex Mono, Cascadia Mono, Consolas, monospace'
  },
  splitLine: { lineStyle: { color: chartTokens.grid } }
}

function mergeAxis(axis, defaults) {
  if (Array.isArray(axis)) {
    return axis.map((item) => mergeAxis(item, defaults))
  }
  if (!axis || typeof axis !== 'object') return axis
  return {
    ...defaults,
    ...axis,
    axisLine: { ...defaults.axisLine, ...axis.axisLine },
    axisTick: { ...defaults.axisTick, ...axis.axisTick },
    axisLabel: { ...defaults.axisLabel, ...axis.axisLabel },
    splitLine: { ...defaults.splitLine, ...axis.splitLine }
  }
}

export function withNeutralChartTheme(option = {}) {
  return {
    color: [...neutralSeriesColors],
    animationDuration: 350,
    textStyle: {
      color: chartTokens.secondary,
      fontFamily: 'Manrope, Microsoft YaHei UI, Microsoft YaHei, sans-serif'
    },
    ...option,
    color: option.color || [...neutralSeriesColors],
    textStyle: {
      color: chartTokens.secondary,
      fontFamily: 'Manrope, Microsoft YaHei UI, Microsoft YaHei, sans-serif',
      ...option.textStyle
    },
    tooltip: {
      backgroundColor: chartTokens.tooltipBg,
      borderWidth: 0,
      textStyle: { color: chartTokens.tooltipInk },
      ...option.tooltip,
      textStyle: {
        color: chartTokens.tooltipInk,
        ...option.tooltip?.textStyle
      }
    },
    legend: {
      textStyle: { color: chartTokens.secondary },
      ...option.legend,
      textStyle: {
        color: chartTokens.secondary,
        ...option.legend?.textStyle
      }
    },
    xAxis: mergeAxis(option.xAxis, baseAxis),
    yAxis: mergeAxis(option.yAxis, {
      ...baseAxis,
      axisLine: { show: false }
    })
  }
}
