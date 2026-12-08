<template>
  <AppShell class="chat-page" :dreamlight="true">
    <div class="chat-layout">
      <aside class="session-rail" aria-label="对话会话">
        <ChatSessionList :sessions="chatStore.sessions" :current-session-id="chatStore.currentSessionId" :loading="chatStore.loading" :error="chatStore.error || ''" :user="userStore.userInfo" :previews="sessionPreviews" @select="handleSelectSession" @delete="handleDeleteSession" @create="openNewChat" @reload="reloadSessions" />
      </aside>

      <main class="chat-main" aria-label="聊天工作区">
        <header class="chat-header">
          <div class="chat-header-left">
            <el-button class="sessions-toggle" circle :icon="Menu" aria-label="打开会话列表" :aria-expanded="showSessions" @click="showSessions = true" />
            <ChatSessionAvatar v-if="chatStore.currentSession" :session="chatStore.currentSession" :user="userStore.userInfo" :size="46" />
            <div class="chat-header-info">
              <span class="room-kicker">DIALOGUE · {{ messageKicker }}</span>
              <h1>{{ chatStore.currentSession ? sessionTitle(chatStore.currentSession) : '对话空间' }}</h1>
              <span v-if="chatStore.currentSession" class="room-status" role="status">
                <span class="status-dot" :class="`is-${statusTone}`"></span>
                {{ roomStatus }}
              </span>
            </div>
          </div>
          <div v-if="chatStore.currentSession" class="chat-header-actions">
            <el-button class="character-toggle" :icon="User" @click="showCharacter = true">角色资料</el-button>
            <el-tooltip content="删除当前对话"><el-button class="delete-current" circle :icon="Delete" aria-label="删除当前对话" @click="handleDeleteCurrentSession" /></el-tooltip>
          </div>
        </header>

        <div v-if="chatStore.currentSession" class="chat-workspace">
          <section class="conversation-panel" aria-label="当前对话">
            <div class="chat-messages" ref="messagesRef" tabindex="0" role="region" aria-label="对话消息" @scroll.passive="captureScrollPosition">
              <div class="reading-column">
                <div v-if="recovering" class="recovery-note" role="status">
                  <el-icon><Warning /></el-icon>
                  <span>{{ recoveryExpired ? '回复状态尚未确认，请刷新状态后再发送。' : stopRequested ? '已停止本次生成，正在同步已保存的回复…' : '实时连接已断开，正在同步回复状态…' }}</span>
                  <button type="button" @click="chatStore.fetchMessages(chatStore.currentSessionId)">刷新状态</button>
                </div>
                <div v-for="msg in chatStore.messages" :key="msg.id" class="message-item" :class="msg.role">
                  <div class="message-avatar"><ChatSessionAvatar :session="chatStore.currentSession" :role="msg.role" :user="userStore.userInfo" :size="30" /></div>
                  <div class="message-content">
                    <div class="message-bubble" :class="{ streaming: msg.streaming, 'is-failed': msg.status === CHAT_MESSAGE_STATUS.FAILED }">
                      <template v-if="msg.content">{{ msg.content }}<span v-if="msg.streaming" class="cursor-blink" aria-hidden="true">▊</span></template>
                      <span v-else-if="stopRequested && isMessageActive(msg.status) && !msg.content" class="stopped-note" role="status">已停止生成，正在同步…</span>
                  <span v-else-if="isWaiting(msg)" class="typing-dots" role="status" aria-label="角色正在回复"><i></i><i></i><i></i></span>
                      <template v-else>{{ emptyMessageText(msg) }}</template>
                    </div>
                    <div class="message-meta">
                      <span class="message-time">{{ msg.time }}</span>
                      <el-tag v-if="showsStatusTag(msg)" :type="messageStatusMeta(msg.status).type" size="small" effect="plain">{{ messageStatusMeta(msg.status).label }}</el-tag>
                      <el-button v-if="isMessageRetryable(msg)" link type="primary" size="small" :disabled="chatStore.streaming" @click="handleRetry(msg)">重新发送</el-button>
                    </div>
                  </div>
                </div>
                <div v-if="chatStore.messages.length === 0" class="no-messages">
                  <span class="empty-avatar"><ChatSessionAvatar :session="chatStore.currentSession" :user="userStore.userInfo" :size="62" /></span>
                  <span class="script-mark dream-script" aria-hidden="true">say hello</span>
                  <h2>和 {{ currentSessionAvatarName }} 打个招呼</h2>
                  <p>从一个问题，或今天的心情开始。</p>
                </div>
              </div>
            </div>

            <div class="chat-input-area">
              <div class="composer-inner">
                <div class="input-tools">
                  <el-tooltip content="表情（开发中）"><el-button circle :icon="Avatar" aria-label="表情（开发中）" disabled /></el-tooltip>
                  <el-tooltip content="图片（开发中）"><el-button circle :icon="Picture" aria-label="图片（开发中）" disabled /></el-tooltip>
                  <el-tooltip content="语音（开发中）"><el-button circle :icon="Microphone" aria-label="语音（开发中）" disabled /></el-tooltip>
                  <span class="keyboard-hint">Enter 发送 · Shift+Enter 换行</span>
                </div>
                <div class="composer-box">
                  <el-input v-model="inputMessage" type="textarea" :autosize="{ minRows: 1, maxRows: 5 }" aria-label="聊天消息" :placeholder="chatStore.streaming ? '角色正在回复，请稍候…' : '写下一句话，继续这段对话…'" resize="none" :disabled="chatStore.streaming" @keydown.enter.exact.prevent="handleSend" />
                  <el-button v-if="chatStore.streaming" class="send-btn stop-btn" circle :icon="VideoPause" title="停止生成" aria-label="停止生成" @click="handleStop" />
                  <el-button v-else class="send-btn" circle :icon="Promotion" aria-label="发送消息" :disabled="!inputMessage.trim() || chatStore.streaming || recovering" @click="handleSend" />
                </div>
                <div v-if="chatStore.error && !chatStore.streaming" class="error-tip" role="alert"><el-icon><Warning /></el-icon><span>{{ errorText }}</span></div>
              </div>
            </div>
          </section>
        </div>

        <section v-else class="no-session">
          <span class="empty-orbit" aria-hidden="true"><DuskStar :size="34" tone="rose" /></span>
          <span class="dream-kicker">A QUIET BEGINNING</span>
          <h2 class="dream-display">故事，从一句问候开始</h2>
          <p>选择一位 AI Character，或从会话列表继续之前的话题。</p>
          <el-button class="start-chat" :icon="Plus" @click="openNewChat">新建对话</el-button>
          <span class="empty-note">你还没有正在进行的对话</span>
        </section>
      </main>
    </div>

    <el-drawer v-model="showSessions" title="会话列表" direction="ltr" size="min(88vw, 340px)" append-to-body class="dream-drawer chat-sessions-drawer">
      <ChatSessionList :sessions="chatStore.sessions" :current-session-id="chatStore.currentSessionId" :loading="chatStore.loading" :error="chatStore.error || ''" :user="userStore.userInfo" :previews="sessionPreviews" @select="handleSelectSession" @delete="handleDeleteSession" @create="openNewChat" @reload="reloadSessions" />
    </el-drawer>
    <el-drawer v-model="showCharacter" title="角色资料" size="min(92vw, 380px)" append-to-body class="dream-drawer chat-character-drawer">
      <ChatCharacterPanel :session="chatStore.currentSession" :user="userStore.userInfo" :streaming="chatStore.streaming" />
    </el-drawer>

    <el-dialog v-model="showAvatarDialog" title="选择 AI Character" width="min(560px, calc(100vw - 32px))" :close-on-click-modal="true" append-to-body class="dream-dialog avatar-dialog">
      <div class="avatar-grid">
        <button v-for="avatar in aiCharacters" :key="avatar.id" type="button" class="avatar-card" :class="{ selected: tempAvatarId === avatar.id }" :aria-pressed="tempAvatarId === avatar.id" @click="tempAvatarId = avatar.id">
          <SimpleAvatar :name="avatar.name" :image-url="avatar.imageUrl" :avatar-color="avatar.avatarColor" :entity-key="avatar.id" type="AI" :size="54" shape="circle" />
          <span class="avatar-card-info"><strong>{{ avatar.name }}</strong><span class="avatar-slogan">{{ avatar.identity || avatar.corePersonality || '暂无角色简介' }}</span><span class="avatar-type">AI Character</span></span>
        </button>
        <div v-if="aiCharacters.length === 0" class="no-avatars"><el-icon :size="36"><User /></el-icon><p>你还没有创建 AI Character</p><el-button type="primary" @click="goToCreateCharacter">去创建</el-button></div>
      </div>
      <template #footer><el-button @click="showAvatarDialog = false">取消</el-button><el-button type="primary" :disabled="!tempAvatarId" @click="handleCreateSession">开始对话</el-button></template>
    </el-dialog>
  </AppShell>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Menu,
  User,
  Delete,
  Avatar,
  Picture,
  Microphone,
  Promotion,
  Warning,
  VideoPause
} from '@element-plus/icons-vue'
import { useChatStore } from '../stores/chat'
import { useUserStore } from '../stores/user'
import ChatSessionAvatar from '../components/chat/ChatSessionAvatar.vue'
import ChatCharacterPanel from '../components/chat/ChatCharacterPanel.vue'
import ChatSessionList from '../components/chat/ChatSessionList.vue'
import AppShell from '../components/layout/AppShell.vue'
import SimpleAvatar from '../components/ui/SimpleAvatar.vue'
import DuskStar from '../components/ui/DuskStar.vue'
import { getCharacterList } from '../api/character'
import { getMessageList } from '../api/chat'
import {
  CHAT_MESSAGE_STATUS,
  isMessageActive,
  isMessageRetryable,
  messageStatusMeta
} from '../utils/chatMessageState'
import {
  formatSessionStamp,
  latestMessageSummary,
  sessionCharacterName,
  sessionTitle
} from '../utils/sessionPresentation'

