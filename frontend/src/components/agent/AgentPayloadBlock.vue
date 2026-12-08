<template>
  <section class="payload-block">
    <header><h4>{{ title }}</h4><span>{{ payload.kind==='json'?'Structured JSON':'Text' }}</span></header>
    <pre :class="{ 'is-collapsed': payload.isLong&&!expanded }">{{ payload.formatted }}</pre>
    <button v-if="payload.isLong" type="button" :aria-label="`${expanded?'Collapse':'Expand'} ${title}`" @click="expanded=!expanded">{{ expanded?'收起':'展开全部' }}</button>
  </section>
</template>

<script setup>
import { ref } from 'vue'
defineProps({title:{type:String,required:true},payload:{type:Object,required:true}})
const expanded=ref(false)
</script>

<style lang="scss" scoped>
.payload-block{min-width:0;padding:12px;border:1px solid var(--app-border);border-radius:12px;background:var(--app-surface-inset)}
.payload-block header{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px}
.payload-block h4{margin:0;color:var(--app-text);font-family:var(--dream-font-body);font-size:12px;font-weight:600}
.payload-block header span{color:var(--app-text-muted);font-family:var(--dream-font-annotation);font-size:10px;letter-spacing:.04em}
.payload-block pre{max-width:100%;max-height:420px;overflow:auto;margin:0;padding:11px;border:1px solid var(--app-border);border-radius:9px;color:var(--app-text);font-family:var(--dream-font-mono);font-size:11.5px;line-height:1.6;white-space:pre-wrap;overflow-wrap:anywhere;word-break:break-word;background:var(--app-surface)}
.payload-block pre.is-collapsed{max-height:150px;overflow:hidden;mask-image:linear-gradient(#000 65%,transparent)}
.payload-block button{margin-top:8px;color:var(--app-accent-primary-strong);font-size:11.5px;font-weight:600}
.payload-block button:focus-visible{outline:2px solid var(--app-accent-secondary);outline-offset:2px}
@media(forced-colors:active){.payload-block,.payload-block pre{border:1px solid CanvasText}}
</style>
