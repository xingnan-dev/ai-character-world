<template>
  <div class="agent-page dream-module">
    <header class="agent-heading">
      <div><span class="eyebrow">GOAL-DRIVEN WORKSPACE</span><h1>Agent 工作台</h1><p>查看 Agent 如何使用上下文与只读工具完成目标。</p></div>
      <div class="heading-actions">
        <el-button class="mobile-runs" @click="runsDrawerOpen=true">最近执行</el-button>
        <el-button class="new-goal" type="primary" @click="openComposer">＋ 新建目标</el-button>
      </div>
    </header>

    <main v-if="agentStore.listLoading && agentStore.runs.length===0" class="page-state" v-loading="true" aria-live="polite"><p>正在加载执行记录…</p></main>
    <main v-else-if="agentStore.listError && agentStore.runs.length===0" class="page-state page-state--error" role="alert"><span class="state-mark">!</span><h2>无法加载 Agent 工作台</h2><p>{{ agentStore.listError }}</p><el-button @click="loadRuns">重试</el-button></main>
    <main v-else-if="agentStore.runs.length===0" class="page-state page-state--empty">
      <DreamEmptyState :title="AGENT_EMPTY_STATE.title" :description="AGENT_EMPTY_STATE.description" hint="Agent 会按目标自主规划步骤，并只调用可用的只读上下文工具。">
        <el-button type="primary" @click="openComposer">＋ 新建目标</el-button>
      </DreamEmptyState>
    </main>

    <main v-else class="workspace-grid">
      <aside class="runs-panel" aria-label="最近执行"><AgentRunList :runs="agentStore.runs" :selected-run-id="agentStore.selectedRunId" :loading="agentStore.listLoading" :error="agentStore.listError" @select="chooseRun" @retry="loadRuns" /></aside>
      <section class="workspace-panel" aria-label="执行详情" :aria-busy="agentStore.detailLoading">
        <div v-if="agentStore.detailError" class="detail-error" role="alert"><h2>无法加载执行记录</h2><p>{{ agentStore.detailError }}</p><el-button v-if="agentStore.selectedRunId" @click="retryDetail">重试</el-button></div>
        <div v-else-if="agentStore.detailLoading && !visibleRun" class="workspace-placeholder" v-loading="true"><p>正在加载执行详情…</p></div>
        <div v-else-if="visibleRun" class="run-overview">
          <div v-if="agentStore.pollingWarning" class="polling-warning" role="status"><span>连接暂时异常</span><p>{{ agentStore.pollingWarning }} 已保留最近一次成功状态。</p></div>
          <header class="run-header"><div><span class="eyebrow">RUN #{{ visibleRun.id }}</span><h2>{{ summarizeAgentGoal(visibleRun.goal,120) }}</h2></div><div class="run-state-actions"><span class="run-status" :data-tone="statusView.tone">{{ statusView.label }}</span><el-button v-if="resumeVisible" type="primary" :loading="agentStore.resumeLoading" :disabled="agentStore.resumeLoading" :aria-label="resumeLabel" @click="resumeSelectedRun">{{ resumeLabel }}</el-button></div></header>
          <section class="recovery-card" :data-tone="recoveryView.tone" role="status"><strong>{{ recoveryView.label }}</strong><p>{{ recoveryView.description }}</p></section>
          <section v-if="agentStore.resumeError" class="resume-error" role="alert"><strong>恢复执行请求失败</strong><p>{{ agentStore.resumeError }}</p><el-button v-if="resumeVisible" :loading="agentStore.resumeLoading" @click="resumeSelectedRun">重试恢复执行</el-button></section>
          <section class="goal-card"><span>目标</span><p>{{ visibleRun.goal }}</p><div v-if="visibleRun.linkedResource" class="goal-linked"><span class="linked-chip">{{ describeAgentLinkedResource(visibleRun.linkedResource) }}</span><small>关联对象仅用于提供上下文，不代表目标已经完成。</small></div></section>
          <dl class="run-facts"><div><dt>执行进度</dt><dd>{{ visibleRun.currentStep }} / {{ visibleRun.maxSteps }}</dd></div><div><dt>恢复状态</dt><dd>{{ agentRecoveryLabel(visibleRun.recoveryState) }}</dd></div><div><dt>创建时间</dt><dd>{{ formatAgentTime(visibleRun.createTime) }}</dd></div><div><dt>更新时间</dt><dd>{{ formatAgentTime(visibleRun.updateTime) }}</dd></div><div><dt>完成时间</dt><dd>{{ formatAgentTime(visibleRun.completionTime) }}</dd></div><div><dt>可恢复</dt><dd>{{ visibleRun.canResume ? '是' : '否' }}</dd></div></dl>
          <section v-if="visibleRun.status==='FAILED'" class="result-card result-card--error" aria-labelledby="run-failure-title"><span>执行失败</span><h3 id="run-failure-title">本次运行未完成</h3><strong>{{ visibleRun.lastErrorCode || 'AGENT_ERROR' }}</strong><p>{{ visibleRun.lastErrorMessage || '执行未能完成。' }}</p><small>更新于 {{ formatAgentTime(visibleRun.updateTime) }} · 结束于 {{ formatAgentTime(visibleRun.completionTime) }}</small><el-button v-if="failedStep" @click="viewFailedStep">查看失败步骤</el-button></section>
          <section v-else-if="visibleRun.status==='COMPLETED'" class="result-card final-result" aria-labelledby="final-result-title"><span class="completed-badge">运行结束</span><h3 id="final-result-title">运行结果</h3><AgentMarkdownResult v-if="finalPayload.kind==='text'" :value="finalPayload.formatted" /><AgentPayloadBlock v-else title="运行结果" :payload="finalPayload" /><small>运行结束于 {{ formatAgentTime(visibleRun.completionTime) }}。运行结束只表示执行结束，不代表目标一定达成。</small></section>
          <AgentStepTimeline :steps="visibleRun.steps" :selected-step-id="selectedStepId" @select="selectStep" />
          <el-button v-if="selectedStep" class="mobile-detail" @click="detailDrawerOpen=true">查看步骤详情</el-button>
        </div>
        <div v-else class="workspace-placeholder"><span class="state-mark" aria-hidden="true">↖</span><h2>选择一次执行</h2><p>从最近执行中选择一项，查看目标与当前状态。</p></div>
      </section>
      <aside class="detail-panel" aria-label="步骤详情"><AgentStepDetail :step="selectedStep" :run-final-result="visibleRun?.finalResult||''" /></aside>
    </main>

    <el-drawer v-model="runsDrawerOpen" append-to-body class="dream-module-drawer" title="最近执行" direction="ltr" size="min(88vw, 340px)"><AgentRunList :runs="agentStore.runs" :selected-run-id="agentStore.selectedRunId" :loading="agentStore.listLoading" :error="agentStore.listError" @select="chooseRun" @retry="loadRuns" /></el-drawer>
    <el-drawer v-model="detailDrawerOpen" append-to-body class="dream-module-drawer" title="步骤详情" direction="rtl" size="min(92vw, 420px)"><AgentStepDetail :step="selectedStep" :run-final-result="visibleRun?.finalResult||''" /></el-drawer>
    <el-dialog v-model="composerOpen" append-to-body class="dream-module-dialog" title="新建 Agent 目标" width="min(92vw, 620px)" :close-on-click-modal="!agentStore.createLoading" :close-on-press-escape="!agentStore.createLoading">
      <div class="goal-composer">
        <div class="resource-picker"><label>关联对象（可选）</label>
          <div v-if="selectedLinkedResource" class="linked-card"><div class="linked-main"><span class="linked-type">{{ selectedLinkedResource.typeLabel }}</span><strong>{{ selectedLinkedResource.name || '未命名对象' }}</strong><small>{{ selectedLinkedResource.descriptor }}</small></div><div class="linked-actions"><small>#{{ selectedLinkedResource.id }}</small><el-button link :disabled="agentStore.createLoading" @click="cancelResource">取消关联</el-button></div></div>
          <template v-else>
            <el-select v-model="resourceChoice" class="resource-select" placeholder="不关联对象，直接在目标中描述" clearable filterable :loading="resourceOptionsLoading" :disabled="agentStore.createLoading" @change="selectResource">
              <el-option-group label="角色"><el-option v-for="character in resourceOptions.characters" :key="`CHARACTER:${character.id}`" :label="linkedOptionLabel('CHARACTER',character)" :value="`CHARACTER:${character.id}`" /></el-option-group>
              <el-option-group label="世界"><el-option v-for="world in resourceOptions.worlds" :key="`WORLD:${world.id}`" :label="linkedOptionLabel('WORLD',world)" :value="`WORLD:${world.id}`" /></el-option-group>
            </el-select>
            <p class="resource-help">选择后 Agent 会直接使用该对象；也可以留空，在目标里写名称。</p>
            <p v-if="resourceLoadError" class="resource-error" role="status">{{ resourceLoadError }}</p>
          </template>
        </div>
        <label for="agent-goal">目标</label><el-input id="agent-goal" v-model="goalDraft" type="textarea" :rows="7" maxlength="4000" show-word-limit resize="vertical" placeholder="用自然语言描述你希望 Agent 完成的事，例如：介绍一下这个角色最近的经历" :disabled="agentStore.createLoading" @keydown.ctrl.enter.prevent="submitGoal" /><p class="composer-help">Agent 将根据目标自主选择可用的只读上下文工具，不需要填写工具名或内部 ID。</p><div v-if="agentStore.createError" class="composer-error" role="alert"><strong>创建请求未确认</strong><p>{{ agentStore.createError }}</p><small>目标与关联对象未改变时，可重试同一请求；重试会复用同一个请求 ID，避免创建重复 Run。</small></div>
      </div>
      <template #footer><div class="composer-actions"><el-button :disabled="agentStore.createLoading" @click="composerOpen=false">取消</el-button><el-button v-if="agentStore.createError&&retryMatchesDraft" type="primary" :loading="agentStore.createLoading" @click="retryGoal">重试同一请求</el-button><el-button v-else type="primary" :loading="agentStore.createLoading" :disabled="agentStore.createLoading" @click="submitGoal">开始执行</el-button></div></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import AgentRunList from '../components/agent/AgentRunList.vue'
