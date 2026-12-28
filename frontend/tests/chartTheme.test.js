import test from 'node:test'
import assert from 'node:assert/strict'
import { chartTokens, neutralSeriesColors, withNeutralChartTheme } from '../src/utils/chartTheme.js'

test('neutral chart theme uses graphite defaults and semantic estimate colour', () => {
  const option = withNeutralChartTheme({
    xAxis: { type: 'time' },
    yAxis: { type: 'value' }
  })

  assert.deepEqual(option.color, [...neutralSeriesColors])
  assert.equal(option.color[0], chartTokens.ink)
  assert.equal(option.tooltip.backgroundColor, chartTokens.tooltipBg)
  assert.equal(option.tooltip.textStyle.color, chartTokens.tooltipInk)
  assert.equal(option.xAxis.axisLabel.color, chartTokens.secondary)
})

test('neutral chart theme preserves page data and formatter contracts', () => {
  const formatter = () => 'SOC 81.29%'
  const option = withNeutralChartTheme({
    color: ['#111111', '#222222'],
    tooltip: {
      trigger: 'axis',
      formatter,
      textStyle: { fontSize: 13 }
    },
    xAxis: {
      type: 'time',
      axisLabel: { hideOverlap: true }
    }
  })

  assert.deepEqual(option.color, ['#111111', '#222222'])
  assert.equal(option.tooltip.trigger, 'axis')
  assert.equal(option.tooltip.formatter, formatter)
  assert.equal(option.tooltip.textStyle.fontSize, 13)
  assert.equal(option.xAxis.type, 'time')
  assert.equal(option.xAxis.axisLabel.hideOverlap, true)
  assert.equal(option.xAxis.axisLabel.color, chartTokens.secondary)
})
