import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync, existsSync, statSync } from 'node:fs'

const source = path => readFileSync(new URL(path, import.meta.url), 'utf8')
const app = source('../src/App.vue')
const router = source('../src/router/index.js')
const main = source('../src/main.js')
const home = source('../src/views/Home.vue')
const chat = source('../src/views/Chat.vue')
const list = source('../src/components/chat/ChatSessionList.vue')
const panel = source('../src/components/chat/ChatCharacterPanel.vue')
const shell = source('../src/components/layout/AppShell.vue')
const nav = source('../src/components/layout/AppTopNav.vue')
const dreamStyles = source('../src/styles/dreamlight.scss')
const store = source('../src/stores/chat.js')
const presentation = source('../src/utils/chatSessionPresentation.js')
const characterList = source('../src/views/CharacterList.vue')
const worldList = source('../src/views/WorldList.vue')
const agentWorkspace = source('../src/views/AgentWorkspace.vue')

test('Home and Chat share the scoped Dreamlight shell without restyling other modules', () => {
  assert.match(app, /<AppShell v-if="route\.meta\.appShell" :dreamlight="Boolean\(route\.meta\.dreamlight\)">/)
  assert.match(router, /component: \(\) => import\('\.\.\/views\/Home\.vue'\)[\s\S]*?dreamlight: true/)
  assert.match(chat, /<AppShell class="chat-page" :dreamlight="true">/)
  assert.match(router, /name: 'Chat'[\s\S]*?navSection: 'chat'/)
  assert.match(shell, /\.app-shell--dreamlight/)
  assert.match(shell, /\.app-shell--dreamlight::after\{opacity:\.055/)
  assert.doesNotMatch(shell, /[^.]app-shell::before\{[^}]*var\(--dream-/)
  assert.match(main, /import '\.\/styles\/dreamlight\.scss'/)
})

test('Character, World and Agent pages share the Dreamlight shell and module surfaces', () => {
  for (const path of ['/personality/edit/:avatarId', '/character/create', '/characters', '/character/:id', '/worlds', '/worlds/create', '/worlds/:worldId', '/worlds/:worldId/interaction', '/agent']) {
    const escaped = path.replaceAll('/', '\\/')
    assert.match(router, new RegExp(`path: '${escaped}'[\\s\\S]{0,220}?dreamlight: true`))
  }
  assert.equal((router.match(/dreamlight: true/g) || []).length, 10)
  for (const view of [characterList, worldList, agentWorkspace]) assert.match(view, /dream-module/)
  for (const view of [characterList, worldList, agentWorkspace]) assert.match(view, /<DreamEmptyState/)
  assert.match(dreamStyles, /@mixin dream-module-tokens[^]*?--app-accent-primary/)
  assert.match(dreamStyles, /\.dream-module[^]*?@include dream-module-tokens/)
  assert.match(dreamStyles, /\.dream-module-dialog/)
  assert.match(dreamStyles, /\.dream-module-drawer/)
})

test('Chat preserves the existing state machine, streaming, retry, recovery and deletion operations', () => {
  for (const api of ['CHAT_MESSAGE_STATUS', 'isMessageRetryable', 'messageStatusMeta', 'stopGeneration', 'retryMessage', 'fetchMessages', 'deleteSession', 'createSession']) assert.match(chat, new RegExp(api))
  assert.match(chat, /const deadline = Date.now\(\) \+ 150000/)
  assert.match(chat, /实时连接已断开，正在同步回复状态/)
  assert.match(chat, /回复状态尚未确认/)
  assert.match(chat, /重新发送/)
  assert.match(chat, /ElMessageBox\.confirm/)
  assert.match(chat, /确定要删除与 \$\{sessionCharacterName\(session\)\} 的对话吗？/)
  assert.match(store, /function createChatSendGuard|createChatSendGuard\(\)/)
  assert.match(store, /requestId/)
  assert.doesNotMatch(chat, /EventSource|new WebSocket|v-html/)
})

test('Chat restores real sessions from the route and keeps query and store in sync', () => {
  assert.match(chat, /route\.query\.session/)
  assert.match(chat, /restoreSession/)
  assert.match(chat, /syncSessionQuery/)
  assert.match(chat, /router\.replace\(\{ path: '\/chat', query \}\)/)
  assert.match(chat, /watch\(\(\) => route\.query\.session/)
  assert.match(chat, /chatStore\.sessions\.find\(session => String\(session\.id\) === String\(queryId\)\)/)
})

test('Chat only follows new messages when the reader is near the bottom', () => {
  assert.match(chat, /followLatest/)
  assert.match(chat, /captureScrollPosition/)
  assert.match(chat, /element\.scrollHeight - element\.scrollTop - element\.clientHeight < 96/)
  assert.match(chat, /if \(!element \|\| \(!force && !followLatest\.value\)\) return/)
  assert.match(chat, /@scroll\.passive="captureScrollPosition"/)
})

test('Chat shows the collapsed profile with frozen-session copy instead of a live online badge', () => {
  assert.match(chat, /const showCharacter = ref\(false\)/)
  assert.match(chat, /<el-drawer v-model="showCharacter"/)
  assert.match(panel, /资料来自本段对话创建时的角色快照/)
  assert.doesNotMatch(panel, /陪伴在线|status-online/)
  assert.match(panel, /<ChatSessionAvatar/)
  assert.match(presentation, /imageUrl: character \? clean\(session\.imageUrl\) : ''/)
  assert.doesNotMatch(chat, /getCharacterById|updateCharacterImage|fetchCharacterList/)
})

test('Chat twins real session timestamps and message snippets with the compact list', () => {
  assert.match(chat, /getMessageList/)
  assert.match(chat, /latestMessageSummary/)
  assert.match(chat, /formatSessionStamp/)
  assert.match(chat, /sessionPreviews/)
  assert.match(chat, /previews/)
  assert.match(list, /previews: \{ type: Object, default: \(\) => \(\{\}\) \}/)
  assert.match(list, /previewOf\(session\)\.stamp/)
  assert.match(list, /previewOf\(session\)\.snippet/)
  assert.match(list, /titleOf\(session\)/)
  assert.doesNotMatch(list, /先删掉|时间旅行|雨夜|想念|在线/)
})

test('Chat keeps multiline content and distinguishes waiting from failure, stop and interruption', () => {
  assert.match(chat, /white-space:pre-wrap/)
  assert.match(chat, /{{ msg\.content }}<span v-if="msg\.streaming"/)
  assert.match(chat, /typing-dots/)
  assert.match(chat, /本次回复失败，可以重新发送。/)
  assert.match(chat, /本次回复已停止。/)
  assert.match(chat, /回复因服务中断未完成。/)
  assert.match(chat, /正在生成回复/)
  assert.doesNotMatch(chat, /陪伴在线/)
})

test('Chat presents clear stop, network failure and localized delete confirmation states', () => {
  assert.match(chat, /const stopRequested = ref\(false\)/)
  assert.match(chat, /const recoveryExpired = ref\(false\)/)
  assert.match(chat, /已停止生成，正在同步…/)
  assert.match(chat, /已停止本次生成，正在同步已保存的回复…/)
  assert.match(chat, /已停止，正在同步状态/)
  assert.match(chat, /const errorText = computed/)
  assert.match(chat, /网络连接失败，请检查连接后重新发送。/)
  const localizedConfirms = chat.match(/confirmButtonText: '删除', cancelButtonText: '取消'/g) || []
  assert.equal(localizedConfirms.length, 2)
})

test('Mobile navigation keeps all five destinations and the user control at 44px touch size', () => {
  assert.match(nav, /\.app-top-nav__link\{flex:1 1 0;min-width:0;min-height:44px/)
  assert.match(nav, /\.app-top-nav__user\{width:44px;height:44px\}/)
})

test('Chat supplies a compact finite-growing composer and reading column', () => {
  assert.match(chat, /:autosize="\{ minRows: 1, maxRows: 5 \}"/)
  assert.match(chat, /--chat-reading-width:720px/)
  assert.match(chat, /width:min\(100%,var\(--chat-reading-width\)\)/)
  assert.match(chat, /min-height:44px!important;max-height:128px/)
  assert.match(chat, /Enter 发送 · Shift\+Enter 换行/)
})

test('migration packages only the used, licensed local art and fonts', () => {
  for (const file of [
    '../src/assets/dreamlight/art/hero-dream.webp',
    '../src/assets/dreamlight/art/world-dream.webp',
    '../src/assets/dreamlight/art/grain-tile.png',
    '../src/assets/dreamlight/fonts/noto-sans-sc-400-zh.woff2',
    '../src/assets/dreamlight/fonts/noto-serif-sc-600-zh.woff2',
    '../src/assets/dreamlight/fonts/bodoni-moda-400.woff2',
    '../src/assets/dreamlight/fonts/bodoni-moda-600.woff2',
    '../src/assets/dreamlight/fonts/pinyon-script-400.woff2',
    '../src/assets/dreamlight/fonts/licenses/noto-sans-sc-OFL.txt',
    '../src/assets/dreamlight/fonts/licenses/noto-serif-sc-OFL.txt',
    '../src/assets/dreamlight/fonts/licenses/bodoni-moda-OFL.txt',
    '../src/assets/dreamlight/fonts/licenses/pinyon-script-OFL.txt'
  ]) assert.ok(existsSync(new URL(file, import.meta.url)), `${file} should exist`)
  assert.ok(statSync(new URL('../src/assets/dreamlight/art/hero-dream.webp', import.meta.url)).size < 400000)
  assert.ok(statSync(new URL('../src/assets/dreamlight/fonts/noto-sans-sc-400-zh.woff2', import.meta.url)).size < 1300000)
  for (const token of ['--dream-page', '--dream-ink', '--dream-rose-deep', '--dream-font-display', '--dream-focus-ring']) assert.match(dreamStyles, new RegExp(token))
  assert.doesNotMatch(dreamStyles, /https?:/)
})

test('migration does not import preview controls, historical trials or fictional samples', () => {
  const visible = `${home}\n${chat}\n${list}\n${panel}\n${nav}`
  assert.doesNotMatch(visible, /DESIGN PREVIEW|ARCHIVE|PreviewTopNav|HeroPreviewDock|preview-dock/)
  assert.doesNotMatch(visible, /hero-fusion|hero-collage|fusion screenshot|fictional-avatar|mock-character/i)
  assert.doesNotMatch(visible, /有人记得你说过的话|04 个房间|01 条微光街|陪伴在线/)
})
