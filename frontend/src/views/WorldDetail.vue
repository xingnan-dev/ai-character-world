<template>
  <div class="detail-page dream-module">
    <header class="page-header"><button @click="router.push('/worlds')">← 返回世界列表</button><div class="header-actions"><el-button v-if="world && !editing" @click="handToAgent">交给 Agent</el-button><el-button v-if="world && !editing" @click="startEditing">编辑世界</el-button><el-button type="primary" :disabled="!world" @click="enterWorld">进入世界</el-button></div></header>
    <main v-loading="worldStore.loading">
      <div v-if="worldStore.error && !world" class="state-card"><p>{{ worldStore.error }}</p><el-button @click="load">重新加载</el-button></div>
      <DreamEmptyState v-else-if="!worldStore.loading && !world" title="世界不存在或已被删除" description="这个世界可能已经结束，或者链接已经失效。" hint="回到世界列表，继续探索其他宇宙。">
        <el-button type="primary" @click="router.push('/worlds')">返回世界列表</el-button>
      </DreamEmptyState>
      <template v-else-if="world">
        <section v-if="!editing" class="hero-card" :class="accentForWorld(world.id)"><div class="hero-orbit" aria-hidden="true"></div><span class="eyebrow"><DuskStar :size="14" tone="rose" /> WORLD PROFILE</span><h1>{{ world.name }}</h1><div class="chips"><span>{{ world.atmosphere || '未设置氛围' }}</span><span>{{ world.scene || '未设置场景' }}</span></div><div class="semantic-grid"><article><b>世界背景</b><p>{{ world.background || '未设置' }}</p></article><article><b>世界规则</b><p>{{ world.rules || '未设置' }}</p></article></div><p v-if="world.sourceDescription" class="source">最初的想法：{{ world.sourceDescription }}</p></section>
        <el-form v-else ref="formRef" :model="form" :rules="rules" label-position="top" class="edit-card">
          <h2>编辑世界语义</h2><el-form-item label="世界名称" prop="name"><el-input v-model="form.name" maxlength="100" /></el-form-item><div class="two-columns"><el-form-item label="氛围"><el-input v-model="form.atmosphere" maxlength="500" /></el-form-item><el-form-item label="场景"><el-input v-model="form.scene" maxlength="1000" /></el-form-item></div><el-form-item label="背景"><el-input v-model="form.background" type="textarea" :rows="4" maxlength="2000" /></el-form-item><el-form-item label="规则"><el-input v-model="form.rules" type="textarea" :rows="4" maxlength="2000" /></el-form-item><div class="edit-actions"><el-button @click="editing=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveWorld">保存</el-button></div>
        </el-form>

        <section class="cast-card"><div class="cast-heading"><div><span class="eyebrow">CAST ORDER</span><h2>参与角色</h2></div><el-button v-if="!world.participantsLocked && !editingRoster" @click="startRosterEdit">替换阵容</el-button></div><el-alert v-if="world.participantsLocked" title="已有互动记录，角色阵容已冻结；世界语义仍可编辑。" type="warning" :closable="false" show-icon />
          <WorldRosterEditor v-if="editingRoster" v-model="selectedCharacters" :characters="characters" />
          <div v-else class="snapshot-list"><article v-for="(participant, index) in visibleWorldParticipants(world)" :key="participant.id"><span class="order">{{ index + 1 }}</span><span class="avatar" :style="{background:participant.character?.avatarColor||'#b97b90'}">{{ participant.character?.name?.charAt(0)||'角' }}</span><div><h3>{{ participant.character?.name || '未知角色' }}</h3><p>{{ snapshotSummary(participant.character) }}</p></div></article></div>
          <div v-if="editingRoster" class="edit-actions"><el-button @click="editingRoster=false">取消</el-button><el-button type="primary" :loading="savingRoster" :disabled="selectedCharacters.length<2||selectedCharacters.length>4" @click="saveRoster">保存阵容</el-button></div>
        </section>
      </template>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCharacterList } from '../api/character'
