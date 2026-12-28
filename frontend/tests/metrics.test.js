import test from 'node:test'
import assert from 'node:assert/strict'
import {
  buildAssessmentTrendSummary,
  buildMetricOption,
  buildMetricTrendSummary,
  buildTimeSeriesData,
  isSamplingGap
} from '../src/utils/metrics.js'

function series(times, value = 50) {
  return times.map((time, index) => ({
    collectTime: new Date(time).toISOString(),
    soc: value + index * 0.01
  }))
}

test('mixed 30-minute history and 5-second realtime samples create no false gaps', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const historyTimes = Array.from({ length: 6 }, (_, index) => base + index * 30 * 60 * 1000)
  const liveStart = historyTimes.at(-1) + 8000
  const liveTimes = Array.from({ length: 120 }, (_, index) => liveStart + index * 5000)
  const data = buildTimeSeriesData(series([...historyTimes, ...liveTimes]), 'soc')

  assert.equal(data.filter((point) => point[1] === null).length, 0)
  assert.deepEqual(data.map((point) => point[1]).slice(0, historyTimes.length), series(historyTimes).map((row) => row.soc))
})

test('historical cadence judgement does not change as realtime samples accumulate', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const historyTimes = Array.from({ length: 5 }, (_, index) => base + index * 30 * 60 * 1000)
  const liveStart = historyTimes.at(-1) + 5000
  const firstLive = series([...historyTimes, ...Array.from({ length: 10 }, (_, index) => liveStart + index * 5000)])
  const secondLive = series([...historyTimes, ...Array.from({ length: 200 }, (_, index) => liveStart + index * 5000)])

  const firstGaps = buildTimeSeriesData(firstLive, 'soc').filter((point) => point[1] === null).length
  const secondGaps = buildTimeSeriesData(secondLive, 'soc').filter((point) => point[1] === null).length
  assert.equal(firstGaps, 0)
  assert.equal(secondGaps, 0)
})

test('a genuine missing interval in a 5-second stream is broken', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const times = [base, base + 5000, base + 10000, base + 130000, base + 135000]
  const data = buildTimeSeriesData(series(times), 'soc')

  assert.equal(data.filter((point) => point[1] === null).length, 1)
  assert.equal(isSamplingGap([5000, 5000, 120000, 5000], 2), true)
})

test('a sustained slower sampling rhythm is not misclassified as a gap', () => {
  const deltas = [5000, 5000, 5000, 30 * 60 * 1000, 30 * 60 * 1000, 30 * 60 * 1000]
  assert.equal(isSamplingGap(deltas, 3), false)
  assert.equal(isSamplingGap(deltas, 4), false)
})

test('monitoring SOH keeps the 80% warning line visible near 98%', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const rows = [
    { collectTime: new Date(base).toISOString(), soh: 97.82 },
    { collectTime: new Date(base + 5000).toISOString(), soh: 97.9 },
    { collectTime: new Date(base + 10000).toISOString(), soh: 97.96 }
  ]
  const option = buildMetricOption(rows, 'soh')

  assert.ok(option.yAxis.min <= 80)
  assert.ok(option.yAxis.max >= 100)
  assert.match(option.title.text, /当前 97\.96%/)
  assert.match(option.title.text, /距预警 17\.96 点/)
  assert.equal(option.series[0].markLine.label.position, 'insideEndTop')
  assert.equal(option.series[0].markLine.data[0].yAxis, 80)
})

test('monitoring SOH below 80% still includes both data and warning threshold', () => {
  const rows = [
    { collectTime: '2026-12-28T00:00:00+08:00', soh: 79.6 },
    { collectTime: '2026-12-28T00:05:00+08:00', soh: 78.4 }
  ]
  const option = buildMetricOption(rows, 'soh')

  assert.ok(option.yAxis.min <= 78.4)
  assert.ok(option.yAxis.max >= 80)
  assert.match(option.title.text, /低于预警 1\.60 点/)
})

