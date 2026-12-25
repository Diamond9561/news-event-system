<template>
  <div
    class="expandable-text"
    :class="{ expanded, clickable: canExpand, 'single-line': lines === 1 }"
    :title="canExpand ? (expanded ? '点击收起' : '点击展开全文') : ''"
    @click.stop="toggle"
  >
    <span class="expandable-text-body" :class="{ clamped: !expanded }" :style="lineStyle">{{ displayText }}</span>
    <button v-if="canExpand" type="button" class="expandable-toggle" @click.stop="toggle">
      {{ expanded ? '收起 ▴' : '展开 ▾' }}
    </button>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  text: { type: [String, Number], default: '' },
  lines: { type: Number, default: 2 },
  threshold: { type: Number, default: 42 },
  collapseText: { type: Boolean, default: true },
})

const expanded = ref(false)
const displayText = computed(() => String(props.text ?? '').trim() || '—')
const canExpand = computed(() => props.collapseText && (displayText.value.length > props.threshold || displayText.value.includes('\n')))
const lineStyle = computed(() => ({ WebkitLineClamp: String(props.lines) }))

function toggle() {
  if (canExpand.value) expanded.value = !expanded.value
}
</script>

<style scoped>
.expandable-text { min-width: 0; color: inherit; line-height: 1.55; }
.expandable-text.clickable { cursor: pointer; }
.expandable-text-body { display: block; white-space: pre-wrap; word-break: break-word; }
.expandable-text.single-line { display: flex; align-items: flex-start; gap: 6px; }
.expandable-text.single-line .expandable-text-body { flex: 1; min-width: 0; }
.expandable-text.single-line .expandable-toggle { flex-shrink: 0; margin-top: 0; }
.expandable-text-body.clamped { display: -webkit-box; -webkit-box-orient: vertical; overflow: hidden; }
.expandable-toggle { margin-top: 3px; padding: 0; border: 0; background: transparent; color: #2563eb; font-size: 11px; font-weight: 600; cursor: pointer; }
.expandable-text:hover .expandable-toggle { color: #1d4ed8; text-decoration: underline; }
</style>
