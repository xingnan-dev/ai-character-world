<template>
  <div class="character-detail-page dream-module">
    <header class="page-header">
      <button type="button" @click="router.push('/characters')">← 返回角色列表</button>
      <div v-if="character" class="header-actions">
        <el-button v-if="!editing && character.characterType === 'AI'" type="primary" :loading="startingChat" @click="startChat">开始对话</el-button>
        <el-button v-if="!editing" @click="handToAgent">交给 Agent</el-button>
        <el-button v-if="!editing" @click="startEditing">编辑</el-button>
        <el-button v-if="!editing" type="danger" plain :loading="deleting" @click="removeCharacter">删除</el-button>
      </div>
    </header>

    <main v-loading="loading">
      <DreamEmptyState v-if="!loading && !character" title="角色不存在" description="它可能已被删除，或这个链接已经失效。" hint="返回角色列表，选择另一位角色继续。">
        <el-button type="primary" @click="router.push('/characters')">返回角色列表</el-button>
      </DreamEmptyState>
      <section v-else-if="character" class="detail-card app-surface--elevated">
        <div class="profile-heading">
          <SimpleAvatar :name="character.name" :image-url="character.imageUrl" :avatar-color="character.avatarColor" :entity-key="character.id" :type="character.characterType" size="lg" />
          <div>
            <h1>{{ character.name }}</h1>
            <p>{{ character.identity || '未设置身份' }}</p>
          </div>
        </div>

        <el-form v-if="editing" ref="formRef" :model="form" :rules="rules" label-position="top" class="edit-form">
          <div class="form-grid">
            <el-form-item label="类型">
              <el-radio-group v-model="form.characterType">
                <el-radio-button value="AI">AI</el-radio-button><el-radio-button value="USER">USER</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="年龄"><el-input-number v-model="form.age" :min="0" :max="150" /></el-form-item>
            <el-form-item label="名称" prop="name"><el-input v-model="form.name" maxlength="80" /></el-form-item>
            <el-form-item label="身份"><el-input v-model="form.identity" maxlength="200" /></el-form-item>
          </div>
          <el-form-item label="核心性格"><el-input v-model="form.corePersonality" type="textarea" :rows="3" maxlength="1000" /></el-form-item>
          <el-form-item label="当前目标"><el-input v-model="form.currentGoal" type="textarea" :rows="2" maxlength="500" /></el-form-item>
          <el-form-item label="角色背景"><el-input v-model="form.biography" type="textarea" :rows="4" maxlength="5000" /></el-form-item>
          <el-form-item label="与用户关系"><el-input v-model="form.relationshipToUser" maxlength="300" /></el-form-item>
          <el-form-item label="说话风格"><el-input v-model="form.speakingStyle" type="textarea" :rows="2" maxlength="500" /></el-form-item>
          <div class="form-grid">
            <el-form-item v-for="field in profileFields" :key="field.key" :label="field.label">
              <el-input v-model="form.profile[field.key]" type="textarea" :rows="3" maxlength="2000" placeholder="每行一项" />
            </el-form-item>
          </div>
          <el-form-item label="头像颜色"><el-color-picker v-model="form.avatarColor" popper-class="dream-module-popper" /></el-form-item>
          <el-form-item label="生成二维形象">
            <el-input v-model="imagePrompt" placeholder="简短外貌描述" />
            <el-button :loading="generatingImage" :disabled="!imagePrompt.trim()" @click="generateImage">生成并预览</el-button>
            <div class="image-preview-grid">
              <div v-if="character.imageUrl" class="image-preview-card"><span>当前已保存</span><img class="generated-preview" :src="character.imageUrl" alt="当前已保存的角色图片" /></div>
              <div v-if="pendingImageUrl" class="image-preview-card"><span>待确认候选</span><img class="generated-preview" :src="pendingImageUrl" alt="待确认的生成角色图片" /></div>
            </div>
          </el-form-item>
          <div class="edit-actions">
            <el-button @click="cancelEditing">取消</el-button>
            <el-button type="primary" :loading="saving" @click="saveChanges">保存修改</el-button>
          </div>
        </el-form>

        <template v-else>
          <div class="details">
            <div class="app-surface--inset"><span>核心性格</span><p>{{ character.corePersonality || '未设置' }}</p></div>
            <div class="app-surface--inset"><span>当前目标</span><p>{{ character.currentGoal || '未设置' }}</p></div>
            <div class="app-surface--inset"><span>角色背景</span><p>{{ character.biography || '未设置' }}</p></div>
            <div class="app-surface--inset"><span>说话风格</span><p>{{ character.speakingStyle || '未设置' }}</p></div>
            <div class="app-surface--inset"><span>与用户关系</span><p>{{ character.relationshipToUser || '未设置' }}</p></div>
            <div class="app-surface--inset"><span>年龄</span><p>{{ character.age ?? '未设置' }}</p></div>
          </div>
          <div class="profile-section">
            <h2>完整人物资料</h2>
            <div class="profile-grid">
              <div v-for="field in profileFields" :key="field.key" class="profile-group app-surface--inset">
                <span>{{ field.label }}</span>
                <div v-if="profileItems(field.key).length" class="tags">
                  <el-tag v-for="item in profileItems(field.key)" :key="item" effect="plain" class="profile-tag">{{ item }}</el-tag>
                </div>
                <p v-else>未设置</p>
              </div>
            </div>
          </div>
        </template>
      </section>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmCharacterImage, deleteCharacter, generateCharacterImage, getCharacterById, updateCharacter } from '../api/character'
