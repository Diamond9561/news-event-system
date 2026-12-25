<template>
  <span class="admin-menu-icon" :class="`tone-${tone}`">
    <svg v-if="name === 'EditPen'" viewBox="0 0 24 24"><path d="m4 17.8-.8 3 3-.8L18.9 7.3l-2.2-2.2L4 17.8zM19.7 6.5l1-1a1.1 1.1 0 0 0 0-1.6l-1.6-1.6a1.1 1.1 0 0 0-1.6 0l-1 1 3.2 3.2z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'HomeFilled'" viewBox="0 0 24 24"><path d="M12 3.1 2.8 11H6v9h4.2v-5.5h3.6V20H18v-9h3.2L12 3.1z" fill="currentColor"/></svg>
    <svg v-else-if="['Document','Tickets'].includes(name)" viewBox="0 0 24 24"><path d="M6 2.8h8l4 4V21H6V2.8zm7.5 1.7v3.3h3.3l-3.3-3.3zM8.5 10v1.6h7V10h-7zm0 3.2v1.6h7v-1.6h-7zm0 3.2v1.6h5v-1.6h-5z" fill="currentColor"/></svg>
    <svg v-else-if="['Collection','Bell'].includes(name)" viewBox="0 0 24 24"><path d="M5 3h14a2 2 0 0 1 2 2v15a1 1 0 0 1-1.5.9L12 17l-7.5 3.9A1 1 0 0 1 3 20V5a2 2 0 0 1 2-2zm2 5v1.8h10V8H7zm0 4v1.8h7V12H7z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'Checked'" viewBox="0 0 24 24"><path d="M6 3h12v5h3v3H3V8h3V3zm2 2v3h8V5H8zm-5 8h18v2H3v-2zm2 3h14l-1.5 4h-11L5 16zm4 1 .7 1.8h4.6L15 17h-6z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'CircleCheck'" viewBox="0 0 24 24"><path d="M12 2.5a9.5 9.5 0 1 0 0 19 9.5 9.5 0 0 0 0-19zm-1.2 14-4-4 1.4-1.4 2.6 2.6 5.8-5.8 1.4 1.4-7.2 7.2z" fill="currentColor"/></svg>
    <svg v-else-if="['Odometer','DataLine','DataAnalysis'].includes(name)" viewBox="0 0 24 24"><path d="M3 19h18v2H3v-2zm2-3h3V9H5v7zm5 0h3V4h-3v12zm5 0h3v-9h-3v9z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'User'" viewBox="0 0 24 24"><path d="M12 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 0 0 0 9zm0 2c-4.4 0-8 2.2-8 5v1.5h16V19c0-2.8-3.6-5-8-5z" fill="currentColor"/></svg>
    <svg v-else-if="['Connection','Grid'].includes(name)" viewBox="0 0 24 24"><path d="M7 4a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm10 0a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM7 14a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm10 0a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM10 10h4v1.5h-4V10zm-1.5 1.5h1.5v2.5H8.5v-2.5zm7 0h1.5v2.5h-1.5v-2.5z" fill="currentColor"/></svg>
    <svg v-else-if="['PriceTag','MagicStick'].includes(name)" viewBox="0 0 24 24"><path d="m3 11.5 8.5-8.5H20v8.5L11.5 20 3 11.5zm13-5.2a1.4 1.4 0 1 0 0 2.8 1.4 1.4 0 0 0 0-2.8z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'Lock'" viewBox="0 0 24 24"><path d="M7 10V8a5 5 0 0 1 10 0v2h1.5a1.5 1.5 0 0 1 1.5 1.5v8A1.5 1.5 0 0 1 18.5 21h-13A1.5 1.5 0 0 1 4 19.5v-8A1.5 1.5 0 0 1 5.5 10H7zm2 0h6V8a3 3 0 0 0-6 0v2zm3 4.2a1.7 1.7 0 0 0-1 3.1V19h2v-1.7a1.7 1.7 0 0 0-1-3.1z" fill="currentColor"/></svg>
    <svg v-else-if="name === 'Setting'" viewBox="0 0 24 24"><path d="m19.4 13-.1-1 2-1.6-2-3.4-2.4 1a7.4 7.4 0 0 0-1.7-1l-.4-2.6h-4l-.4 2.6a7.4 7.4 0 0 0-1.7 1l-2.4-1-2 3.4 2 1.6a7.8 7.8 0 0 0 0 2l-2 1.6 2 3.4 2.4-1a7.4 7.4 0 0 0 1.7 1l.4 2.6h4l.4-2.6a7.4 7.4 0 0 0 1.7-1l2.4 1 2-3.4-2-1.6.1-1zM12.5 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z" fill="currentColor"/></svg>
    <svg v-else viewBox="0 0 24 24"><path d="M4 4h7v7H4V4zm9 0h7v7h-7V4zM4 13h7v7H4v-7zm9 0h7v7h-7v-7z" fill="currentColor"/></svg>
  </span>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({
  name: { type: String, default: '' },
  index: { type: Number, default: 0 },
})
const tone = computed(() => props.index % 7)
</script>

<style scoped>
.admin-menu-icon { flex-shrink: 0; width: 28px; height: 28px; border-radius: 8px; display: inline-flex; align-items: center; justify-content: center; color: #fff; box-shadow: inset 0 1px 0 rgba(255,255,255,.22), 0 3px 8px rgba(4,18,38,.18); }
.admin-menu-icon svg { width: 16px; height: 16px; display: block; }
.tone-0 { background: linear-gradient(135deg,#2563eb,#60a5fa); }
.tone-1 { background: linear-gradient(135deg,#7c3aed,#a78bfa); }
.tone-2 { background: linear-gradient(135deg,#ea580c,#fb923c); }
.tone-3 { background: linear-gradient(135deg,#15803d,#4ade80); }
.tone-4 { background: linear-gradient(135deg,#be123c,#fb7185); }
.tone-5 { background: linear-gradient(135deg,#0e7490,#22d3ee); }
.tone-6 { background: linear-gradient(135deg,#475569,#94a3b8); }
</style>
