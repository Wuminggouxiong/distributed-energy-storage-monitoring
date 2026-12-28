import { formatShortTime, formatTime } from './dict.js'
import { chartTokens } from './chartTheme.js'

export const metricDefinitions = [
  { key: 'voltage', label: '电压', unit: 'V', digits: 2, color: chartTokens.ink, area: 'rgba(59, 66, 63, 0.08)' },
  { key: 'current', label: '电流', unit: 'A', digits: 2, color: chartTokens.secondary, area: 'rgba(89, 97, 94, 0.08)' },
  { key: 'temperature', label: '温度', unit: '℃', digits: 2, color: chartTokens.mutedNeutral, area: 'rgba(119, 128, 124, 0.08)', warning: 45 },
  { key: 'soc', label: 'SOC', unit: '%', digits: 2, color: chartTokens.graphite, area: 'rgba(47, 53, 51, 0.08)', warning: 15 },
  { key: 'soh', label: '监测 SOH', unit: '%', digits: 2, color: chartTokens.mutedNeutral, area: 'rgba(119, 128, 124, 0.06)', warning: 80, warningLabel: '低 SOH 预警 80%', lineType: 'dashed' },
  { key: 'power', label: '功率', unit: 'kW', digits: 2, color: chartTokens.secondary, area: 'rgba(89, 97, 94, 0.07)' }
]

export function metricByKey(key) {
  return metricDefinitions.find((item) => item.key === key) || metricDefinitions[0]
}

export function isSamplingGap(deltas, index) {
  const current = deltas[index]
  if (!Number.isFinite(current) || current <= 0) return false
  const reference = index > 0 ? deltas[index - 1] : deltas[index + 1]
  if (!Number.isFinite(reference) || reference <= 0) return false
  if (current <= Math.max(30000, reference * 4)) return false

  // A sustained slower rhythm is a sampling regime change, not one missing interval.
  const next = deltas[index + 1]
  if (Number.isFinite(next) && next >= current * 0.5 && next <= current * 2) {
    return false
  }
  return true
}

export function buildTimeSeriesData(rows, key) {
  if (!rows?.length) return []
  const points = []
  for (const row of rows) {
    const time = new Date(row.collectTime).getTime()
    const value = Number(row[key])
    if (Number.isFinite(time) && Number.isFinite(value)) {
      points.push({ time, value })
    }
  }
  if (!points.length) return []
  const deltas = points.slice(1).map((point, index) => point.time - points[index].time)
  const data = []

  for (let index = 0; index < points.length; index++) {
    const point = points[index]
    if (index > 0 && isSamplingGap(deltas, index - 1)) {
      data.push([point.time - 1, null])
    }
    data.push([point.time, point.value])
  }
  return data
}

export function timeAxisLabel(value) {
  return formatShortTime(new Date(value))
}

function finiteMetricValues(rows, key) {
  return (rows || [])
    .map((row) => Number(row[key]))
    .filter((value) => Number.isFinite(value))
}

export function buildMetricAxisConfig(rows, metric) {
  const values = finiteMetricValues(rows, metric.key)
  if (metric.key === 'soh') {
    const dataMin = values.length ? Math.min(...values) : 100
    return { min: Math.min(75, Math.floor(dataMin - 2)), max: 100, scale: false }
  }
  if (metric.key === 'soc') {
    return { min: 0, max: 100, scale: false }
  }
  if (metric.warning) {
    const dataMin = values.length ? Math.min(...values) : metric.warning
    const dataMax = values.length ? Math.max(...values) : metric.warning
    return {
      min: Math.max(0, Math.floor(Math.min(dataMin - 5, metric.warning - 10))),
      max: Math.ceil(Math.max(dataMax + 5, metric.warning + 10)),
      scale: false
    }
  }
  return { scale: true }
}

export function buildThresholdSummary(rows, metric) {
  if (!metric.warning) return ''
  const values = finiteMetricValues(rows, metric.key)
  if (!values.length) return ''
  const current = values[values.length - 1]
  const distance = Math.abs(current - metric.warning)
  const relation = current <= metric.warning ? '低于预警' : '距预警'
  const suffix = metric.unit === '%' ? ' 点' : ` ${metric.unit}`
  return `当前 ${current.toFixed(metric.digits)}${metric.unit} · ${relation} ${distance.toFixed(metric.digits)}${suffix}`
}

