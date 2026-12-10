<template>
  <section class="run-list" :aria-busy="loading">
    <header class="run-list__header">
      <div><span class="eyebrow">RECENT RUNS</span><h2>最近执行</h2></div>
      <button type="button" class="refresh-button" aria-label="重新加载 Agent Run 列表" :disabled="loading" @click="$emit('retry')">↻</button>
    </header>
    <div v-if="error" class="inline-error" role="alert"><span>{{ error }}</span><button type="button" @click="$emit('retry')">重试</button></div>
    <div v-loading="loading" class="run-list__body">
      <DreamEmptyState v-if="!loading && runs.length === 0" compact title="暂无执行记录" description="创建一个目标后，Agent 的执行记录会出现在这里。" />
      <button
        v-for="run in runs"
        :key="run.id"
        type="button"
        class="run-item"
        :class="{ 'is-active': selectedRunId === run.id }"
        :aria-pressed="selectedRunId === run.id"
        :aria-label="`选择 Agent Run ${run.id}：${summarizeAgentGoal(run.goal)}`"
        @click="$emit('select', run.id)"
      >
        <span class="run-item__top"><strong>执行 #{{ run.id }}</strong><span class="status" :data-tone="agentStatusPresentation(run.status).tone">{{ agentStatusPresentation(run.status).label }}</span></span>
        <span class="run-item__goal">{{ summarizeAgentGoal(run.goal) }}</span>
        <span v-if="run.linkedResource" class="run-item__linked">{{ describeAgentLinkedResource(run.linkedResource) }}</span>
        <span v-if="canShowResume(run)" class="resume-badge">可继续执行</span>
        <span class="run-item__meta"><span>{{ getRunRecoveryPresentation(run).label }} · {{ run.currentStep }} / {{ run.maxSteps }} 步</span><time>{{ formatAgentTime(run.updateTime || run.createTime) }}</time></span>
      </button>
    </div>
  </section>
</template>

<script setup>
import DreamEmptyState from '../ui/DreamEmptyState.vue'
import { agentStatusPresentation, canShowResume, describeAgentLinkedResource, formatAgentTime, getRunRecoveryPresentation, summarizeAgentGoal } from '../../utils/agentPresentation'

defineProps({
  runs: { type: Array, default: () => [] },
  selectedRunId: { type: Number, default: null },
  loading: Boolean,
  error: { type: String, default: '' }
})
defineEmits(['select', 'retry'])
</script>

<style lang="scss" scoped>
.run-list{height:100%;min-width:0;padding:16px;border:1px solid var(--app-border);border-radius:20px;background:var(--app-surface-elevated);box-shadow:var(--app-shadow-sm)}
.run-list__header,.run-item__top,.run-item__meta{display:flex;align-items:center;justify-content:space-between;gap:8px}
.run-list__header{margin-bottom:14px}
.eyebrow{color:var(--app-accent-primary-strong);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);font-weight:600;letter-spacing:1.3px}
.run-list h2{margin:4px 0 0;color:var(--app-text);font-family:var(--dream-font-display);font-size:18px;font-weight:600}
.refresh-button{width:34px;height:34px;border:1px solid var(--app-border);border-radius:50%;color:var(--app-accent-primary-strong);font-size:14px;background:var(--app-surface)}
.refresh-button:hover{border-color:rgba(199,121,144,.4);background:var(--app-surface-subtle)}
.refresh-button:focus-visible,.run-item:focus-visible,.inline-error button:focus-visible{outline:2px solid var(--app-accent-secondary);outline-offset:2px;box-shadow:var(--app-focus-ring)}
.run-list__body{min-height:120px;display:grid;align-content:start;gap:6px}
.run-item{position:relative;width:100%;min-width:0;padding:11px 12px;text-align:left;border:1px solid var(--app-border);border-radius:12px;color:var(--app-text);background:var(--app-surface);transition:background var(--app-motion-fast) var(--app-ease-standard),border-color var(--app-motion-fast) var(--app-ease-standard)}
.run-item:hover{border-color:rgba(199,121,144,.34);background:var(--app-surface-subtle)}
.run-item.is-active{border-color:rgba(199,121,144,.44);background:rgba(244,219,227,.28);box-shadow:inset 3px 0 0 var(--dream-rose)}
.run-item__top strong{color:var(--app-text);font-family:var(--dream-font-annotation);font-size:11.5px}
.run-item__goal{display:-webkit-box;overflow:hidden;margin:7px 0;color:var(--app-text-secondary);font-size:12.5px;line-height:1.5;overflow-wrap:anywhere;-webkit-box-orient:vertical;-webkit-line-clamp:2}
.run-item__meta{color:var(--app-text-muted);font-size:10.5px;line-height:1.5}
.run-item__linked{display:inline-block;max-width:100%;margin-bottom:6px;padding:2px 7px;border:1px solid rgba(199,121,144,.22);border-radius:var(--app-radius-pill);color:var(--app-accent-primary-strong);font-size:10px;font-weight:600;background:rgba(244,219,227,.28);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.run-item__meta span{min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.run-item__meta time{flex:0 0 auto}
.status{padding:3px 7px;border:1px solid var(--app-border);border-radius:var(--app-radius-pill);font-size:10px;font-weight:600;background:var(--app-surface-inset)}
.status[data-tone="running"]{color:var(--app-accent-primary);border-color:rgba(199,121,144,.24);background:rgba(244,219,227,.3)}
.status[data-tone="completed"]{color:var(--app-success);border-color:rgba(91,147,122,.2);background:var(--app-success-soft)}
.status[data-tone="failed"]{color:var(--app-danger);border-color:rgba(185,109,116,.22);background:var(--app-danger-soft)}
.status[data-tone="pending"]{color:var(--app-warning);border-color:rgba(205,138,97,.22);background:var(--app-warning-soft)}
.resume-badge{width:max-content;max-width:100%;margin-bottom:5px;padding:2px 7px;border:1px solid rgba(169,116,67,.18);border-radius:var(--app-radius-pill);color:var(--app-warning);font-size:10px;font-weight:600;background:var(--app-warning-soft)}
.inline-error{display:grid;gap:7px;margin-bottom:10px;padding:10px;border:1px solid rgba(185,109,116,.22);border-radius:10px;color:var(--app-danger);background:var(--app-danger-soft);font-size:11.5px;line-height:1.5}
.inline-error span{overflow-wrap:anywhere}
.inline-error button{width:max-content;color:var(--app-danger);font-weight:600}
@media(max-width:1120px){.run-list{border-radius:16px}}
@media(prefers-reduced-motion:reduce){.run-item{transition:none}}
@media(forced-colors:active){.run-list,.run-item{border:1px solid CanvasText}}
</style>
