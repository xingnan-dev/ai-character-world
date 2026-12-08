import test from 'node:test'
import assert from 'node:assert/strict'
import {
  compactSnippet,
  formatSessionStamp,
  latestMessageSummary,
  latestSession,
  sessionCharacterName,
  sessionForCharacter,
  sessionSummary,
  sessionTitle
} from '../src/utils/sessionPresentation.js'

test('session titles and character names follow real fields instead of invented labels', () => {
  const session = { title: '雨夜里的信', characterName: 'Nyx', avatarName: '旧伙伴' }
  assert.equal(sessionTitle(session), '雨夜里的信')
  assert.equal(sessionCharacterName(session), 'Nyx')
  assert.equal(sessionTitle({ characterName: 'Nyx' }), 'Nyx')
  assert.equal(sessionTitle({ avatarName: '旧伙伴' }), '旧伙伴')
  assert.equal(sessionTitle({}), '对话')
  assert.equal(sessionCharacterName({}), '对话')
})

test('session summaries only use stored profile fields with a neutral fallback', () => {
  assert.equal(sessionSummary({ identity: '占星师', corePersonality: '安静' }), '占星师')
  assert.equal(sessionSummary({ corePersonality: '安静', characterName: 'Nyx' }), '安静')
  assert.equal(sessionSummary({ characterName: 'Nyx' }), '与 Nyx 的对话')
})

test('latest session and character lookup use the API ordering without fabricating a match', () => {
  const sessions = [{ id: 7, characterId: 1, createTime: '2026-12-08T09:00:00' }, { id: 3, characterId: 3, createTime: '2026-11-01T09:00:00' }]
  assert.equal(latestSession(sessions).id, 7)
  assert.equal(latestSession([]), null)
  assert.equal(latestSession(null), null)
  assert.equal(sessionForCharacter(sessions, 3).id, 3)
  assert.equal(sessionForCharacter(sessions, '3').id, 3)
  assert.equal(sessionForCharacter(sessions, 9), null)
})

test('session timestamps stay readable and never turn invalid data into a fake date', () => {
  assert.equal(formatSessionStamp('2026-12-09T10:05:00', new Date(2026, 11, 20)), '12-09 10:05')
  assert.equal(formatSessionStamp('2026-12-09T10:05:00', new Date(2027, 0, 2)), '2026-12-09')
  assert.equal(formatSessionStamp(''), '')
  assert.equal(formatSessionStamp('待同步'), '待同步')
})

test('compact snippets preserve code points and report the latest stored message', () => {
  assert.equal(compactSnippet('  a \n b  '), 'a b')
  assert.equal(compactSnippet('abcdef', 3), 'abc…')
  assert.equal(compactSnippet('你好世界', 3), '你好世…')
  assert.deepEqual(latestMessageSummary([
    { content: '较早的消息', createTime: '2026-12-09T09:00:00' },
    { content: '   ', createTime: '2026-12-09T09:01:00' },
    { content: '  最新回复  ', createTime: '2026-12-09T09:02:00' }
  ]), {
    content: '最新回复',
    role: '',
    time: '2026-12-09T09:02:00'
  })
  assert.deepEqual(latestMessageSummary(null), { content: '', role: '', time: '' })
})