const TREND_MIN_POINTS = 3
const TREND_MIN_SPAN_MS = 60 * 1000
const TREND_FLAT_RATIO = 0.05
const TREND_RELATIVE_FLAT_RATIO = 0.01
const TREND_UNCLEAR_RATIO = 0.5

function formatMetricValue(value, metric) {
  const text = value.toFixed(metric.digits)
  return metric.unit === '%' || metric.unit === '℃' ? `${text}${metric.unit}` : `${text} ${metric.unit}`
}

function formatMetricDifference(value, metric) {
  const amount = Math.abs(value).toFixed(metric.digits)
  return metric.unit === '%' ? `${amount} 个百分点` : `${amount} ${metric.unit}`
}

function finiteTimePoints(rows, key) {
  return (rows || [])
    .map((row) => ({
      time: new Date(row.collectTime).getTime(),
      value: Number(row[key])
    }))
    .filter((point) => Number.isFinite(point.time) && Number.isFinite(point.value))
    .sort((left, right) => left.time - right.time)
}

/**
 * Describe a time series from its actual observations. Direction is only
 * reported when there are enough points, a meaningful time span and a clear
 * first-to-last movement relative to the observed range.
 */
export function analyzeMetricTrend(rows, metricKey) {
  const metric = metricByKey(metricKey)
  const points = finiteTimePoints(rows, metric.key)
  if (!points.length) {
    return { metric, count: 0, trend: 'empty' }
  }
  const first = points[0]
  const last = points[points.length - 1]
  const values = points.map((point) => point.value)
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = last.time - first.time
  const delta = last.value - first.value
  const range = max - min
  const epsilon = 10 ** (-metric.digits) / 2
  const relativeEpsilon = Math.max(Math.abs(first.value), Math.abs(last.value)) * TREND_RELATIVE_FLAT_RATIO
  const flatTolerance = Math.max(epsilon, relativeEpsilon, range * TREND_FLAT_RATIO)
  let trend

  if (points.length < TREND_MIN_POINTS) {
    trend = 'insufficient'
  } else if (span < TREND_MIN_SPAN_MS) {
    trend = 'short'
  } else if (range <= Math.max(epsilon, relativeEpsilon)) {
    trend = 'flat'
  } else if (Math.abs(delta) <= flatTolerance) {
    trend = 'unclear'
  } else if (Math.abs(delta) < range * TREND_UNCLEAR_RATIO) {
    trend = 'unclear'
  } else {
    trend = delta > 0 ? 'up' : 'down'
  }

  return {
    metric,
    count: points.length,
    trend,
    first,
    last,
    min,
    max,
    span,
    delta,
    range,
    hasWarning: metric.warning !== undefined && metric.warning !== null
  }
}

function describeMetricTrend(analysis) {
  const { metric, trend, delta } = analysis
  if (trend === 'insufficient') {
    return `有效采样点不足 ${TREND_MIN_POINTS} 个，数据不足，暂不判断趋势`
  }
  if (trend === 'short') {
    return '采样时间跨度不足 1 分钟，暂不判断趋势'
  }
  if (trend === 'flat') {
    return '数据全程基本持平，未呈现明显升降'
  }
  const change = `首尾${delta > 0 ? '上升' : '下降'} ${formatMetricDifference(delta, metric)}`
  if (trend === 'unclear') {
    const epsilon = 10 ** (-metric.digits) / 2
    return Math.abs(delta) <= epsilon
      ? '首尾基本持平，但期间有波动，未呈现明确单向趋势'
      : `${change}，但期间有波动，未呈现明确单向趋势`
  }
  return change
}

