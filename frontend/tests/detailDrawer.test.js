import test from 'node:test'
import assert from 'node:assert/strict'
import { useDetailDrawer } from '../src/composables/useDetailDrawer.js'

test('switching details clears old content and ignores the older response', async () => {
  const drawer = useDetailDrawer()
  let resolveFirst
  const firstPromise = new Promise((resolve) => {
    resolveFirst = resolve
  })

  const first = drawer.open(1, () => firstPromise)
  assert.equal(drawer.visible.value, true)
  assert.equal(drawer.loading.value, true)
  assert.equal(drawer.detail.value, null)

  const second = drawer.open(2, async () => ({ id: 2 }))
  await second
  assert.deepEqual(drawer.detail.value, { id: 2 })
  assert.equal(drawer.loading.value, false)

  resolveFirst({ id: 1 })
  assert.equal(await first, false)
  assert.deepEqual(drawer.detail.value, { id: 2 })
})

test('detail failure clears content and retry reloads the same record', async () => {
  const drawer = useDetailDrawer()
  let shouldFail = true
  const loader = async (id) => {
    if (shouldFail) throw new Error('network down')
    return { id }
  }

  assert.equal(await drawer.open(7, loader), false)
  assert.equal(drawer.detail.value, null)
  assert.equal(drawer.error.value, 'network down')
  assert.equal(drawer.loading.value, false)

  shouldFail = false
  assert.equal(await drawer.retry(), true)
  assert.deepEqual(drawer.detail.value, { id: 7 })
  assert.equal(drawer.error.value, '')
})
