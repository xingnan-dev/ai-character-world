<template>
  <div class="character-list-page dream-module">
    <header class="page-header">
      <div>
        <span class="eyebrow">CHARACTER SPACE</span>
        <h1>我的角色</h1>
        <p>管理你的 AI 角色与用户角色，每一段对话都从这里开始。</p>
      </div>
      <el-button type="primary" size="large" @click="router.push('/character/create')">＋ 创建角色</el-button>
    </header>

    <main>
      <div class="filters app-surface--inset" role="group" aria-label="角色类型筛选">
        <button v-for="option in filters" :key="option.value" type="button"
          :class="{ active: selectedType === option.value }" :aria-pressed="selectedType === option.value" @click="selectType(option.value)">
          {{ option.label }}
        </button>
      </div>
      <div v-loading="loading" class="list-content">
        <el-alert v-if="!loading && loadError" :title="loadError" type="error" :closable="false" show-icon>
          <template #default><button class="retry-button" type="button" @click="loadCharacters">重新加载</button></template>
        </el-alert>
        <DreamEmptyState v-else-if="!loading && characters.length === 0"
          :title="selectedType ? '这个分类下还没有角色' : '还没有角色'"
          :description="selectedType ? '切换筛选，或创建一位新的角色。' : '创建一个角色，让第一段对话有地方开始。'"
          :hint="selectedType ? '全部角色仍保存在角色空间里。' : 'AI 角色可以和你聊天，用户角色可以作为你的世界身份。'">
          <el-button type="primary" @click="router.push('/character/create')">创建第一个角色</el-button>
        </DreamEmptyState>
        <div v-else class="character-grid">
          <article v-for="character in characters" :key="character.id" class="character-card app-surface--elevated" tabindex="0" role="link" :aria-label="`查看角色 ${character.name} 的完整资料`"
            @click="openCharacter(character.id)" @keydown.enter.prevent="openCharacter(character.id)" @keydown.space.prevent="openCharacter(character.id)">
            <div class="card-heading"><SimpleAvatar :name="character.name" :image-url="character.imageUrl" :avatar-color="character.avatarColor" :entity-key="character.id" :type="character.characterType" size="md" /></div>
            <h2>{{ character.name }}</h2>
            <p class="identity">{{ character.identity || '未设置身份' }}</p>
            <dl>
              <div><dt>性格</dt><dd>{{ character.corePersonality || '未设置' }}</dd></div>
              <div><dt>当前目标</dt><dd>{{ character.currentGoal || '未设置' }}</dd></div>
            </dl>
            <span class="view-link">查看完整资料 →</span>
            <el-button v-if="character.characterType === 'USER'" size="small"
              :type="userStore.userInfo.currentUserCharacterId === character.id ? 'success' : 'primary'"
              :disabled="userStore.userInfo.currentUserCharacterId === character.id"
              @click.stop="selectIdentity(character)">
              {{ userStore.userInfo.currentUserCharacterId === character.id ? '当前身份' : '设为当前身份' }}
            </el-button>
          </article>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getCharacterList } from '../api/character'
import SimpleAvatar from '../components/ui/SimpleAvatar.vue'
import DreamEmptyState from '../components/ui/DreamEmptyState.vue'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const characters = ref([])
const selectedType = ref('')
const loadError = ref('')
const filters = [{ label: '全部', value: '' }, { label: 'AI 角色', value: 'AI' }, { label: '用户角色', value: 'USER' }]
let loadSequence = 0