import AgentStepTimeline from '../components/agent/AgentStepTimeline.vue'
import AgentStepDetail from '../components/agent/AgentStepDetail.vue'
import AgentPayloadBlock from '../components/agent/AgentPayloadBlock.vue'
import AgentMarkdownResult from '../components/agent/AgentMarkdownResult.vue'
import DreamEmptyState from '../components/ui/DreamEmptyState.vue'
import { ElMessage } from 'element-plus'
import { getCharacterById, getCharacterList } from '../api/character'
import { getWorldById, getWorldList } from '../api/world'
import { useAgentStore } from '../stores/agent'
import { AGENT_EMPTY_STATE, agentRecoveryLabel, agentStatusPresentation, canShowResume, chooseDefaultStep, describeAgentLinkedResource, finalResultPresentation, findFailedStep, formatAgentTime, getResumeLabel, getRunRecoveryPresentation, parseAgentRunId, shouldFollowLatestStep, summarizeAgentGoal } from '../utils/agentPresentation'

const route=useRoute(),router=useRouter(),agentStore=useAgentStore()
const runsDrawerOpen=ref(false),detailDrawerOpen=ref(false),composerOpen=ref(false),goalDraft=ref(''),selectedStepId=ref(null),followLatestStep=ref(true)
const resourceChoice=ref(''),selectedLinkedResource=ref(null),resourceOptions=ref({characters:[],worlds:[]}),resourceOptionsLoading=ref(false),resourceLoadError=ref('')
const visibleRun=computed(()=>agentStore.selectedRun?.id===agentStore.selectedRunId?agentStore.selectedRun:null)
const selectedStep=computed(()=>visibleRun.value?.steps.find(step=>step.id===selectedStepId.value)||null)
const statusView=computed(()=>agentStatusPresentation(visibleRun.value?.status))
const recoveryView=computed(()=>getRunRecoveryPresentation(visibleRun.value))
const resumeVisible=computed(()=>canShowResume(visibleRun.value))
const resumeLabel=computed(()=>getResumeLabel(visibleRun.value))
const failedStep=computed(()=>findFailedStep(visibleRun.value?.steps))
const finalPayload=computed(()=>finalResultPresentation(visibleRun.value?.finalResult))
const loadRuns=()=>agentStore.loadRuns().catch(()=>{})
const retryDetail=()=>agentStore.loadRun().catch(()=>{})
const chooseRun=async id=>{runsDrawerOpen.value=false;if(parseAgentRunId(route.query.runId)===id){await agentStore.selectRun(id).catch(()=>{});return}await router.replace({query:{...route.query,runId:String(id)}})}
const dataOf=response=>response?.data??response
const linkedOptionLabel=(type,item)=>type==='WORLD'
  ? `${item.name||'未命名世界'} · ${item.atmosphere||item.scene||'世界'}`
  : `${item.name||'未命名角色'} · ${item.identity||'角色'}`
