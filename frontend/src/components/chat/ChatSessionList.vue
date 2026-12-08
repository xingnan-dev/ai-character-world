<template>
  <section class="chat-session-list" aria-label="会话列表">
    <header class="session-list-heading">
      <div class="heading-copy">
        <span class="dream-kicker">DIALOGUES</span>
        <h2>对话 <span class="session-count">{{ sessions.length }}</span></h2>
      </div>
      <el-button class="create-session" type="primary" :icon="Plus" aria-label="新建对话" @click="$emit('create')">新建</el-button>
    </header>

    <div class="session-list-scroll">
      <div v-if="loading && !sessions.length" class="list-state" role="status">
        <el-icon class="is-loading" :size="22"><Loading /></el-icon><p>正在加载会话…</p>
      </div>
      <div v-else-if="error && !sessions.length" class="list-state" role="alert">
        <p>{{ error }}</p><el-button @click="$emit('reload')">重新加载</el-button>
      </div>
      <div v-else-if="!sessions.length" class="list-state">
        <el-icon :size="28"><ChatLineRound /></el-icon>
        <h3>还没有对话</h3><p>选择一位角色，开始交流。</p>
        <el-button link type="primary" @click="$emit('create')">创建第一段对话</el-button>
      </div>
      <ul v-else class="chat-items">
        <li v-for="session in sessions" :key="session.id" class="session-row" :class="{ active: session.id === currentSessionId }">
          <button type="button" class="chat-item" :aria-pressed="session.id === currentSessionId" @click="$emit('select', session)">
            <ChatSessionAvatar :session="session" :user="user" :size="36" />
            <span class="chat-info">
              <span class="chat-info-top">
                <strong>{{ titleOf(session) }}</strong>
                <time v-if="previewOf(session).stamp">{{ previewOf(session).stamp }}</time>
              </span>
              <span class="chat-character">{{ assistantFor(session).name }}</span>
              <span class="chat-snippet">{{ previewOf(session).snippet || `与 ${assistantFor(session).name} 的对话` }}</span>
            </span>
          </button>
          <button type="button" class="delete-session" :aria-label="`删除与 ${assistantFor(session).name} 的对话`" @click="$emit('delete', session)">
            <el-icon :size="15"><Delete /></el-icon>
          </button>
        </li>
      </ul>
    </div>
    <footer><RouterLink to="/characters">管理我的角色 <span aria-hidden="true">↗</span></RouterLink></footer>
  </section>
</template>

<script setup>
import { Plus, Loading, ChatLineRound, Delete } from '@element-plus/icons-vue'
import ChatSessionAvatar from './ChatSessionAvatar.vue'
import { resolveAssistantPresentation } from '../../utils/chatSessionPresentation'

