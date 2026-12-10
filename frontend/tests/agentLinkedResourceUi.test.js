import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { JSDOM } from 'jsdom'
import {
  describeAgentLinkedResource,
  normalizeAgentLinkedResource,
  normalizeAgentRun,
  validateAgentLinkedResource
} from '../src/utils/agentPresentation.js'

const source = path => readFileSync(new URL(path, import.meta.url), 'utf8').replace(/\r\n/g, '\n')
const workspace = source('../src/views/AgentWorkspace.vue')
const store = source('../src/stores/agent.js')
const runList = source('../src/components/agent/AgentRunList.vue')
const characterDetail = source('../src/views/CharacterDetail.vue')
const worldDetail = source('../src/views/WorldDetail.vue')

const dom = new JSDOM('<!doctype html><html><body></body></html>')
globalThis.window = dom.window
globalThis.document = dom.window.document
const { renderAgentMarkdown } = await import('../src/utils/agentMarkdown.js')

test('linked resource normalization accepts only WORLD/CHARACTER with a positive id', () => {
  assert.deepEqual(normalizeAgentLinkedResource({ type: 'world', id: 4, name: '雾港' }), { type: 'WORLD', id: 4, name: '雾港', typeLabel: '世界' })
  assert.deepEqual(normalizeAgentLinkedResource({ type: 'CHARACTER', id: '7', name: '许夏' }), { type: 'CHARACTER', id: 7, name: '许夏', typeLabel: '角色' })
  assert.equal(normalizeAgentLinkedResource(null), null)
  assert.equal(normalizeAgentLinkedResource({ type: 'WORLD', id: 0 }), null)
  assert.equal(normalizeAgentLinkedResource({ type: 'ROOM', id: 4 }), null)
})

test('client-side linked resource validation rejects empty or malformed selections', () => {
  assert.equal(validateAgentLinkedResource(null).valid, true)
  assert.deepEqual(validateAgentLinkedResource({ type: 'character', id: 9, name: '林舟' }).linkedResource, { type: 'CHARACTER', id: 9, name: '林舟' })
  for (const invalid of [{ type: '', id: 1 }, { type: 'WORLD' }, { type: 'CHARACTER', id: -2 }, { type: 'OTHER', id: 2 }]) {
    assert.equal(validateAgentLinkedResource(invalid).valid, false)
  }
})

test('run normalization keeps linkedContext for refresh and Recent Runs readback', () => {
  const run = normalizeAgentRun({ id: 12, status: 'COMPLETED', linkedResource: { type: 'WORLD', id: 4, name: '雾港' } })
  assert.deepEqual(run.linkedResource, { type: 'WORLD', id: 4, name: '雾港', typeLabel: '世界' })
  assert.match(describeAgentLinkedResource(run.linkedResource), /世界 · 雾港/)
  assert.equal(normalizeAgentRun({ id: 3, status: 'COMPLETED' }).linkedResource, null)
})

test('store sends the optional link in the create payload and omits it when unlinked', () => {
  assert.match(store, /const linked = validateAgentLinkedResource\(retry \? this\.pendingLinkedResource : linkedResource\)/)
  assert.match(store, /\.\.\.\(linked\.linkedResource \? \{ linkedResource: \{ type: linked\.linkedResource\.type, id: linked\.linkedResource\.id \} \} : \{\}\)/)
  assert.match(store, /this\.pendingLinkedResource = linked\.linkedResource/)
  assert.match(store, /this\.pendingLinkedResource = null/)
})

test('composer showcases a selected object, permits cancel, and never auto-executes', () => {
  assert.match(workspace, /selectedLinkedResource\.typeLabel/)
  assert.match(workspace, /@click="cancelResource"/)
  assert.match(workspace, /@click="submitGoal"/)
  const consume = workspace.match(/const consumeDetailLink=async\(\)=>\{[\s\S]*?\n\}/)?.[0] || ''
  assert.match(consume, /linkedCharacterId/)
  assert.match(consume, /linkedWorldId/)
  assert.match(consume, /router\.replace/)
  assert.match(consume, /openComposer/)
  assert.doesNotMatch(consume, /createRun|submitGoal|retryCreate/)
})

test('submission forwards the selection while leaving name resolution to the backend', () => {
  assert.match(workspace, /agentStore\.createRun\(goalDraft\.value,\{linkedResource:linked\}\)/)
  assert.doesNotMatch(workspace, /linkedResource:\{type:selectedLinkedResource\.value\.type,id:selectedLinkedResource\.value\.id,name/)
  assert.match(workspace, /sameLinkedResource\(selectedLinkedResource\.value,agentStore\.pendingLinkedResource\)/)
})

test('detail pages expose an explicit hand-off that only prefills the composer', () => {
  assert.match(characterDetail, /交给 Agent/)
  assert.match(characterDetail, /query: \{ linkedCharacterId: String\(id\) \}/)
  assert.match(worldDetail, /交给 Agent/)
  assert.match(worldDetail, /query:\{linkedWorldId:String\(id\)\}/)
})

test('selected association is visible in the Run detail and Recent Runs', () => {
  assert.match(workspace, /visibleRun\.linkedResource/)
  assert.match(workspace, /describeAgentLinkedResource\(visibleRun\.linkedResource\)/)
  assert.match(runList, /run\.linkedResource/)
  assert.match(runList, /describeAgentLinkedResource\(run\.linkedResource\)/)
})

test('final natural-language text uses sanitized Markdown, structured payloads stay raw', () => {
  assert.match(workspace, /AgentMarkdownResult v-if="finalPayload\.kind==='text'"/)
  assert.match(workspace, /AgentPayloadBlock v-else title="运行结果"/)
  assert.doesNotMatch(workspace, /finalResult\s*=/)
})

test('Markdown keeps headings, paragraphs, lists, bold, code blocks and safe links', () => {
  const { html, empty } = renderAgentMarkdown('# 标题\n\n段落\n\n- 一\n- 二\n\n**重点**\n\n```\ncode\n```\n\n[链接](https://example.com/doc)')
  assert.equal(empty, false)
  assert.match(html, /<h1>/)
  assert.match(html, /<p>/)
  assert.match(html, /<ul>/)
  assert.match(html, /<strong>/)
  assert.match(html, /<pre><code>/)
  assert.match(html, /href="https:\/\/example\.com\/doc"/)
})

test('Markdown removes executable HTML, event handlers and external images', () => {
  const { html } = renderAgentMarkdown('<script>alert(1)</script>\n\n<p onclick="alert(2)">hi</p>\n\n![x](https://evil.example/track.png)\n\n<img src="https://evil.example/track2.png" onerror="alert(3)">')
  assert.doesNotMatch(html, /<script|<img|onclick|onerror|src=/i)
})

test('Markdown strips dangerous and protocol-relative URLs', () => {
  const { html } = renderAgentMarkdown('[a](javascript:alert(1)) [b](data:text/html;base64,PHNjcmlwdD4=) [c](//evil.example/x) [d](file:///etc/passwd)')
  assert.doesNotMatch(html, /href="(?:javascript|data|file):|href="\/\/evil/i)
})

test('Markdown sanitization fails closed for empty or DOM-less input', () => {
  assert.deepEqual(renderAgentMarkdown(''), { html: '', empty: true })
  assert.deepEqual(renderAgentMarkdown(null), { html: '', empty: true })
})