const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()
const userStore = useUserStore()

const messagesRef = ref(null)
const inputMessage = ref('')
const showAvatarDialog = ref(false)
const showSessions = ref(false)
const showCharacter = ref(false)
const tempAvatarId = ref(null)
const aiCharacters = ref([])
const recoveryExpired = ref(false)
const stopRequested = ref(false)
const followLatest = ref(true)
const sessionPreviews = ref({})
const recovering = computed(() => !chatStore.streaming && chatStore.messages.some(message => isMessageActive(message.status)))
let recoveryTimer
watch(() => `${chatStore.currentSessionId}:${recovering.value}`, (_, __, onCleanup) => {
  let disposed = false
  const sessionId = chatStore.currentSessionId
  const deadline = Date.now() + 150000
  recoveryExpired.value = false
  const poll = async () => {
    if (disposed || !recovering.value || chatStore.currentSessionId !== sessionId) return
    if (Date.now() >= deadline) { recoveryExpired.value = true; return }
    await chatStore.fetchMessages(sessionId)
    if (!disposed) recoveryTimer = setTimeout(poll, 2000)
  }
  if (recovering.value && sessionId) recoveryTimer = setTimeout(poll, 1000)
  onCleanup(() => { disposed = true; clearTimeout(recoveryTimer) })
})

