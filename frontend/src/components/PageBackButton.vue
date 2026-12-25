<template>
  <button type="button" class="page-back-button" :class="{ compact }" :title="title" @click="goBack">
    <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10.7 5.3 4 12l6.7 6.7 1.4-1.4L7.8 13H20v-2H7.8l4.3-4.3-1.4-1.4z" fill="currentColor"/></svg>
    <span>{{ label }}</span>
  </button>
</template>

<script setup>
import { useRouter } from 'vue-router'

const props = defineProps({
  fallback: { type: String, default: '/' },
  label: { type: String, default: '返回上一页' },
  title: { type: String, default: '返回上一页并恢复来源页面状态' },
  compact: { type: Boolean, default: false },
})

const router = useRouter()

function goBack() {
  const state = window.history.state
  if (state?.back) {
    router.back()
    return
  }
  router.push(props.fallback || '/')
}
</script>

<style scoped>
.page-back-button {
  display: inline-flex; align-items: center; justify-content: center; gap: 6px;
  margin-bottom: 12px;
  min-height: 34px; padding: 0 12px; border: 1px solid #cbd5e1; border-radius: 8px;
  background: #fff; color: #334155; font: inherit; font-size: 12px; font-weight: 600;
  line-height: 1; white-space: nowrap; cursor: pointer; transition: border-color .18s, color .18s, background .18s;
}
.page-back-button:hover { border-color: #94a3b8; background: #f8fafc; color: #0f172a; }
.page-back-button svg { width: 16px; height: 16px; }
.page-back-button.compact { min-height: 30px; padding: 0 9px; margin-bottom: 0; }
@media (max-width: 720px) {
  .page-back-button:not(.compact) span { display: none; }
  .page-back-button:not(.compact) { width: 34px; padding: 0; }
}
</style>