const linkedFromItem=(type,item)=>({
  type,
  id:item.id,
  name:item.name||'',
  typeLabel:type==='WORLD'?'世界':'角色',
  descriptor:type==='WORLD'?(item.atmosphere||item.scene||'世界'):(item.identity||item.characterType||'角色')
})
const loadResourceOptions=async()=>{
  if(resourceOptionsLoading.value)return
  resourceOptionsLoading.value=true;resourceLoadError.value=''
  try{
    const [characterResponse,worldResponse]=await Promise.all([getCharacterList(),getWorldList()])
    resourceOptions.value={characters:dataOf(characterResponse)||[],worlds:dataOf(worldResponse)||[]}
  }catch(error){resourceLoadError.value=error?.message||'无法加载可选对象。仍可直接在目标中描述名称。'}
  finally{resourceOptionsLoading.value=false}
}
const selectResource=choice=>{
  if(!choice){cancelResource();return}
  const [type,rawId]=String(choice).split(':');const id=parseAgentRunId(rawId)
  if(!id){cancelResource();return}
  const item=type==='WORLD'
    ? resourceOptions.value.worlds.find(world=>world.id===id)
    : resourceOptions.value.characters.find(character=>character.id===id)
  if(!item){cancelResource();return}
  selectedLinkedResource.value=linkedFromItem(type,item)
  resourceChoice.value=choice
}
const cancelResource=()=>{selectedLinkedResource.value=null;resourceChoice.value=''}
const sameLinkedResource=(left,right)=> (left?.type||'')===(right?.type||'')&&(left?.id??null)===(right?.id??null)
const retryMatchesDraft=computed(()=>Boolean(agentStore.pendingRequestId)
  &&goalDraft.value.trim()===agentStore.pendingGoal
  &&sameLinkedResource(selectedLinkedResource.value,agentStore.pendingLinkedResource))
