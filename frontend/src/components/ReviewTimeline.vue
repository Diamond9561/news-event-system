<template>
  <div class="review-timeline" :class="{ compact }">
    <el-empty v-if="!ordered.length" description="暂无审核记录" :image-size="58" />
    <article v-for="item in ordered" :key="item.id" class="timeline-row" :class="actionMeta(item.action).className">
      <div class="timeline-rail">
        <span class="action-icon">
          <svg v-if="item.action === 'submit'" viewBox="0 0 24 24"><path d="M4 11.5 20 4l-5 16-4-6-7-2.5zm8.6 1.4L16 8l-6.1 3.2 2.7 1.7z" fill="currentColor"/></svg>
          <svg v-else-if="item.action === 'resubmit'" viewBox="0 0 24 24"><path d="M12 4a8 8 0 1 0 7.75 10h-2.1A6 6 0 1 1 12 6c1.66 0 3.14.67 4.22 1.76L13 11h7V4l-3.13 3.13A7.97 7.97 0 0 0 12 4z" fill="currentColor"/></svg>
          <svg v-else-if="item.action === 'approve'" viewBox="0 0 24 24"><path d="M9.2 16.4 4.8 12l-1.4 1.4 5.8 5.8L21 7.4 19.6 6 9.2 16.4z" fill="currentColor"/></svg>
          <svg v-else-if="item.action === 'reject'" viewBox="0 0 24 24"><path d="M6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12 19 6.4 17.6 5 12 10.6 6.4 5z" fill="currentColor"/></svg>
          <svg v-else-if="item.action === 'reviewing'" viewBox="0 0 24 24"><path d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zm1 4v5l3.6 2.1-.8 1.4L11 12.8V7h2zm-8 7H2.8a9.3 9.3 0 0 0 5 6.5L9 19.5A7 7 0 0 1 5 14zm14 0a7 7 0 0 1-4 5.5l1.2 1.6a9.3 9.3 0 0 0 5-6.5H19v-.6z" fill="currentColor"/></svg>
          <svg v-else viewBox="0 0 24 24"><path d="M6 11h12v2H6z" fill="currentColor"/></svg>
        </span>
        <i v-if="index < ordered.length - 1"></i>
      </div>
      <div class="timeline-content">
        <div class="timeline-head">
          <div><span class="action-label">{{ actionMeta(item.action).label }}</span><button v-if="showNewsTitle && item.newsTitle" type="button" class="timeline-news-title" :class="{ clickable: clickableNews && item.newsId }" @click.stop="clickableNews && $emit('news-click', item)">{{ item.newsTitle }}</button></div>
          <time>{{ formatTime(item.createTime) }}</time>
        </div>
        <p>{{ item.comment || '无补充意见' }}</p>
        <small v-if="item.reviewerName">{{ actionMeta(item.action).actorLabel }}：{{ item.reviewerName }}</small>
      </div>
    </article>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  records: { type: Array, default: () => [] },
  showNewsTitle: { type: Boolean, default: false },
  clickableNews: { type: Boolean, default: false },
  compact: { type: Boolean, default: false },
})
const emit = defineEmits(['news-click'])

const actionMap = {
  submit: { label: '提交审核', actorLabel: '提交人', className: 'submit' },
  resubmit: { label: '修改重提', actorLabel: '重提人', className: 'resubmit' },
  approve: { label: '审核通过', actorLabel: '审核人', className: 'approve' },
  reject: { label: '审核驳回', actorLabel: '审核人', className: 'reject' },
  reviewing: { label: '审核中', actorLabel: '审核人', className: 'reviewing' },
  offline: { label: '稿件下线', actorLabel: '操作人', className: 'offline' },
}

const ordered = computed(() => [...(props.records || [])].sort((a, b) => {
  const ta = String(a.createTime || '')
  const tb = String(b.createTime || '')
  return ta === tb ? Number(a.id || 0) - Number(b.id || 0) : ta.localeCompare(tb)
}))

