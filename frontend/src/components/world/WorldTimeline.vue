<template>
  <section ref="panel" class="timeline-panel" aria-live="polite">
    <div class="timeline-heading">
      <div><span>STORY TIMELINE</span><h2>世界里的对话</h2></div>
      <el-button v-if="hasMore" :loading="loadingMore" @click="loadOlder">加载更早记录</el-button>
      <span v-else-if="viewItems.length && historyLoaded" class="history-end">已到最早记录</span>
    </div>
    <DreamEmptyState v-if="!viewItems.length" compact title="还没有互动记录" description="在下方输入第一句话，让角色们依次回应，故事就从此开始。" hint="每次发送会生成一轮新的世界事件。" />
    <div v-else class="round-list">
      <article v-for="item in viewItems" :key="item.round.id" class="round-block" :data-round-id="item.round.id">
        <div class="round-meta"><time>{{ timeText(item.round.createTime) }}</time><span :class="`round-${item.round.status.toLowerCase()}`">{{ roundText(item.round.status) }}</span></div>
        <div v-for="event in item.events" :key="event.id" class="event" :class="`${event.kind.toLowerCase()}-event`">
          <template v-if="event.kind === 'USER'">
            <div class="event-body"><b>{{ event.actor.name }}</b><p>{{ event.content }}</p></div><span class="avatar user-avatar" :style="{ background: event.actor.avatarColor }">{{ event.actor.initial }}</span>
          </template>
          <template v-else-if="event.kind === 'AI'">
            <span class="avatar" :style="{ background: event.actor.avatarColor }">{{ event.actor.initial }}</span>
            <div class="event-body"><b>{{ event.actor.name }}</b><p v-if="event.status === 'COMPLETED'">{{ event.content }}</p><p v-else class="failed">{{ errorText(event.errorCode) }}</p></div>
          </template>
          <template v-else>
            <span class="avatar unknown-avatar" :style="{ background: event.actor.avatarColor }">{{ event.actor.initial }}</span>
            <div class="event-body"><b>{{ event.actor.name }}</b><p v-if="event.status === 'COMPLETED'">{{ event.content }}</p><p v-else class="failed">{{ errorText(event.errorCode) }}</p></div>
          </template>
        </div>
        <div v-if="['PENDING','RUNNING'].includes(item.round.status)" class="waiting"><i></i><i></i><i></i><span>角色正在依次回应</span></div>
        <p v-if="item.round.status === 'PARTIAL_FAILED'" class="round-warning">{{ errorText(item.round.errorCode) }}</p>
        <p v-if="item.round.status === 'FAILED'" class="round-warning failed">{{ errorText(item.round.errorCode) }}</p>
      </article>
    </div>
    <div ref="sentinel" class="timeline-sentinel" aria-hidden="true"></div>
    <div v-if="newResponses" class="new-responses"><el-button size="small" @click="goLatest">有新回应，回到最新</el-button></div>
    <div v-if="historyError" class="history-error"><span>{{ historyError }}</span><el-button link type="primary" :loading="loadingMore" @click="loadOlder">重试</el-button></div>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import DreamEmptyState from '../ui/DreamEmptyState.vue'
import { worldInteractionErrorMessage } from '../../utils/worldInteraction'
import { buildWorldTimelineViewModel } from '../../utils/worldTimelineViewModel'
import { calculateAnchorAdjustment, classifyTimelineUpdate, isNearBottom } from '../../utils/worldTimelineScroll'

const props = defineProps({
  items: { type: Array, default: () => [] },
  participants: { type: Array, default: () => [] },
  hasMore: Boolean,
  loadingMore: Boolean,
  historyError: { type: String, default: '' }
})
const emit = defineEmits(['load-more'])
const panel = ref(null)
const sentinel = ref(null)
const nearBottom = ref(true)
const newResponses = ref(false)
const historyLoaded = ref(false)
let previousItems = []
let historyAnchor = null

function scrollElement() { return document.scrollingElement || document.documentElement }
function updateBottom() { const el = scrollElement(); nearBottom.value = isNearBottom({ scrollTop: window.scrollY, clientHeight: window.innerHeight, scrollHeight: el.scrollHeight }) }
function goLatest() { sentinel.value?.scrollIntoView({ behavior: 'smooth', block: 'end' }); newResponses.value = false; nearBottom.value = true }
function firstVisibleRound() {
  const nodes = [...(panel.value?.querySelectorAll('[data-round-id]') || [])]
  return nodes.map(node => ({ id: node.dataset.roundId, top: node.getBoundingClientRect().top })).find(entry => entry.top >= 0) || null
}
function loadOlder() { historyAnchor = firstVisibleRound(); emit('load-more') }