const props = defineProps({
  sessions: { type: Array, default: () => [] },
  currentSessionId: { type: [Number, String], default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  user: { type: Object, default: () => ({}) },
  previews: { type: Object, default: () => ({}) }
})
defineEmits(['select', 'delete', 'create', 'reload'])
const assistantFor = resolveAssistantPresentation
const previewOf = session => props.previews?.[String(session.id)] || {}
const titleOf = session => {
  const title = typeof session?.title === 'string' ? session.title.trim() : ''
  return title || assistantFor(session).name
}
</script>

<style lang="scss" scoped>
.chat-session-list{min-width:0;min-height:0;height:100%;display:flex;flex-direction:column;color:var(--dream-ink);font-family:var(--dream-font-body)}
.session-list-heading{flex:none;display:flex;align-items:center;justify-content:space-between;gap:10px;padding:20px 15px 14px;border-bottom:1px solid var(--dream-line-soft)}
.heading-copy{min-width:0}.heading-copy h2{display:flex;align-items:center;gap:8px;margin-top:5px;color:var(--dream-ink);font-family:var(--dream-font-display);font-size:22px;font-weight:600;line-height:1.25;letter-spacing:.01em}
.session-count{min-width:22px;padding:2px 7px;border:1px solid var(--dream-line-soft);border-radius:var(--dream-radius-pill);color:var(--dream-ink-3);font-family:var(--dream-font-body);font-size:10px;font-weight:500;text-align:center;background:rgba(255,252,247,.56)}
.create-session.el-button{flex:none;min-height:38px;margin:0;padding:0 11px;border-radius:var(--dream-radius-pill);border-color:#303453;color:var(--dream-ink-inverse);font-size:11px;font-weight:500;background:#303453;box-shadow:0 7px 16px rgba(48,52,83,.16)}
.create-session.el-button:hover{border-color:#42496f;color:var(--dream-ink-inverse);background:#42496f}
.create-session.el-button:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px;box-shadow:var(--dream-focus-ring)}
.session-list-scroll{min-height:0;flex:1;overflow-y:auto;overscroll-behavior:contain;scrollbar-gutter:stable;padding:8px}
.chat-items{display:flex;flex-direction:column;gap:2px}
.session-row{position:relative;min-width:0;display:flex;align-items:stretch;border:1px solid transparent;border-radius:12px;transition:background var(--dream-motion) var(--dream-ease),border-color var(--dream-motion) var(--dream-ease)}
.session-row:hover{background:rgba(255,252,247,.5)}
.session-row.active{border-color:rgba(199,121,144,.24);background:linear-gradient(110deg,rgba(244,219,227,.44),rgba(255,252,247,.48));box-shadow:inset 2px 0 var(--dream-rose)}
.chat-item{min-width:0;min-height:84px;flex:1;display:flex;align-items:center;gap:9px;padding:10px 2px 10px 8px;border-radius:12px;text-align:left;color:var(--dream-ink)}
.chat-item :deep(.simple-avatar){border-width:2px;box-shadow:0 3px 10px rgba(68,62,82,.14)}
.chat-info{min-width:0;flex:1;display:flex;flex-direction:column;gap:1px}
.chat-info-top{display:flex;align-items:baseline;justify-content:space-between;gap:6px;min-width:0}
.chat-info-top strong{min-width:0;overflow:hidden;color:var(--dream-ink);font-family:var(--dream-font-display);font-size:14.5px;font-weight:600;line-height:1.5;text-overflow:ellipsis;white-space:nowrap}
.chat-info-top time{flex:none;color:var(--dream-ink-2);font-family:var(--dream-font-annotation);font-size:9px;letter-spacing:.03em}
.chat-character{overflow:hidden;color:var(--dream-ink-2);font-size:10px;line-height:1.5;text-overflow:ellipsis;white-space:nowrap}
.chat-snippet{overflow:hidden;color:var(--dream-ink-3);font-size:10.5px;line-height:1.55;text-overflow:ellipsis;white-space:nowrap}
.delete-session{width:28px;flex:none;display:grid;place-items:center;border-radius:8px;color:var(--dream-ink-3);opacity:.56;transition:color var(--dream-motion) var(--dream-ease),background var(--dream-motion) var(--dream-ease),opacity var(--dream-motion) var(--dream-ease)}
.delete-session:hover,.session-row:hover .delete-session,.session-row.active .delete-session{opacity:1;color:var(--dream-danger);background:rgba(185,109,116,.08)}
.chat-item:focus-visible,.delete-session:focus-visible,.create-session:focus-visible,footer a:focus-visible{outline:2px solid var(--dream-focus);outline-offset:2px;box-shadow:var(--dream-focus-ring)}
.list-state{display:flex;flex-direction:column;align-items:center;gap:11px;padding:32px 12px;text-align:center;color:var(--dream-ink-3);line-height:1.65}
.list-state :deep(.el-icon){color:var(--dream-rose)}
.list-state h3{color:var(--dream-ink);font-family:var(--dream-font-display);font-size:16px}.list-state p{overflow-wrap:anywhere;font-size:12px}
.list-state :deep(.el-button){min-height:36px;color:var(--dream-ink-2)}
footer{flex:none;padding:11px 15px;border-top:1px solid var(--dream-line-soft)}
footer a{min-height:38px;display:flex;align-items:center;justify-content:space-between;border-radius:8px;color:var(--dream-ink-3);font-size:11px}
footer a:hover{color:var(--dream-rose)}
@media(max-width:1000px){.session-list-heading{padding-top:8px}.delete-session{width:42px;opacity:1}}
@media(prefers-reduced-motion:reduce){.session-row,.delete-session{transition:none}}
@media(forced-colors:active){.session-row.active{outline:2px solid Highlight}.create-session.el-button{border:1px solid ButtonText}}
</style>
