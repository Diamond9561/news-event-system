<template>
  <Teleport to="body">
    <div
      v-if="visible"
      class="image-lightbox"
      role="dialog"
      aria-modal="true"
      aria-label="新闻图片预览"
    >
      <div class="lightbox-backdrop" @click="close" />

      <header class="lightbox-toolbar">
        <div class="lightbox-title">
          <strong>{{ currentImage.caption || currentImage.alt || '图片预览' }}</strong>
          <span v-if="currentImage.credit">{{ currentImage.credit }}</span>
        </div>
        <div class="lightbox-tools">
          <span class="lightbox-counter">{{ activeIndex + 1 }} / {{ images.length }}</span>
          <button type="button" aria-label="缩小图片" :disabled="scale <= 1" @click="zoomBy(-0.5)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 11h14v2H5z" /></svg>
          </button>
          <button type="button" class="zoom-value" aria-label="恢复原始大小" @click="resetTransform">{{ zoomPercent }}%</button>
          <button type="button" aria-label="放大图片" :disabled="scale >= 4" @click="zoomBy(0.5)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6z" /></svg>
          </button>
          <button type="button" class="close-button" aria-label="关闭图片预览" @click="close">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6.4 5 12 10.6 17.6 5 19 6.4 13.4 12l5.6 5.6-1.4 1.4-5.6-5.6L6.4 19 5 17.6l5.6-5.6L5 6.4z" /></svg>
          </button>
        </div>
      </header>

      <div
        ref="stage"
        class="lightbox-stage"
        :class="{ zoomed: scale > 1 }"
        @pointerdown="onPointerDown"
        @pointermove="onPointerMove"
        @pointerup="onPointerUp"
        @pointercancel="onPointerUp"
        @wheel.prevent="onWheel"
        @dblclick="toggleZoom"
      >
        <button
          v-if="images.length > 1"
          type="button"
          class="lightbox-arrow previous"
          aria-label="上一张图片"
          @pointerdown.stop
          @dblclick.stop
          @click.stop="go(-1)"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m14.7 5.3 1.4 1.4L10.8 12l5.3 5.3-1.4 1.4L8 12z" /></svg>
        </button>

        <div v-if="imageLoading" class="lightbox-loading" aria-hidden="true" />
        <img
          ref="image"
          class="lightbox-image"
          :class="{ loaded: !imageLoading }"
          :src="currentImage.src"
          :alt="currentImage.alt || currentImage.caption || '新闻图片'"
          :style="imageStyle"
          draggable="false"
          @load="imageLoading = false"
          @dragstart.prevent
        />

        <button
          v-if="images.length > 1"
          type="button"
          class="lightbox-arrow next"
          aria-label="下一张图片"
          @pointerdown.stop
          @dblclick.stop
          @click.stop="go(1)"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9.3 5.3-1.4 1.4 5.3 5.3-5.3 5.3 1.4 1.4L15 12z" /></svg>
        </button>
      </div>

      <div class="lightbox-mobile-tip">双击或双指缩放 · 放大后可拖动查看</div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  images: { type: Array, default: () => [] },
  initialIndex: { type: Number, default: 0 },
})
const emit = defineEmits(['update:visible'])

const stage = ref(null)
const image = ref(null)
const activeIndex = ref(0)
const scale = ref(1)
const panX = ref(0)
const panY = ref(0)
const imageLoading = ref(false)
const pointers = new Map()
let dragState = null
let pinchState = null
let previousOverflow = ''

const currentImage = computed(() => props.images[activeIndex.value] || {})
const zoomPercent = computed(() => Math.round(scale.value * 100))
const imageStyle = computed(() => ({
  transform: `translate3d(${panX.value}px, ${panY.value}px, 0) scale(${scale.value})`,
  cursor: scale.value > 1 ? 'grab' : 'zoom-in',
}))

function clamp(value, min, max) { return Math.min(max, Math.max(min, value)) }

function resetTransform() {
  scale.value = 1
  panX.value = 0
  panY.value = 0
  pointers.clear()
  dragState = null
  pinchState = null
}

function clampPan() {
  if (scale.value <= 1 || !stage.value) {
    panX.value = 0
    panY.value = 0
    return
  }
  const maxX = stage.value.clientWidth * (scale.value - 1) / 2
  const maxY = stage.value.clientHeight * (scale.value - 1) / 2
  panX.value = clamp(panX.value, -maxX, maxX)
  panY.value = clamp(panY.value, -maxY, maxY)
}

function zoomBy(delta) {
  scale.value = clamp(scale.value + delta, 1, 4)
  clampPan()
}

