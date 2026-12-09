import test from 'node:test'
import assert from 'node:assert/strict'
import { createChatStreamSyncGate } from '../src/utils/chatStreamSyncGate.js'

test('a newer stream supersedes an earlier sync token for the same session', () => {
  const gate = createChatStreamSyncGate()
  const first = gate.begin(11)
  assert.equal(gate.isCurrent(11, first), true)
  const second = gate.begin(11)
  assert.equal(gate.isCurrent(11, first), false)
  assert.equal(gate.isCurrent(11, second), true)
})

test('sync tokens for different sessions stay independent', () => {
  const gate = createChatStreamSyncGate()
  const first = gate.begin(11)
  gate.begin(12)
  assert.equal(gate.isCurrent(11, first), true)
})

test('an unknown session has no current sync token', () => {
  const gate = createChatStreamSyncGate()
  assert.equal(gate.isCurrent(99, 1), false)
})
