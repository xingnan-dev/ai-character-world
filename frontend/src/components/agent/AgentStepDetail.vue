<template>
  <section v-if="detail" class="step-detail" :data-kind="detail.kind" :data-tool="detail.toolName || undefined">
    <header class="detail-header"><div><span class="eyebrow">STEP {{ step.stepNumber }}</span><h2>{{ detail.presentation.label }}</h2></div><span class="phase">{{ detail.presentation.phase }}</span></header>
    <section v-if="detail.kind==='duplicate'" class="guard-note"><strong>Reused Previous Result</strong><p>The same completed tool call had already succeeded, so the Agent reused the existing result instead of executing it again.</p></section>
    <section v-if="detail.kind==='failed'" class="failure-note"><strong>Step Failed</strong><span>{{ detail.errorCode || 'STEP_ERROR' }}</span><p>{{ detail.errorMessage || 'The step could not be completed.' }}</p></section>
    <section class="detail-section"><h3>Decision Summary</h3><p>{{ detail.decisionSummary }}</p></section>
    <section v-if="detail.toolName" class="detail-section tool-section"><div class="section-heading"><h3>Tool</h3><span>Read-only</span></div><strong>{{ detail.tool.label }}</strong><code>{{ detail.toolName }}</code><p>{{ detail.tool.description }}</p></section>
    <AgentPayloadBlock v-if="detail.toolName" title="Arguments" :payload="detail.arguments" />
    <section v-if="detail.waitingForResult" class="waiting-result" role="status"><strong>Tool in progress</strong><p>Waiting for tool result.</p></section>
    <AgentPayloadBlock v-else-if="detail.kind==='tool'||detail.kind==='duplicate'||detail.kind==='final'" :title="detail.resultLabel" :payload="detail.result" />
    <section class="detail-section metadata"><h3>Execution Metadata</h3><dl><div><dt>Attempt</dt><dd>{{ detail.attemptSummary }}</dd></div><div><dt>Tool attempts</dt><dd>{{ detail.toolAttemptCount }}</dd></div><div><dt>Retries</dt><dd>{{ detail.retryCount }}</dd></div><div v-if="detail.toolCallId"><dt>Tool call ID</dt><dd class="technical">{{ detail.toolCallId }}</dd></div><div><dt>Created</dt><dd>{{ formatAgentTime(detail.createTime) }}</dd></div><div><dt>Updated</dt><dd>{{ formatAgentTime(detail.updateTime) }}</dd></div><div><dt>Completed</dt><dd>{{ formatAgentTime(detail.completionTime) }}</dd></div></dl></section>
  </section>
  <section v-else class="detail-empty"><DreamEmptyState compact title="选择执行步骤" description="从时间线选择一个步骤，查看决策摘要、工具参数、observation 与结果。" hint="可使用方向键在步骤之间移动。" /></section>
</template>

<script setup>
import { computed } from 'vue'
import AgentPayloadBlock from './AgentPayloadBlock.vue'
import DreamEmptyState from '../ui/DreamEmptyState.vue'
import { buildAgentStepDetail, formatAgentTime } from '../../utils/agentPresentation'
const props=defineProps({step:{type:Object,default:null},runFinalResult:{type:String,default:''}})
const detail=computed(()=>buildAgentStepDetail(props.step,props.runFinalResult))
</script>

<style lang="scss" scoped>
.step-detail{min-width:0;display:grid;gap:11px}
.detail-header,.section-heading{display:flex;align-items:flex-start;justify-content:space-between;gap:9px}
.eyebrow{color:var(--app-accent-primary-strong);font-family:var(--dream-font-annotation);font-size:10.5px;font-weight:600;letter-spacing:1.2px}
.detail-header h2{margin:5px 0 0;color:var(--app-text);font-family:var(--dream-font-display);font-size:19px;font-weight:600;line-height:1.4}
.phase,.section-heading span{flex:0 0 auto;padding:3px 8px;border:1px solid rgba(199,121,144,.2);border-radius:var(--app-radius-pill);color:var(--app-accent-primary);font-size:10px;font-weight:600;background:rgba(244,219,227,.28)}
.detail-section,.guard-note,.failure-note,.waiting-result{min-width:0;padding:12px 13px;border:1px solid var(--app-border);border-radius:12px;background:var(--app-surface)}
.detail-section h3{margin:0 0 7px;color:var(--app-text);font-family:var(--dream-font-display);font-size:14px;font-weight:600}
.detail-section p,.guard-note p,.failure-note p,.waiting-result p{overflow-wrap:anywhere;line-height:1.65;color:var(--app-text-secondary);font-size:12px;white-space:pre-wrap}
.guard-note{border-color:rgba(91,147,122,.22);background:var(--app-success-soft)}
.guard-note strong{color:var(--app-success);font-size:12.5px}
.guard-note p{color:var(--app-text-secondary)}
.failure-note{border-color:rgba(185,109,116,.24);background:var(--app-danger-soft)}
.failure-note strong,.failure-note span{display:block;color:var(--app-danger)}
.failure-note strong{font-size:12.5px}
.failure-note span{margin:4px 0;font-family:var(--dream-font-mono);font-size:11.5px;overflow-wrap:anywhere}
.waiting-result{color:var(--app-accent-primary);background:rgba(244,219,227,.26)}
.waiting-result strong{font-size:12.5px}
.waiting-result p{margin-top:2px}
.tool-section strong,.tool-section code{display:block}
.tool-section strong{margin-top:5px;color:var(--app-text);font-size:13px}
.tool-section code{margin:4px 0 7px;color:var(--app-accent-primary-strong);font-family:var(--dream-font-mono);font-size:11px;overflow-wrap:anywhere}
.tool-section p{margin:0}
.metadata dl{display:grid;gap:6px;margin:0}
.metadata dl div{min-width:0;display:grid;grid-template-columns:92px minmax(0,1fr);gap:8px}
.metadata dt{color:var(--app-text-muted);font-size:11px;line-height:1.5}
.metadata dd{min-width:0;margin:0;color:var(--app-text);font-size:11.5px;line-height:1.5;overflow-wrap:anywhere}
.technical{font-family:var(--dream-font-mono)!important;font-size:10.5px!important;color:var(--app-text-secondary)!important}
@media(max-width:600px){.detail-header h2{font-size:17px}.metadata dl div{grid-template-columns:80px minmax(0,1fr)}}
@media(forced-colors:active){.detail-section,.guard-note,.failure-note,.waiting-result{border:1px solid CanvasText}}
</style>