const viewItems = computed(() => buildWorldTimelineViewModel(props.items, props.participants))
watch(() => props.items, async next => {
  const update = classifyTimelineUpdate(previousItems, next, { historyLoad: Boolean(historyAnchor) })
  previousItems = Array.isArray(next) ? next.slice() : []
  await nextTick()
  if (update === 'INITIAL') { if (viewItems.value.length) goLatest(); return }
  if (update === 'HISTORY_PREPEND' && historyAnchor) {
    const node = panel.value?.querySelector(`[data-round-id="${CSS.escape(String(historyAnchor.id))}"]`)
    const adjustment = calculateAnchorAdjustment(historyAnchor.top, node?.getBoundingClientRect().top)
    if (node) window.scrollBy(0, adjustment)
    historyAnchor = null
  } else if ((update === 'TAIL_APPEND' || update === 'TAIL_UPDATE') && nearBottom.value) goLatest()
  else if (update !== 'UNCHANGED' && !nearBottom.value) newResponses.value = true
}, { immediate: true })
watch(() => props.loadingMore, (loading, wasLoading) => {
  if (wasLoading && !loading && !props.historyError) historyLoaded.value = true
})
watch(() => props.historyError, error => { if (error) historyAnchor = null })
watch(() => props.items.length, length => { if (!length) { historyLoaded.value = false; newResponses.value = false; historyAnchor = null } })
onMounted(async () => { updateBottom(); window.addEventListener('scroll', updateBottom, { passive: true }); if (viewItems.value.length) await nextTick(); if (viewItems.value.length && previousItems.length) goLatest() })
onBeforeUnmount(() => window.removeEventListener('scroll', updateBottom))
const errorText = code => worldInteractionErrorMessage(code, '该角色暂时未能回应')
const roundText = status => ({ PENDING: '等待中', RUNNING: '进行中', COMPLETED: '已完成', PARTIAL_FAILED: '部分完成', FAILED: '未完成' })[status] || status
const timeText = value => value ? new Date(value).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : ''
</script>

<style lang="scss" scoped>
.timeline-panel{min-width:0;padding:clamp(16px,2.4vw,22px);border:1px solid var(--world-border);border-radius:20px;background:var(--world-surface);box-shadow:var(--world-shadow-inset)}
.timeline-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:18px}
.timeline-heading>div>span{color:var(--world-primary);font-family:var(--dream-font-annotation);font-size:var(--app-type-label);letter-spacing:1.4px}
.timeline-heading h2{margin:4px 0 0;color:var(--world-ink);font-family:var(--dream-font-display);font-size:19px;font-weight:600}
.timeline-heading .el-button{margin-left:auto}
.history-end{color:var(--world-muted);font-size:11.5px}
.round-list{display:flex;flex-direction:column;gap:20px}
.round-block{position:relative;padding-bottom:18px;border-bottom:1px dashed var(--world-border)}
.round-block:last-child{padding-bottom:0;border-bottom:0}
.round-meta{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:11px;color:var(--world-muted);font-size:11px}
.round-meta span{padding:3px 8px;border:1px solid rgba(91,147,122,.2);border-radius:var(--world-radius-pill);color:var(--world-success);font-weight:600;background:var(--world-success-soft)}
.round-meta .round-running,.round-meta .round-pending{color:var(--world-primary);border-color:rgba(199,121,144,.22);background:rgba(244,219,227,.3)}
.round-meta .round-partial_failed{color:var(--world-warning);border-color:rgba(205,138,97,.24);background:var(--world-warning-soft)}
.round-meta .round-failed{color:var(--world-danger);border-color:rgba(185,109,116,.24);background:var(--world-danger-soft)}
.event{display:flex;align-items:flex-start;gap:9px;margin:10px 0;min-width:0}
.user-event{justify-content:flex-end}
.avatar{width:36px;height:36px;display:grid;place-items:center;flex:0 0 auto;border:2px solid rgba(255,255,255,.6);border-radius:50%;color:var(--app-text-inverse);font-weight:700;box-shadow:var(--world-shadow-sm)}
.user-avatar{color:#6e3218}
.event-body{min-width:0;max-width:min(80%,620px)}
.event-body b{display:block;margin:0 3px 3px;color:var(--world-muted);font-size:11.5px;font-weight:600;overflow-wrap:anywhere}
.user-event .event-body b{text-align:right}
.event-body p{margin:0;padding:10px 13px;border:1px solid var(--world-border);border-radius:5px 14px 14px 14px;color:var(--world-ink);font-size:13px;line-height:1.68;white-space:pre-wrap;overflow-wrap:anywhere;background:var(--world-surface-blue)}
.user-event .event-body p{border-color:rgba(199,121,144,.2);border-radius:14px 5px 14px 14px;background:rgba(244,219,227,.34)}
.event-body p.failed,.round-warning.failed{color:var(--world-danger);border-color:rgba(185,109,116,.22);background:var(--world-danger-soft)}
.waiting{display:flex;align-items:center;gap:4px;margin:12px 0 0 45px;color:var(--world-muted);font-size:11.5px}
.waiting i{width:5px;height:5px;border-radius:50%;background:var(--dream-rose);animation:bounce 1.2s infinite}
.waiting i:nth-child(2){animation-delay:.15s}
.waiting i:nth-child(3){animation-delay:.3s}
.waiting span{margin-left:6px}
.round-warning{margin:9px 0 0 45px;padding:8px 11px;border:1px solid rgba(205,138,97,.24);border-radius:10px;color:var(--world-warning);font-size:11.5px;line-height:1.65;background:var(--world-warning-soft);overflow-wrap:anywhere}
.new-responses,.history-error{display:flex;align-items:center;justify-content:center;gap:10px;margin-top:12px;font-size:12px;color:var(--world-muted)}
.history-error{justify-content:space-between;padding:8px 11px;border:1px solid rgba(185,109,116,.2);border-radius:10px;background:var(--world-danger-soft);color:var(--world-danger)}
@keyframes bounce{0%,60%,100%{transform:translateY(0)}30%{transform:translateY(-4px)}}
@media(max-width:620px){.timeline-panel{padding:15px}.timeline-heading{align-items:flex-start;flex-wrap:wrap}.timeline-heading h2{font-size:18px}.timeline-heading .el-button{padding:6px 9px}.event-body{max-width:84%}.round-warning,.waiting{margin-left:0}}
@media(prefers-reduced-motion:reduce){.waiting i{animation:none}}
@media(forced-colors:active){.timeline-panel,.event-body p,.round-warning{border:1px solid CanvasText}}
</style>
