<template>
  <div class="home-view">
    <section class="hero" aria-labelledby="hero-title">
      <div class="hero-art" aria-hidden="true">
        <img :src="heroDream" alt="" />
        <span class="hero-art__wash"></span>
        <span class="hero-art__beam"></span>
      </div>
      <span class="hero-orbit hero-orbit--one" aria-hidden="true"></span>
      <span class="hero-orbit hero-orbit--two" aria-hidden="true"></span>
      <DuskStar class="hero-mark hero-mark--one" :size="18" tone="rose" />
      <DuskStar class="hero-mark hero-mark--two" :size="11" tone="ice" :spark="false" />

      <div class="home-wrap hero-inner">
        <div class="hero-copy">
          <span class="dream-kicker">AIWORLD · 浮光卷 / DREAMLIGHT</span>
          <p class="hero-script dream-script" aria-hidden="true">kept, softly</p>
          <h1 id="hero-title" class="hero-title dream-display">
            <span class="hero-title__line">把故事，</span>
            <span class="hero-title__line">慢慢说下去<span class="hero-title__dot">。</span></span>
          </h1>
          <p class="hero-lede">
            和角色聊聊今天的心情，或从上次停下的地方继续。对话会保存在你的账号里，等你回来。
          </p>

          <button v-if="latest" type="button" class="continue-card" :aria-label="`继续与${continueCharacter}的对话：${continueTitle}`" @click="openChat(latest.id)">
            <span class="continue-avatar" aria-hidden="true">
              <ChatSessionAvatar :session="latest" :user="userStore.userInfo" :size="62" />
            </span>
            <span class="continue-copy">
              <span class="continue-eyebrow">继续上次 · LAST CONVERSATION</span>
              <span class="continue-title-row">
                <strong>{{ continueTitle }}</strong>
                <em>{{ continueCharacter }}</em>
              </span>
              <span class="continue-quote">{{ continueQuote }}</span>
            </span>
            <span class="continue-side">
              <time>{{ continueTime }}</time>
              <span class="continue-cta">继续对话 <b aria-hidden="true">→</b></span>
            </span>
          </button>
          <button v-else type="button" class="continue-card continue-card--empty" aria-label="开始第一段对话" @click="router.push('/chat')">
            <span class="continue-avatar is-empty" aria-hidden="true"><DuskStar :size="26" tone="rose" /></span>
            <span class="continue-copy">
              <span class="continue-eyebrow">WELCOME · 新的开始</span>
              <span class="continue-title-row"><strong>还没有对话</strong></span>
              <span class="continue-quote">选一位角色，从一句问候开始。</span>
            </span>
            <span class="continue-side"><span class="continue-cta">开始聊天 <b aria-hidden="true">→</b></span></span>
          </button>

          <nav class="hero-actions" aria-label="快捷入口">
            <RouterLink v-for="item in quickActions" :key="item.path" :to="item.path" class="hero-action">{{ item.title }} <span aria-hidden="true">↗</span></RouterLink>
          </nav>
          <div class="hero-foot">
            <span>{{ statsText }}</span>
            <span class="hero-foot__line" aria-hidden="true"></span>
            <span class="hero-script hero-foot__script" aria-hidden="true">a quieter way to talk</span>
          </div>
        </div>
      </div>
    </section>

    <div class="home-wrap home-body">
      <section class="characters" id="characters" aria-labelledby="characters-title">
        <header class="section-heading">
          <div>
            <span class="dream-kicker">CHARACTERS / {{ aiCharacters.length }}</span>
            <h2 id="characters-title" class="dream-display">你的角色，各自有故事</h2>
          </div>
          <RouterLink to="/characters" class="section-link">全部角色 <span aria-hidden="true">→</span></RouterLink>
        </header>

        <ul v-if="previewCharacters.length" class="character-grid">
          <li v-for="character in previewCharacters" :key="character.id">
            <button type="button" class="character-card" :aria-label="`查看角色 ${character.name}`" @click="openCharacter(character.id)">
              <span class="character-portrait" aria-hidden="true">
                <SimpleAvatar :name="character.name" :image-url="character.imageUrl" :avatar-color="character.avatarColor" :entity-key="character.id" type="AI" :size="64" shape="circle" />
              </span>
              <span class="character-copy">
                <span class="character-name"><strong>{{ character.name }}</strong></span>
                <span class="character-identity">{{ character.identity || 'AI Character' }}</span>
                <span class="character-note">{{ characterNote(character) }}</span>
              </span>
              <span class="character-arrow" aria-hidden="true">↗</span>
            </button>
          </li>
        </ul>
        <div v-else class="empty-panel">
          <span class="empty-symbol" aria-hidden="true"><DuskStar :size="26" tone="rose" /></span>
          <div><h3>还没有角色</h3><p>创建一个角色，让第一段对话有地方开始。</p></div>
          <RouterLink class="dream-button" to="/character/create">创建角色 <span aria-hidden="true">→</span></RouterLink>
        </div>
        <div class="character-foot">
          <span>{{ characterFoot }}</span>
          <span class="character-foot__line" aria-hidden="true"></span>
          <span class="dream-script" aria-hidden="true">more rooms, later</span>
        </div>
      </section>

      <section class="world-band" id="world" aria-labelledby="world-title">
        <div class="world-art" aria-hidden="true">
          <img :src="worldDream" alt="" loading="lazy" />
          <span class="world-art__veil"></span>
          <span class="world-orbit"></span>
        </div>
        <div class="world-copy">
          <span class="dream-kicker">WORLD / {{ worlds.length }}</span>
          <h2 id="world-title" class="dream-display">{{ currentWorld ? currentWorld.name : '创建你的第一个世界' }}</h2>
          <p>{{ currentWorld ? (currentWorld.atmosphere || currentWorld.background || '这个世界还没有补充场景说明。') : '把一个场景、几位角色放在一起，让他们在同一个世界里继续发生故事。' }}</p>
          <div v-if="currentWorld" class="world-meta">
            <span class="world-roster" aria-label="世界角色">
              <SimpleAvatar v-for="participant in worldParticipants" :key="participant.id" :name="participant.character?.name" :image-url="participant.character?.imageUrl" :avatar-color="participant.character?.avatarColor" :entity-key="`world-${currentWorld.id}-${participant.id}`" :size="26" shape="circle" />
              <span>{{ worldParticipantCount }} 位角色</span>
            </span>
            <span v-if="currentWorld.scene">{{ currentWorld.scene }}</span>
            <span v-if="worldCreatedStamp">创建于 {{ worldCreatedStamp }}</span>
          </div>
          <div class="world-actions">
            <RouterLink v-if="currentWorld" class="world-link" :to="`/worlds/${currentWorld.id}`">进入世界 <span aria-hidden="true">→</span></RouterLink>
            <RouterLink v-else class="world-link" to="/worlds/create">创建世界 <span aria-hidden="true">→</span></RouterLink>
            <RouterLink to="/worlds" class="world-secondary">全部世界</RouterLink>
          </div>
        </div>
      </section>

      <footer class="home-footer">
        <div class="home-footer__brand">
          <span class="dream-script">AIworld</span>
          <small>浮光卷 · dreamlight</small>
        </div>
        <p>角色、世界与对话均来自你的账号数据。</p>
        <button type="button" class="footer-top" @click="backToTop">回到顶部 <span aria-hidden="true">↑</span></button>
      </footer>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getCharacterList } from '../api/character'