const currentSessionAvatarName = computed(() => chatStore.currentSession ? sessionCharacterName(chatStore.currentSession) : '')
const messageKicker = computed(() => chatStore.messages.length ? `${chatStore.messages.length} 条消息` : '新的对话')
const roomStatus = computed(() => {
  if (chatStore.streaming) return '正在生成回复'
  if (recovering.value) return recoveryExpired.value ? '回复状态待确认' : stopRequested.value ? '已停止，正在同步状态' : '正在同步回复状态'
  if (chatStore.error) return '发送出现问题'
  return '对话已就绪'
})
const errorText = computed(() => {
  const message = String(chatStore.error || '').trim()
  return /failed to fetch|networkerror|load failed/i.test(message)
    ? '网络连接失败，请检查连接后重新发送。'
    : message
})
const statusTone = computed(() => {
  if (chatStore.streaming) return 'busy'
  if (recovering.value || chatStore.error) return 'warning'
  return 'ready'
})

function captureScrollPosition() {
  const element = messagesRef.value
  if (!element) return
  followLatest.value = element.scrollHeight - element.scrollTop - element.clientHeight < 96
}

function scrollToBottom(force = false) {
  nextTick(() => {
    const element = messagesRef.value
    if (!element || (!force && !followLatest.value)) return
    element.scrollTop = element.scrollHeight
    followLatest.value = true
  })
}

watch(() => chatStore.messages.length, () => scrollToBottom())
watch(
  () => {
    const last = chatStore.messages[chatStore.messages.length - 1]
    return last ? `${last.id}:${last.content?.length || 0}:${last.status}` : ''
  },
  () => scrollToBottom()
)

const isWaiting = message => message.role === 'assistant' && isMessageActive(message.status) && !message.content

const showsStatusTag = message => message.role === 'assistant' && !isMessageActive(message.status) && message.status !== CHAT_MESSAGE_STATUS.COMPLETED

const emptyMessageText = (message) => {
  if (message.status === CHAT_MESSAGE_STATUS.FAILED) return '本次回复失败，可以重新发送。'
  if (message.status === CHAT_MESSAGE_STATUS.CANCELLED) return '本次回复已停止。'
  if (message.status === CHAT_MESSAGE_STATUS.INTERRUPTED) return '回复因服务中断未完成。'
  return ''
}

function setPreview(session, summary = {}) {
  if (!session) return
  sessionPreviews.value = {
    ...sessionPreviews.value,
    [String(session.id)]: {
      snippet: summary.content || '还没有消息',
      stamp: formatSessionStamp(summary.time || session.createTime)
    }
  }
}

function refreshCurrentPreview() {
  const session = chatStore.currentSession
  if (!session || !chatStore.messages.length) return
  const summary = latestMessageSummary(chatStore.messages.map(message => ({
    content: message.content,
    createTime: message.rawTime || message.time
  })))
  if (summary.content) setPreview(session, summary)
}

function seedPreviews() {
  const next = { ...sessionPreviews.value }
  for (const session of chatStore.sessions) {
    const key = String(session.id)
    if (!next[key]) next[key] = { snippet: '还没有消息', stamp: formatSessionStamp(session.createTime) }
  }
  sessionPreviews.value = next
}