import { setWorldUserCharacter } from '../api/world'
import { useUserStore } from '../stores/user'
import { useWorldStore } from '../stores/world'
import WorldRosterEditor from '../components/world/WorldRosterEditor.vue'
import DreamEmptyState from '../components/ui/DreamEmptyState.vue'
import DuskStar from '../components/ui/DuskStar.vue'
import { accentForWorld, buildParticipantPayload, buildWorldSemanticPayload, createWorldForm, eligibleAiCharacters, snapshotSummary, visibleWorldParticipants } from '../utils/worldBuilder'
import { worldInteractionLocation } from '../utils/worldNavigation'
const route=useRoute();const router=useRouter();const worldStore=useWorldStore();const userStore=useUserStore();const world=computed(()=>worldStore.currentWorld)
const editing=ref(false),editingRoster=ref(false),saving=ref(false),savingRoster=ref(false),formRef=ref(null);const form=reactive(createWorldForm());const characters=ref([]),selectedCharacters=ref([]);const rules={name:[{required:true,message:'请输入世界名称',trigger:'blur'}]}
function worldId(){const id=Number(route.params.worldId);return Number.isSafeInteger(id)&&id>0?id:null}
function handToAgent(){const id=worldId();if(!id){ElMessage.error('当前世界不可用，无法交给 Agent。');return}router.push({path:'/agent',query:{linkedWorldId:String(id)}})}
async function load(){const id=worldId();if(!id){worldStore.error='无效的World ID';return}try{await worldStore.loadDetail(id)}catch(error){console.error('Load world failed:',error)}}
function startEditing(){Object.assign(form,createWorldForm(world.value));editing.value=true}
async function saveWorld(){const valid=await formRef.value?.validate().catch(()=>false);if(!valid||saving.value)return;saving.value=true;try{await worldStore.update(worldId(),buildWorldSemanticPayload({...form,sourceDescription:world.value.sourceDescription}));editing.value=false;ElMessage.success('世界设定已更新')}catch(error){console.error('Update world failed:',error)}finally{saving.value=false}}
async function startRosterEdit(){if(world.value.participantsLocked)return;try{const response=await getCharacterList('AI');characters.value=eligibleAiCharacters(response.data||response);const byId=new Map(characters.value.map(item=>[item.id,item]));selectedCharacters.value=world.value.participants.map(item=>byId.get(item.sourceCharacterId)).filter(Boolean);editingRoster.value=true}catch(error){console.error('Load characters failed:',error)}}
async function saveRoster(){if(savingRoster.value)return;savingRoster.value=true;try{await worldStore.replaceParticipants(worldId(),buildParticipantPayload(selectedCharacters.value));editingRoster.value=false;ElMessage.success('角色阵容已更新')}catch(error){console.error('Replace roster failed:',error)}finally{savingRoster.value=false}}
async function enterWorld(){const characterId=userStore.userInfo.currentUserCharacterId;if(!characterId){ElMessage.warning('请先在角色页面设置当前USER Character身份');router.push('/characters');return}try{if(world.value?.userCharacterId!==characterId)await setWorldUserCharacter(worldId(),characterId);const location=worldInteractionLocation(route.params.worldId);if(location)router.push(location)}catch(error){ElMessage.error(error.message||'绑定世界用户身份失败')}}
watch(()=>route.params.worldId,()=>{editing.value=false;editingRoster.value=false;worldStore.error='';load()})
onMounted(()=>{worldStore.clearTransient();userStore.getUserInfoAction();load()});onUnmounted(()=>{worldStore.clearTransient()})
</script>