function toggleZoom(event) {
  if (!event?.target?.closest?.('.lightbox-image')) return
  scale.value = scale.value > 1.05 ? 1 : 2
  panX.value = 0
  panY.value = 0
}

function onWheel(event) {
  zoomBy(event.deltaY < 0 ? 0.25 : -0.25)
}

function pointerPosition(event) {
  const rect = stage.value?.getBoundingClientRect() || { left: 0, top: 0 }
  return { x: event.clientX - rect.left, y: event.clientY - rect.top }
}

function onPointerDown(event) {
  if (event.target.closest?.('button')) return
  const position = pointerPosition(event)
  pointers.set(event.pointerId, position)
  try { stage.value?.setPointerCapture?.(event.pointerId) } catch {}

  if (pointers.size === 1) {
    dragState = {
      startX: position.x,
      startY: position.y,
      panX: panX.value,
      panY: panY.value,
      moved: false,
      swipe: scale.value <= 1,
    }
    pinchState = null
  } else if (pointers.size === 2) {
    const [a, b] = [...pointers.values()]
    const midpointX = (a.x + b.x) / 2
    const midpointY = (a.y + b.y) / 2
    pinchState = {
      distance: Math.hypot(a.x - b.x, a.y - b.y) || 1,
      scale: scale.value,
      panX: panX.value,
      panY: panY.value,
      midpointX,
      midpointY,
    }
    dragState = null
  }
}

function onPointerMove(event) {
  if (!pointers.has(event.pointerId)) return
  const position = pointerPosition(event)
  pointers.set(event.pointerId, position)

  if (pointers.size >= 2 && pinchState) {
    const [a, b] = [...pointers.values()]
    const distance = Math.hypot(a.x - b.x, a.y - b.y) || 1
    const midpointX = (a.x + b.x) / 2
    const midpointY = (a.y + b.y) / 2
    scale.value = clamp(pinchState.scale * distance / pinchState.distance, 1, 4)
    panX.value = pinchState.panX + midpointX - pinchState.midpointX
    panY.value = pinchState.panY + midpointY - pinchState.midpointY
    clampPan()
    return
  }

  if (dragState) {
    const dx = position.x - dragState.startX
    const dy = position.y - dragState.startY
    if (Math.abs(dx) > 4 || Math.abs(dy) > 4) dragState.moved = true
    if (!dragState.swipe) {
      panX.value = dragState.panX + dx
      panY.value = dragState.panY + dy
      clampPan()
    }
  }
}

function onPointerUp(event) {
  const position = pointers.get(event.pointerId)
  pointers.delete(event.pointerId)
  if (pointers.size === 1) {
    const [remaining] = [...pointers.values()]
    dragState = {
      startX: remaining.x,
      startY: remaining.y,
      panX: panX.value,
      panY: panY.value,
      moved: true,
      swipe: false,
    }
    pinchState = null
    return
  }
  if (!pointers.size) {
    if (dragState?.swipe && dragState.moved && position && props.images.length > 1) {
      const dx = position.x - dragState.startX
      const dy = position.y - dragState.startY
      if (Math.abs(dx) > 55 && Math.abs(dx) > Math.abs(dy) * 1.3) go(dx < 0 ? 1 : -1)
    }
    dragState = null
    pinchState = null
  }
}

function go(step) {
  if (props.images.length < 2) return
  activeIndex.value = (activeIndex.value + step + props.images.length) % props.images.length
  resetTransform()
  imageLoading.value = true
}

function close() { emit('update:visible', false) }

function onKeydown(event) {
  if (!props.visible) return
  if (event.key === 'Escape') close()
  else if (event.key === 'ArrowLeft') go(-1)
  else if (event.key === 'ArrowRight') go(1)
  else if (event.key === '+' || event.key === '=') zoomBy(0.5)
  else if (event.key === '-') zoomBy(-0.5)
  else if (event.key === '0') resetTransform()
}

function lockBody(locked) {
  if (locked) {
    previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
  } else {
    document.body.style.overflow = previousOverflow
  }
}

watch(() => props.visible, (open) => {
  if (open) {
    activeIndex.value = clamp(Number(props.initialIndex) || 0, 0, Math.max(0, props.images.length - 1))
    resetTransform()
    imageLoading.value = true
  } else {
    resetTransform()
  }
  lockBody(open)
})

onMounted(() => window.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  if (props.visible) lockBody(false)
})
</script>

