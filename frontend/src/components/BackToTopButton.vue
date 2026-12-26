<template>
  <transition name="back-top-fade">
    <button v-if="visible" type="button" class="back-to-top" title="回到顶部" aria-label="回到顶部" @click="scrollToTop">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 4 5.3 10.7l1.4 1.4L11 7.8V20h2V7.8l4.3 4.3 1.4-1.4L12 4z" fill="currentColor"/></svg>
    </button>
  </transition>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

const visible = ref(false)

function updateVisible() {
  visible.value = window.scrollY > 320
}

function scrollToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  updateVisible()
  window.addEventListener('scroll', updateVisible, { passive: true })
})

onBeforeUnmount(() => window.removeEventListener('scroll', updateVisible))
</script>

<style scoped>
.back-to-top {
  position: fixed; right: 22px; bottom: 86px; z-index: 1700; width: 42px; height: 42px;
  border: 1px solid #cbd5e1; border-radius: 50%; display: grid; place-items: center;
  color: #334155; background: rgba(255,255,255,.96); box-shadow: 0 8px 22px rgba(15,23,42,.18);
  cursor: pointer; transition: transform .18s, color .18s, border-color .18s, opacity .2s;
}
.back-to-top:hover { transform: translateY(-2px); color: #0f172a; border-color: #94a3b8; }
.back-to-top svg { width: 20px; height: 20px; }
.back-top-fade-enter-active, .back-top-fade-leave-active { transition: opacity .2s, transform .2s; }
.back-top-fade-enter-from, .back-top-fade-leave-to { opacity: 0; transform: translateY(8px); }
@media (max-width: 640px) { .back-to-top { right: 14px; bottom: 74px; width: 40px; height: 40px; } }
</style>

<style>
body.ai-chat-open .back-to-top {
  opacity: 0;
  pointer-events: none;
  transform: translateY(8px);
}
</style>
