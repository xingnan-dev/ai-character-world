<template>
  <div class="world-page dream-module">
    <header class="page-header">
      <div><span class="eyebrow">MY UNIVERSES</span><h1>我的世界</h1><p>你的所有创作宇宙都汇聚于此。每个世界，等待你继续书写。</p></div>
      <el-button class="world-primary-button" type="primary" size="large" @click="router.push('/worlds/create')">＋ 创建世界</el-button>
    </header>
    <main v-loading="worldStore.loading">
      <div v-if="worldStore.error && !worldStore.loading" class="retry-card"><p>{{ worldStore.error }}</p><el-button @click="load">重新加载</el-button></div>
      <DreamEmptyState v-else-if="!worldStore.loading && worldStore.list.length === 0" title="还没有创建世界" description="描述一座城、一段关系，或一个还没写完的故事。" hint="创建后，你可以挑选 2～4 位 AI 角色，让世界开始运转。">
        <el-button class="world-primary-button" type="primary" @click="router.push('/worlds/create')">描述第一个世界</el-button>
      </DreamEmptyState>
      <div v-else class="world-grid">
        <article v-for="world in worldStore.list" :key="world.id" class="world-card" :class="accentForWorld(world.id)" @click="open(world.id)">
          <div class="world-cover" aria-hidden="true"><DuskStar :size="22" tone="rose" /><span></span><i></i></div>
          <div class="card-body"><div class="card-top"><span class="scene">{{ world.scene || '未命名场景' }}</span><span>{{ visibleWorldParticipants(world).length }} / 4 位角色</span></div>
          <h2>{{ world.name }}</h2><p>{{ world.atmosphere || world.background || '等待你补充世界氛围' }}</p>
          <div class="card-actions"><button type="button" class="world-card-link" @click.stop="open(world.id)">查看详情 →</button><button type="button" class="world-card-delete" @click.stop="remove(world)">删除</button></div>
          </div>
        </article>
      </div>
    </main>
  </div>
