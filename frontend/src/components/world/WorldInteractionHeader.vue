<template>
  <header class="interaction-header">
    <button type="button" class="back" @click="$emit('back')">← 返回世界详情</button>
    <div v-if="world" class="world-title">
      <span>WORLD INTERACTION</span>
      <h1>{{ world.name }}</h1>
      <p>{{ world.scene || world.atmosphere || '一个等待故事发生的世界' }}</p>
    </div>
    <div v-if="round" class="round-status" :class="statusClass">
      <i></i>{{ statusText }}
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ world: Object, round: Object })
defineEmits(['back'])

const statusText = computed(() => ({
  PENDING: '等待开始',
  RUNNING: '角色依次回应中',
  COMPLETED: '本轮已完成',
  PARTIAL_FAILED: '部分角色未回应',
  FAILED: '本轮未完成'
})[props.round?.status] || '可以开始互动')

const statusClass = computed(() => `status-${(props.round?.status || 'ready').toLowerCase()}`)
</script>

<style lang="scss" scoped>
.interaction-header{width:min(1120px,100%);margin:auto;padding:20px 0 16px;display:grid;grid-template-columns:160px minmax(0,1fr) auto;align-items:center;gap:16px}
.back{justify-self:start;min-height:34px;padding:6px 12px;border:1px solid var(--world-border);border-radius:var(--world-radius-pill);color:var(--world-muted);font-size:12px;background:var(--world-surface)}
.back:hover{color:var(--world-ink);border-color:rgba(199,121,144,.36)}
.world-title{min-width:0}
.world-title span{color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);font-weight:600;letter-spacing:1.4px}
.world-title h1{margin:4px 0 2px;color:var(--world-ink);font-size:clamp(22px,2.6vw,28px);line-height:1.28;overflow-wrap:anywhere}
.world-title p{margin:0;color:var(--world-muted);font-size:12px;line-height:1.6;overflow-wrap:anywhere}
.round-status{display:flex;align-items:center;gap:7px;padding:6px 11px;border:1px solid var(--world-border);border-radius:var(--world-radius-pill);color:var(--world-muted);font-size:11.5px;font-weight:600;white-space:nowrap;background:var(--world-surface)}
.round-status i{width:7px;height:7px;border-radius:50%;background:var(--world-success)}
.status-pending,.status-running{color:var(--world-primary);background:rgba(244,219,227,.32)}
.status-pending i,.status-running i{background:var(--dream-rose);animation:pulse 1.4s infinite}
.status-completed{color:var(--world-success)}
.status-completed i{background:var(--world-success)}
.status-partial_failed{color:var(--world-warning);border-color:rgba(205,138,97,.24);background:var(--world-warning-soft)}
.status-partial_failed i{background:var(--dream-apricot)}
.status-failed{color:var(--world-danger);border-color:rgba(185,109,116,.24);background:var(--world-danger-soft)}
.status-failed i{background:var(--world-danger)}
@keyframes pulse{0%,100%{opacity:1}50%{opacity:.4}}
@media(max-width:700px){.interaction-header{grid-template-columns:1fr auto;gap:10px;padding:16px 0}.world-title{grid-column:1/-1;grid-row:2}.world-title h1{font-size:23px}.round-status{font-size:11px}}
@media(prefers-reduced-motion:reduce){.status-pending i,.status-running i{animation:none}.back{transition:none}}
@media(forced-colors:active){.back,.round-status{border:1px solid CanvasText}}
</style>