import { getWorldList } from '../api/world'
import { getMessageList, getSessionList } from '../api/chat'
import { useUserStore } from '../stores/user'
import ChatSessionAvatar from '../components/chat/ChatSessionAvatar.vue'
import SimpleAvatar from '../components/ui/SimpleAvatar.vue'
import DuskStar from '../components/ui/DuskStar.vue'
import {
  formatSessionStamp,
  latestMessageSummary,
  sessionCharacterName,
  sessionTitle
} from '../utils/sessionPresentation'
import heroDream from '../assets/dreamlight/art/hero-dream.webp'
import worldDream from '../assets/dreamlight/art/world-dream.webp'

const router = useRouter()
const userStore = useUserStore()
const aiCharacters = ref([])
const worlds = ref([])
const sessions = ref([])
const latestMessages = ref([])

const dataOf = response => {
  const value = response?.data ?? response
  return Array.isArray(value) ? value : []
}
const currentUserCharacter = computed(() => userStore.userInfo?.currentUserCharacter || null)
const previewCharacters = computed(() => aiCharacters.value.slice(0, 4))
const latest = computed(() => sessions.value[0] || null)
const currentWorld = computed(() => worlds.value[0] || null)
const worldParticipants = computed(() => (currentWorld.value?.participants || []).slice(0, 4))
const worldParticipantCount = computed(() => (currentWorld.value?.participants || []).length)
const worldCreatedStamp = computed(() => currentWorld.value ? formatSessionStamp(currentWorld.value.createTime) : '')
const continueCharacter = computed(() => latest.value ? sessionCharacterName(latest.value) : '角色')
const continueTitle = computed(() => latest.value ? sessionTitle(latest.value) : '新的对话')
const continueSummary = computed(() => latestMessageSummary(latestMessages.value))
const continueQuote = computed(() => continueSummary.value.content || '回到这段对话，接着上次停下的地方。')
const continueTime = computed(() => formatSessionStamp(continueSummary.value.time || latest.value?.createTime))
const statsText = computed(() => {
  if (!aiCharacters.value.length && !worlds.value.length && !sessions.value.length) return '从一个角色开始'
  return `${aiCharacters.value.length} 位角色 · ${worlds.value.length} 个世界 · ${sessions.value.length} 段对话`
})
const characterFoot = computed(() => {
  if (!aiCharacters.value.length) return '角色空间还空着'
  return aiCharacters.value.length > previewCharacters.value.length
    ? `还有 ${aiCharacters.value.length - previewCharacters.value.length} 位角色`
    : '全部角色已在这里'
})
const quickActions = computed(() => {
  const identity = currentUserCharacter.value
    ? { title: '用户身份', path: `/character/${currentUserCharacter.value.id}` }
    : { title: '设置身份', path: '/character/create?type=USER' }
  return [
    { title: '创建角色', path: '/character/create' },
    { title: '角色空间', path: '/characters' },
    { title: worlds.value.length ? '我的世界' : '创建世界', path: worlds.value.length ? '/worlds' : '/worlds/create' },
    { title: '聊天', path: '/chat' },
    { title: 'Agent', path: '/agent' },
    identity
  ]
})

