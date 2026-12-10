<template>
  <div class="agent-markdown" v-html="rendered"></div>
</template>

<script setup>
import { computed } from 'vue'
import { renderAgentMarkdown } from '../../utils/agentMarkdown'
const props = defineProps({ value: { type: String, default: '' } })
const rendered = computed(() => renderAgentMarkdown(props.value).html)
</script>

<style lang="scss" scoped>
.agent-markdown{min-width:0;color:var(--app-text);font-size:13px;line-height:1.75;overflow-wrap:anywhere}
.agent-markdown :deep(h1),.agent-markdown :deep(h2),.agent-markdown :deep(h3),.agent-markdown :deep(h4){margin:14px 0 6px;color:var(--app-text);font-family:var(--dream-font-display);line-height:1.45}
.agent-markdown :deep(h1){font-size:21px}
.agent-markdown :deep(h2){font-size:18px}
.agent-markdown :deep(h3){font-size:15.5px}
.agent-markdown :deep(h4){font-size:14px}
.agent-markdown :deep(p){margin:7px 0;white-space:normal}
.agent-markdown :deep(ul),.agent-markdown :deep(ol){margin:7px 0;padding-left:20px}
.agent-markdown :deep(li){margin:3px 0}
.agent-markdown :deep(strong),.agent-markdown :deep(b){font-weight:700;color:var(--app-text)}
.agent-markdown :deep(em),.agent-markdown :deep(i){font-style:italic}
.agent-markdown :deep(code){padding:1px 5px;border:1px solid var(--app-border);border-radius:5px;color:var(--app-accent-primary-strong);font-family:var(--dream-font-mono);font-size:12px;background:var(--app-surface-inset)}
.agent-markdown :deep(pre){margin:9px 0;padding:11px;border:1px solid var(--app-border);border-radius:9px;background:var(--app-surface-inset);overflow:auto}
.agent-markdown :deep(pre code){padding:0;border:0;color:var(--app-text);background:transparent;font-size:11.5px;line-height:1.6;white-space:pre-wrap}
.agent-markdown :deep(blockquote){margin:9px 0;padding:7px 12px;border-left:3px solid var(--dream-rose);color:var(--app-text-secondary);background:var(--app-surface-inset)}
.agent-markdown :deep(a){color:var(--app-accent-primary-strong);text-decoration:underline;overflow-wrap:anywhere}
.agent-markdown :deep(a:focus-visible){outline:2px solid var(--app-accent-secondary);outline-offset:2px}
.agent-markdown :deep(table){width:100%;margin:9px 0;border-collapse:collapse;font-size:12px}
.agent-markdown :deep(th),.agent-markdown :deep(td){padding:6px 8px;border:1px solid var(--app-border);text-align:left}
.agent-markdown :deep(hr){height:1px;margin:12px 0;border:0;background:var(--app-border)}
@media(forced-colors:active){.agent-markdown :deep(pre),.agent-markdown :deep(code),.agent-markdown :deep(table){border:1px solid CanvasText}}
</style>