const openComposer=(linked=null)=>{
  const preset=linked&&typeof linked==='object'&&linked.id?linked:null
  agentStore.createError='';agentStore.pendingGoal='';agentStore.pendingRequestId='';agentStore.pendingLinkedResource=null
  goalDraft.value='';cancelResource()
  if(preset){selectedLinkedResource.value=preset;resourceChoice.value=`${preset.type}:${preset.id}`}
  composerOpen.value=true
  void loadResourceOptions()
}
const consumeDetailLink=async()=>{
  const characterId=parseAgentRunId(route.query.linkedCharacterId)
  const worldId=parseAgentRunId(route.query.linkedWorldId)
  if(!characterId&&!worldId)return
  const nextQuery={...route.query};delete nextQuery.linkedCharacterId;delete nextQuery.linkedWorldId
  await router.replace({query:nextQuery})
  void loadResourceOptions()
  try{
    if(characterId){const item=dataOf(await getCharacterById(characterId));openComposer(linkedFromItem('CHARACTER',item))}
    else{const item=dataOf(await getWorldById(worldId));openComposer(linkedFromItem('WORLD',item))}
  }catch{
    ElMessage.warning('带入的对象已不可用，请重新选择后再发起目标。')
    openComposer()
  }
}
const finishCreate=async run=>{if(!run)return;goalDraft.value='';composerOpen.value=false;cancelResource();await router.replace({query:{...route.query,runId:String(run.id)}})}
const submitGoal=async()=>{
  const linked=selectedLinkedResource.value?{type:selectedLinkedResource.value.type,id:selectedLinkedResource.value.id,name:selectedLinkedResource.value.name}:null
  try{await finishCreate(await agentStore.createRun(goalDraft.value,{linkedResource:linked}))}catch{}
}
const retryGoal=async()=>{try{await finishCreate(await agentStore.retryCreate())}catch{}}
const selectStep=id=>{selectedStepId.value=id;followLatestStep.value=shouldFollowLatestStep(id,visibleRun.value?.steps||[]);if(typeof window!=='undefined'&&window.matchMedia?.('(max-width: 760px)').matches)detailDrawerOpen.value=true}
const resumeSelectedRun=async()=>{const id=visibleRun.value?.id;if(!id||id!==agentStore.selectedRunId||!canShowResume(visibleRun.value))return;await agentStore.resumeRun(id).catch(()=>{})}
const viewFailedStep=()=>{if(failedStep.value)selectStep(failedStep.value.id)}