function characterNote(character) {
  return character.corePersonality || character.currentGoal || '角色资料尚未填写'
}

function openCharacter(id) {
  router.push(`/character/${id}`)
}

function openChat(sessionId) {
  router.push({ path: '/chat', query: { session: sessionId } })
}

function backToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(async () => {
  const results = await Promise.allSettled([
    userStore.getUserInfoAction(),
    getCharacterList('AI'),
    getWorldList(),
    getSessionList()
  ])
  if (results[1].status === 'fulfilled') {
    aiCharacters.value = dataOf(results[1].value).filter(character => character.characterType === 'AI')
  }
  if (results[2].status === 'fulfilled') worlds.value = dataOf(results[2].value)
  if (results[3].status === 'fulfilled') sessions.value = dataOf(results[3].value)
  if (!latest.value) return
  try {
    latestMessages.value = dataOf(await getMessageList(latest.value.id))
  } catch (error) {
    latestMessages.value = []
  }
})
</script>

<style lang="scss" scoped>
.home-view{position:relative;flex:1;min-width:0;overflow-x:clip;color:var(--dream-ink);font-family:var(--dream-font-body)}
.home-wrap{width:min(1180px,calc(100% - 48px));margin:0 auto}
.hero{position:relative;min-height:min(560px,calc(100dvh - var(--dream-nav-h) - 84px));display:flex;align-items:center;overflow:hidden;isolation:isolate;background:radial-gradient(ellipse 32% 46% at 3% 42%,rgba(207,150,166,.16),transparent 72%),radial-gradient(ellipse 38% 52% at 84% 10%,rgba(143,185,208,.12),transparent 70%)}
.hero-art{position:absolute;z-index:0;top:0;right:0;bottom:0;left:37%;pointer-events:none}
.hero-art img{width:100%;height:100%;object-fit:cover;object-position:52% 50%;transform:scale(1.04);-webkit-mask-image:linear-gradient(90deg,transparent 0%,rgba(0,0,0,.42) 17%,#000 42%),linear-gradient(0deg,transparent 0%,rgba(0,0,0,.62) 13%,#000 30%),linear-gradient(180deg,transparent 0%,#000 12%);mask-image:linear-gradient(90deg,transparent 0%,rgba(0,0,0,.42) 17%,#000 42%),linear-gradient(0deg,transparent 0%,rgba(0,0,0,.62) 13%,#000 30%),linear-gradient(180deg,transparent 0%,#000 12%);-webkit-mask-composite:source-in;mask-composite:intersect}
.hero-art__wash{position:absolute;inset:0;background:radial-gradient(ellipse 30% 38% at 48% 44%,rgba(255,243,235,.32),transparent 68%),linear-gradient(92deg,rgba(244,239,237,.34),transparent 32%),linear-gradient(0deg,rgba(241,236,238,.48),transparent 24%);pointer-events:none}
.hero-art__beam{position:absolute;top:4%;right:8%;width:34%;height:76%;background:linear-gradient(111deg,transparent 8%,rgba(255,246,236,.28) 48%,transparent 86%);filter:blur(18px);transform:rotate(-7deg);opacity:.82}
.hero-orbit{position:absolute;z-index:1;border:1px solid rgba(91,135,160,.2);border-radius:50%;pointer-events:none}
.hero-orbit--one{top:11%;right:-9%;width:56%;height:54%;transform:rotate(-13deg)}
.hero-orbit--two{right:17%;bottom:7%;width:24%;height:13%;border-color:rgba(187,119,140,.22);transform:rotate(7deg)}
.hero-mark{position:absolute;z-index:2;opacity:.72;pointer-events:none}
.hero-mark--one{top:16%;right:7%}.hero-mark--two{right:39%;bottom:14%}
.hero-inner{position:relative;z-index:2;padding-top:30px;padding-bottom:28px}
.hero-copy{min-width:0;max-width:548px}
.hero-script{margin:12px 0 -3px 2px;color:var(--dream-rose);font-size:clamp(28px,2.7vw,38px);line-height:1;opacity:.9}
.hero-title{margin-top:8px;color:var(--dream-ink);font-size:clamp(40px,4.4vw,60px);line-height:1.16;letter-spacing:.015em}
.hero-title__line{display:block}.hero-title__line:last-child{color:#30344f}.hero-title__dot{color:var(--dream-rose)}
.hero-lede{max-width:438px;margin-top:14px;color:var(--dream-ink-2);font-size:14.5px;line-height:1.88}
.continue-card{position:relative;width:min(100%,486px);min-height:96px;display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:center;gap:14px;margin-top:22px;padding:12px 13px 12px 12px;overflow:hidden;text-align:left;color:var(--dream-ink);border:1px solid rgba(58,62,91,.16);border-radius:18px;background:linear-gradient(118deg,rgba(255,252,247,.88),rgba(252,242,236,.67));box-shadow:var(--dream-shadow-inset),0 16px 36px rgba(81,73,91,.12);backdrop-filter:blur(14px);transition:transform var(--dream-motion) var(--dream-ease),border-color var(--dream-motion) var(--dream-ease),box-shadow var(--dream-motion) var(--dream-ease)}
.continue-card:hover{transform:translateY(-2px);border-color:rgba(184,112,133,.32);box-shadow:var(--dream-shadow-inset),0 21px 44px rgba(81,73,91,.16),0 0 0 5px rgba(218,168,181,.1)}
.continue-card:focus-visible{outline:2px solid var(--dream-focus);outline-offset:3px;box-shadow:var(--dream-focus-ring)}
.continue-avatar{position:relative;width:62px;height:62px;flex:none;display:grid;place-items:center;overflow:hidden;border:1px solid rgba(94,81,83,.22);border-radius:50%;background:#e8dfe5;box-shadow:0 0 0 4px rgba(255,255,255,.5)}
.continue-avatar.is-empty{color:var(--dream-rose);background:radial-gradient(circle at 35% 30%,rgba(255,255,255,.7),transparent 62%),rgba(244,219,227,.62)}
.continue-copy{min-width:0;display:flex;flex-direction:column;gap:2px}
.continue-eyebrow{overflow:hidden;color:var(--dream-rose-deep);font-family:var(--dream-font-annotation);font-size:9px;font-weight:600;letter-spacing:.16em;text-overflow:ellipsis;white-space:nowrap}
.continue-title-row{display:flex;align-items:baseline;gap:8px;min-width:0}
.continue-title-row strong{overflow:hidden;font-family:var(--dream-font-display);font-size:19px;font-weight:600;line-height:1.45;letter-spacing:.01em;text-overflow:ellipsis;white-space:nowrap}
.continue-title-row em{flex:none;color:var(--dream-ink-3);font-family:var(--dream-font-body);font-size:11px;font-style:normal}
.continue-quote{overflow:hidden;color:var(--dream-ink-2);font-size:12px;line-height:1.6;text-overflow:ellipsis;white-space:nowrap}
.continue-side{min-width:92px;display:flex;flex-direction:column;align-items:flex-end;justify-content:space-between;align-self:stretch;gap:8px;padding:3px 2px 2px 0}
.continue-side time{color:var(--dream-ink-3);font-family:var(--dream-font-annotation);font-size:9.5px;letter-spacing:.08em}
.continue-cta{display:inline-flex;align-items:center;gap:6px;min-height:30px;padding:0 10px;border-radius:var(--dream-radius-pill);color:var(--dream-ink-inverse);font-size:10px;font-weight:500;letter-spacing:.03em;white-space:nowrap;background:#303453}
.continue-cta b{font-family:var(--dream-font-annotation);font-size:12px;font-weight:400;line-height:1}
.hero-actions{display:flex;flex-wrap:wrap;gap:6px;margin-top:14px;max-width:486px}
.hero-action{min-height:36px;display:inline-flex;align-items:center;gap:5px;padding:0 11px;border:1px solid var(--dream-line-soft);border-radius:var(--dream-radius-pill);color:var(--dream-ink-2);font-size:11.5px;background:rgba(255,252,247,.46);transition:color var(--dream-motion) var(--dream-ease),border-color var(--dream-motion) var(--dream-ease),background var(--dream-motion) var(--dream-ease)}
.hero-action:hover{color:var(--dream-ink);border-color:rgba(184,112,133,.32);background:rgba(255,253,249,.78)}
.hero-action span{color:var(--dream-rose);font-family:var(--dream-font-annotation);font-size:12px}
.hero-foot{display:flex;align-items:center;gap:11px;margin-top:16px;color:var(--dream-ink-2);font-family:var(--dream-font-annotation);font-size:10.5px;letter-spacing:.11em;text-transform:uppercase}
.hero-foot__line{width:30px;height:1px;background:linear-gradient(90deg,rgba(58,62,91,.26),transparent)}
.hero-foot__script{color:var(--dream-rose);font-size:17px;letter-spacing:0;text-transform:none}
.home-body{position:relative;z-index:3;padding-bottom:28px}
.section-heading{display:flex;align-items:flex-end;justify-content:space-between;gap:18px;padding:26px 0 14px;border-top:1px solid var(--dream-line-soft)}
.section-heading h2{margin-top:5px;color:var(--dream-ink);font-size:clamp(26px,2.6vw,33px);line-height:1.24}
.section-heading > p{max-width:270px;padding-bottom:3px;color:var(--dream-ink-3);font-size:11.5px;line-height:1.7;text-align:right}
.section-link{display:inline-flex;align-items:center;gap:5px;min-height:44px;color:var(--dream-ink-3);font-size:11.5px;letter-spacing:.03em}
.section-link:hover{color:var(--dream-rose)}
.character-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.character-card{--character-accent:var(--dream-rose);--character-wash:rgba(245,222,229,.4);width:100%;min-width:0;min-height:116px;display:grid;grid-template-columns:auto minmax(0,1fr) auto;align-items:center;gap:14px;padding:14px;overflow:hidden;text-align:left;color:var(--dream-ink);border:1px solid var(--dream-line-soft);border-radius:18px;background:radial-gradient(ellipse 44% 78% at 4% 50%,var(--character-wash),transparent 72%),linear-gradient(118deg,rgba(255,252,247,.8),rgba(255,250,244,.46));box-shadow:var(--dream-shadow-inset),0 10px 26px rgba(78,71,90,.07);transition:transform var(--dream-motion) var(--dream-ease),border-color var(--dream-motion) var(--dream-ease),box-shadow var(--dream-motion) var(--dream-ease)}
.character-card:hover{transform:translateY(-2px);border-color:rgba(184,112,133,.4);box-shadow:var(--dream-shadow-inset),0 16px 34px rgba(78,71,90,.12)}
.character-card:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px}
.character-portrait{position:relative;width:64px;height:64px;flex:none;display:grid;place-items:center}
.character-portrait :deep(.simple-avatar){box-shadow:0 0 0 4px rgba(255,255,255,.46),0 8px 20px rgba(74,67,88,.13)}
.character-copy{min-width:0;display:flex;flex-direction:column;gap:1px}
.character-name{display:flex;align-items:baseline;gap:8px;min-width:0}
.character-name strong{color:var(--dream-ink);font-family:var(--dream-font-display);font-size:20px;font-weight:600;line-height:1.45;letter-spacing:.02em;overflow-wrap:anywhere}
.character-identity{overflow:hidden;color:var(--dream-ink-2);font-size:11.5px;line-height:1.6;text-overflow:ellipsis;white-space:nowrap}
.character-note{display:-webkit-box;overflow:hidden;margin-top:3px;color:var(--dream-ink-3);font-size:11px;line-height:1.58;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow-wrap:anywhere}
.character-arrow{align-self:flex-start;display:grid;place-items:center;width:28px;height:28px;margin-top:2px;border:1px solid var(--dream-line-soft);border-radius:50%;color:var(--dream-ink-3);font-family:var(--dream-font-annotation);font-size:11px;transition:color var(--dream-motion) var(--dream-ease),border-color var(--dream-motion) var(--dream-ease),transform var(--dream-motion) var(--dream-ease)}
.character-card:hover .character-arrow{color:var(--dream-rose);border-color:rgba(184,112,133,.42);transform:translate(2px,-2px)}
.empty-panel{min-height:116px;display:flex;align-items:center;gap:16px;padding:18px 20px;border:1px solid var(--dream-line-soft);border-radius:18px;background:rgba(255,252,247,.62);box-shadow:var(--dream-shadow-inset)}
.empty-symbol{width:54px;height:54px;flex:none;display:grid;place-items:center;border:1px solid rgba(188,126,143,.24);border-radius:50%;background:rgba(244,219,227,.4);color:var(--dream-rose)}
.empty-panel h3{font-family:var(--dream-font-display);font-size:19px}.empty-panel p{margin-top:3px;color:var(--dream-ink-3);font-size:12px;line-height:1.6}
.dream-button{min-height:44px;margin-left:auto;flex:none;display:inline-flex;align-items:center;gap:7px;padding:0 16px;border-radius:var(--dream-radius-pill);color:var(--dream-ink-inverse);font-size:12px;background:#303453;white-space:nowrap}
.dream-button:hover{color:var(--dream-ink-inverse);background:#41466b}
.character-foot{display:flex;align-items:center;gap:10px;margin-top:12px;color:var(--dream-ink-3);font-family:var(--dream-font-annotation);font-size:9px;letter-spacing:.12em;text-transform:uppercase}
.character-foot__line{width:26px;height:1px;background:linear-gradient(90deg,var(--dream-line),transparent)}
.character-foot .dream-script{color:var(--dream-rose);font-size:16px;letter-spacing:0;text-transform:none}
.world-band{position:relative;min-height:214px;display:grid;grid-template-columns:minmax(0,.92fr) minmax(0,1.08fr);margin-top:26px;overflow:hidden;border:1px solid var(--dream-line-soft);border-radius:22px;background:linear-gradient(116deg,rgba(255,251,244,.82),rgba(244,238,236,.58));box-shadow:var(--dream-shadow-inset),0 16px 38px rgba(79,72,91,.08);scroll-margin-top:calc(var(--dream-nav-h) + 18px)}
.world-art{position:absolute;z-index:0;top:0;right:0;bottom:0;left:48%;overflow:hidden;pointer-events:none}
.world-art img{width:100%;height:100%;object-fit:cover;object-position:62% 50%;-webkit-mask-image:linear-gradient(90deg,transparent 0,rgba(0,0,0,.48) 18%,#000 46%);mask-image:linear-gradient(90deg,transparent 0,rgba(0,0,0,.48) 18%,#000 46%)}
.world-art__veil{position:absolute;inset:0;background:radial-gradient(ellipse 52% 60% at 62% 40%,rgba(255,246,238,.22),transparent 70%),linear-gradient(0deg,rgba(238,231,235,.34),transparent 34%);pointer-events:none}
.world-orbit{position:absolute;top:16%;right:6%;width:260px;height:92px;border:1px solid rgba(96,137,160,.26);border-radius:50%;transform:rotate(-9deg)}
.world-copy{position:relative;z-index:2;min-width:0;max-width:500px;display:flex;flex-direction:column;align-items:flex-start;gap:7px;padding:24px 26px 22px}
.world-copy h2{margin-top:2px;color:var(--dream-ink);font-size:clamp(25px,2.4vw,31px);line-height:1.24;overflow-wrap:anywhere}
.world-copy p{max-width:440px;color:var(--dream-ink-2);font-size:12.5px;line-height:1.78;overflow-wrap:anywhere}
.world-meta{display:flex;flex-wrap:wrap;align-items:center;gap:5px 11px;color:var(--dream-ink-2);font-family:var(--dream-font-annotation);font-size:10px;letter-spacing:.06em}
.world-meta > span:not(:first-child)::before{content:"·";margin-right:11px;color:var(--dream-ink-3)}
.world-roster{display:inline-flex;align-items:center;gap:0}
.world-roster :deep(.simple-avatar){margin-left:-7px;border-width:1px;box-shadow:0 3px 10px rgba(70,64,84,.16)}
.world-roster :deep(.simple-avatar:first-child){margin-left:0}
.world-roster span{margin-left:7px}
.world-actions{display:flex;align-items:center;gap:15px;margin-top:auto;padding-top:5px}
.world-link{min-height:38px;display:inline-flex;align-items:center;gap:8px;padding:0 1px;border-bottom:1px solid rgba(58,62,91,.24);color:var(--dream-ink);font-size:11.5px;font-weight:500;letter-spacing:.03em;transition:border-color var(--dream-motion) var(--dream-ease),color var(--dream-motion) var(--dream-ease)}
.world-link span{font-family:var(--dream-font-annotation);font-size:13px;transition:transform var(--dream-motion) var(--dream-ease)}
.world-link:hover{color:var(--dream-rose);border-color:rgba(184,112,133,.46)}
.world-link:hover span{transform:translateX(3px)}
.world-secondary{min-height:38px;display:inline-flex;align-items:center;color:var(--dream-ink-3);font-size:11px}
.world-secondary:hover{color:var(--dream-rose)}
.home-footer{display:flex;align-items:center;justify-content:space-between;gap:24px;margin-top:38px;padding:22px 0 16px;border-top:1px solid var(--dream-line-soft)}
.home-footer__brand{display:flex;align-items:baseline;gap:11px;min-width:0}
.home-footer__brand span{color:var(--dream-ink-2);font-size:24px;line-height:1}
.home-footer__brand small{color:var(--dream-ink-3);font-family:var(--dream-font-annotation);font-size:9px;letter-spacing:.13em;text-transform:uppercase}
.home-footer p{max-width:440px;color:var(--dream-ink-3);font-size:10px;line-height:1.7;letter-spacing:.04em;text-align:right}
.footer-top{min-height:44px;padding:0 4px;border-radius:var(--dream-radius-sm);color:var(--dream-ink-3);font-size:11px;white-space:nowrap}
.footer-top:hover{color:var(--dream-ink)}
.footer-top span{margin-left:5px;color:var(--dream-rose)}
@media(max-width:1024px){.home-wrap{width:calc(100% - 40px)}.hero-art{left:40%}.hero-copy{max-width:500px}.character-grid{gap:10px}}
@media(max-width:860px){.hero{min-height:0;display:block;overflow:visible}.hero-art{position:relative;left:auto;width:100%;height:290px;overflow:hidden}.hero-art img{transform:scale(1.02);object-position:55% 52%;-webkit-mask-image:linear-gradient(0deg,transparent 0%,#000 24%),linear-gradient(90deg,transparent 0%,#000 9%),linear-gradient(270deg,transparent 0%,#000 9%);mask-image:linear-gradient(0deg,transparent 0%,#000 24%),linear-gradient(90deg,transparent 0%,#000 9%),linear-gradient(270deg,transparent 0%,#000 9%);-webkit-mask-composite:source-in;mask-composite:intersect}.hero-inner{padding-top:24px}.hero-copy{max-width:620px}.hero-orbit--one{top:4%;right:-14%;width:68%;height:200px;opacity:.7}.hero-orbit--two,.hero-mark--one{display:none}.section-heading{padding-top:24px}.character-grid{grid-template-columns:1fr}.character-card{min-height:108px}.world-band{grid-template-columns:1fr;min-height:0}.world-art{position:relative;left:auto;order:2;height:184px;margin:0 18px 18px;border-radius:14px;overflow:hidden}.world-art img{-webkit-mask-image:none;mask-image:none}.world-art__veil{background:linear-gradient(0deg,rgba(238,231,235,.28),transparent 42%)}.world-copy{order:1;max-width:100%;padding:22px 22px 16px}.world-stamp{display:none}.home-footer{flex-wrap:wrap}.home-footer p{order:3;max-width:none;text-align:left}}
@media(max-width:640px){.home-wrap{width:calc(100% - 30px)}.hero-art{height:232px}.hero-script{margin-top:10px;font-size:29px}.hero-title{font-size:clamp(33px,9.4vw,43px)}.hero-lede{margin-top:11px;font-size:13.5px;line-height:1.86}.continue-card{grid-template-columns:54px minmax(0,1fr) 34px;gap:11px;min-height:88px;margin-top:18px;padding:11px;border-radius:16px}.continue-avatar{width:54px;height:54px}.continue-title-row{gap:6px}.continue-title-row strong{font-size:17px}.continue-title-row em{display:none}.continue-quote{font-size:10.5px}.continue-side{min-width:0;align-items:flex-end;justify-content:center;padding:0}.continue-side time{display:none}.continue-cta{width:32px;min-height:32px;justify-content:center;padding:0;font-size:0}.continue-cta b{font-size:13px}.hero-actions{gap:5px;margin-top:12px}.hero-action{min-height:34px;padding:0 10px;font-size:11px}.hero-foot{margin-top:14px;font-size:10px}.hero-foot__script{display:none}.section-heading{align-items:flex-start;flex-direction:column;gap:3px;padding-top:22px}.section-link{display:none}.character-card{grid-template-columns:56px minmax(0,1fr) 26px;gap:11px;min-height:100px;padding:12px;border-radius:16px}.character-portrait{width:56px;height:56px}.character-portrait :deep(.simple-avatar){width:56px!important;height:56px!important}.character-name strong{font-size:18px}.character-note{-webkit-line-clamp:2}.character-foot .dream-script{display:none}.empty-panel{flex-wrap:wrap;padding:16px}.dream-button{margin-left:0}.world-band{margin-top:22px;border-radius:18px}.world-copy{padding:18px 16px 14px}.world-art{height:154px;margin:0 12px 12px}.world-actions{gap:12px}.home-footer{flex-direction:column;align-items:flex-start;gap:12px;margin-top:28px}.home-footer p{order:2;font-size:9px}}
@media(max-width:390px){.home-wrap{width:calc(100% - 24px)}.hero-title{font-size:32px}.hero-script{font-size:26px}.continue-card{width:100%}.hero-action{padding:0 9px}.home-footer p{font-size:8.5px}}
@media(prefers-reduced-motion:reduce){.continue-card,.character-card,.hero-action,.world-link{transition:none}.continue-card:hover,.character-card:hover{transform:none}}
@media(forced-colors:active){.continue-card,.character-card,.character-arrow,.world-band,.empty-panel{border:1px solid CanvasText}.hero-art,.hero-orbit,.hero-mark,.world-art{display:none}}
</style>
