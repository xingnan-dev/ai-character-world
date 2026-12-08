<template>
  <aside class="chat-character-panel" aria-label="会话角色资料">
    <header class="panel-head">
      <span class="dream-kicker">CHARACTER</span>
      <ChatSessionAvatar :session="session" :user="user" size="xl" show-type />
      <h4>{{ character.name }}</h4>
      <p class="panel-sub">当前对话中的角色</p>
    </header>
    <p v-if="session?.biography" class="panel-biography">{{ session.biography }}</p>
    <dl v-if="details.length" class="panel-details">
      <template v-for="([label, value]) in details" :key="label">
        <dt>{{ label }}</dt><dd>{{ value }}</dd>
      </template>
    </dl>
    <p v-else class="panel-empty">角色资料未设置</p>
    <footer class="panel-note">
      <DuskStar :size="11" tone="rose" :spark="false" aria-hidden="true" />
      <span>资料来自本段对话创建时的角色快照{{ streaming ? '，回复生成中' : '' }}</span>
    </footer>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import ChatSessionAvatar from './ChatSessionAvatar.vue'
import DuskStar from '../ui/DuskStar.vue'
import { resolveAssistantPresentation, resolveCharacterDetails } from '../../utils/chatSessionPresentation'

const props = defineProps({
  session: { type: Object, default: null },
  user: { type: Object, default: () => ({}) },
  streaming: { type: Boolean, default: false }
})
const character = computed(() => resolveAssistantPresentation(props.session))
const details = computed(() => resolveCharacterDetails(props.session))
</script>

<style lang="scss" scoped>
.chat-character-panel{min-width:0;min-height:0;display:flex;flex-direction:column;gap:16px;overflow-y:auto;overscroll-behavior:contain;padding:22px 18px 18px;color:var(--dream-ink);font-family:var(--dream-font-body)}
.panel-head{display:flex;flex-direction:column;align-items:center;gap:12px;text-align:center}
.panel-head :deep(.simple-avatar){box-shadow:0 0 0 5px rgba(255,252,247,.52),0 14px 30px rgba(70,64,84,.16)}
.chat-character-panel h4{max-width:100%;margin:1px 0 0;overflow-wrap:anywhere;color:var(--dream-ink);font-family:var(--dream-font-display);font-size:24px;font-weight:600;letter-spacing:.02em;line-height:1.35}
.panel-sub{color:var(--dream-ink-3);font-size:10px;letter-spacing:.08em}
.panel-biography{margin:0;color:var(--dream-ink-2);font-size:12px;line-height:1.8;text-align:center;overflow-wrap:anywhere}
.panel-details{align-self:stretch;display:flex;flex-direction:column;gap:0;margin:0;padding:4px 14px;border:1px solid var(--dream-line-soft);border-radius:14px;background:rgba(255,252,247,.55);box-shadow:var(--dream-shadow-inset)}
.panel-details dt{padding-top:10px;color:var(--dream-ink-3);font-size:10px;letter-spacing:.13em}
.panel-details dd{min-width:0;margin:2px 0 0;padding-bottom:10px;border-bottom:1px solid var(--dream-line-soft);color:var(--dream-ink);font-size:12px;line-height:1.72;overflow-wrap:anywhere}
.panel-details dd:last-child{border-bottom:0}
.panel-empty{color:var(--dream-ink-3);font-size:12px;text-align:center}
.panel-note{display:flex;align-items:flex-start;gap:6px;margin-top:auto;padding-top:12px;border-top:1px solid var(--dream-line-soft);color:var(--dream-ink-3);font-size:9.5px;line-height:1.65;letter-spacing:.03em}
.panel-note :deep(.dream-star){margin-top:1px}
@media(forced-colors:active){.panel-details,.panel-note{border-color:CanvasText}}
</style>