watch(()=>agentStore.selectedRunId,()=>{selectedStepId.value=null;followLatestStep.value=true})
watch(()=>visibleRun.value?.steps||[],(steps,previousSteps)=>{
  if(steps.length===0){selectedStepId.value=null;followLatestStep.value=true;return}
  const stillExists=steps.some(step=>step.id===selectedStepId.value)
  const wasFollowing=followLatestStep.value||(!stillExists&&shouldFollowLatestStep(selectedStepId.value,previousSteps||[]))
  if(!stillExists||wasFollowing){selectedStepId.value=chooseDefaultStep(steps)?.id??null;followLatestStep.value=true}
})

const syncRouteRun=async value=>{
  if(value==null||value===''){if(agentStore.selectedRunId) await agentStore.selectRun(agentStore.selectedRunId).catch(()=>{});return}
  const id=parseAgentRunId(value)
  if(id&&agentStore.selectedRunId===id&&agentStore.selectedRun?.id===id){agentStore.startPolling(id);return}
  await agentStore.selectRun(value).catch(()=>{})
}
watch(()=>route.query.runId,syncRouteRun)
onMounted(async()=>{agentStore.attachVisibility();await loadRuns();await syncRouteRun(route.query.runId);await consumeDetailLink()})
onUnmounted(()=>agentStore.disposePolling())
onBeforeRouteLeave(()=>agentStore.disposePolling())
</script>

