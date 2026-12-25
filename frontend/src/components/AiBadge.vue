<template>
  <span class="ai-badge" :class="`ai-badge--${size}`">
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 2.5l1.75 5.2 5.25 1.8-5.25 1.8L12 16.5l-1.75-5.2L5 9.5l5.25-1.8L12 2.5zm6.2 11.2l.85 2.45 2.45.85-2.45.85-.85 2.45-.85-2.45-2.45-.85 2.45-.85.85-2.45zM5.1 14.8l.72 2.08 2.08.72-2.08.72-.72 2.08-.72-2.08-2.08-.72 2.08-.72.72-2.08z" fill="currentColor"/>
    </svg>
    <span v-if="label">{{ label }}</span>
  </span>
</template>

<script setup>
defineProps({
  label: { type: String, default: 'AI' },
  size: { type: String, default: 'md' },
})
</script>

<style scoped>
.ai-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 8px;
  border-radius: 999px;
  color: #fff;
  background: linear-gradient(135deg, #1d4ed8, #7c3aed 58%, #db2777);
  box-shadow: 0 3px 10px rgba(79, 70, 229, 0.28);
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
}
.ai-badge svg { width: 14px; height: 14px; }
.ai-badge--sm { padding: 2px 6px; font-size: 11px; }
.ai-badge--lg { padding: 7px 12px; font-size: 14px; }
</style>
