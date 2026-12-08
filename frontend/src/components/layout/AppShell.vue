<template><div class="app-shell app-v2-theme" :class="{ 'app-shell--dreamlight': dreamlight }"><AppTopNav /><main class="app-shell__content"><slot /></main></div></template>
<script setup>
import AppTopNav from './AppTopNav.vue'
defineProps({ dreamlight: { type: Boolean, default: false } })
</script>
<style lang="scss" scoped>
.app-shell{--app-content-width:1180px;position:relative;isolation:isolate;min-width:0;min-height:100dvh;display:flex;flex-direction:column;overflow-x:clip;color:var(--app-text-primary);background:linear-gradient(135deg,var(--app-atmosphere-warm-ivory),rgba(247,246,241,.94) 48%,rgba(248,241,246,.92))}
.app-shell::before{content:'';position:fixed;z-index:-2;inset:-14vmax;pointer-events:none;opacity:var(--app-aura-opacity);background:radial-gradient(ellipse at 12% 15%,var(--app-atmosphere-mint),transparent 28%),radial-gradient(ellipse at 37% 4%,var(--app-atmosphere-mist-blue),transparent 27%),radial-gradient(ellipse at 72% 9%,var(--app-atmosphere-soft-pink),transparent 29%),radial-gradient(ellipse at 94% 25%,var(--app-atmosphere-pale-violet),transparent 30%),radial-gradient(ellipse at 75% 92%,rgba(92,190,230,.16),transparent 32%);filter:blur(42px);transform:translateZ(0)}
.app-shell::after{content:'';position:fixed;z-index:-1;inset:0;pointer-events:none;opacity:.35;background-image:radial-gradient(circle at 16% 21%,rgba(255,255,255,.8) 0 1px,transparent 1.8px),radial-gradient(circle at 81% 16%,rgba(255,255,255,.7) 0 1px,transparent 2px);background-size:190px 190px,260px 260px}
.app-shell__content{position:relative;z-index:1;width:100%;min-width:0;flex:1 1 auto;display:flex;flex-direction:column}.app-shell__content :deep(> *){width:100%;min-width:0;min-height:0;flex:1 0 auto}
.app-shell--dreamlight{--app-content-width:1180px;font-family:var(--dream-font-body);color:var(--dream-ink);background:radial-gradient(ellipse 58% 52% at 86% 4%,rgba(143,185,208,.34),transparent 64%),radial-gradient(ellipse 48% 48% at 12% 96%,rgba(229,166,181,.27),transparent 68%),radial-gradient(ellipse 52% 46% at 50% 38%,rgba(255,251,243,.56),transparent 72%),linear-gradient(164deg,#f4efed 0%,var(--dream-page) 48%,#ebe7ed 100%)}
.app-shell--dreamlight::before{inset:0;opacity:1;background:radial-gradient(ellipse 34% 30% at 78% 16%,rgba(255,241,234,.7),transparent 70%),radial-gradient(ellipse 26% 34% at 15% 56%,rgba(174,201,220,.17),transparent 70%),radial-gradient(ellipse 32% 24% at 66% 92%,rgba(245,202,210,.18),transparent 74%);filter:none;transform:none}
.app-shell--dreamlight::after{opacity:.055;mix-blend-mode:multiply;background-image:url("../../assets/dreamlight/art/grain-tile.png");background-size:256px 256px}
@media(max-width:1024px){.app-shell{--app-content-width:960px}.app-shell::before{filter:blur(32px)}}
@media(max-width:768px){.app-shell::before{inset:-8vmax;opacity:.58;filter:blur(24px)}.app-shell::after{opacity:.2}.app-shell--dreamlight::before{inset:0;opacity:1;filter:none}.app-shell--dreamlight::after{opacity:.055}}
@media(prefers-reduced-motion:reduce){.app-shell::before,.app-shell::after{animation:none!important}}
@media(forced-colors:active){.app-shell{background:Canvas}.app-shell::before,.app-shell::after{display:none}}
</style>
