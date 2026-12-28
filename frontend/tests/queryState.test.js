import test from 'node:test'
import assert from 'node:assert/strict'
import { useQueryState } from '../src/composables/useQueryState.js'

test('failure preserves last success time and success clears the error', () => {
  const state = useQueryState()
  const firstSuccess = new Date('2026-12-28T10:00:00+08:00')

  state.markSuccess(firstSuccess)
  state.markFailure(new Error('network down'))
  assert.equal(state.error.value, 'network down')
  assert.equal(state.lastSuccessAt.value.getTime(), firstSuccess.getTime())

  state.markSuccess(new Date('2026-12-28T10:01:00+08:00'))
  assert.equal(state.error.value, '')
  assert.equal(state.lastSuccessAt.value.getMinutes(), 1)
})

test('stale older requests cannot overwrite newer query state', () => {
  const state = useQueryState()
  const older = state.beginRequest()
  const newer = state.beginRequest()

  assert.equal(state.markFailure(new Error('older failure'), older), false)
  assert.equal(state.error.value, '')
  assert.equal(state.markSuccess(new Date(), newer), true)
  assert.equal(state.markFailure(new Error('older success race'), older), false)
  assert.equal(state.error.value, '')
})

test('an older request finishing first keeps loading true for the newer request', () => {
  const state = useQueryState()
  let loading = true
  const older = state.beginRequest()
  const newer = state.beginRequest()
  loading = true

  if (state.isCurrentRequest(older)) loading = false
  assert.equal(loading, true)

  if (state.isCurrentRequest(newer)) loading = false
  assert.equal(loading, false)
})

test('monitoring auxiliary query states isolate old and new requests independently', () => {
  const statusState = useQueryState()
  const stationState = useQueryState()

  const oldStatus = statusState.beginRequest()
  const newStatus = statusState.beginRequest()
  const oldStation = stationState.beginRequest()
  const newStation = stationState.beginRequest()

  statusState.markFailure(new Error('old status failed'), oldStatus)
  assert.equal(statusState.error.value, '')
  assert.equal(statusState.markSuccess(new Date(), newStatus), true)
  statusState.markSuccess(new Date(), oldStatus)
  assert.equal(statusState.error.value, '')

  stationState.markFailure(new Error('current station failed'), newStation)
  assert.equal(stationState.error.value, 'current station failed')
  stationState.markSuccess(new Date(), oldStation)
  assert.equal(stationState.error.value, 'current station failed')
  assert.equal(statusState.error.value, '')
})

test('usable data distinguishes initial failure, stale data and a successful empty result', () => {
  const state = useQueryState()
  assert.equal(state.hasUsableData(0), false)

  state.markSuccess(new Date())
  assert.equal(state.hasUsableData(0), true)

  state.markFailure(new Error('refresh failed'))
  assert.equal(state.hasUsableData(0), false)
  assert.equal(state.hasUsableData(3), true)

  state.markSuccess(new Date())
  assert.equal(state.hasUsableData(0), true)
})