function describeMetricThreshold(analysis) {
  if (!analysis.hasWarning) return ''
  const { metric, last } = analysis
  const threshold = metric.unit === '%' || metric.unit === '℃'
    ? `${metric.warning}${metric.unit}`
    : `${metric.warning} ${metric.unit}`
  const delta = last.value - metric.warning
  const epsilon = 10 ** (-metric.digits) / 2
  if (Math.abs(delta) <= epsilon) return `参考阈值 ${threshold}，当前等于阈值`
  return `参考阈值 ${threshold}，当前${delta > 0 ? '高于' : '低于'}阈值 ${formatMetricDifference(delta, metric)}`
}

/**
 * Build a concise, data-backed summary for a metric time-series chart.
 * Use `compact` when multiple series share one accessible summary.
 */
export function buildMetricTrendSummary(rows, metricKey, options = {}) {
  const analysis = analyzeMetricTrend(rows, metricKey)
  if (!analysis.count) return `${analysis.metric.label}暂无可用采样数据，无法生成趋势摘要。`
  const { metric, first, last, min, max, count } = analysis
  const thresholdText = options.includeThreshold === false ? '' : describeMetricThreshold(analysis)
  const trendText = describeMetricTrend(analysis)

  if (options.compact) {
    const latest = formatMetricValue(last.value, metric)
    const range = `${formatMetricValue(min, metric)}–${formatMetricValue(max, metric)}`
    const threshold = thresholdText ? `；${thresholdText}` : ''
    return `${metric.label} 最新 ${latest}，区间 ${range}，${trendText}${threshold}。`
  }

  const rangeLabel = options.rangeLabel ? `${options.rangeLabel}` : ''
  const coverage = count > 1 ? `（${formatShortTime(first.time)} 至 ${formatShortTime(last.time)}）` : ''
  const prefix = rangeLabel ? `${rangeLabel}共` : '共'
  const threshold = thresholdText ? `${thresholdText}。` : ''
  return `${prefix} ${count} 个有效采样点${coverage}。最新 ${formatMetricValue(last.value, metric)}，最低 ${formatMetricValue(min, metric)}，最高 ${formatMetricValue(max, metric)}；${trendText}。${threshold}`
}

export function buildAssessmentTrendSummary(report, statusLabel = '') {
  const points = (report?.history || [])
    .map((item) => ({
      cycle: Number(item.cycleCount),
      soh: Number(item.soh),
      time: new Date(item.assessedAt || 0).getTime()
    }))
    .filter((point) => Number.isFinite(point.cycle) && Number.isFinite(point.soh))
    .sort((left, right) => left.cycle - right.cycle || left.time - right.time)

  if (!points.length) return '暂无容量法评估记录，无法生成趋势摘要。'

  const first = points[0]
  const last = points[points.length - 1]
  const sohValues = points.map((point) => point.soh)
  const min = Math.min(...sohValues)
  const max = Math.max(...sohValues)
  const delta = last.soh - first.soh
  const range = max - min
  const epsilon = 0.005
  const relativeEpsilon = Math.max(Math.abs(first.soh), Math.abs(last.soh)) * TREND_RELATIVE_FLAT_RATIO
  const flatTolerance = Math.max(epsilon, relativeEpsilon, range * TREND_FLAT_RATIO)
  let trendText

  if (points.length < TREND_MIN_POINTS) {
    trendText = '评估记录不足 3 条，数据不足，暂不判断衰减趋势'
  } else if (last.cycle - first.cycle < 1) {
    trendText = '累计循环跨度不足 1 次，暂不判断衰减趋势'
  } else if (range <= Math.max(epsilon, relativeEpsilon)) {
    trendText = '容量法 SOH 全程基本持平，未呈现明显衰减'
  } else if (Math.abs(delta) <= flatTolerance) {
    trendText = '容量法 SOH 首尾基本持平，但期间有波动，未呈现明确衰减趋势'
  } else if (Math.abs(delta) < range * TREND_UNCLEAR_RATIO) {
    trendText = `容量法 SOH 首尾${delta < 0 ? '下降' : '上升'} ${Math.abs(delta).toFixed(2)} 个百分点，但期间有波动，未呈现明确单向趋势`
  } else {
    trendText = `容量法 SOH 首尾${delta < 0 ? '下降' : '上升'} ${Math.abs(delta).toFixed(2)} 个百分点`
  }

  const roundedSoh = Number(last.soh.toFixed(2))
  const thresholdDelta = roundedSoh - 80
  const thresholdRelation = thresholdDelta > 0 ? '高于' : thresholdDelta < 0 ? '低于' : '等于'
  const thresholdText = Math.abs(thresholdDelta) <= epsilon
    ? '图中寿命终点参考线为 80%，当前等于寿命终点'
    : `图中寿命终点参考线为 80%，当前${thresholdRelation}终点 ${Math.abs(thresholdDelta).toFixed(2)} 个百分点`
  const slope = Number(report?.fittedSlope)
  const hasFittedLine = Number.isFinite(slope) && slope < 0
  const fitText = hasFittedLine ? '图中虚线为线性拟合（演示）。' : ''
  const statusText = statusLabel
    ? `模型状态：${statusLabel}${report?.predictionStatus && report.predictionStatus !== 'OK' ? '，不据此确认衰减趋势' : ''}。`
    : ''

  return `共 ${points.length} 条容量法评估记录，累计循环 ${first.cycle.toFixed(1)} 至 ${last.cycle.toFixed(1)} 次；最新容量法 SOH ${last.soh.toFixed(2)}%，区间 ${min.toFixed(2)}%–${max.toFixed(2)}%。${trendText}。${thresholdText}。${fitText}${statusText}`
}

