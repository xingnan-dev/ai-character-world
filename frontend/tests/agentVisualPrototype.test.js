import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const source = path => readFileSync(new URL(path, import.meta.url), 'utf8')
const workspace = source('../src/views/AgentWorkspace.vue')
const timeline = source('../src/components/agent/AgentStepTimeline.vue')
const detail = source('../src/components/agent/AgentStepDetail.vue')
const payload = source('../src/components/agent/AgentPayloadBlock.vue')
const runList = source('../src/components/agent/AgentRunList.vue')
const presentation = source('../src/utils/agentPresentation.js')

test('Dreamlight theme is scoped to the Agent page through the module root', () => {
  assert.match(workspace, /class="agent-page dream-module"/)
  assert.doesNotMatch(workspace, /:root\s*\{[^}]*--agent-/)
})
test('Agent surfaces reuse the shared Dreamlight tokens instead of a private aura palette', () => {
  for (const token of ['--app-surface', '--app-text', '--app-accent-primary', '--app-border', '--app-danger', '--app-success']) assert.match(workspace, new RegExp(token))
  assert.match(workspace, /var\(--dream-font-display\)/)
  assert.doesNotMatch(workspace, /radial-gradient|filter:blur|backdrop-filter|--agent-blur|--agent-bg/)
  assert.doesNotMatch(runList, /radial-gradient|filter:blur|backdrop-filter|agent-v2/)
  assert.doesNotMatch(workspace, /<canvas|WebGLRenderer|new THREE|particle/i)
})
test('timeline has semantic endpoint, duplicate echo and tool aura identities', () => {
  assert.match(timeline, /data-decision/)
  assert.match(timeline, /DUPLICATE_TOOL_CALL/)
  assert.match(timeline, /FINAL/)
  assert.match(timeline, /getToolPresentation\(step\.toolName\)/)
  for (const tool of ['get_character_context', 'search_character_memory', 'get_world_context']) assert.match(presentation, new RegExp(tool))
})
test('stable payload surfaces keep JSON and text sharp in monospace', () => {
  assert.match(payload, /var\(--dream-font-mono\)/)
  assert.match(payload, /white-space:pre-wrap/)
  assert.match(payload, /overflow-wrap:anywhere/)
  assert.match(payload, /overflow:auto/)
  assert.match(payload, /max-height:420px/)
})
test('Agent drawers and dialog use teleported Dreamlight module classes and mobile layout', () => {
  const drawers = workspace.match(/class="dream-module-drawer"/g) || []
  assert.equal(drawers.length, 2)
  assert.match(workspace, /class="dream-module-dialog"/)
  assert.match(workspace, /append-to-body/)
  assert.match(workspace, /@media\(max-width:760px\)[\s\S]*grid-template-columns:1fr/)
})
test('reduced motion disables status and interaction motion', () => {
  assert.match(workspace, /@media\(prefers-reduced-motion:reduce\)/)
  assert.match(timeline, /@media\(prefers-reduced-motion:reduce\)/)
  assert.match(workspace, /animation:none/)
})
test('visual presentation retains selection and alert accessibility semantics', () => {
  assert.match(timeline, /aria-selected/)
  assert.match(timeline, /aria-current/)
  assert.match(workspace, /role="alert"/)
  assert.match(workspace, /role="status"/)
})
test('Agent UI contains no Thinking or hidden reasoning labels', () => {
  assert.doesNotMatch(`${workspace}\n${timeline}\n${detail}`, />\s*Thinking\s*</i)
  assert.doesNotMatch(`${workspace}\n${timeline}\n${detail}`, /chain.of.thought|hidden reasoning|思维链|思考过程/i)
})