test('metric trend summary states data insufficiency and short windows explicitly', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const insufficient = buildMetricTrendSummary([
    { collectTime: new Date(base).toISOString(), soh: 97.9 },
    { collectTime: new Date(base + 60000).toISOString(), soh: 97.8 }
  ], 'soh', { rangeLabel: '最近 30 分钟' })
  assert.match(insufficient, /2 个有效采样点/)
  assert.match(insufficient, /数据不足，暂不判断趋势/)
  assert.doesNotMatch(insufficient, /首尾/)

  const shortWindow = buildMetricTrendSummary([
    { collectTime: new Date(base).toISOString(), soh: 97.9 },
    { collectTime: new Date(base + 10000).toISOString(), soh: 97.8 },
    { collectTime: new Date(base + 20000).toISOString(), soh: 97.7 }
  ], 'soh')
  assert.match(shortWindow, /采样时间跨度不足 1 分钟，暂不判断趋势/)
})

test('metric trend summary describes actual decline and threshold distance', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const rows = [
    { collectTime: new Date(base).toISOString(), soh: 90 },
    { collectTime: new Date(base + 10 * 60000).toISOString(), soh: 89 },
    { collectTime: new Date(base + 20 * 60000).toISOString(), soh: 87 },
    { collectTime: new Date(base + 30 * 60000).toISOString(), soh: 85 }
  ]
  const summary = buildMetricTrendSummary(rows, 'soh', { rangeLabel: '最近 6 小时' })
  assert.match(summary, /最近 6 小时共 4 个有效采样点/)
  assert.match(summary, /最新 85\.00%/)
  assert.match(summary, /最低 85\.00%，最高 90\.00%/)
  assert.match(summary, /首尾下降 5\.00 个百分点/)
  assert.match(summary, /参考阈值 80%，当前高于阈值 5\.00 个百分点/)
})

test('metric trend summary does not force a direction for volatile series', () => {
  const base = Date.parse('2026-12-28T00:00:00+08:00')
  const rows = [
    { collectTime: new Date(base).toISOString(), soc: 50 },
    { collectTime: new Date(base + 5 * 60000).toISOString(), soc: 90 },
    { collectTime: new Date(base + 10 * 60000).toISOString(), soc: 20 },
    { collectTime: new Date(base + 15 * 60000).toISOString(), soc: 60 }
  ]
  const summary = buildMetricTrendSummary(rows, 'soc')
  assert.match(summary, /首尾上升 10\.00 个百分点/)
  assert.match(summary, /期间有波动，未呈现明确单向趋势/)

  const compact = buildMetricTrendSummary(rows, 'soc', { compact: true, includeThreshold: false })
  assert.match(compact, /SOC 最新 60\.00%/)
  assert.doesNotMatch(compact, /参考阈值/)
})

test('assessment summary uses recorded capacity SOH and model status', () => {
  const report = {
    predictionStatus: 'OK',
    fittedSlope: -0.2,
    history: [
      { cycleCount: 10, soh: 90, assessedAt: '2026-12-28T09:00:00+08:00' },
      { cycleCount: 20, soh: 87, assessedAt: '2026-12-28T09:05:00+08:00' },
      { cycleCount: 30, soh: 84, assessedAt: '2026-12-28T09:10:00+08:00' }
    ]
  }
  const summary = buildAssessmentTrendSummary(report, '估算有效')
  assert.match(summary, /共 3 条容量法评估记录/)
  assert.match(summary, /累计循环 10\.0 至 30\.0 次/)
  assert.match(summary, /最新容量法 SOH 84\.00%/)
  assert.match(summary, /首尾下降 6\.00 个百分点/)
  assert.match(summary, /寿命终点参考线为 80%，当前高于终点 4\.00 个百分点/)
  assert.match(summary, /图中虚线为线性拟合（演示）/)
  assert.match(summary, /模型状态：估算有效。/)
})

test('assessment summary does not force a trend when records are insufficient', () => {
  const report = {
    predictionStatus: 'UNRELIABLE_TREND',
    fittedSlope: -0.2,
    history: [
      { cycleCount: 10, soh: 90, assessedAt: '2026-12-28T09:00:00+08:00' },
      { cycleCount: 20, soh: 84, assessedAt: '2026-12-28T09:05:00+08:00' }
    ]
  }
  const summary = buildAssessmentTrendSummary(report, '趋势不可靠')
  assert.match(summary, /评估记录不足 3 条，数据不足，暂不判断衰减趋势/)
  assert.match(summary, /模型状态：趋势不可靠，不据此确认衰减趋势/)
})
