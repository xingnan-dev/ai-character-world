<template>
  <section class="step-timeline" aria-label="Agent Step Timeline">
    <header class="timeline-header"><div><span class="eyebrow">STEP TIMELINE</span><h3>Execution Timeline</h3></div><span>{{ orderedSteps.length }} steps</span></header>
    <DreamEmptyState v-if="orderedSteps.length===0" compact title="等待第一步决策" description="Agent 正在准备第一次决策，状态会自动更新。" />
    <ol v-else class="timeline-list" role="listbox" aria-label="Execution steps">
      <li v-for="(step,index) in orderedSteps" :key="step.id || step.stepNumber" class="timeline-node">
        <button
          :ref="element=>setButtonRef(element,index)"
          type="button"
          class="step-card"
          :class="{ 'is-active': selectedStepId===step.id }"
          :data-decision="step.decisionType || 'PENDING'"
          :data-tool="step.toolName || undefined"
          role="option"
          :aria-selected="selectedStepId===step.id"
          :aria-current="selectedStepId===step.id?'step':undefined"
          @click="selectStep(step)"
          @keydown="handleKeydown($event,index)"
        >
          <span class="node-marker" :data-tone="getStepPresentation(step).tone" aria-hidden="true">{{ nodeSymbol(step) }}</span>
          <span class="step-content"><span class="step-heading"><strong>Step {{ step.stepNumber }}</strong><span class="phase">{{ getStepPresentation(step).phase }}</span><span class="status" :data-tone="getStepPresentation(step).tone">{{ getStepPresentation(step).label }}</span></span><span class="decision-type">{{ step.decisionType || 'Decision pending' }}</span><span class="summary"><b>Decision Summary</b>{{ summarize(step.decisionSummary) }}</span><span v-if="step.toolName" class="tool-name">{{ getToolPresentation(step.toolName).label }} <small>{{ step.toolName }}</small></span><time>{{ formatAgentTime(step.updateTime || step.createTime) }}</time></span>
        </button>
      </li>
    </ol>
  </section>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import DreamEmptyState from '../ui/DreamEmptyState.vue'
import { formatAgentTime, getStepPresentation, getToolPresentation, summarizeAgentGoal } from '../../utils/agentPresentation'

const props=defineProps({steps:{type:Array,default:()=>[]},selectedStepId:{type:Number,default:null}})
const emit=defineEmits(['select'])
const buttonRefs=ref([])
const orderedSteps=computed(()=>[...props.steps].sort((a,b)=>a.stepNumber-b.stepNumber))
const summarize=value=>summarizeAgentGoal(value||'No decision summary available yet.',110)
const nodeSymbol=step=>step.decisionType==='FINAL'?'✦':step.decisionType==='DUPLICATE_TOOL_CALL'?'◎':step.status==='TOOL_RUNNING'?'◉':step.decisionType==='TOOL_CALL'?'◇':'●'
const setButtonRef=(element,index)=>{if(element)buttonRefs.value[index]=element}
const selectStep=step=>emit('select',step.id)
const focusAt=async index=>{const bounded=Math.max(0,Math.min(index,orderedSteps.value.length-1));const step=orderedSteps.value[bounded];if(!step)return;selectStep(step);await nextTick();buttonRefs.value[bounded]?.focus()}
const handleKeydown=(event,index)=>{if(event.key==='ArrowDown'||event.key==='ArrowRight'){event.preventDefault();void focusAt(index+1)}else if(event.key==='ArrowUp'||event.key==='ArrowLeft'){event.preventDefault();void focusAt(index-1)}else if(event.key==='Home'){event.preventDefault();void focusAt(0)}else if(event.key==='End'){event.preventDefault();void focusAt(orderedSteps.value.length-1)}}
</script>