async function loadSessionPreviews() {
  const targets = chatStore.sessions.slice(0, 24)
  await Promise.allSettled(targets.map(async (session) => {
    try {
      const response = await getMessageList(session.id)
      const messages = response?.data || response || []
      const summary = latestMessageSummary(messages)
      if (!chatStore.sessions.some(item => String(item.id) === String(session.id))) return
      setPreview(session, summary)
    } catch (error) {
      // Keep the real creation-time fallback when history cannot be read.
    }
  }))
}

function syncSessionQuery(sessionId) {
  const currentQuery = route.query.session == null ? null : String(route.query.session)
  const nextQuery = sessionId == null ? null : String(sessionId)
  if (currentQuery === nextQuery) return
  const query = { ...route.query }
  if (nextQuery == null) delete query.session
  else query.session = nextQuery
  router.replace({ path: '/chat', query })
}

async function selectSession(session, { syncUrl = true } = {}) {
  showSessions.value = false
  stopRequested.value = false
  if (String(session.id) === String(chatStore.currentSessionId)) {
    if (syncUrl) syncSessionQuery(session.id)
    return
  }
  await chatStore.selectSession(session.id)
  followLatest.value = true
  scrollToBottom(true)
  refreshCurrentPreview()
  if (syncUrl) syncSessionQuery(session.id)
}

async function restoreSession() {
  const queryId = route.query.session
  const requested = queryId == null
    ? null
    : chatStore.sessions.find(session => String(session.id) === String(queryId))
  const current = chatStore.sessions.find(session => String(session.id) === String(chatStore.currentSessionId))
  const target = requested || current || chatStore.sessions[0]
  if (!target) {
    if (queryId != null) syncSessionQuery(null)
    return
  }
  await selectSession(target)
}

watch(() => route.query.session, async (queryId) => {
  if (queryId == null) return
  if (String(chatStore.currentSessionId) === String(queryId)) return
  const session = chatStore.sessions.find(item => String(item.id) === String(queryId))
  if (!session) return
  await selectSession(session, { syncUrl: false })
})

onMounted(async () => {
  try {
    const characterResponse = await getCharacterList('AI')
    aiCharacters.value = characterResponse.data || characterResponse || []
  } catch (error) {
    aiCharacters.value = []
  }
  await chatStore.fetchSessions()
  seedPreviews()
  loadSessionPreviews()
  await restoreSession()
})

onBeforeUnmount(() => {
  chatStore.stopGeneration()
})

const openNewChat = () => { showSessions.value = false; showAvatarDialog.value = true }
const goToCreateCharacter = () => { showAvatarDialog.value = false; router.push('/character/create?type=AI') }

const reloadSessions = async () => {
  await chatStore.fetchSessions()
  seedPreviews()
  loadSessionPreviews()
}

const handleSelectSession = async (session) => {
  await selectSession(session)
}