import { buildCharacterUpdatePayload, createCharacterForm } from '../utils/characterDraft'
import SimpleAvatar from '../components/ui/SimpleAvatar.vue'
import DreamEmptyState from '../components/ui/DreamEmptyState.vue'
import { useChatStore } from '../stores/chat'

const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()
const startingChat = ref(false)
const loading = ref(false)
const saving = ref(false)
const deleting = ref(false)
const editing = ref(false)
const character = ref(null)
const formRef = ref(null)
const form = reactive(createCharacterForm())
const imagePrompt = ref(''); const pendingImageUrl = ref(''); const pendingImageId = ref(null); const generatingImage = ref(false)
const profileFields = [
  { key: 'values', label: '价值观' }, { key: 'likes', label: '喜欢' },
  { key: 'dislikes', label: '不喜欢' }, { key: 'interests', label: '兴趣' },
  { key: 'fears', label: '恐惧' }, { key: 'secrets', label: '秘密' },
  { key: 'behaviorTendencies', label: '行为倾向' }
]
const rules = { name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }] }

function characterId() {
  const id = Number(route.params.id)
  return Number.isSafeInteger(id) && id > 0 ? id : null
}

function handToAgent() {
  const id = character.value?.id
  if (!Number.isSafeInteger(id) || id <= 0) { ElMessage.error('当前角色不可用，无法交给 Agent。'); return }
  router.push({ path: '/agent', query: { linkedCharacterId: String(id) } })
}

async function loadCharacter() {
  const id = characterId()
  if (!id) { ElMessage.error('无效的角色ID'); return }
  loading.value = true
  try {
    const response = await getCharacterById(id)
    character.value = response.data
  } catch (error) {
    character.value = null
    console.error('Load character failed:', error)
  } finally {
    loading.value = false
  }
}

function startEditing() {
  const editable = createCharacterForm(character.value)
  Object.assign(form, editable)
  form.profile = { ...editable.profile }
  editing.value = true
}

function cancelEditing() { editing.value = false }
async function startChat() {
  if (startingChat.value || character.value?.characterType !== 'AI') return
  startingChat.value = true
  try {
    await chatStore.createSession(characterId(), character.value.name)
    await router.push('/chat')
  } catch (error) {
    ElMessage.error(error.message || '创建对话失败，请重试')
  } finally {
    startingChat.value = false
  }
}
function profileItems(field) { return Array.isArray(character.value?.profile?.[field]) ? character.value.profile[field] : [] }

async function saveChanges() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || saving.value) return
  saving.value = true
  try {
    await updateCharacter(characterId(), buildCharacterUpdatePayload(form))
    if (pendingImageId.value) await confirmCharacterImage({ generationId: pendingImageId.value, characterId: characterId() })
    await loadCharacter()
    editing.value = false
    ElMessage.success('角色资料已更新')
  } catch (error) {
    console.error('Update character failed:', error)
  } finally {
    saving.value = false
  }
}

async function generateImage() { if (generatingImage.value) return; generatingImage.value = true; try { const response = await generateCharacterImage({ requestId: crypto.randomUUID(), characterId: characterId(), prompt: imagePrompt.value.trim() }); const data = response.data || response; if (data.status !== 'SUCCEEDED') throw new Error(data.error || '图片生成失败'); pendingImageUrl.value = data.imageUrl; pendingImageId.value = data.id } catch (error) { ElMessage.error(error.message || '图片生成失败，请稍后重试') } finally { generatingImage.value = false } }

