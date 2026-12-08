<template>
  <div class="character-create-page dream-module">
    <header class="page-header">
      <button class="back-button" type="button" @click="router.push('/characters')">← 返回角色列表</button>
      <div>
        <span class="eyebrow">CHARACTER STUDIO</span>
        <h1>创建你的角色</h1>
        <p>用自然语言生成角色草稿，确认并编辑后再保存。</p>
      </div>
    </header>

    <main class="create-layout">
      <section class="creator-card app-surface--elevated">
        <div class="mode-tabs">
          <button :class="{ active: mode === 'ai' }" type="button" @click="mode = 'ai'">AI 辅助创建</button>
          <button :class="{ active: mode === 'manual' }" type="button" @click="mode = 'manual'">手动创建</button>
        </div>

        <div class="type-row">
          <span>角色类型</span>
          <el-radio-group v-model="form.characterType">
            <el-radio-button value="AI">AI 角色</el-radio-button>
            <el-radio-button value="USER">用户角色</el-radio-button>
          </el-radio-group>
        </div>

        <div v-if="mode === 'ai'" class="ai-panel app-surface--inset">
          <el-input
            v-model="description"
            type="textarea"
            :rows="5"
            maxlength="2000"
            show-word-limit
            placeholder="例如：创建一位冷静理性的研究员，重视诚实与成长，喜欢宇宙和人工智能，说话简洁自然。"
          />
          <el-button
            type="primary"
            size="large"
            :loading="parsing"
            :disabled="!description.trim() || parsing"
            @click="parseDescription"
          >
            {{ parsing ? 'AI 正在理解角色…' : 'AI 生成角色草稿' }}
          </el-button>
          <el-alert v-if="parseError" :title="parseError" type="error" :closable="false" show-icon />
          <el-alert
            v-else-if="parsed"
            title="AI 草稿已生成。以下所有内容都可以修改，保存时将使用你编辑后的版本。"
            type="success"
            :closable="false"
            show-icon
          />
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="character-form">
          <div class="section-title">基础设定</div>
          <div class="form-grid two-columns">
            <el-form-item label="角色名称" prop="name">
              <el-input v-model="form.name" maxlength="80" show-word-limit />
            </el-form-item>
            <el-form-item label="年龄">
              <el-input-number v-model="form.age" :min="0" :max="150" controls-position="right" />
            </el-form-item>
            <el-form-item label="身份">
              <el-input v-model="form.identity" maxlength="200" show-word-limit />
            </el-form-item>
            <el-form-item label="与用户的关系">
              <el-input v-model="form.relationshipToUser" maxlength="300" show-word-limit />
            </el-form-item>
          </div>

          <el-form-item label="核心性格">
            <el-input v-model="form.corePersonality" type="textarea" :rows="3" maxlength="1000" show-word-limit />
          </el-form-item>
          <el-form-item label="当前目标">
            <el-input v-model="form.currentGoal" type="textarea" :rows="2" maxlength="500" show-word-limit />
          </el-form-item>
          <el-form-item label="角色背景">
            <el-input v-model="form.biography" type="textarea" :rows="4" maxlength="5000" show-word-limit />
          </el-form-item>
          <el-form-item label="说话风格">
            <el-input v-model="form.speakingStyle" type="textarea" :rows="2" maxlength="500" show-word-limit />
          </el-form-item>

          <div class="section-title">深层设定</div>
          <p class="section-help">每行填写一项，每类最多 10 项。</p>
          <div class="form-grid two-columns">
            <el-form-item v-for="field in profileFields" :key="field.key" :label="field.label">
              <el-input
                v-model="form.profile[field.key]"
                type="textarea"
                :rows="3"
                maxlength="2000"
                :placeholder="field.placeholder"
              />
            </el-form-item>
          </div>

          <div class="section-title">视觉标识</div>
          <div class="image-generator">
            <el-input v-model="appearanceDescription" maxlength="1000" placeholder="简短外貌描述，例如：银发、蓝眼、白色外套的年轻研究员" />
            <el-button :loading="generatingImage" :disabled="!appearanceDescription.trim()" @click="generateImage">生成一张角色图片</el-button>
            <el-alert v-if="imageError" :title="imageError" type="error" show-icon :closable="false" />
            <img v-if="candidateImageUrl" class="generated-preview" :src="candidateImageUrl" alt="生成的角色图片" />
            <small>生成后可预览；保存角色时才会确认绑定，重新生成不会覆盖旧图片。</small>
          </div>
          <div class="color-editor">
            <el-color-picker v-model="form.avatarColor" popper-class="dream-module-popper" />
            <span>{{ form.avatarColor }}</span>
            <small>未选择图片时使用稳定的 2D 首字头像。</small>
          </div>

          <div class="form-actions">
            <el-button size="large" @click="router.push('/characters')">取消</el-button>
            <el-button type="primary" size="large" :loading="saving" @click="saveCharacter">保存角色</el-button>
          </div>
        </el-form>
      </section>

      <aside class="preview-card app-surface--glass" aria-label="角色预览">
        <SimpleAvatar :name="form.name" :image-url="form.imageUrl" :avatar-color="form.avatarColor" :entity-key="form.name" :type="form.characterType" size="xl" />
        <h2>{{ form.name || '未命名角色' }}</h2>
        <p>{{ form.identity || '等待填写角色身份' }}</p>
        <div class="preview-divider"></div>
        <dl>
          <div><dt>性格</dt><dd>{{ form.corePersonality || '尚未设置' }}</dd></div>
          <div><dt>目标</dt><dd>{{ form.currentGoal || '尚未设置' }}</dd></div>
          <div><dt>关系</dt><dd>{{ form.relationshipToUser || '尚未设置' }}</dd></div>
        </dl>
      </aside>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { confirmCharacterImage, createCharacter, generateCharacterImage, parseCharacter } from '../api/character'