const handleDeleteSession = async (session) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除与 ${sessionCharacterName(session)} 的对话吗？`,
      '删除确认',
      { type: 'warning', customClass: 'dream-dialog chat-confirm', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await chatStore.deleteSession(session.id)
    const remaining = { ...sessionPreviews.value }
    delete remaining[String(session.id)]
    sessionPreviews.value = remaining
    if (!chatStore.currentSessionId) syncSessionQuery(null)
    ElMessage.success('对话已删除')
  } catch (e) {
    // cancelled
  }
}

const handleDeleteCurrentSession = async () => {
  if (!chatStore.currentSessionId) return
  try {
    await ElMessageBox.confirm('确定要删除当前对话吗？', '删除确认', {
      type: 'warning', customClass: 'dream-dialog chat-confirm', confirmButtonText: '删除', cancelButtonText: '取消'
    })
    const deletedId = chatStore.currentSessionId
    await chatStore.deleteSession(deletedId)
    const remaining = { ...sessionPreviews.value }
    delete remaining[String(deletedId)]
    sessionPreviews.value = remaining
    syncSessionQuery(null)
    ElMessage.success('对话已删除')
  } catch (e) {
    // cancelled
  }
}

const handleCreateSession = async () => {
  if (!tempAvatarId.value) return
  try {
    const avatar = aiCharacters.value.find(character => character.id === tempAvatarId.value)
    const session = await chatStore.createSession(
      tempAvatarId.value,
      avatar ? avatar.name : '新对话'
    )
    showAvatarDialog.value = false
    tempAvatarId.value = null
    setPreview(session, {})
    syncSessionQuery(session.id)
    followLatest.value = true
    scrollToBottom(true)
    ElMessage.success('对话已创建')
  } catch (err) {
    ElMessage.error(err.message || '创建对话失败')
  }
}

const handleSend = async () => {
  const text = inputMessage.value.trim()
  if (!text || chatStore.streaming || recovering.value) return

  if (!chatStore.currentSessionId) {
    ElMessage.warning('请先选择或创建一个对话')
    return
  }

  inputMessage.value = ''
  stopRequested.value = false
  await chatStore.sendMessage(text)
  refreshCurrentPreview()
}

const handleStop = () => {
  if (chatStore.stopGeneration()) {
    stopRequested.value = true
    ElMessage.info('已停止生成')
  }
}

const handleRetry = async (message) => {
  await chatStore.retryMessage(message)
  refreshCurrentPreview()
}
</script>

<style lang="scss" scoped>
.chat-page.app-shell{height:100dvh;min-height:0;overflow:hidden}
.chat-page :deep(.app-shell__content){flex:1 1 0;min-height:0;overflow:hidden}
.chat-page{--chat-reading-width:720px;--chat-rail-width:236px;font-family:var(--dream-font-body);color:var(--dream-ink)}
.chat-page .chat-layout{width:min(1220px,calc(100% - 32px));min-width:0;min-height:0;height:100%;flex:1 1 0;display:flex;gap:16px;margin:0 auto;padding:16px 0;overflow:hidden;color:var(--dream-ink)}
.session-rail{width:var(--chat-rail-width);flex:0 0 var(--chat-rail-width);min-width:0;min-height:0;overflow:hidden;border:1px solid var(--dream-line);border-radius:18px;background:linear-gradient(158deg,rgba(255,251,245,.8),rgba(247,240,236,.58));box-shadow:var(--dream-shadow-inset),0 14px 34px rgba(71,67,91,.09);backdrop-filter:blur(16px)}
.chat-main{min-width:0;min-height:0;flex:1;display:flex;flex-direction:column;gap:12px}
.chat-header{flex:none;min-width:0;min-height:70px;display:flex;align-items:center;justify-content:space-between;gap:12px;padding:10px 15px;border:1px solid var(--dream-line);border-radius:16px;background:rgba(255,251,245,.68);box-shadow:var(--dream-shadow-inset),0 10px 26px rgba(71,67,91,.07);backdrop-filter:blur(16px)}
.chat-header-left{min-width:0;display:flex;align-items:center;gap:11px}
.chat-header-info{min-width:0}
.room-kicker{display:block;overflow:hidden;color:var(--dream-rose-deep);font-family:var(--dream-font-annotation);font-size:8.5px;font-weight:600;letter-spacing:.14em;text-overflow:ellipsis;white-space:nowrap}
.chat-header-info h1{margin:1px 0 0;overflow:hidden;color:var(--dream-ink);font-family:var(--dream-font-display);font-size:21px;font-weight:600;line-height:1.4;letter-spacing:.01em;text-overflow:ellipsis;white-space:nowrap}
.room-status{display:flex;align-items:center;gap:5px;margin-top:1px;color:var(--dream-ink-3);font-size:9.5px;line-height:1.5;letter-spacing:.03em}
.status-dot{width:5px;height:5px;flex:none;border-radius:50%;background:var(--dream-success)}
.status-dot.is-busy{background:var(--dream-rose);animation:chat-pulse 1.5s ease-in-out infinite}
.status-dot.is-warning{background:var(--dream-apricot)}
.chat-header-actions{flex:none;display:flex;align-items:center;gap:6px}
.chat-header .el-button{min-height:38px;margin:0;border-radius:var(--dream-radius-pill);color:var(--dream-ink-2);font-size:11px;border-color:var(--dream-line);background:rgba(255,252,247,.55)}
.chat-header .el-button:hover{color:var(--dream-ink);border-color:rgba(199,121,144,.4);background:rgba(255,253,249,.86)}
.chat-header .el-button:focus-visible,.sessions-toggle:focus-visible,.send-btn:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px;box-shadow:var(--dream-focus-ring)}
.sessions-toggle{display:none!important}
.character-toggle{display:inline-flex}
.delete-current{width:38px;padding:0}
.chat-workspace{min-width:0;min-height:0;flex:1;display:flex}
.conversation-panel{position:relative;min-width:0;min-height:0;flex:1;display:flex;flex-direction:column;overflow:hidden;border:1px solid var(--dream-line);border-radius:18px;background:linear-gradient(180deg,rgba(255,252,247,.8),rgba(249,244,240,.6));box-shadow:var(--dream-shadow-inset),0 14px 36px rgba(71,67,91,.08)}
.chat-messages{min-height:0;flex:1;overflow-y:auto;overscroll-behavior:contain;scrollbar-gutter:stable;padding:24px 20px 10px;background:radial-gradient(ellipse 38% 24% at 50% 4%,rgba(255,250,241,.64),transparent 70%)}
.chat-messages:focus-visible{outline:2px solid var(--dream-focus);outline-offset:-4px}
.reading-column{width:min(100%,var(--chat-reading-width));margin:0 auto;display:flex;flex-direction:column;gap:18px}
.recovery-note{display:flex;align-items:center;gap:8px;padding:9px 11px;border:1px solid rgba(205,138,97,.34);border-radius:12px;color:var(--dream-ink-2);font-size:11px;line-height:1.55;background:rgba(230,179,140,.16)}
.recovery-note .el-icon{flex:none;color:var(--dream-apricot)}
.recovery-note span{min-width:0;flex:1;overflow-wrap:anywhere}
.recovery-note button{min-height:28px;flex:none;padding:0 7px;border-radius:8px;color:var(--dream-ink);font-size:10.5px;text-decoration:underline;text-underline-offset:3px}
.recovery-note button:hover{color:var(--dream-rose)}
.recovery-note button:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px}
.message-item{min-width:0;display:flex;align-items:flex-start;gap:9px}
.message-item.user{flex-direction:row-reverse}
.message-item.user .message-content{align-items:flex-end}
.message-avatar{flex:none;padding-top:2px}
.message-avatar :deep(.simple-avatar){border-width:2px;box-shadow:0 3px 10px rgba(63,57,78,.14)}
.message-content{min-width:0;max-width:min(84%,620px);display:flex;flex-direction:column;gap:5px}
.message-item.user .message-content{max-width:min(78%,560px)}
.message-bubble{min-width:0;padding:12px 15px;border:1px solid var(--dream-line-soft);border-radius:15px;border-top-left-radius:5px;color:var(--dream-ink);font-size:14.5px;line-height:1.78;white-space:pre-wrap;overflow-wrap:anywhere;background:rgba(255,252,247,.86);box-shadow:0 3px 12px rgba(78,71,89,.055)}
.message-item.assistant .message-bubble{background:linear-gradient(130deg,rgba(255,253,249,.92),rgba(255,250,244,.78))}
.message-item.user .message-bubble{border-color:#343957;border-top-left-radius:15px;border-top-right-radius:5px;color:var(--dream-ink-inverse);background:linear-gradient(135deg,#363b5a,#2b304f);box-shadow:0 5px 16px rgba(43,48,79,.16)}
.message-bubble.streaming{border-color:rgba(199,121,144,.36);background:linear-gradient(130deg,rgba(250,238,241,.7),rgba(255,252,247,.82))}
.message-bubble.is-failed{border-color:rgba(185,109,116,.52);color:var(--dream-danger);background:rgba(246,224,225,.5)}
.cursor-blink{margin-left:2px;color:var(--dream-rose);animation:chat-blink 1s step-end infinite}
.typing-dots{display:inline-flex;align-items:center;gap:4px;height:16px;padding:2px 1px}
.typing-dots i{width:4px;height:4px;border-radius:50%;background:var(--dream-rose);animation:chat-typing 1.25s ease-in-out infinite}
.typing-dots i:nth-child(2){animation-delay:.16s}.typing-dots i:nth-child(3){animation-delay:.32s}
.stopped-note{color:var(--dream-ink-2);font-size:12px;letter-spacing:.02em}
.message-meta{display:flex;align-items:center;flex-wrap:wrap;gap:7px;min-height:18px}
.message-time{padding:0 2px;color:var(--dream-ink-2);font-family:var(--dream-font-annotation);font-size:10px;letter-spacing:.04em}
.message-meta .el-button{min-height:26px;margin:0;padding:0 2px;color:var(--dream-ink-2);font-size:10.5px}
.message-meta .el-button:hover{color:var(--dream-rose)}
.message-meta .el-button:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px}
.message-meta :deep(.el-tag){height:20px;border-radius:var(--dream-radius-pill);font-size:9px;font-weight:500}
.message-meta :deep(.el-tag--danger){color:var(--dream-danger);border-color:rgba(185,109,116,.46);background:rgba(246,224,225,.5)}
.message-meta :deep(.el-tag--warning){color:var(--dream-apricot);border-color:rgba(205,138,97,.4);background:rgba(230,179,140,.16)}
.no-messages{min-height:300px;flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:11px;padding:26px 8px;text-align:center;color:var(--dream-ink-3)}
.empty-avatar{position:relative;display:grid;place-items:center;margin-bottom:4px}
.empty-avatar :deep(.simple-avatar){box-shadow:0 0 0 5px rgba(255,252,247,.5),0 14px 30px rgba(71,67,91,.12)}
.script-mark{color:var(--dream-rose);font-size:24px;line-height:1}
.no-messages h2{color:var(--dream-ink);font-family:var(--dream-font-display);font-size:21px;font-weight:600;line-height:1.4;overflow-wrap:anywhere}
.no-messages p{font-size:12px;line-height:1.7}
.chat-input-area{flex:none;padding:9px 20px 15px;border-top:1px solid var(--dream-line-soft);background:linear-gradient(180deg,rgba(255,251,245,.64),rgba(255,252,247,.88))}
.composer-inner{width:min(100%,var(--chat-reading-width));margin:0 auto}
.input-tools{display:flex;align-items:center;gap:4px;margin-bottom:6px}
.input-tools .el-button{width:28px;height:28px;min-height:28px;margin:0;border:0;border-radius:8px;color:var(--dream-ink-3);background:rgba(255,252,247,.44)}
.input-tools .el-button.is-disabled{color:var(--dream-ink-3);background:rgba(255,252,247,.3)}
.keyboard-hint{margin-left:auto;color:var(--dream-ink-3);font-family:var(--dream-font-annotation);font-size:8.5px;letter-spacing:.07em}
.composer-box{min-width:0;display:flex;align-items:flex-end;gap:9px;padding:5px 6px 5px 12px;border:1px solid var(--dream-line);border-radius:15px;background:rgba(255,254,250,.92);box-shadow:var(--dream-shadow-inset);transition:border-color var(--dream-motion) var(--dream-ease),box-shadow var(--dream-motion) var(--dream-ease)}
.composer-box:focus-within{border-color:rgba(63,125,159,.5);box-shadow:0 0 0 3px rgba(122,174,200,.2)}
.composer-box :deep(.el-textarea){min-width:0;flex:1}
.composer-box :deep(.el-textarea__inner){min-height:44px!important;max-height:128px;padding:10px 1px;border:0;border-radius:0;color:var(--dream-ink);font-size:14.5px;line-height:1.68;background:transparent;box-shadow:none!important;font-family:var(--dream-font-body)}
.composer-box :deep(.el-textarea__inner::placeholder){color:var(--dream-ink-3)}
.composer-box :deep(.el-textarea__inner:focus){box-shadow:none!important}
.composer-box :deep(.el-textarea.is-disabled .el-textarea__inner){color:var(--dream-ink-3);background:transparent}
.send-btn.el-button{flex:none;width:41px;height:41px;min-height:41px;margin:0 0 1px;padding:0;border:0;border-radius:50%;color:var(--dream-ink-inverse);background:#303453;box-shadow:0 5px 14px rgba(48,52,83,.18)}
.send-btn.el-button:hover{color:var(--dream-ink-inverse);background:#42496f}
.send-btn.el-button.is-disabled,.send-btn.el-button.is-disabled:hover{color:rgba(255,248,239,.72);background:rgba(67,72,99,.5);box-shadow:none}
.stop-btn.el-button{color:var(--dream-ink-inverse);background:var(--dream-danger)}
.stop-btn.el-button:hover{background:#a95d65}
.send-btn:focus-visible{outline:2px solid var(--dream-focus);outline-offset:3px;box-shadow:var(--dream-focus-ring)}
.error-tip{display:flex;align-items:flex-start;gap:7px;margin-top:8px;padding:8px 10px;border:1px solid rgba(185,109,116,.42);border-radius:10px;color:var(--dream-danger);font-size:11px;line-height:1.55;overflow-wrap:anywhere;background:rgba(246,224,225,.42)}
.error-tip .el-icon{flex:none;margin-top:1px}
.no-session{position:relative;min-width:0;min-height:0;flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:13px;padding:36px 24px;text-align:center;overflow:auto;border:1px solid var(--dream-line);border-radius:18px;background:linear-gradient(162deg,rgba(255,251,245,.8),rgba(247,240,236,.58));box-shadow:var(--dream-shadow-inset),0 14px 36px rgba(71,67,91,.08)}
.empty-orbit{width:82px;height:82px;display:grid;place-items:center;border:1px solid rgba(199,121,144,.28);border-radius:50%;background:radial-gradient(circle at 50% 44%,rgba(255,252,247,.9),rgba(244,219,227,.42));box-shadow:0 0 0 8px rgba(255,252,247,.36),0 16px 34px rgba(71,67,91,.1)}
.no-session h2{max-width:100%;color:var(--dream-ink);font-size:clamp(26px,3.2vw,34px);line-height:1.3;overflow-wrap:anywhere}
.no-session p{max-width:380px;color:var(--dream-ink-2);font-size:12.5px;line-height:1.8}
.start-chat.el-button{min-height:42px;margin-top:4px;padding:0 18px;border-radius:var(--dream-radius-pill);border-color:#303453;color:var(--dream-ink-inverse);font-size:12px;background:#303453}
.start-chat.el-button:hover{border-color:#42496f;color:var(--dream-ink-inverse);background:#42496f}
.start-chat.el-button:focus-visible{outline:2px solid var(--dream-focus);outline-offset:3px;box-shadow:var(--dream-focus-ring)}
.empty-note{color:var(--dream-ink-3);font-size:10px;letter-spacing:.04em}
.avatar-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(210px,1fr));gap:10px;max-height:55dvh;overflow-y:auto;padding:2px}
.avatar-card{display:flex;align-items:center;gap:11px;min-width:0;padding:12px;text-align:left;color:var(--dream-ink);border:1px solid var(--dream-line-soft);border-radius:14px;background:rgba(255,252,247,.6)}
.avatar-card:hover{border-color:rgba(199,121,144,.36)}
.avatar-card.selected{border-color:rgba(199,121,144,.6);background:rgba(244,219,227,.35);box-shadow:0 0 0 3px rgba(199,121,144,.12)}
.avatar-card:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px}
.avatar-card-info{min-width:0;display:flex;flex-direction:column;gap:3px}
.avatar-card-info strong{overflow-wrap:anywhere;font-family:var(--dream-font-display);font-size:16px;font-weight:600}
.avatar-slogan{overflow:hidden;color:var(--dream-ink-3);font-size:11px;line-height:1.5;text-overflow:ellipsis;white-space:nowrap}
.avatar-type{align-self:flex-start;padding:2px 6px;border-radius:var(--dream-radius-pill);color:var(--dream-ink-3);font-size:8.5px;letter-spacing:.08em;background:rgba(244,219,227,.32)}
.no-avatars{grid-column:1/-1;padding:22px;text-align:center;color:var(--dream-ink-3)}
.no-avatars p{margin:10px 0 16px;font-size:12px}
@keyframes chat-blink{50%{opacity:0}}
@keyframes chat-typing{0%,60%,100%{transform:translateY(0);opacity:.45}30%{transform:translateY(-3px);opacity:1}}
@keyframes chat-pulse{50%{opacity:.35}}
@media(max-width:1279px){.chat-page{--chat-rail-width:224px}}
@media(max-width:1000px){.session-rail{display:none}.sessions-toggle{display:inline-flex!important}.chat-page .chat-layout{width:calc(100% - 24px);padding:12px 0}.chat-header{min-height:66px}}
@media(max-width:760px){.chat-page .chat-layout{width:calc(100% - 16px);padding:8px 0 10px}.chat-main{gap:8px}.chat-header{min-height:62px;padding:8px 10px;border-radius:14px}.chat-header-left{gap:8px}.chat-header-info h1{font-size:18px}.room-kicker{font-size:8px}.room-status{font-size:9px}.character-toggle{padding:0 9px}.chat-messages{padding:18px 12px 6px}.reading-column{gap:15px}.message-bubble{padding:11px 13px;font-size:14px;line-height:1.75}.message-content{max-width:88%}.message-item.user .message-content{max-width:84%}.chat-input-area{padding:8px 10px 10px}.keyboard-hint{display:none}.composer-box :deep(.el-textarea__inner){font-size:16px;min-height:42px!important}.send-btn.el-button{width:38px;height:38px;min-height:38px}.no-session{padding:26px 18px}.no-session h2{font-size:25px}.no-session p{font-size:12px}.avatar-grid{grid-template-columns:1fr}}
@media(max-width:390px){.chat-header-info h1{font-size:17px}.chat-header .el-button{min-height:34px}.room-status{max-width:170px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.message-bubble{font-size:13.5px}}
@media(prefers-reduced-motion:reduce){.cursor-blink,.status-dot.is-busy,.typing-dots i{animation:none}.composer-box,.status-dot{transition:none}}
@media(forced-colors:active){.conversation-panel,.chat-header,.session-rail,.no-session,.composer-box,.avatar-card{border:1px solid CanvasText}.avatar-card.selected{outline:2px solid Highlight}}
</style>

<style lang="scss">
.dream-drawer.chat-sessions-drawer,.dream-drawer.chat-character-drawer{color:var(--dream-ink);background:linear-gradient(168deg,#fbf7f2,#f3edee);--el-color-primary:#303453;--el-text-color-primary:var(--dream-ink);--el-text-color-regular:var(--dream-ink-2);--el-border-color:var(--dream-line-soft);font-family:var(--dream-font-body)}
.chat-sessions-drawer .el-drawer__header,.chat-character-drawer .el-drawer__header{margin:0;padding:16px 16px 10px;color:var(--dream-ink)}
.chat-sessions-drawer .el-drawer__header span,.chat-character-drawer .el-drawer__header span{font-family:var(--dream-font-display);font-size:18px;font-weight:600}
.chat-sessions-drawer .el-drawer__body{min-height:0;padding:0 6px 10px;overflow:hidden}
.chat-character-drawer .el-drawer__body{padding:4px 12px 12px}
.chat-character-drawer .chat-character-panel{min-height:100%}
.dream-dialog.avatar-dialog,.dream-dialog.chat-confirm{color:var(--dream-ink);border:1px solid var(--dream-line);border-radius:18px;background:linear-gradient(160deg,#fbf7f2,#f4eeee);--el-color-primary:#303453;--el-color-primary-light-3:#42496f;--el-color-primary-dark-2:#252a47;--el-text-color-primary:var(--dream-ink);--el-text-color-regular:var(--dream-ink-2);--el-border-color:var(--dream-line);--el-border-radius-base:10px;font-family:var(--dream-font-body)}
.avatar-dialog .el-dialog__title{color:var(--dream-ink);font-family:var(--dream-font-display);font-size:18px;font-weight:600}
.avatar-dialog .el-dialog__body{padding:10px 18px}
.avatar-dialog .el-button,.chat-confirm .el-button{min-height:40px;border-radius:10px}
.chat-confirm .el-message-box__title{font-family:var(--dream-font-display)}
</style>