export function buildMetricOption(rows, metricKey) {
  const metric = metricByKey(metricKey)
  const timeData = buildTimeSeriesData(rows, metric.key)
  const axis = buildMetricAxisConfig(rows, metric)
  const thresholdSummary = buildThresholdSummary(rows, metric)
  const series = {
    name: metric.label,
    type: 'line',
    smooth: false,
    showSymbol: rows.length <= 1000,
    symbol: 'circle',
    symbolSize: 3,
    sampling: 'lttb',
    large: rows.length > 2000,
    connectNulls: false,
    lineStyle: { width: metric.lineType ? 1.9 : 2.2, color: metric.color, type: metric.lineType || 'solid' },
    itemStyle: { color: metric.color, borderColor: chartTokens.surfaceOverlay, borderWidth: 1.5 },
    areaStyle: { color: metric.area },
    data: timeData
  }
  if (metric.warning) {
    series.markLine = {
      silent: true,
      symbol: 'none',
      lineStyle: { color: chartTokens.critical, type: 'dashed', width: 1.2 },
      label: {
        color: chartTokens.critical,
        fontSize: 12,
        position: 'insideEndTop',
        formatter: metric.warningLabel || `预警 ${metric.warning}${metric.unit}`
      },
      data: [{ yAxis: metric.warning }]
    }
  }
  return {
    animationDuration: 350,
    title: thresholdSummary ? {
      text: thresholdSummary,
      left: 'center',
      top: 2,
      textStyle: { color: chartTokens.secondary, fontSize: 12, fontWeight: 500 }
    } : undefined,
    tooltip: {
      trigger: 'axis',
      backgroundColor: chartTokens.tooltipBg,
      borderWidth: 0,
      textStyle: { color: chartTokens.tooltipInk },
      formatter: (params) => {
        const point = Array.isArray(params) ? params.find((item) => item.value?.[1] !== null) : params
        if (!point?.value) return ''
        const [timestamp, value] = point.value
        return `${formatTime(new Date(timestamp))}<br/>${point.marker || ''}${metric.label}：${Number(value).toFixed(metric.digits)} ${metric.unit}`
      }
    },
    grid: { left: 58, right: 26, top: thresholdSummary ? 48 : 28, bottom: 40 },
    xAxis: {
      type: 'time',
      boundaryGap: false,
      axisLine: { lineStyle: { color: chartTokens.axis } },
      axisTick: { show: false },
      axisLabel: { color: chartTokens.secondary, fontSize: 12, hideOverlap: true, formatter: timeAxisLabel }
    },
    yAxis: {
      type: 'value',
      ...axis,
      axisLabel: { color: chartTokens.secondary, fontSize: 12, formatter: `{value} ${metric.unit}` },
      splitLine: { lineStyle: { color: chartTokens.grid } }
    },
    series: [series]
  }
}
