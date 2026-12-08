<template>
  <section class="composer">
    <div v-if="notice" class="notice" :class="{ busy: queueBusy }"><span>{{ notice }}</span><el-button v-if="canRecover" size="small" @click="$emit('recover')">恢复执行</el-button></div>
    <el-input
      :model-value="modelValue"
      type="textarea"
      :rows="3"
      maxlength="4000"
      show-word-limit
      resize="none"
      placeholder="你想在这个世界里说些什么？"
      :disabled="busy"
      @update:model-value="$emit('update:modelValue', $event)"
      @keydown.ctrl.enter.prevent="$emit('send')"
      @keydown.meta.enter.prevent="$emit('send')"
    />
    <div class="composer-actions"><span>{{ busy ? '请等待本轮角色依次回应' : 'Ctrl / ⌘ + Enter 发送' }}</span><el-button type="primary" :loading="sending" :disabled="busy || !modelValue.trim() || modelValue.trim().length > 4000" @click="$emit('send')">发送本轮</el-button></div>
  </section>
</template>

<script setup>
defineProps({ modelValue: { type: String, default: '' }, busy: Boolean, sending: Boolean, notice: String, queueBusy: Boolean, canRecover: Boolean })
defineEmits(['update:modelValue', 'send', 'recover'])
</script>

<style lang="scss" scoped>
.composer{position:sticky;bottom:14px;z-index:3;margin-top:14px;padding:14px;border:1px solid var(--world-border);border-radius:18px;background:var(--dream-surface-strong);box-shadow:var(--world-shadow-lg);backdrop-filter:blur(12px)}
.notice{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:10px;margin-bottom:10px;padding:8px 11px;border:1px solid rgba(199,121,144,.22);border-radius:11px;color:var(--world-primary);font-size:12px;line-height:1.6;background:rgba(244,219,227,.28)}
.notice.busy{color:var(--world-warning);border-color:rgba(205,138,97,.24);background:var(--world-warning-soft)}
.notice span{min-width:0;overflow-wrap:anywhere}
.composer-actions{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:10px}
.composer-actions span{color:var(--world-muted);font-size:11.5px}
:deep(.el-textarea__inner){color:var(--world-ink);line-height:1.65;background:var(--world-surface);box-shadow:0 0 0 1px var(--world-border) inset}
:deep(.el-textarea__inner:focus){box-shadow:0 0 0 1px var(--dream-rose) inset,0 0 0 3px rgba(199,121,144,.14)}
@media(max-width:620px){.composer{position:static;bottom:auto;padding:11px}.notice{align-items:flex-start;flex-direction:column}.composer-actions span{max-width:52%}.composer-actions :deep(.el-button){flex:0 0 auto}}
@media(forced-colors:active){.composer,.notice{border:1px solid CanvasText}}
</style>