async function removeCharacter() {
  if (deleting.value) return
  try {
    await ElMessageBox.confirm(`确定删除角色“${character.value.name}”吗？`, '删除角色', {
      type: 'warning', customClass: 'dream-module-message', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  deleting.value = true
  try {
    await deleteCharacter(characterId())
    ElMessage.success('角色已删除')
    await router.push('/characters')
  } catch (error) {
    console.error('Delete character failed:', error)
  } finally {
    deleting.value = false
  }
}

loadCharacter()
</script>

<style lang="scss" scoped>
.character-detail-page{min-width:0;min-height:100%;padding:clamp(20px,3vw,34px) 24px 48px;color:var(--app-text-primary)}
.page-header, main{width:min(900px,100%);margin:auto}
.page-header{margin-bottom:20px;display:flex;justify-content:space-between;align-items:flex-start;gap:12px}
.page-header>button{min-height:38px;padding:8px 14px;border:1px solid var(--app-border-strong);border-radius:var(--app-radius-pill);color:var(--app-accent-primary-strong);background:var(--app-surface);font-size:12px;box-shadow:var(--app-shadow-sm);transition:background var(--app-motion-fast) var(--app-ease-standard),border-color var(--app-motion-fast) var(--app-ease-standard)}
.page-header>button:hover{background:var(--app-surface-elevated);border-color:rgba(199,121,144,.4)}
.header-actions{display:flex;flex-wrap:wrap;gap:8px}
.detail-card{min-width:0;padding:clamp(22px,3vw,32px);border-radius:20px;background:var(--app-surface-elevated)}
.profile-heading{display:flex;align-items:center;gap:18px}
.profile-heading h1{margin:0 0 4px;color:var(--app-text-primary);font-size:clamp(26px,3.4vw,34px);line-height:1.25;overflow-wrap:anywhere}
.profile-heading p{margin:0;color:var(--app-text-secondary);font-size:13px;line-height:1.65;overflow-wrap:anywhere}
.details{margin-top:24px;display:grid;grid-template-columns:1fr 1fr;gap:10px}
.details div{min-width:0;padding:14px 16px;border:1px solid var(--app-border);border-radius:14px;background:var(--app-surface-inset)}
.details span,.profile-group>span{color:var(--app-text-muted);font-family:var(--dream-font-annotation);font-size:var(--app-type-metadata);letter-spacing:.04em}
.details p{margin:6px 0 0;font-size:13px;line-height:1.7;overflow-wrap:anywhere}
.profile-section{margin-top:24px;padding-top:20px;border-top:1px solid var(--app-border)}
.profile-section h2{margin:0 0 14px;color:var(--app-text-primary);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.profile-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.profile-group{min-width:0;padding:14px 16px;border:1px solid var(--app-border);border-radius:14px;background:var(--app-surface-inset)}
.profile-group p{color:var(--app-text-secondary);font-size:12.5px;line-height:1.65;overflow-wrap:anywhere}
.tags{display:flex;flex-wrap:wrap;gap:6px;margin-top:9px}
.tags :deep(.el-tag){max-width:100%;height:auto;min-height:26px;padding:3px 9px;color:var(--app-accent-primary);border-color:rgba(199,121,144,.28);border-radius:var(--app-radius-pill);background:rgba(244,219,227,.28);white-space:normal;overflow-wrap:anywhere}
.edit-form{margin-top:22px;padding-top:20px;border-top:1px solid var(--app-border)}
.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}
.edit-actions{display:flex;justify-content:flex-end;gap:10px}
.image-preview-grid{display:flex;flex-wrap:wrap;gap:14px;margin-top:10px}
.image-preview-card{display:flex;flex-direction:column;gap:6px;color:var(--app-text-muted);font-size:11.5px}
.generated-preview{display:block;width:150px;height:auto;max-width:100%;aspect-ratio:3/4;object-fit:cover;border-radius:14px;border:1px solid var(--app-border-strong);background:var(--app-surface-subtle)}
:deep(.el-form-item__label){color:var(--app-text-primary);font-size:12.5px}
:deep(.el-input__wrapper),:deep(.el-textarea__inner){color:var(--app-text-primary);background:var(--app-surface-elevated);box-shadow:0 0 0 1px var(--app-border-strong) inset}
:deep(.el-input__wrapper.is-focus),:deep(.el-textarea__inner:focus){box-shadow:0 0 0 1px var(--app-accent-secondary) inset,0 0 0 3px rgba(199,121,144,.14)}
@media(max-width:1024px){.page-header,main{width:min(860px,100%)}.detail-card{padding:26px}}
@media(max-width:650px){.character-detail-page{padding:20px 16px 40px}.page-header{align-items:stretch;flex-direction:column}.header-actions{width:100%}.header-actions :deep(.el-button){flex:1;margin-left:0}.detail-card{padding:20px 16px}.details,.profile-grid,.form-grid{grid-template-columns:1fr}.profile-heading{align-items:flex-start;gap:14px}.edit-actions{flex-direction:column-reverse}.edit-actions :deep(.el-button){width:100%;margin-left:0}}
@media(prefers-reduced-motion:reduce){.detail-card{scroll-behavior:auto}.page-header>button{transition:none}}
@media(forced-colors:active){.detail-card,.details>div,.profile-group{border:1px solid CanvasText}}
</style>