async function loadCharacters() {
  const sequence = ++loadSequence
  loading.value = true
  loadError.value = ''
  try {
    const response = await getCharacterList(selectedType.value || undefined)
    if (sequence === loadSequence) characters.value = response.data || []
  } catch (error) {
    if (sequence === loadSequence) characters.value = []
    if (sequence === loadSequence) loadError.value = error?.message || '角色加载失败，请稍后重试。'
    console.error('Load characters failed:', error)
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

function selectType(type) { if (selectedType.value !== type) { selectedType.value = type; loadCharacters() } }
function openCharacter(id) { router.push(`/character/${id}`) }
async function selectIdentity(character) { await userStore.selectCurrentUserCharacter(character.id); ElMessage.success('当前用户身份已更新') }
onMounted(()=>{ userStore.getUserInfoAction(); loadCharacters() })
</script>

<style lang="scss" scoped>
.character-list-page { min-width:0; min-height:100%; padding:clamp(20px,3vw,34px) 24px 48px; color:var(--app-text-primary); }
.page-header, main { width: min(1120px, 100%); margin: auto; }
.page-header { margin-bottom:24px; display:flex; justify-content:space-between; align-items:flex-end; gap:20px; }
.page-header h1 { margin:8px 0 4px; color:var(--app-text-primary); font-size:var(--app-type-page-title); line-height:1.24; }
.page-header p { margin:0; color:var(--app-text-secondary); font-size:13px; line-height:1.7; }
.filters { display:flex; gap:4px; margin-bottom:20px; padding:4px; width:fit-content; max-width:100%; border-radius:var(--app-radius-pill); background:var(--app-surface); }
.filters button { min-height:40px; padding:8px 16px; border-radius:var(--app-radius-pill); color:var(--app-text-secondary); font-size:12px; font-weight:500; }
.filters button:hover { color:var(--app-text-primary); background:var(--app-surface-subtle); }
.filters button.active { color:var(--app-text-primary); font-weight:700; background:var(--app-primary-soft); box-shadow:inset 0 0 0 1px rgba(199,121,144,.32); }
.list-content { min-height:300px; }
.retry-button { margin-top:10px; padding:8px 12px; border-radius:var(--app-radius-sm); color:var(--app-danger); font-weight:700; background:var(--app-danger-soft); }
.character-grid { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:14px; }
.character-card { min-width:0; padding:var(--app-card-padding); border-radius:18px; cursor:pointer; background:var(--app-surface-elevated); transition:border-color var(--app-motion-normal) var(--app-ease-standard),box-shadow var(--app-motion-normal) var(--app-ease-standard),transform var(--app-motion-normal) var(--app-ease-standard); }
.character-card:hover, .character-card:focus-visible { transform:translateY(-2px); border-color:rgba(199,121,144,.42); box-shadow:var(--app-selected-glow); }
.character-card h2 { margin:16px 0 4px; color:var(--app-text-primary); font-size:21px; line-height:1.4; overflow-wrap:anywhere; }
.card-heading { display:flex; justify-content:space-between; align-items:flex-start; }
.identity { min-height:21px; color:var(--app-text-secondary); font-size:12.5px; line-height:1.6; overflow-wrap:anywhere; }
dl { margin:18px 0 14px; }
dl div { margin-top:8px; padding:10px 12px; border:1px solid var(--app-border); border-radius:var(--app-radius-sm); background:var(--app-surface-inset); }
dt { color:var(--app-text-muted); font-family:var(--dream-font-annotation); font-size:var(--app-type-label); letter-spacing:.05em; }
dd { margin:4px 0 0; color:var(--app-text-primary); font-size:12.5px; line-height:1.55; display:-webkit-box; overflow:hidden; overflow-wrap:anywhere; -webkit-line-clamp:2; -webkit-box-orient:vertical; }
.view-link { display:inline-flex; align-items:center; min-height:32px; color:var(--app-accent-primary); font-size:12px; font-weight:600; }
.character-card :deep(.el-button) { margin-top:8px; }
@media (max-width:1024px) { .page-header, main { width:min(960px,100%); } .character-grid { gap:12px; } }
@media (max-width:900px) { .character-grid { grid-template-columns:repeat(2,minmax(0,1fr)); } }
@media (max-width:620px) { .character-list-page { padding:20px 16px 40px; } .page-header { align-items:flex-start; flex-direction:column; gap:16px; } .page-header :deep(.el-button) { width:100%; } .filters { width:100%; } .filters button { flex:1 1 0; padding-inline:8px; } .character-grid { grid-template-columns:1fr; } }
@media (prefers-reduced-motion:reduce) { .character-card { transition:none; } .character-card:hover, .character-card:focus-visible { transform:none; } }
@media (forced-colors:active) { .filters, .character-card { border:1px solid CanvasText; } .filters button.active { outline:2px solid Highlight; } }
</style>