<style lang="scss" scoped>
.step-timeline{margin-top:16px;padding:16px;border:1px solid var(--app-border);border-radius:14px;background:var(--app-surface-inset)}
.timeline-header,.step-heading{display:flex;align-items:center;gap:8px}
.timeline-header{justify-content:space-between;margin-bottom:13px}
.timeline-header h3{margin:4px 0 0;color:var(--app-text);font-family:var(--dream-font-display);font-size:17px;font-weight:600}
.timeline-header>span{color:var(--app-text-muted);font-size:11px}
.eyebrow{color:var(--app-accent-primary-strong);font-family:var(--dream-font-annotation);font-size:10.5px;font-weight:600;letter-spacing:1.2px}
.timeline-list{display:grid;gap:7px}
.timeline-node{position:relative;padding-left:10px}
.timeline-node:not(:last-child):before{content:"";position:absolute;top:32px;bottom:-14px;left:23px;width:1px;background:var(--app-border)}
.step-card{position:relative;width:100%;min-width:0;display:grid;grid-template-columns:36px minmax(0,1fr);gap:10px;padding:11px;text-align:left;border:1px solid var(--app-border);border-radius:12px;color:var(--app-text);background:var(--app-surface);transition:background var(--app-motion-fast) var(--app-ease-standard),border-color var(--app-motion-fast) var(--app-ease-standard)}
.step-card:hover{border-color:rgba(199,121,144,.34);background:var(--app-surface-subtle)}
.step-card.is-active{border-color:rgba(199,121,144,.44);background:rgba(244,219,227,.26);box-shadow:inset 3px 0 0 var(--dream-rose)}
.step-card:focus-visible{outline:2px solid var(--app-accent-secondary);outline-offset:2px;box-shadow:var(--app-focus-ring)}
.node-marker{position:relative;z-index:1;width:32px;height:32px;display:grid;place-items:center;border:1px solid var(--app-border-strong);border-radius:50%;color:var(--app-text-secondary);font-size:14px;font-weight:600;background:var(--app-surface)}
.node-marker[data-tone="running"],.node-marker[data-tone="decided"]{border-color:rgba(199,121,144,.42);color:var(--app-accent-primary);background:rgba(244,219,227,.32)}
.node-marker[data-tone="completed"],.node-marker[data-tone="reused"]{border-color:rgba(91,147,122,.34);color:var(--app-success);background:var(--app-success-soft)}
.node-marker[data-tone="failed"]{border-color:rgba(185,109,116,.36);color:var(--app-danger);background:var(--app-danger-soft)}
.step-content{min-width:0;display:grid;gap:5px}
.step-heading{flex-wrap:wrap}
.step-heading strong{color:var(--app-text);font-family:var(--dream-font-annotation);font-size:11.5px}
.phase,.status,.decision-type{width:max-content;max-width:100%;padding:2px 7px;border:1px solid var(--app-border);border-radius:var(--app-radius-pill);color:var(--app-text-secondary);font-size:10px;font-weight:600;background:var(--app-surface)}
.status[data-tone="failed"]{color:var(--app-danger);border-color:rgba(185,109,116,.2);background:var(--app-danger-soft)}
.status[data-tone="completed"],.status[data-tone="reused"]{color:var(--app-success);border-color:rgba(91,147,122,.2);background:var(--app-success-soft)}
.status[data-tone="running"],.status[data-tone="decided"]{color:var(--app-accent-primary);border-color:rgba(199,121,144,.22);background:rgba(244,219,227,.3)}
.decision-type{color:var(--app-text-secondary)}
.summary{min-width:0;display:flex;gap:6px;color:var(--app-text-secondary);font-size:12px;line-height:1.55;overflow-wrap:anywhere}
.summary b{flex:0 0 auto;color:var(--app-text);font-size:11px}
.tool-name{color:var(--app-accent-primary-strong);font-size:12px;font-weight:600;overflow-wrap:anywhere}
.tool-name small{margin-left:4px;color:var(--app-text-muted);font-family:var(--dream-font-mono);font-size:10.5px;font-weight:400}
.step-content time{color:var(--app-text-muted);font-size:10.5px}
@media(max-width:600px){.step-timeline{padding:12px}.timeline-node{padding-left:0}.timeline-node:not(:last-child):before{left:15px}.step-card{grid-template-columns:32px minmax(0,1fr);padding:10px}.summary{display:grid;gap:2px}.phase,.status,.decision-type{font-size:9.5px}}
@media(prefers-reduced-motion:reduce){.step-card{transition:none}}
@media(forced-colors:active){.step-timeline,.step-card{border:1px solid CanvasText}}
</style>