<style lang="scss" scoped>
.agent-page{min-width:0;min-height:calc(100dvh - 74px);padding:clamp(20px,3vw,34px) max(24px,calc((100% - 1280px)/2)) 44px;color:var(--app-text);background:transparent}
.agent-heading{display:flex;align-items:flex-end;justify-content:space-between;gap:20px;margin-bottom:20px}
.eyebrow{color:var(--app-accent-primary-strong);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);font-weight:600;letter-spacing:1.4px}
.agent-heading h1{margin:6px 0 4px;color:var(--app-text);font-size:var(--app-type-page-title);line-height:1.24;letter-spacing:-.01em}
.agent-heading p,.workspace-placeholder p,.detail-placeholder p,.detail-placeholder small{color:var(--app-text-secondary);font-size:13px;line-height:1.7}
.agent-heading p{max-width:560px}
.heading-actions{display:flex;flex-wrap:wrap;gap:8px}
.mobile-runs,.mobile-detail{display:none}
.workspace-grid{min-width:0;min-height:620px;display:grid;grid-template-columns:280px minmax(0,1fr) 340px;gap:14px}
.runs-panel,.workspace-panel,.detail-panel{min-width:0}
.workspace-panel,.detail-panel{border:1px solid var(--app-border);border-radius:20px;background:var(--app-surface-elevated);box-shadow:var(--app-shadow-sm)}
.workspace-panel{padding:clamp(18px,2.4vw,24px)}
.detail-panel{padding:18px}
.run-header{display:flex;align-items:flex-start;justify-content:space-between;gap:16px}
.run-header h2{max-width:700px;margin-top:6px;color:var(--app-text);font-family:var(--dream-font-display);font-size:22px;font-weight:600;line-height:1.4;overflow-wrap:anywhere}
.run-state-actions{display:flex;align-items:center;justify-content:flex-end;flex-wrap:wrap;gap:8px;flex:0 0 auto}
.run-status{position:relative;flex:0 0 auto;padding:5px 10px 5px 22px;border:1px solid var(--app-border);border-radius:var(--app-radius-pill);color:var(--app-text-secondary);font-size:11.5px;font-weight:600;background:var(--app-surface)}
.run-status::before{content:"";position:absolute;left:9px;top:50%;width:6px;height:6px;border-radius:50%;background:currentColor;transform:translateY(-50%)}
.run-status[data-tone="running"]{color:var(--app-accent-primary);border-color:rgba(199,121,144,.26);background:rgba(244,219,227,.32)}
.run-status[data-tone="completed"]{color:var(--app-success);border-color:rgba(91,147,122,.22);background:var(--app-success-soft)}
.run-status[data-tone="failed"]{color:var(--app-danger);border-color:rgba(185,109,116,.24);background:var(--app-danger-soft)}
.run-status[data-tone="pending"]{color:var(--app-warning);border-color:rgba(205,138,97,.24);background:var(--app-warning-soft)}
.goal-card,.result-card,.recovery-card,.resume-error{margin-top:16px;padding:16px 18px;border:1px solid var(--app-border);border-radius:14px;background:var(--app-surface-inset)}
.goal-card span,.result-card span{display:block;margin-bottom:7px;color:var(--app-text-muted);font-family:var(--dream-font-annotation);font-size:10.5px;font-weight:700;text-transform:uppercase;letter-spacing:.08em}
.goal-card p,.result-card p{margin:0;color:var(--app-text);font-size:13px;line-height:1.7;white-space:pre-wrap;overflow-wrap:anywhere}
.run-facts{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;margin-top:12px}
.run-facts div{min-width:0;padding:11px 12px;border:1px solid var(--app-border);border-radius:var(--app-radius-sm);background:var(--app-surface-inset)}
.run-facts dt{margin-bottom:4px;color:var(--app-text-muted);font-size:11px}
.run-facts dd{margin:0;overflow:hidden;color:var(--app-text);font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}
.result-card--error{border-color:rgba(185,109,116,.26);color:var(--app-danger);background:var(--app-danger-soft)}
.result-card--error strong{display:block;margin-bottom:7px;font-family:var(--dream-font-mono);font-size:12px;overflow-wrap:anywhere}
.polling-warning{margin-bottom:14px;padding:10px 13px;border:1px solid rgba(205,138,97,.26);border-radius:12px;color:var(--app-warning);background:var(--app-warning-soft);font-size:12px;line-height:1.65}
.polling-warning span{font-weight:700}
.polling-warning p{margin:2px 0 0}
.workspace-placeholder,.detail-placeholder,.page-state{display:grid;place-content:center;justify-items:center;gap:9px;text-align:center}
.workspace-placeholder,.detail-placeholder{min-height:420px}
.detail-placeholder{min-height:100%}
.detail-symbol,.state-mark{width:52px;height:52px;display:grid;place-items:center;border:1px solid rgba(199,121,144,.24);border-radius:50%;color:var(--app-accent-primary);font-size:22px;background:rgba(244,219,227,.32)}
.detail-placeholder h2,.workspace-placeholder h2,.page-state h2{margin:0;color:var(--app-text);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.workspace-placeholder p,.detail-placeholder p,.detail-placeholder small{max-width:280px;margin:0;font-size:12.5px}
.detail-error{padding:20px;border:1px solid rgba(185,109,116,.24);border-radius:14px;color:var(--app-danger);background:var(--app-danger-soft)}
.detail-error h2{font-size:18px}
.detail-error p{margin:6px 0 12px;line-height:1.6;overflow-wrap:anywhere}
.page-state{width:min(720px,100%);min-height:460px;margin:20px auto;padding:32px;border:1px solid var(--app-border);border-radius:20px;background:var(--app-surface-elevated);box-shadow:var(--app-shadow-sm)}
.page-state p{max-width:520px;margin:0;color:var(--app-text-secondary);line-height:1.65}
.page-state--empty{display:block;width:min(1120px,100%);min-height:0;margin:20px auto;padding:0;border:0;background:transparent;box-shadow:none}
.page-state--empty .dream-empty-state{width:100%;text-align:left}
.page-state--error .state-mark{color:var(--app-danger);border-color:rgba(185,109,116,.24);background:var(--app-danger-soft)}
.goal-composer label{display:block;margin-bottom:7px;color:var(--app-text);font-size:12.5px;font-weight:600}
.resource-picker{margin-bottom:16px}
.resource-picker label{display:block;margin-bottom:7px;color:var(--app-text);font-size:12.5px;font-weight:600}
.resource-select{width:100%}
.resource-help{margin:6px 0 0;color:var(--app-text-secondary);font-size:12px;line-height:1.65}
.resource-error{margin:6px 0 0;color:var(--app-danger);font-size:12px;line-height:1.6}
.linked-card{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:11px 13px;border:1px solid rgba(199,121,144,.26);border-radius:12px;background:rgba(244,219,227,.28)}
.linked-main{min-width:0;display:flex;align-items:baseline;flex-wrap:wrap;gap:6px 9px}
.linked-type{flex:0 0 auto;padding:2px 8px;border:1px solid rgba(199,121,144,.28);border-radius:var(--app-radius-pill);color:var(--app-accent-primary-strong);font-size:11px;font-weight:600;background:var(--app-surface)}
.linked-main strong{min-width:0;color:var(--app-text);font-size:13px;overflow-wrap:anywhere}
.linked-main small{flex-basis:100%;color:var(--app-text-secondary);font-size:11.5px;line-height:1.5;overflow-wrap:anywhere}
.linked-actions{flex:0 0 auto;display:flex;align-items:center;gap:8px}
.linked-actions small{color:var(--app-text-muted);font-size:11px;font-family:var(--dream-font-mono)}
.linked-actions :deep(.el-button){margin-left:0}
.goal-linked{display:flex;align-items:center;flex-wrap:wrap;gap:6px 10px;margin-top:10px}
.linked-chip{padding:3px 9px;border:1px solid rgba(199,121,144,.26);border-radius:var(--app-radius-pill);color:var(--app-accent-primary-strong);font-size:11.5px;font-weight:600;background:rgba(244,219,227,.3)}
.goal-linked small{color:var(--app-text-secondary);font-size:11.5px;line-height:1.5}
.goal-composer :deep(.el-textarea__inner){color:var(--app-text);line-height:1.7;background:var(--app-surface);box-shadow:0 0 0 1px var(--app-border-strong) inset}
.composer-help{margin:8px 0 0;color:var(--app-text-secondary);font-size:12px;line-height:1.7}
.composer-error{margin-top:14px;padding:12px 13px;border:1px solid rgba(185,109,116,.24);border-radius:12px;color:var(--app-danger);background:var(--app-danger-soft);font-size:12px;line-height:1.6}
.composer-error strong{font-size:12.5px}
.composer-error p{margin:3px 0}
.composer-error small{display:block;color:var(--app-text-secondary)}
.composer-actions{display:flex;justify-content:flex-end;gap:8px}
.recovery-card strong{display:block;margin-bottom:3px;font-size:12.5px}
.recovery-card p,.resume-error p{margin:0;color:var(--app-text-secondary);font-size:12px;line-height:1.65;white-space:pre-wrap;overflow-wrap:anywhere}
.recovery-card[data-tone="recoverable"]{border-color:rgba(205,138,97,.26);background:var(--app-warning-soft)}
.recovery-card[data-tone="running"]{border-color:rgba(199,121,144,.22);background:rgba(244,219,227,.28)}
.resume-error{color:var(--app-danger);border-color:rgba(185,109,116,.24);background:var(--app-danger-soft)}
.resume-error strong{display:block}
.resume-error p{margin:4px 0 9px}
.final-result{display:grid;gap:9px}
.final-result h3,.result-card--error h3{margin:0;color:var(--app-text);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.final-result small,.result-card--error small{color:var(--app-text-muted);font-size:11px}
.completed-badge{width:max-content!important;margin:0!important;padding:3px 8px;border:1px solid rgba(91,147,122,.22);border-radius:var(--app-radius-pill);color:var(--app-success)!important;background:var(--app-success-soft)}
.result-card--error .el-button{width:max-content;margin-top:10px}
@media(max-width:1120px){.mobile-runs{display:inline-flex}.workspace-grid{grid-template-columns:minmax(0,1fr) 320px}.runs-panel{display:none}}
@media(max-width:760px){.agent-page{min-height:calc(100dvh - 112px);padding:20px 16px 36px}.agent-heading{align-items:flex-start;flex-direction:column;gap:14px}.agent-heading h1{font-size:clamp(28px,8.4vw,32px)}.heading-actions{width:100%;flex-wrap:wrap}.workspace-grid{min-height:520px;grid-template-columns:1fr}.workspace-panel{padding:16px}.detail-panel{display:none}.run-facts{grid-template-columns:repeat(2,minmax(0,1fr))}.run-header{align-items:flex-start;flex-direction:column}.run-state-actions{justify-content:flex-start}.mobile-detail{display:inline-flex;margin-top:16px}.page-state{min-height:360px;margin:0;padding:20px}.page-state--empty{padding:0}.agent-heading :deep(.el-button)+.agent-heading :deep(.el-button){margin-left:0}.heading-actions :deep(.el-button){flex:1 1 auto;margin-left:0}}
@media(max-width:430px){.run-facts{grid-template-columns:1fr}.goal-card,.result-card,.recovery-card{padding:13px 14px}}
@media(prefers-reduced-motion:reduce){.run-status[data-tone="running"]{animation:none}.workspace-panel,.detail-panel,.run-item,.step-card{transition:none!important;scroll-behavior:auto!important}}
@media(forced-colors:active){.workspace-panel,.detail-panel,.goal-card,.result-card,.recovery-card,.page-state{border:1px solid CanvasText}}
</style>
