<template>
  <div class="builder-page dream-module">
    <header><button @click="router.push('/worlds')">← 返回世界列表</button><span>WORLD BUILDER</span><h1>创造一个世界</h1><p>先描述想象，再亲手确认每一条设定。</p><div class="flow"><b class="active">1</b><span>世界设定</span><i></i><b>2</b><span>角色阵容</span><i></i><b>3</b><span>完成</span></div></header>
    <main>
      <section class="panel prompt-panel">
        <div class="step"><b>1</b><div><h2>描述世界</h2><p>AI只生成可编辑的纯文本语义草稿。</p></div></div>
        <el-input v-model="description" type="textarea" :rows="5" maxlength="2000" show-word-limit placeholder="例如：一座永远下雨的赛博朋克城市，角色们在午夜侦探事务所相遇……" />
        <div class="prompt-actions"><el-button type="primary" :loading="parsing" :disabled="!description.trim()" @click="generateDraft">AI生成草稿</el-button><el-button @click="manualStart">跳过AI，手动填写</el-button></div>
        <el-alert v-if="parseFallback" :title="parseError || 'AI 解析失败，原始描述已保留；请手动填写或稍后重试。'" type="warning" :closable="false" show-icon />
      </section>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="panel semantic-panel">
        <div class="step"><b>2</b><div><h2>编辑世界设定</h2><p>这些字段会作为运行时语义，与未来视觉主题保持分离。</p></div></div>
        <el-form-item label="世界名称" prop="name"><el-input v-model="form.name" maxlength="100" show-word-limit /></el-form-item>
        <div class="two-columns"><el-form-item label="氛围"><el-input v-model="form.atmosphere" maxlength="500" /></el-form-item><el-form-item label="当前场景"><el-input v-model="form.scene" maxlength="1000" /></el-form-item></div>
        <el-form-item label="世界背景"><el-input v-model="form.background" type="textarea" :rows="4" maxlength="2000" show-word-limit /></el-form-item>
        <el-form-item label="世界规则"><el-input v-model="form.rules" type="textarea" :rows="4" maxlength="2000" show-word-limit /></el-form-item>
        <p v-if="form.sourceDescription" class="source-note">原始描述：{{ form.sourceDescription }}</p>
      </el-form>

      <WorldRosterEditor v-model="selectedCharacters" :characters="characters" />
      <div v-if="characterError" class="retry-row"><span>{{ characterError }}</span><el-button @click="loadCharacters">重试加载角色</el-button></div>
      <footer><el-button size="large" @click="router.push('/worlds')">取消</el-button><el-button type="primary" size="large" :loading="submitting" :disabled="!canSubmit" @click="submit">创建世界</el-button></footer>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCharacterList } from '../api/character'
import { useWorldStore } from '../stores/world'
import WorldRosterEditor from '../components/world/WorldRosterEditor.vue'
import { applyWorldDraft, buildParticipantPayload, buildWorldSemanticPayload, createWorldForm, eligibleAiCharacters } from '../utils/worldBuilder'

const router=useRouter(); const worldStore=useWorldStore(); const formRef=ref(null)
const description=ref(''); const form=reactive(createWorldForm()); const characters=ref([]); const selectedCharacters=ref([])
const parsing=ref(false); const submitting=ref(false); const parseFallback=ref(false); const parseError=ref(''); const characterError=ref('')
const rules={name:[{required:true,message:'请输入世界名称',trigger:'blur'}]}
const canSubmit=computed(()=>form.name.trim()&&selectedCharacters.value.length>=2&&selectedCharacters.value.length<=4&&!submitting.value)
async function loadCharacters(){characterError.value='';try{const response=await getCharacterList('AI');characters.value=eligibleAiCharacters(response.data||response)}catch(error){characters.value=[];characterError.value=error.message||'角色加载失败'}}
async function generateDraft(){if(parsing.value||!description.value.trim())return;parsing.value=true;parseFallback.value=false;parseError.value='';try{const draft=await worldStore.parse(description.value.trim());applyWorldDraft(form,draft,description.value)}catch(error){parseFallback.value=true;parseError.value=error?.message||'AI 解析失败，原始描述已保留；请手动填写或稍后重试。';form.sourceDescription=description.value.trim()}finally{parsing.value=false}}
function manualStart(){parseFallback.value=false;parseError.value='';form.sourceDescription=description.value.trim();document.querySelector('.semantic-panel')?.scrollIntoView({behavior:'smooth'})}
async function submit(){if(!canSubmit.value)return;const valid=await formRef.value?.validate().catch(()=>false);if(!valid||submitting.value)return;submitting.value=true;try{const world=await worldStore.create({...buildWorldSemanticPayload(form),participants:buildParticipantPayload(selectedCharacters.value)});ElMessage.success('世界创建成功');await router.push(`/worlds/${world.id}`)}catch(error){console.error('Create world failed:',error)}finally{submitting.value=false}}
onMounted(()=>{worldStore.clearTransient();loadCharacters()}); onUnmounted(()=>{worldStore.error='';worldStore.draft=null})
</script>

