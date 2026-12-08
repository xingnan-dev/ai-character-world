<template>
  <header class="app-top-nav">
    <div class="app-top-nav__inner">
      <RouterLink class="app-top-nav__brand" to="/home" aria-label="AIworld 首页">
        <span class="app-top-nav__brand-mark" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="21" height="21">
            <ellipse cx="12" cy="12" rx="9.5" ry="5.4" transform="rotate(-18 12 12)" fill="none" stroke="currentColor" stroke-width="1.1" />
            <circle cx="12" cy="12" r="2.1" fill="none" stroke="currentColor" stroke-width="1.1" />
            <circle cx="12" cy="12" r="0.9" fill="currentColor" opacity="0.68" />
          </svg>
        </span>
        <span class="app-top-nav__wordmark">AIworld</span>
        <span class="app-top-nav__edition dream-script" aria-hidden="true">dreamlight</span>
      </RouterLink>
      <nav class="app-top-nav__links" aria-label="主导航">
        <RouterLink v-for="item in navigationItems" :key="item.section" :to="item.to" class="app-top-nav__link" :class="{ 'is-active': activeSection === item.section }" :aria-current="activeSection === item.section ? 'page' : undefined">{{ item.label }}</RouterLink>
      </nav>
      <el-dropdown trigger="click" placement="bottom-end">
        <button class="app-top-nav__user" type="button" :aria-label="`${displayName}的用户菜单`"><span aria-hidden="true">{{ userInitial }}</span></button>
        <template #dropdown><el-dropdown-menu><el-dropdown-item disabled>{{ displayName }}</el-dropdown-item><el-dropdown-item divided @click="logout">退出登录</el-dropdown-item></el-dropdown-menu></template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'
const route=useRoute(),router=useRouter(),userStore=useUserStore()
const navigationItems=[{label:'首页',to:'/home',section:'home'},{label:'角色',to:'/characters',section:'characters'},{label:'世界',to:'/worlds',section:'worlds'},{label:'聊天',to:'/chat',section:'chat'},{label:'Agent',to:'/agent',section:'agent'}]
const pathSection=computed(()=>route.path==='/home'?'home':route.path.startsWith('/character')?'characters':route.path.startsWith('/worlds')?'worlds':route.path.startsWith('/chat')?'chat':route.path.startsWith('/agent')?'agent':'')
const activeSection=computed(()=>route.meta.navSection||pathSection.value)
const displayName=computed(()=>userStore.nickname||'用户')
const userInitial=computed(()=>displayName.value.trim().charAt(0).toUpperCase()||'U')
async function logout(){await userStore.logout();await router.push('/login')}
</script>

<style lang="scss" scoped>
.app-top-nav{position:sticky;top:0;z-index:30;flex:0 0 auto;color:var(--dream-ink);background:rgba(249,245,243,.78);border-bottom:1px solid rgba(58,62,91,.09);box-shadow:0 1px 0 rgba(255,255,255,.5);backdrop-filter:blur(20px) saturate(1.06)}
.app-top-nav__inner{width:min(var(--app-content-width,1180px),calc(100% - 48px));min-height:var(--dream-nav-h,64px);margin:0 auto;display:grid;grid-template-columns:minmax(max-content,1fr) auto minmax(40px,1fr);align-items:center;gap:20px}
.app-top-nav__brand{width:max-content;min-height:44px;display:inline-flex;align-items:center;gap:9px;border-radius:var(--dream-radius-sm);color:var(--dream-ink);white-space:nowrap}
.app-top-nav__brand:hover{color:var(--dream-rose)}
.app-top-nav__brand-mark{display:grid;place-items:center;color:var(--dream-rose);opacity:.86}
.app-top-nav__wordmark{font-family:var(--dream-font-latin);font-size:22px;font-weight:600;line-height:1;letter-spacing:.02em}
.app-top-nav__edition{margin-left:-2px;padding-top:8px;color:var(--dream-rose);font-size:15px;line-height:1;opacity:.82}
.app-top-nav__links{display:flex;align-items:center;gap:2px;padding:3px;border:1px solid var(--dream-line-soft);border-radius:var(--dream-radius-pill);background:rgba(255,252,247,.42)}
.app-top-nav__link{position:relative;min-width:48px;min-height:38px;display:grid;place-items:center;padding:0 14px;border-radius:var(--dream-radius-pill);color:var(--dream-ink-3);font-size:12.5px;font-weight:400;letter-spacing:.04em;touch-action:manipulation;transition:color var(--dream-motion) var(--dream-ease),background var(--dream-motion) var(--dream-ease)}
.app-top-nav__link::after{content:'';position:absolute;right:16px;bottom:5px;left:16px;height:1px;transform:scaleX(0);background:linear-gradient(90deg,var(--dream-rose),var(--dream-ice));transition:transform var(--dream-motion) var(--dream-ease)}
.app-top-nav__link:hover{color:var(--dream-ink);background:rgba(255,255,255,.38)}
.app-top-nav__link.is-active{color:var(--dream-ink);font-weight:500;background:rgba(255,253,249,.76)}
.app-top-nav__link.is-active::after{transform:scaleX(1)}
.app-top-nav__user{width:38px;height:38px;justify-self:end;display:grid;place-items:center;border:1px solid rgba(58,62,91,.18);border-radius:50%;color:var(--dream-ink);font-family:var(--dream-font-display);font-size:15px;font-weight:600;background:radial-gradient(circle at 30% 25%,rgba(255,255,255,.72),transparent 58%),linear-gradient(145deg,rgba(216,231,238,.72),rgba(244,227,231,.68));box-shadow:0 0 0 3px rgba(255,255,255,.44);touch-action:manipulation}
.app-top-nav__brand:focus-visible,.app-top-nav__link:focus-visible,.app-top-nav__user:focus-visible{outline:2px solid var(--dream-focus);outline-offset:3px;box-shadow:var(--dream-focus-ring)}
@media(max-width:1024px) and (min-width:761px){.app-top-nav__inner{width:calc(100% - 36px);gap:14px}.app-top-nav__links{gap:0}.app-top-nav__link{padding:0 10px;font-size:12px}.app-top-nav__edition{display:none}}
@media(max-width:760px){.app-top-nav__inner{width:calc(100% - 28px);min-height:112px;grid-template-columns:minmax(0,1fr) auto;grid-template-rows:58px 48px;gap:0 12px}.app-top-nav__brand{min-width:0;max-width:100%;font-size:17px}.app-top-nav__wordmark{font-size:19px}.app-top-nav__edition{padding-top:6px;font-size:13px}.app-top-nav__links{grid-column:1/-1;grid-row:2;width:100%;justify-content:space-between;gap:0;padding:2px}.app-top-nav__link{flex:1 1 0;min-width:0;min-height:44px;padding:0 4px;font-size:13px}.app-top-nav__link::after{right:9px;bottom:3px;left:9px}.app-top-nav__user{width:44px;height:44px}}
@media(max-width:420px){.app-top-nav__inner{width:calc(100% - 20px)}.app-top-nav__edition{display:none}.app-top-nav__link{font-size:12px}.app-top-nav{backdrop-filter:blur(12px)}}
@media(forced-colors:active){.app-top-nav,.app-top-nav__link.is-active,.app-top-nav__user{border:1px solid CanvasText}.app-top-nav__link.is-active::after{background:Highlight}}
</style>
