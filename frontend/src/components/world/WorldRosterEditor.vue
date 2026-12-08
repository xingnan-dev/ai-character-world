<template>
  <section class="roster-editor">
    <div class="section-heading">
      <div><span class="eyebrow">CAST</span><h2>选择参与角色</h2></div>
      <span class="counter" :class="{ valid: validCount }">{{ modelValue.length }} / 2～4</span>
    </div>
    <el-alert v-if="locked" title="该世界已有互动记录，角色阵容已冻结" type="warning" :closable="false" show-icon />
    <template v-else>
      <p class="hint">只展示当前可用的AI Character。无需VRM模型也可以加入世界。</p>
      <div v-if="characters.length" class="character-options">
        <button v-for="character in characters" :key="character.id" type="button" class="character-option"
          :class="{ selected: isSelected(character.id) }" :disabled="!isSelected(character.id) && modelValue.length >= 4"
          @click="toggle(character)">
          <span class="letter-avatar" :style="{ background: character.avatarColor || '#b97b90' }">{{ character.name?.charAt(0) || '角' }}</span>
          <span><strong>{{ character.name }}</strong><small>{{ character.identity || character.corePersonality || 'AI角色' }}</small></span>
          <span class="check">{{ isSelected(character.id) ? '✓' : '+' }}</span>
        </button>
      </div>
      <DreamEmptyState v-else compact title="还没有可用的 AI 角色" description="先创建一位 AI 角色，再把它加入世界阵容。" hint="需要 2～4 位 AI 角色才能开始互动。" />
      <div v-if="modelValue.length" class="ordered-roster">
        <h3>出场顺序</h3>
        <div v-for="(character, index) in modelValue" :key="character.id" class="roster-row">
          <span class="order">{{ index + 1 }}</span>
          <span class="letter-avatar small" :style="{ background: character.avatarColor || '#b97b90' }">{{ character.name?.charAt(0) || '角' }}</span>
          <strong>{{ character.name }}</strong>
          <div class="move-actions">
            <el-button circle size="small" :disabled="index === 0" aria-label="上移" @click="move(index, -1)">↑</el-button>
            <el-button circle size="small" :disabled="index === modelValue.length - 1" aria-label="下移" @click="move(index, 1)">↓</el-button>
            <el-button circle size="small" type="danger" plain aria-label="移除" @click="remove(index)">×</el-button>
          </div>
        </div>
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import DreamEmptyState from '../ui/DreamEmptyState.vue'
import { moveRosterItem } from '../../utils/worldBuilder'

const props = defineProps({
  characters: { type: Array, default: () => [] },
  modelValue: { type: Array, default: () => [] },
  locked: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])
const validCount = computed(() => props.modelValue.length >= 2 && props.modelValue.length <= 4)
const isSelected = id => props.modelValue.some(character => character.id === id)
function toggle(character) {
  if (isSelected(character.id)) emit('update:modelValue', props.modelValue.filter(item => item.id !== character.id))
  else if (props.modelValue.length < 4) emit('update:modelValue', [...props.modelValue, character])
}
function move(index, direction) { emit('update:modelValue', moveRosterItem(props.modelValue, index, direction)) }
function remove(index) { emit('update:modelValue', props.modelValue.filter((_, itemIndex) => itemIndex !== index)) }
</script>

<style lang="scss" scoped>
.roster-editor{padding:clamp(18px,2.8vw,26px);border:1px solid var(--world-border);border-top:3px solid var(--world-primary);border-radius:20px;color:var(--world-ink);background:var(--world-surface);box-shadow:var(--world-shadow-inset)}
.section-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:10px}
.section-heading h2{margin:4px 0 0;color:var(--world-ink);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.eyebrow{color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);font-weight:600;letter-spacing:1.4px}
.counter{padding:4px 10px;border:1px solid rgba(185,109,116,.2);border-radius:var(--world-radius-pill);color:var(--world-danger);font-size:11.5px;background:var(--world-danger-soft)}
.counter.valid{color:var(--world-success);border-color:rgba(91,147,122,.22);background:var(--world-success-soft)}
.hint{margin:0 0 14px;color:var(--world-muted);font-size:12px;line-height:1.65}
.character-options{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}
.character-option{display:flex;align-items:center;gap:10px;min-width:0;padding:11px 12px;border:1px solid var(--world-border);border-radius:14px;color:var(--world-ink);text-align:left;background:var(--world-surface-blue);transition:border-color var(--app-motion-fast) var(--app-ease-standard),background var(--app-motion-fast) var(--app-ease-standard),box-shadow var(--app-motion-fast) var(--app-ease-standard)}
.character-option span:nth-child(2){display:flex;min-width:0;flex:1;flex-direction:column}
.character-option small{margin-top:2px;color:var(--world-muted);font-size:11.5px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.character-option.selected{border-color:rgba(199,121,144,.5);background:rgba(244,219,227,.32);box-shadow:0 0 0 2px rgba(199,121,144,.12)}
.character-option:disabled{opacity:.45;cursor:not-allowed;filter:grayscale(.35)}
.letter-avatar{width:40px;height:40px;display:grid;place-items:center;flex:0 0 auto;border:1px solid rgba(255,255,255,.6);border-radius:50%;font-weight:700;color:var(--app-text-inverse)}
.letter-avatar.small{width:32px;height:32px}
.check{color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:18px}
.ordered-roster{margin-top:18px;padding-top:14px;border-top:1px solid var(--world-border)}
.ordered-roster h3{margin:0 0 8px;color:var(--world-ink);font-size:13px;font-weight:600}
.roster-row{display:flex;align-items:center;gap:9px;padding:9px 11px;margin-top:7px;border:1px solid var(--world-border);border-radius:12px;background:var(--world-surface-blue);min-width:0}
.roster-row .order{width:20px;flex:0 0 auto;color:var(--world-primary);font-family:var(--dream-font-annotation);font-weight:700}
.roster-row strong{flex:1;min-width:0;font-size:12.5px;overflow-wrap:anywhere}
.move-actions{display:flex;gap:4px;flex:0 0 auto}
@media(max-width:680px){.character-options{grid-template-columns:1fr}.roster-editor{padding:18px}.roster-row{flex-wrap:wrap}.move-actions{margin-left:auto}}
@media(prefers-reduced-motion:reduce){.character-option{transition:none}}
@media(forced-colors:active){.roster-editor,.character-option,.roster-row{border:1px solid CanvasText}}
</style>