import { applyCharacterDraft, buildCharacterCreatePayload, createCharacterForm } from '../utils/characterDraft'
import { createCharacterImageFlow } from '../utils/characterImageFlow'
import SimpleAvatar from '../components/ui/SimpleAvatar.vue'

const router = useRouter()
const route = useRoute()
const mode = ref('ai')
const description = ref('')
const parsing = ref(false)
const saving = ref(false)
const parsed = ref(false)
const parseError = ref('')
const formRef = ref(null)
const form = reactive(createCharacterForm())
const appearanceDescription = ref('')
const generatingImage = ref(false)
const imageError = ref('')
const candidateImageUrl = ref('')
const imageFlow = createCharacterImageFlow({
  generateImage: generateCharacterImage,
  confirmImage: confirmCharacterImage,
  createCharacter,
  createRequestId: () => crypto.randomUUID()
})
if (route.query.type === 'USER') form.characterType = 'USER'

const profileFields = [
  { key: 'values', label: '价值观', placeholder: '诚实\n成长' },
  { key: 'likes', label: '喜欢', placeholder: '阅读\n安静的夜晚' },
  { key: 'dislikes', label: '不喜欢', placeholder: '欺骗' },
  { key: 'interests', label: '兴趣', placeholder: '人工智能\n宇宙' },
  { key: 'fears', label: '恐惧', placeholder: '被遗忘' },
  { key: 'secrets', label: '秘密', placeholder: '每行一项' },
  { key: 'behaviorTendencies', label: '行为倾向', placeholder: '先分析再行动' }
]

const rules = { name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }] }

async function parseDescription() {
  if (!description.value.trim() || parsing.value) return
  parsing.value = true
  parsed.value = false
  parseError.value = ''
  try {
    const response = await parseCharacter({
      characterType: form.characterType,
      description: description.value.trim()
    })
    applyCharacterDraft(form, response.data)
    parsed.value = true
  } catch (error) {
    parseError.value = error?.message || 'AI 解析失败，原始描述已保留，请手动填写或稍后重试。'
  } finally {
    parsing.value = false
  }
}

async function saveCharacter() {
  if (saving.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = buildCharacterCreatePayload(form, description.value)
    // The image is confirmed only after the Character exists; this keeps generation separate from draft persistence.
    payload.visualType = 'INITIAL'
    payload.imageUrl = undefined
    const characterId = await imageFlow.createAndConfirm(payload)
    ElMessage.success('角色创建成功')
    await router.push(`/character/${characterId}`)
  } catch (error) {
    console.error('Create character failed:', error)
  } finally {
    saving.value = false
  }
}

async function generateImage() {
  if (generatingImage.value || !appearanceDescription.value.trim()) return
  generatingImage.value = true; imageError.value = ''
  try { const data = await imageFlow.generate(appearanceDescription.value); if (data) candidateImageUrl.value = data.imageUrl } catch (error) { imageError.value = error.message || '图片生成失败，请稍后重试' } finally { generatingImage.value = false }
}
</script>

