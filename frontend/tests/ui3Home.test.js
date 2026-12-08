import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const home = readFileSync(new URL('../src/views/Home.vue', import.meta.url), 'utf8')

test('Home uses the bound USER Character and lists real AI Characters with a safe fallback', () => {
  assert.doesNotMatch(home, /avatarStore|fetchAvatarList/)
  assert.match(home, /currentUserCharacter/)
  assert.match(home, /getCharacterList\('AI'\)/)
  assert.match(home, /<SimpleAvatar/)
  assert.match(home, /:image-url="character\.imageUrl"/)
  assert.match(home, /:avatar-color="character\.avatarColor"/)
  assert.match(home, /characterType === 'AI'/)
  assert.match(home, /\/character\/create\?type=USER/)
})

test('Home stops loading the Three VRM presentation without deleting its dependencies', () => {
  assert.doesNotMatch(home, /AIAvatarShow|AvatarRenderer|SpaceBackground|modelUrl|\.vrm|three/i)
})

test('Home keeps the real core shortcuts while shared navigation owns logout', () => {
  for (const text of ['创建角色', '/character/create', '/characters', '/worlds', '/chat', '/agent']) assert.match(home, new RegExp(text))
  assert.doesNotMatch(home, /退出登录|userStore\.logout\(\)|home-nav/)
  assert.match(home, /var\(--dream-/)
})