function actionMeta(action) { return actionMap[action] || { label: action || '审核记录', actorLabel: '操作人', className: 'offline' } }
function formatTime(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '-' }
</script>

<style scoped>
.review-timeline { display: flex; flex-direction: column; gap: 0; }
.timeline-row { display: grid; grid-template-columns: 38px minmax(0,1fr); gap: 10px; padding-bottom: 14px; }
.timeline-row:last-child { padding-bottom: 0; }
.timeline-rail { position: relative; display: flex; justify-content: center; }
.timeline-rail > i { position: absolute; top: 34px; bottom: -14px; width: 2px; border-radius: 2px; background: #dce5ef; }
.action-icon { position: relative; z-index: 1; width: 32px; height: 32px; border-radius: 10px; display: grid; place-items: center; color: #fff; box-shadow: 0 4px 10px rgba(15,23,42,.13); }
.action-icon svg { width: 17px; height: 17px; }
.submit .action-icon { background: linear-gradient(135deg,#2563eb,#60a5fa); }
.resubmit .action-icon { background: linear-gradient(135deg,#ea580c,#fb923c); }
.approve .action-icon { background: linear-gradient(135deg,#15803d,#4ade80); }
.reject .action-icon { background: linear-gradient(135deg,#b91c1c,#f87171); }
.reviewing .action-icon { background: linear-gradient(135deg,#0284c7,#38bdf8); }
.offline .action-icon { background: linear-gradient(135deg,#475569,#94a3b8); }
.timeline-content { min-width: 0; padding: 8px 10px 9px; border-radius: 8px; background: #f8fafc; border: 1px solid #e4ebf3; border-left-width: 3px; }
.submit .timeline-content { border-left-color: #3b82f6; }
.resubmit .timeline-content { border-left-color: #f97316; }
.approve .timeline-content { border-left-color: #22c55e; }
.reject .timeline-content { border-left-color: #ef4444; }
.reviewing .timeline-content { border-left-color: #0ea5e9; }
.offline .timeline-content { border-left-color: #94a3b8; }
.timeline-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 9px; }
.timeline-head > div { min-width: 0; display: flex; align-items: center; flex-wrap: wrap; gap: 5px 8px; }
.action-label { font-size: 12px; font-weight: 800; }
.submit .action-label { color: #1d4ed8; } .resubmit .action-label { color: #c2410c; } .approve .action-label { color: #15803d; } .reject .action-label { color: #b91c1c; } .reviewing .action-label { color: #0369a1; } .offline .action-label { color: #64748b; }
.timeline-news-title { max-width: 100%; padding: 0; border: 0; background: transparent; color: #334155; font-size: 12px; font-weight: 700; line-height: 1.5; text-align: left; }
.timeline-news-title.clickable { padding-bottom: 2px; background-image: linear-gradient(currentColor, currentColor); background-repeat: no-repeat; background-position: 0 100%; background-size: 0 1px; color: inherit; cursor: pointer; transition: color .18s, background-size .18s; }
.timeline-news-title.clickable:hover { color: #475569; background-size: 100% 1px; }
.timeline-head time { flex-shrink: 0; color: #94a3b8; font-size: 10px; white-space: nowrap; }
.timeline-content p { margin: 5px 0 3px; color: #475569; font-size: 12px; line-height: 1.65; word-break: break-word; }
.timeline-content small { color: #94a3b8; font-size: 10px; }
.compact .timeline-row { grid-template-columns: 30px minmax(0,1fr); gap: 7px; padding-bottom: 10px; }
.compact .action-icon { width: 26px; height: 26px; border-radius: 8px; } .compact .action-icon svg { width: 14px; height: 14px; }
.compact .timeline-rail > i { top: 28px; bottom: -10px; }
.compact .timeline-content { padding: 6px 8px; }
</style>