<style lang="scss" scoped>
.character-create-page{min-width:0;min-height:100%;padding:clamp(20px,3vw,34px) 24px 48px;color:var(--app-text-primary)}
.page-header{width:min(1180px,100%);margin:0 auto 22px;display:flex;align-items:flex-start;gap:18px}
.page-header h1{margin:7px 0 4px;color:var(--app-text-primary);font-size:var(--app-type-page-title);line-height:1.24}
.page-header p{margin:0;color:var(--app-text-secondary);font-size:13px;line-height:1.7}
.back-button{min-height:38px;flex:0 0 auto;padding:8px 14px;border:1px solid var(--app-border-strong);border-radius:var(--app-radius-pill);color:var(--app-accent-primary-strong);background:var(--app-surface);font-size:12px;box-shadow:var(--app-shadow-sm);transition:background var(--app-motion-fast) var(--app-ease-standard),border-color var(--app-motion-fast) var(--app-ease-standard)}
.back-button:hover{background:var(--app-surface-elevated);border-color:rgba(199,121,144,.4)}
.create-layout{width:min(1180px,100%);margin:auto;display:grid;grid-template-columns:minmax(0,1fr) 296px;gap:20px;align-items:start}
.creator-card,.preview-card{min-width:0}
.creator-card{padding:calc(var(--app-card-padding) + 2px);border-radius:20px;background:var(--app-surface-elevated)}
.mode-tabs{display:grid;grid-template-columns:1fr 1fr;padding:4px;border-radius:var(--app-radius-pill);background:var(--app-surface)}
.mode-tabs button{min-height:40px;padding:10px 12px;border-radius:var(--app-radius-pill);color:var(--app-text-secondary);font-size:12.5px}
.mode-tabs button.active{color:var(--app-text-primary);font-weight:700;background:var(--app-primary-soft);box-shadow:inset 0 0 0 1px rgba(199,121,144,.32)}
.type-row{margin:20px 0;display:flex;justify-content:space-between;align-items:center;gap:14px;color:var(--app-text-primary);font-size:13px}
.ai-panel{display:grid;gap:12px;margin-bottom:22px;padding:18px;border:1px solid var(--app-border);border-radius:16px;background:var(--app-surface-inset)}
.character-form{border-top:1px solid var(--app-border);margin-top:22px;padding-top:20px}
.section-title{margin:6px 0 14px;color:var(--app-text-primary);font-family:var(--dream-font-display);font-size:18px;font-weight:600}
.section-help{margin:-6px 0 14px;color:var(--app-text-secondary);font-size:12px;line-height:1.65}
.form-grid.two-columns{display:grid;grid-template-columns:1fr 1fr;gap:0 18px}
.image-generator{display:grid;gap:10px;margin-bottom:14px}
.image-generator small,.color-editor small{color:var(--app-text-muted);font-size:11.5px;line-height:1.6}
.generated-preview{width:112px;height:auto;max-width:100%;aspect-ratio:3/4;object-fit:cover;border:1px solid var(--app-border-strong);border-radius:12px;box-shadow:var(--app-shadow-sm);background:var(--app-surface-inset)}
.color-editor{display:flex;align-items:center;gap:10px;margin-bottom:24px;color:var(--app-text-secondary);font-size:12px}
.color-editor small{margin-left:6px}
.form-actions{display:flex;justify-content:flex-end;gap:10px;padding-top:18px;border-top:1px solid var(--app-border)}
.preview-card{position:sticky;top:98px;padding:26px 22px;border-radius:20px;text-align:center;background:var(--app-surface-glass)}
.preview-card :deep(.simple-avatar){margin:0 auto 16px}
.preview-card h2{margin:10px 0 4px;color:var(--app-text-primary);font-size:22px;line-height:1.35;overflow-wrap:anywhere}
.preview-card>p{color:var(--app-text-secondary);font-size:12.5px;line-height:1.65;overflow-wrap:anywhere}
.preview-divider{height:1px;margin:18px 0;background:var(--app-border)}
dl{margin:0;text-align:left}
dl div{margin-bottom:10px;padding:10px 12px;border:1px solid var(--app-border);border-radius:var(--app-radius-sm);background:var(--app-surface-inset)}
dt{margin-bottom:4px;color:var(--app-text-muted);font-family:var(--dream-font-annotation);font-size:11.5px;letter-spacing:.05em}
dd{margin:0;color:var(--app-text-primary);font-size:12.5px;line-height:1.6;overflow-wrap:anywhere}
:deep(.el-form-item__label){color:var(--app-text-primary);font-size:12.5px}
:deep(.el-input__wrapper),:deep(.el-textarea__inner){color:var(--app-text-primary);background:var(--app-surface-elevated);box-shadow:0 0 0 1px var(--app-border-strong) inset}
:deep(.el-input__wrapper.is-focus),:deep(.el-textarea__inner:focus){box-shadow:0 0 0 1px var(--app-accent-secondary) inset,0 0 0 3px rgba(199,121,144,.14)}
@media(max-width:1024px){.create-layout{gap:16px;grid-template-columns:minmax(0,1fr) 272px}.creator-card{padding:var(--app-card-padding)}}
@media(max-width:860px){.character-create-page{padding:22px 20px 40px}.create-layout{grid-template-columns:1fr}.preview-card{position:static;grid-row:1;padding:20px 18px}.page-header{flex-direction:column-reverse}}
@media(max-width:600px){.character-create-page{padding-inline:16px}.page-header{align-items:flex-start}.creator-card{padding:18px 15px}.form-grid.two-columns{grid-template-columns:1fr}.type-row{align-items:flex-start;flex-direction:column;gap:10px}.color-editor{align-items:flex-start;flex-wrap:wrap}.color-editor small{width:100%;margin-left:0}.form-actions{flex-direction:column-reverse}.form-actions :deep(.el-button){width:100%;margin-left:0}}
@media(prefers-reduced-motion:reduce){.back-button{transition:none}}
@media(forced-colors:active){.creator-card,.preview-card,.ai-panel{border:1px solid CanvasText}}
</style>
