<template>
  <aside class="world-sidebar">
    <section class="world-summary">
      <span class="eyebrow">WORLD NOTES</span>
      <h2>{{ world?.atmosphere || '世界氛围' }}</h2>
      <p>{{ world?.background || '这个世界的故事正在等待你开启。' }}</p>
      <div v-if="world?.rules" class="rules"><b>世界规则</b><p>{{ world.rules }}</p></div>
    </section>
    <section class="cast-panel">
      <div class="cast-title"><span class="eyebrow">CAST</span><b>{{ participants.length }} 位角色</b></div>
      <article v-for="participant in participants" :key="participant.id" :class="{ speaking: String(participant.id) === String(speakingParticipantId) }">
        <span class="avatar" :style="{ background: participant.character?.avatarColor || '#b97b90' }">{{ participant.character?.name?.charAt(0) || '角' }}</span>
        <div><h3>{{ participant.character?.name || '未知角色' }}</h3><p>{{ summary(participant.character) }}</p><small v-if="String(participant.id) === String(speakingParticipantId)">正在准备回应…</small></div>
      </article>
    </section>
  </aside>
</template>

<script setup>
import { snapshotSummary } from '../../utils/worldBuilder'
defineProps({ world: Object, participants: { type: Array, default: () => [] }, speakingParticipantId: [Number, String] })
const summary = snapshot => snapshotSummary(snapshot)
</script>

<style lang="scss" scoped>
.world-sidebar{display:flex;flex-direction:column;gap:14px;min-width:0}
.world-summary,.cast-panel{padding:18px;border:1px solid var(--world-border);border-radius:18px;background:var(--world-surface);box-shadow:var(--world-shadow-inset)}
.world-summary{border-top:3px solid var(--dream-rose)}
.eyebrow{color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);letter-spacing:1.2px}
.world-summary h2{margin:7px 0 8px;color:var(--world-ink);font-family:var(--dream-font-display);font-size:18px;font-weight:600;line-height:1.4;overflow-wrap:anywhere}
.world-summary p{margin:0;color:var(--world-muted);font-size:12px;line-height:1.68;white-space:pre-wrap;overflow-wrap:anywhere}
.rules{margin-top:12px;padding:10px 11px;border:1px solid var(--world-border);border-radius:var(--world-radius-sm);background:var(--world-surface-blue)}
.rules b{color:var(--world-primary);font-size:11.5px}
.rules p{margin-top:4px;font-size:11.5px}
.cast-panel{border-top:3px solid var(--world-primary)}
.cast-title{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:10px;color:var(--world-muted);font-size:11.5px}
article{display:flex;align-items:center;gap:10px;min-width:0;padding:9px;margin-top:7px;border:1px solid transparent;border-radius:12px;background:var(--world-surface-blue);transition:border-color var(--app-motion-fast) var(--app-ease-standard),background var(--app-motion-fast) var(--app-ease-standard)}
article.speaking{border-color:rgba(199,121,144,.4);background:rgba(244,219,227,.32);box-shadow:0 0 0 2px rgba(199,121,144,.1)}
.avatar{width:38px;height:38px;display:grid;place-items:center;flex:0 0 auto;border:2px solid rgba(255,255,255,.6);border-radius:50%;color:var(--app-text-inverse);font-weight:700;box-shadow:var(--world-shadow-sm)}
article>div{min-width:0}
h3,p{margin:0}
h3{color:var(--world-ink);font-size:13px;line-height:1.4;overflow-wrap:anywhere}
article p{margin-top:1px;color:var(--world-muted);font-size:11.5px;line-height:1.45;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
small{display:block;margin-top:3px;color:var(--world-primary);font-size:11px;font-weight:600}
@media(max-width:850px){.world-sidebar{display:grid;grid-template-columns:1fr 1.25fr;align-items:start}}
@media(max-width:620px){.world-sidebar{display:flex}.world-summary p{display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden}.cast-panel{overflow:hidden}.cast-panel article{min-width:0}}
@media(prefers-reduced-motion:reduce){article{transition:none}}
@media(forced-colors:active){.world-summary,.cast-panel,article{border:1px solid CanvasText}}
</style>