<style lang="scss" scoped>
.detail-page{min-width:0;min-height:100%;padding:clamp(20px,3vw,34px) 24px 48px;color:var(--world-ink);background:transparent}
.page-header,main{width:min(1040px,100%);margin:auto}
.page-header{display:flex;justify-content:space-between;align-items:flex-start;gap:12px;padding:0 0 18px}
.page-header>button{min-height:34px;padding:6px 12px;border:1px solid var(--world-border);border-radius:var(--world-radius-pill);color:var(--world-muted);font-size:12px;background:var(--world-surface)}
.page-header>button:hover{color:var(--world-ink);border-color:rgba(199,121,144,.36)}
.header-actions{display:flex;flex-wrap:wrap;gap:8px}
.hero-card,.edit-card,.cast-card,.state-card{position:relative;margin-bottom:16px;padding:clamp(20px,3vw,28px);border:1px solid var(--world-border);border-radius:20px;background:var(--world-surface);box-shadow:var(--world-shadow-inset)}
.hero-card{overflow:hidden;border-top:3px solid var(--dream-rose)}
.hero-orbit{position:absolute;width:210px;height:210px;right:-88px;top:-106px;border:1px solid rgba(188,126,143,.3);border-radius:50%}
.hero-orbit::after{content:"";position:absolute;inset:34px;border:1px solid rgba(48,52,83,.12);border-radius:50%}
.accent-sky,.accent-mint,.accent-peach{--accent:var(--world-primary);--accent-soft:var(--world-primary-soft)}
.eyebrow{position:relative;display:inline-flex;align-items:center;gap:6px;color:var(--world-primary);font-family:var(--dream-font-annotation);font-weight:600;letter-spacing:1.4px;font-size:var(--app-type-label)}
h1{position:relative;margin:8px 0 14px;color:var(--world-ink);font-size:clamp(28px,3.4vw,34px);line-height:1.26;letter-spacing:-.01em;overflow-wrap:anywhere}
.chips{position:relative;display:flex;flex-wrap:wrap;gap:6px}
.chips span{max-width:100%;padding:4px 10px;border:1px solid rgba(199,121,144,.22);border-radius:var(--world-radius-pill);color:var(--world-primary);font-size:11.5px;background:rgba(244,219,227,.28);overflow-wrap:anywhere}
.chips span:nth-child(2){border-color:rgba(205,138,97,.2);background:rgba(246,226,207,.34)}
.semantic-grid{position:relative;display:grid;grid-template-columns:1.35fr 1fr;gap:10px;margin-top:20px}
.semantic-grid article{padding:16px;border:1px solid var(--world-border);border-radius:14px;background:var(--world-surface-blue)}
.semantic-grid b{color:var(--world-primary);font-size:11.5px;letter-spacing:.06em}
.semantic-grid p,.source,.snapshot-list p{color:var(--world-muted);font-size:12.5px;line-height:1.7;white-space:pre-wrap;overflow-wrap:anywhere}
.source{position:relative;margin-top:14px;padding:10px 12px;border:1px solid var(--world-border);border-radius:var(--world-radius-sm);background:var(--world-surface-blue);font-size:12px}
.two-columns{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}
.edit-actions,.cast-heading{display:flex;justify-content:space-between;align-items:center}
.edit-actions{justify-content:flex-end;gap:8px;margin-top:12px}
.cast-card{border-top:3px solid var(--world-primary)}
.cast-heading h2{margin:4px 0 0;color:var(--world-ink);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.snapshot-list{margin-top:14px}
.snapshot-list article{display:flex;align-items:center;gap:12px;padding:12px;margin-top:7px;border:1px solid var(--world-border);border-radius:14px;background:var(--world-surface-blue);min-width:0}
.order{width:22px;flex:0 0 auto;color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:12px;font-weight:700}
.avatar{width:44px;height:44px;display:grid;place-items:center;flex:0 0 auto;border:1px solid rgba(255,255,255,.7);border-radius:50%;color:var(--app-text-inverse);font-weight:700;box-shadow:var(--world-shadow-sm)}
.snapshot-list h3,.snapshot-list p{margin:0}
.snapshot-list h3{color:var(--world-ink);font-size:13.5px;overflow-wrap:anywhere}
.snapshot-list p{margin-top:2px;font-size:12px}
:deep(.el-form-item__label){color:var(--world-ink);font-size:12.5px;font-weight:600}
:deep(.el-input__wrapper),:deep(.el-textarea__inner){color:var(--world-ink);background:var(--world-surface);box-shadow:0 0 0 1px var(--world-border) inset}
:deep(.el-input__wrapper.is-focus),:deep(.el-textarea__inner:focus){box-shadow:0 0 0 1px var(--dream-rose) inset,0 0 0 3px rgba(199,121,144,.14)}
@media(max-width:760px){.detail-page{padding:20px 16px 36px}.hero-card,.edit-card,.cast-card,.state-card{padding:18px}.semantic-grid,.two-columns{grid-template-columns:1fr}.page-header{gap:12px;flex-direction:column}.page-header>button{width:100%}.header-actions{width:100%}.header-actions :deep(.el-button){flex:1;margin-left:0}.hero-orbit{opacity:.5}h1{font-size:clamp(27px,8vw,32px)}}
@media(prefers-reduced-motion:reduce){.hero-orbit{transition:none}}
@media(forced-colors:active){.hero-card,.edit-card,.cast-card,.snapshot-list article{border:1px solid CanvasText}}
</style>