<style scoped>
.image-lightbox { position: fixed; inset: 0; z-index: 4000; display: flex; flex-direction: column; color: #fff; background: rgba(3, 8, 18, .94); overscroll-behavior: contain; }
.lightbox-backdrop { position: absolute; inset: 0; background: radial-gradient(circle at 50% 42%, rgba(35, 55, 82, .24), transparent 60%); }
.lightbox-toolbar { position: relative; z-index: 3; min-height: 64px; padding: 10px 18px; display: flex; align-items: center; justify-content: space-between; gap: 18px; background: linear-gradient(180deg, rgba(0, 0, 0, .62), rgba(0, 0, 0, 0)); }
.lightbox-title { min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.lightbox-title strong { max-width: min(56vw, 760px); overflow: hidden; color: #f8fafc; font-size: 14px; font-weight: 600; line-height: 1.45; text-overflow: ellipsis; white-space: nowrap; }
.lightbox-title span { color: #aeb9c9; font-size: 11px; }
.lightbox-tools { flex-shrink: 0; display: flex; align-items: center; gap: 7px; }
.lightbox-counter { margin-right: 5px; color: #cbd5e1; font-size: 12px; font-variant-numeric: tabular-nums; }
.lightbox-tools button { width: 36px; height: 36px; padding: 0; display: grid; place-items: center; border: 1px solid rgba(255, 255, 255, .2); border-radius: 9px; color: #f8fafc; background: rgba(15, 23, 42, .68); cursor: pointer; transition: background .18s, border-color .18s, transform .18s; }
.lightbox-tools button:hover:not(:disabled) { border-color: rgba(255, 255, 255, .48); background: rgba(30, 41, 59, .94); }
.lightbox-tools button:active:not(:disabled) { transform: scale(.96); }
.lightbox-tools button:disabled { opacity: .34; cursor: not-allowed; }
.lightbox-tools svg { width: 19px; height: 19px; fill: currentColor; }
.lightbox-tools .zoom-value { width: 55px; color: #dbeafe; font-size: 11px; font-variant-numeric: tabular-nums; }
.lightbox-tools .close-button { margin-left: 5px; border-color: rgba(248, 113, 113, .38); background: rgba(127, 29, 29, .6); }
.lightbox-stage { position: relative; z-index: 2; flex: 1; min-height: 0; padding: 0 76px; display: flex; align-items: center; justify-content: center; overflow: hidden; touch-action: none; user-select: none; }
.lightbox-image { display: block; max-width: 100%; max-height: 100%; object-fit: contain; border-radius: 5px; box-shadow: 0 22px 65px rgba(0, 0, 0, .55); opacity: 0; transform-origin: center; transition: opacity .18s ease, transform .12s ease-out; -webkit-user-drag: none; }
.lightbox-image.loaded { opacity: 1; }
.lightbox-stage.zoomed .lightbox-image { transition: opacity .18s ease; }
.lightbox-arrow { position: absolute; top: 50%; z-index: 4; width: 46px; height: 64px; padding: 0; display: grid; place-items: center; border: 1px solid rgba(255, 255, 255, .17); border-radius: 13px; color: #fff; background: rgba(15, 23, 42, .64); backdrop-filter: blur(6px); cursor: pointer; transform: translateY(-50%); transition: background .18s, border-color .18s; }
.lightbox-arrow:hover { border-color: rgba(255, 255, 255, .46); background: rgba(30, 41, 59, .9); }
.lightbox-arrow.previous { left: 15px; }
.lightbox-arrow.next { right: 15px; }
.lightbox-arrow svg { width: 28px; height: 28px; fill: currentColor; }
.lightbox-loading { position: absolute; width: 34px; height: 34px; border: 3px solid rgba(255, 255, 255, .18); border-top-color: #93c5fd; border-radius: 50%; animation: lightbox-spin .8s linear infinite; }
.lightbox-mobile-tip { position: relative; z-index: 3; padding: 8px 16px 13px; color: #94a3b8; font-size: 11px; text-align: center; }
@keyframes lightbox-spin { to { transform: rotate(360deg); } }
@media (max-width: 760px) {
  .lightbox-toolbar { min-height: 56px; padding: 8px 10px; gap: 8px; }
  .lightbox-title strong { max-width: 44vw; font-size: 12px; }
  .lightbox-title span { max-width: 45vw; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .lightbox-counter { display: none; }
  .lightbox-tools { gap: 4px; }
  .lightbox-tools button { width: 33px; height: 33px; border-radius: 8px; }
  .lightbox-tools .zoom-value { width: 46px; }
  .lightbox-stage { padding: 0 7px; }
  .lightbox-arrow { top: auto; bottom: 11px; width: 40px; height: 40px; border-radius: 50%; transform: none; background: rgba(15, 23, 42, .76); }
  .lightbox-arrow.previous { left: 14px; }
  .lightbox-arrow.next { right: 14px; }
  .lightbox-mobile-tip { padding-bottom: 58px; }
}
</style>
