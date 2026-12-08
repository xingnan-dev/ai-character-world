<template>
  <section class="dream-empty-state" :class="{ 'is-compact': compact }">
    <span class="dream-empty-state__star" aria-hidden="true"><DuskStar :size="compact ? 20 : 26" tone="rose" /></span>
    <div class="dream-empty-state__copy">
      <h2 v-if="title">{{ title }}</h2>
      <p v-if="description">{{ description }}</p>
      <p v-if="hint" class="dream-empty-state__hint">{{ hint }}</p>
    </div>
    <div v-if="$slots.default" class="dream-empty-state__actions"><slot /></div>
  </section>
</template>

<script setup>
import DuskStar from './DuskStar.vue'

defineProps({
  title: { type: String, default: '' },
  description: { type: String, default: '' },
  hint: { type: String, default: '' },
  compact: { type: Boolean, default: false }
})
</script>

<style lang="scss" scoped>
.dream-empty-state{display:flex;align-items:center;gap:16px;min-width:0;min-height:156px;padding:20px 22px;border:1px solid var(--dream-line-soft);border-radius:18px;background:rgba(255,252,247,.62);box-shadow:var(--dream-shadow-inset);color:var(--dream-ink)}
.dream-empty-state__star{width:54px;height:54px;display:grid;place-items:center;flex:0 0 auto;border:1px solid rgba(188,126,143,.24);border-radius:50%;color:var(--dream-rose);background:rgba(244,219,227,.4)}
.dream-empty-state__copy{min-width:0}
.dream-empty-state__copy h2{color:var(--dream-ink);font-family:var(--dream-font-display);font-size:19px;font-weight:600;line-height:1.4}
.dream-empty-state__copy p{margin-top:4px;color:var(--dream-ink-2);font-size:12.5px;line-height:1.7;overflow-wrap:anywhere}
.dream-empty-state__hint{margin-top:6px!important;color:var(--dream-ink-3)!important;font-size:11.5px!important}
.dream-empty-state__actions{display:flex;align-items:center;flex-wrap:wrap;gap:8px;margin-left:auto;flex:0 0 auto}
.dream-empty-state.is-compact{min-height:112px;gap:12px;padding:16px 18px}
.dream-empty-state.is-compact .dream-empty-state__star{width:44px;height:44px}
.dream-empty-state.is-compact .dream-empty-state__copy h2{font-size:16.5px}
.dream-empty-state.is-compact .dream-empty-state__copy p{font-size:12px}
@media(max-width:640px){.dream-empty-state{align-items:flex-start;flex-direction:column}.dream-empty-state__actions{margin-left:0}.dream-empty-state__actions :deep(.el-button){width:100%}}
</style>