<style lang="scss" scoped>
.builder-page{min-width:0;min-height:100%;padding:clamp(20px,3vw,34px) 24px 40px;color:var(--world-ink);background:transparent}
header,main{width:min(1040px,100%);margin:auto}
header{position:relative;padding:0 0 22px}
header button{margin-bottom:16px;min-height:34px;padding:6px 12px;border:1px solid var(--world-border);border-radius:var(--world-radius-pill);color:var(--world-muted);font-size:12px;background:var(--world-surface)}
header button:hover{color:var(--world-ink);border-color:rgba(199,121,144,.36)}
header>span{display:block;color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);letter-spacing:1.6px}
h1{margin:6px 0 4px;color:var(--world-ink);font-size:var(--app-type-page-title);line-height:1.24;letter-spacing:-.01em}
header p,.step p{color:var(--world-muted);font-size:12.5px;line-height:1.7}
.flow{position:absolute;right:0;top:30px;display:flex;align-items:center;gap:8px}
.flow b{width:27px;height:27px;display:grid;place-items:center;border:1px solid var(--world-border);border-radius:50%;color:var(--world-muted);font-size:11.5px;background:var(--world-surface)}
.flow b.active{color:var(--app-text-inverse);border-color:var(--world-primary);background:var(--world-primary)}
.flow span{color:var(--world-muted);font-size:11.5px;font-weight:600}
.flow i{width:28px;height:1px;background:var(--world-border)}
.panel{margin-bottom:16px;padding:clamp(18px,2.8vw,26px);border:1px solid var(--world-border);border-radius:20px;background:var(--world-surface);box-shadow:var(--world-shadow-inset)}
.prompt-panel{border-top:3px solid var(--world-primary)}
.semantic-panel{border-top:3px solid var(--dream-rose)}
.step{display:flex;gap:12px;margin-bottom:18px}
.step b{width:32px;height:32px;display:grid;place-items:center;flex:0 0 auto;border-radius:10px;color:var(--app-text-inverse);font-size:13px;background:var(--world-primary)}
.step h2{margin:0 0 3px;color:var(--world-ink);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.step p{margin:0}
.prompt-actions,footer{display:flex;justify-content:flex-end;gap:8px;margin-top:14px}
.prompt-actions :deep(.el-button){margin-left:0}
.two-columns{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}
.source-note{padding:11px 13px;border:1px solid var(--world-border);border-radius:var(--world-radius-sm);color:var(--world-muted);font-size:12px;line-height:1.65;background:var(--world-surface-blue);white-space:pre-wrap;overflow-wrap:anywhere}
.retry-row{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:10px;padding:12px 14px;border:1px solid rgba(185,109,116,.24);border-radius:14px;color:var(--world-danger);background:var(--world-danger-soft);font-size:12.5px}
footer{padding:10px 0 8px}
:deep(.el-form-item__label){color:var(--world-ink);font-size:12.5px;font-weight:600}
:deep(.el-input__wrapper),:deep(.el-textarea__inner){color:var(--world-ink);background:var(--world-surface);box-shadow:0 0 0 1px var(--world-border) inset}
:deep(.el-input__wrapper.is-focus),:deep(.el-textarea__inner:focus){box-shadow:0 0 0 1px var(--dream-rose) inset,0 0 0 3px rgba(199,121,144,.14)}
@media(max-width:760px){.builder-page{padding:20px 16px 36px}.flow{position:static;margin-top:16px}.flow span,.flow i{display:none}.panel{padding:18px}.two-columns{grid-template-columns:1fr}h1{font-size:clamp(28px,9vw,34px)}.prompt-actions,footer{flex-wrap:wrap}.prompt-actions :deep(.el-button),footer :deep(.el-button){flex:1 1 auto}.retry-row{align-items:flex-start;flex-direction:column}}
@media(prefers-reduced-motion:reduce){footer{scroll-behavior:auto}}
@media(forced-colors:active){.panel,.retry-row{border:1px solid CanvasText}}
</style>
