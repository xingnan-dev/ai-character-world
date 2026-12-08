import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const source = path => readFileSync(new URL(path, import.meta.url), 'utf8')
const home = source('../src/views/Home.vue')
const router = source('../src/router/index.js')
const nav = source('../src/components/layout/AppTopNav.vue')
const shell = source('../src/components/layout/AppShell.vue')

test('Home route uses the shared Dreamlight shell and preserves authentication metadata', () => {
  assert.match(router, /path: '\/home'[\s\S]*?requiresAuth: true[\s\S]*?appShell: true[\s\S]*?dreamlight: true[\s\S]*?navSection: 'home'/)
  assert.match(shell, /<AppTopNav/)
  assert.match(shell, /app-shell--dreamlight/)
  assert.doesNotMatch(home, /AppTopNav|退出登录|userStore\.logout/)
})

test('shared navigation remains the single five-route accessible navigation', () => {
  for (const path of ['/home','/characters','/worlds','/chat','/agent']) assert.match(nav, new RegExp(`to:'${path}'`))
  assert.match(nav, /aria-current/)
  assert.match(nav, /pathSection\.value/)
})

test('Home reads only real sessions, Characters and Worlds from the existing APIs', () => {
  assert.match(home, /getSessionList/)
  assert.match(home, /getMessageList/)
  assert.match(home, /getCharacterList\('AI'\)/)
  assert.match(home, /getWorldList/)
  assert.match(home, /userStore\.getUserInfoAction\(\)/)
  assert.match(home, /latestMessageSummary/)
  assert.match(home, /sessionTitle/)
  assert.match(home, /sessionCharacterName/)
  assert.match(home, /formatSessionStamp/)
  assert.match(home, /currentUserCharacter/)
  assert.match(home, /characterType === 'AI'/)
  assert.match(home, /<SimpleAvatar/)
})

test('Home gives new accounts real empty-state entries for Characters, Worlds and chats', () => {
  assert.match(home, /还没有角色/)
  assert.match(home, /创建你的第一个世界/)
  assert.match(home, /还没有对话/)
  assert.match(home, /开始聊天/)
  assert.match(home, /选一位角色，从一句问候开始/)
  assert.match(home, /所有内容来自|均来自你的账号数据/)
})

test('Home avoids absolute-memory claims and fictional status, weather or fixed counts', () => {
  assert.match(home, /对话会保存在你的账号里/)
  assert.doesNotMatch(home, /有人记得你说过的话/)
  assert.doesNotMatch(home, /陪伴在线|在线|天气|04 个房间|01 条微光街|正在听你说/)
  assert.doesNotMatch(home, /DESIGN PREVIEW|ARCHIVE|PreviewTopNav|HeroPreviewDock|preview control/i)
})

test('Home preserves the operable entries including Agent, identity and Worlds', () => {
  for (const title of ['创建角色', '角色空间', '聊天', 'Agent', '用户身份']) assert.match(home, new RegExp(`title: '${title}'`))
  assert.match(home, /位角色/)
  assert.match(home, /个世界/)
  assert.match(home, /段对话/)
  assert.match(home, /title: worlds\.value\.length \? '我的世界' : '创建世界'/)
  assert.match(home, /path: worlds\.value\.length \? '\/worlds' : '\/worlds\/create'/)
  assert.match(home, /\/character\/create\?type=USER/)
  assert.match(home, /v-for="item in quickActions"/)
  assert.match(home, /aria-label="快捷入口"/)
})

test('Home tightens the first screen while keeping responsive layout and Character entry', () => {
  assert.match(home, /min-height:min\(560px,calc\(100dvh - var\(--dream-nav-h\) - 84px\)\)/)
  assert.match(home, /class="character-grid"/)
  assert.match(home, /grid-template-columns:repeat\(2,minmax\(0,1fr\)\)/)
  for (const width of ['1024', '860', '640', '390']) assert.match(home, new RegExp(`max-width:${width}px`))
  assert.match(home, /min-width:0/)
  assert.match(home, /overflow-wrap:anywhere/)
})

test('Home consumes packaged Dreamlight art and scoped tokens without preview assets', () => {
  assert.match(home, /from '\.\.\/assets\/dreamlight\/art\/hero-dream\.webp'/)
  assert.match(home, /from '\.\.\/assets\/dreamlight\/art\/world-dream\.webp'/)
  for (const token of ['--dream-ink', '--dream-line-soft', '--dream-font-display', '--dream-motion']) assert.match(home, new RegExp(token))
  assert.doesNotMatch(home, /hero-fusion|hero-collage|collage|mockAvatar|fictional/i)
  assert.doesNotMatch(home, /https?:\/\/|@font-face|AvatarRenderer|\.vrm|new THREE|WebGL|<canvas/i)
})

test('Home accessibility and motion fallbacks remain explicit', () => {
  assert.equal((home.match(/<h1/g) || []).length, 1)
  assert.match(home, /aria-labelledby="hero-title"/)
  assert.match(home, /aria-hidden="true"/)
  assert.match(home, /:focus-visible/)
  assert.match(home, /@media\(prefers-reduced-motion:reduce\)/)
  assert.match(home, /@media\(forced-colors:active\)/)
  assert.match(home, /min-height:44px/)
})