</template>
<script setup>
import { onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useWorldStore } from '../stores/world'
import DreamEmptyState from '../components/ui/DreamEmptyState.vue'
import DuskStar from '../components/ui/DuskStar.vue'
import { accentForWorld, visibleWorldParticipants } from '../utils/worldBuilder'
const router=useRouter(); const worldStore=useWorldStore()
const load=()=>worldStore.loadList().catch(error=>console.error('Load worlds failed:',error))
const open=id=>router.push(`/worlds/${id}`)
async function remove(world){try{await ElMessageBox.confirm(`确定删除世界“${world.name}”吗？`,'删除世界',{type:'warning',customClass:'dream-module-message',confirmButtonText:'删除',cancelButtonText:'取消'})}catch{return}try{await worldStore.remove(world.id);ElMessage.success('世界已删除');await worldStore.loadList()}catch(error){console.error('Delete world failed:',error)}}
onMounted(()=>{worldStore.clearTransient();load()}); onUnmounted(()=>{worldStore.error=''})
</script>
<style lang="scss" scoped>
.world-page{min-width:0;min-height:100%;padding:clamp(20px,3vw,34px) 24px 48px;color:var(--world-ink);background:transparent}
.page-header,main{width:min(1180px,100%);margin:auto}
.page-header{display:flex;justify-content:space-between;align-items:flex-end;gap:20px;padding:0 0 22px}
.eyebrow{color:var(--world-primary);letter-spacing:1.6px;font-size:var(--app-type-label);font-weight:800}
h1{margin:7px 0 4px;color:var(--world-ink);font-size:var(--app-type-page-title);line-height:1.24;letter-spacing:-.01em}
.page-header p,.world-card p{color:var(--world-muted);font-size:13px;line-height:1.7}
.world-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px;padding-bottom:40px}
.world-card{overflow:hidden;min-width:0;min-height:318px;border:1px solid var(--world-border);border-radius:20px;background:var(--world-surface);box-shadow:var(--world-shadow-inset);cursor:pointer;transition:transform var(--app-motion-normal) var(--app-ease-standard),box-shadow var(--app-motion-normal) var(--app-ease-standard),border-color var(--app-motion-normal) var(--app-ease-standard)}
.world-card:hover{transform:translateY(-3px);border-color:rgba(199,121,144,.36);box-shadow:var(--world-shadow-lg)}
.world-card h2{margin:14px 0 7px;color:var(--world-ink);font-size:22px;line-height:1.35;overflow-wrap:anywhere}
.world-card p{min-height:46px;display:-webkit-box;overflow:hidden;overflow-wrap:anywhere;-webkit-line-clamp:2;-webkit-box-orient:vertical}
.world-cover{position:relative;height:118px;display:grid;place-items:center;overflow:hidden;border-bottom:1px solid var(--world-border);background:linear-gradient(150deg,rgba(244,219,227,.4),rgba(255,252,247,.82) 48%,rgba(223,233,241,.46))}
.world-cover span{position:absolute;width:132px;height:132px;border:1px solid rgba(188,126,143,.26);border-radius:50%;transform:rotate(-12deg)}
.world-cover i{position:absolute;width:46px;height:46px;right:22px;bottom:-18px;border:1px solid rgba(48,52,83,.18);border-radius:50%}
.world-cover :deep(.dusk-star){position:relative;z-index:1;opacity:.9}
.accent-sky,.accent-mint,.accent-peach{--accent:var(--world-primary);--accent-soft:var(--world-primary-soft)}
.card-body{padding:18px 20px}
.card-top,.card-actions{display:flex;justify-content:space-between;align-items:center;gap:8px}
.card-top{font-size:11.5px;color:var(--world-muted)}
.scene{max-width:66%;overflow:hidden;padding:4px 9px;border:1px solid rgba(199,121,144,.22);border-radius:var(--world-radius-pill);color:var(--world-primary);font-size:11px;text-overflow:ellipsis;white-space:nowrap;background:rgba(244,219,227,.3)}
.card-actions{margin-top:18px;padding-top:13px;border-top:1px solid var(--world-border)}
.world-card-link{color:var(--world-primary);font-size:12px;font-weight:700}
.world-card-link::after{content:" →";font-family:var(--dream-font-annotation)}
.world-card-delete{color:var(--world-danger);font-size:12px;font-weight:600}
.retry-card{padding:24px;border:1px solid rgba(162,78,65,.24);border-radius:18px;color:var(--world-danger);text-align:center;background:var(--world-danger-soft)}
.retry-card p{margin:0 0 12px}
:deep(.world-primary-button.el-button--primary){--el-button-text-color:var(--app-text-inverse);--el-button-bg-color:var(--app-primary-strong);--el-button-border-color:var(--app-primary-strong);--el-button-hover-text-color:var(--app-text-inverse);--el-button-hover-bg-color:var(--app-primary);--el-button-hover-border-color:var(--app-primary);--el-button-active-text-color:var(--app-text-inverse);--el-button-active-bg-color:var(--app-primary-strong);--el-button-active-border-color:var(--app-primary-strong);--el-button-disabled-text-color:var(--app-text-inverse);--el-button-disabled-bg-color:#60637a;--el-button-disabled-border-color:#60637a;color:var(--app-text-inverse);font-weight:700}
:deep(.world-primary-button.el-button--primary:hover),:deep(.world-primary-button.el-button--primary:focus-visible),:deep(.world-primary-button.el-button--primary.is-loading){color:var(--app-text-inverse)}
:deep(.world-primary-button.el-button--primary:focus-visible){box-shadow:var(--app-focus-ring)}
:deep(.world-primary-button.el-button--primary.is-disabled),:deep(.world-primary-button.el-button--primary:disabled){color:var(--app-text-inverse);opacity:1}
@media(max-width:850px){.world-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:600px){.world-page{padding:20px 16px 40px}.page-header{align-items:flex-start;gap:16px;flex-direction:column}.page-header :deep(.el-button){width:100%}.world-grid{grid-template-columns:1fr}.world-card{min-height:0}h1{font-size:clamp(28px,9vw,34px)}}
@media(prefers-reduced-motion:reduce){.world-card{transition:none}.world-card:hover{transform:none}}
@media(forced-colors:active){.world-card,.retry-card{border:1px solid CanvasText}}
</style>
