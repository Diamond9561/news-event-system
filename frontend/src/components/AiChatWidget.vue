<template>
  <div class="ai-chat-root" :class="{ 'is-open': open, 'is-dragging': dragging }" :style="rootStyle">
    <transition name="ai-panel">
      <section v-if="open" ref="panelRef" class="ai-panel" :class="{ 'is-dragging': panelDragging }" :style="panelStyle" aria-label="AI 新闻问答助手">
        <header class="chat-head" :class="{ 'is-dragging': panelDragging }" @pointerdown="startPanelDrag" @pointermove="onPanelDragMove" @pointerup="endPanelDrag" @pointercancel="cancelPanelDrag">
          <div class="head-brand">
            <div class="head-icon">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M12 2.5l1.75 5.2 5.25 1.8-5.25 1.8L12 16.5l-1.75-5.2L5 9.5l5.25-1.8L12 2.5zm6.2 11.2l.85 2.45 2.45.85-2.45.85-.85 2.45-.85-2.45-2.45-.85 2.45-.85.85-2.45z" fill="currentColor"/>
              </svg>
            </div>
            <div>
              <div class="head-title">AI 新闻问答助手 <AiBadge label="AI" size="sm" /></div>
              <div class="head-sub">只基于站内已发布新闻回答</div>
            </div>
          </div>
          <div class="head-actions" @pointerdown.stop>
            <button v-if="userStore.isLoggedIn" class="icon-btn" :class="{ active: showHistory }" title="历史会话" @click="toggleHistory">
              <svg viewBox="0 0 24 24"><path d="M12 4a8 8 0 1 0 7.75 10h-2.1A6 6 0 1 1 12 6c1.66 0 3.14.67 4.22 1.76L13 11h7V4l-3.13 3.13A7.97 7.97 0 0 0 12 4zm-1 4v5l4 2 .8-1.6-3.3-1.65V8H11z" fill="currentColor"/></svg>
            </button>
            <button class="icon-btn" title="清空对话" @click="clearChat">
              <svg viewBox="0 0 24 24"><path d="M7 7h10l-.8 12H7.8L7 7zm2-3h6l1 2h3v2H5V6h3l1-2zm1 6v6h2v-6h-2zm4 0v6h2v-6h-2z" fill="currentColor"/></svg>
            </button>
            <button class="icon-btn" title="恢复按钮默认位置" @click="resetPosition">
              <svg viewBox="0 0 24 24"><path d="M12 4V1L7 5l5 4V6a6 6 0 1 1-5.65 8h-2.1A8 8 0 1 0 12 4z" fill="currentColor"/></svg>
            </button>
            <button class="icon-btn" title="关闭" @click="open = false">
              <svg viewBox="0 0 24 24"><path d="M6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12 19 6.4 17.6 5 12 10.6 6.4 5z" fill="currentColor"/></svg>
            </button>
          </div>
        </header>

        <transition name="history-mask">
          <div v-if="showHistory" class="history-mask" @click="showHistory = false"></div>
        </transition>
        <transition name="history-drawer">
          <aside v-if="showHistory" class="history-panel" aria-label="历史会话">
            <div class="history-title-row">
              <div>
                <div class="history-title">历史会话</div>
                <small>选择后继续刚才的问答</small>
              </div>
              <button class="history-close" title="收起历史会话" @click="showHistory = false">×</button>
            </div>
            <div class="history-list">
              <div v-if="!sessions.length" class="history-empty">暂无历史会话</div>
              <button
                v-for="item in sessions"
                :key="item.id"
                class="history-item"
                :class="{ active: item.id === sessionId }"
                @click="loadSession(item)"
              >
                <span>{{ item.title }}</span>
                <small>{{ formatTime(item.lastMessageTime) }}</small>
              </button>
            </div>
            <button class="new-chat-btn" @click="newChat">＋ 开启新对话</button>
          </aside>
        </transition>

        <div ref="messageListRef" class="chat-body">
          <div v-if="!messages.length" class="welcome">
            <div class="welcome-badge"><AiBadge label="AI 助手" size="lg" /></div>
            <h3>从站内新闻里找答案</h3>
            <p>可询问新闻脉络、事件进展、热度排行；没有相关新闻时会明确说明并推荐近期内容。</p>
            <div class="quick-chips">
              <button v-for="q in quickQuestions" :key="q" @click="send(q)">{{ q }}</button>
            </div>
          </div>

          <div v-for="(message, index) in messages" :key="message.key" class="message-row" :class="message.role">
            <div v-if="message.role === 'assistant'" class="msg-avatar">AI</div>
            <div class="message-main">
              <div class="message-meta" v-if="message.role === 'assistant' && (message.mode || message.model)">
                <span class="mode-pill" :class="message.mode === 'MODEL' ? 'model' : 'local'">
                  {{ message.mode === 'MODEL' ? 'AI 模型' : '本地模拟' }}
                </span>
                <span class="model-name">{{ message.model || 'local-v1' }}</span>
              </div>
              <div class="message-bubble">
                <div v-if="message.noRelevantNews" class="no-result-note">未检索到直接相关的已发布新闻，以下为近似推荐。</div>
                <div class="message-text" v-html="renderText(message.content)"></div>
                <span v-if="message.streaming" class="typing-cursor"></span>
                <div v-if="message.error" class="message-error">
                  <span>{{ message.error }}</span>
                  <button @click="retryMessage(index)">重试</button>
                </div>
              </div>

              <div v-if="message.chart?.length" class="mini-chart">
                <div class="chart-title">数据参考 · 阅读热度</div>
                <div v-for="item in message.chart" :key="item.name" class="chart-row">
                  <span class="chart-label">{{ item.name }}</span>
                  <div class="chart-track"><i :style="{ width: chartWidth(item.value, message.chart) }"></i></div>
                  <b>{{ formatNumber(item.value) }}</b>
                </div>
              </div>

              <div v-if="message.citations?.length" class="citation-list">
                <div style="font-size:12px;color:#64748b;margin-bottom:6px">引用来源</div>
                <button
                  v-for="(citation, cIndex) in message.citations"
                  :key="`${message.key}-${citation.id}-${cIndex}`"
                  class="citation-card"
                  @click="goNews(citation.id)"
                >
                  <span class="citation-index">{{ cIndex + 1 }}</span>
                  <div class="citation-info">
                    <strong>{{ citation.title }}</strong>
                    <small>{{ citation.sourceName || '站内信源' }} · {{ formatTime(citation.publishTime) }}</small>
                  </div>
                  <span class="citation-arrow">›</span>
                </button>
              </div>

              <div v-if="message.role === 'assistant' && !message.streaming && message.content" class="message-actions">
                <span class="disclaimer">AI 生成，请人工核实</span>
                <div class="action-right">
                  <button title="复制" @click="copyMessage(message)">复制</button>
                  <button title="有帮助" :class="{ chosen: message.feedback === 1 }" @click="setFeedback(message, 1)">赞</button>
                  <button title="需改进" :class="{ chosen: message.feedback === -1 }" @click="setFeedback(message, -1)">踩</button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <footer class="chat-footer">
          <div class="quick-bar">
            <div v-if="messages.length" class="footer-chips">
              <button v-for="q in followQuestions" :key="q" :disabled="loading" @click="send(q)">{{ q }}</button>
            </div>
            <button class="new-topic-btn" title="开启新对话" @click="newChat">＋ 新对话</button>
          </div>
          <div class="input-shell">
            <textarea
              v-model="input"
              rows="1"
              maxlength="1000"
              placeholder="输入问题，例如：最近有哪些新能源新闻？"
              @keydown.enter.exact.prevent="send()"
            ></textarea>
            <button class="send-btn" :disabled="loading || !input.trim()" @click="send()">
              <span v-if="loading" class="loader"></span>
              <span v-else>发送</span>
            </button>
          </div>
          <div class="footer-note">
            <span>{{ userStore.isLoggedIn ? '登录会话自动保存' : '未登录可使用基础问答，登录后保存历史' }}</span>
            <span>AI 只辅助检索与整理</span>
          </div>
        </footer>
      </section>
    </transition>

    <button ref="floatingButtonRef" class="floating-btn" :class="{ active: open, dragging }" title="按住可拖动，双击恢复默认位置"
      @pointerdown="startDrag" @pointermove="onDragMove" @pointerup="endDrag" @pointercancel="cancelDrag"
      @dblclick.stop="resetPosition" @keydown.enter.prevent="toggleOpen" @keydown.space.prevent="toggleOpen">
      <span v-if="!open" class="pulse"></span>
      <svg v-if="!open" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M12 2.5l1.75 5.2 5.25 1.8-5.25 1.8L12 16.5l-1.75-5.2L5 9.5l5.25-1.8L12 2.5zm6.2 11.2l.85 2.45 2.45.85-2.45.85-.85 2.45-.85-2.45-2.45-.85 2.45-.85.85-2.45zM5.1 14.8l.72 2.08 2.08.72-2.08.72-.72 2.08-.72-2.08-2.08-.72 2.08-.72.72-2.08z" fill="currentColor"/>
      </svg>
      <svg v-else viewBox="0 0 24 24" aria-hidden="true"><path d="M6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12 19 6.4 17.6 5 12 10.6 6.4 5z" fill="currentColor"/></svg>
      <span v-if="!open">AI 问答</span>
    </button>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AiBadge from '@/components/AiBadge.vue'
import { feedbackAiMessage, streamAiChat } from '@/api/ai'
import { useAiChatStore } from '@/stores/aiChat'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const aiStore = useAiChatStore()
const { messages, sessionId, sessions } = storeToRefs(aiStore)
const open = ref(false)
const input = ref('')
const loading = ref(false)
const showHistory = ref(false)
const messageListRef = ref(null)
const floatingButtonRef = ref(null)
const panelRef = ref(null)
const dragging = ref(false)
const panelDragging = ref(false)
const POSITION_KEY = 'ai_chat_button_position'
const PANEL_POSITION_KEY = 'ai_chat_panel_position'
const EDGE_MARGIN = 14
const BUTTON_WIDTH = 110
const BUTTON_HEIGHT = 54
const SNAP_THRESHOLD = 30
const viewport = reactive({ width: typeof window === 'undefined' ? 1440 : window.innerWidth, height: typeof window === 'undefined' ? 900 : window.innerHeight })
const position = reactive({ x: 0, y: 0 })
const panelPosition = reactive({ x: null, y: null })
let dragState = null
let panelDragState = null

const displayedPosition = computed(() => clampButtonPosition(position.x, position.y))
const rootStyle = computed(() => ({ left: `${displayedPosition.value.x}px`, top: `${displayedPosition.value.y}px` }))
const panelStyle = computed(() => {
  if (!open.value || viewport.width <= 640) return {}
  const panelWidth = Math.min(430, viewport.width - 20)
  const panelHeight = Math.min(760, viewport.height - 20)
  if (panelPosition.x !== null && panelPosition.y !== null) {
    const next = clampPanelPosition(panelPosition.x, panelPosition.y, panelWidth, panelHeight)
    return { left: `${next.x}px`, top: `${next.y}px`, right: 'auto', bottom: 'auto' }
  }
  const next = defaultPanelPosition(panelWidth, panelHeight)
  return { left: `${next.left}px`, top: `${next.top}px`, right: 'auto', bottom: 'auto' }
})

const quickQuestions = [
  '最近有哪些新能源相关新闻？',
  '看看当前新闻热度排行',
  '算力枢纽有什么最新进展？',
  '中欧班列今年开行情况如何？',
  '湿地保护有哪些新报道？',
]
const followQuestions = ['继续看相关新闻', '看看热度排行', '换个话题']

function key() {
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function buttonSize() {
  return { width: BUTTON_WIDTH, height: BUTTON_HEIGHT }
}

function panelSize() {
  const rect = panelRef.value?.getBoundingClientRect()
  return { width: rect?.width || Math.min(430, viewport.width - 20), height: rect?.height || Math.min(760, viewport.height - 20) }
}

function clampPanelPosition(x, y, width = panelSize().width, height = panelSize().height) {
  const margin = 10
  return {
    x: Math.min(Math.max(margin, x), Math.max(margin, viewport.width - width - margin)),
    y: Math.min(Math.max(margin, y), Math.max(margin, viewport.height - height - margin)),
  }
}

function defaultPanelPosition(width, height) {
  const size = buttonSize()
  const anchor = displayedPosition.value
  const gap = 12
  let left = anchor.x - width - gap
  if (left < 10) left = anchor.x + size.width + gap
  left = Math.min(Math.max(10, left), Math.max(10, viewport.width - width - 10))
  let top = anchor.y - height - gap
  if (top < 10) top = 10
  top = Math.min(Math.max(10, top), Math.max(10, viewport.height - height - 10))
  return { left, top }
}

function applyPanelPosition(x, y, persist = false) {
  const next = clampPanelPosition(x, y)
  panelPosition.x = next.x
  panelPosition.y = next.y
  if (persist) localStorage.setItem(PANEL_POSITION_KEY, JSON.stringify(next))
}

function restorePanelPosition() {
  try {
    const saved = JSON.parse(localStorage.getItem(PANEL_POSITION_KEY) || 'null')
    if (saved && Number.isFinite(Number(saved.x)) && Number.isFinite(Number(saved.y))) {
      panelPosition.x = Number(saved.x)
      panelPosition.y = Number(saved.y)
      return
    }
  } catch {}
  panelPosition.x = null
  panelPosition.y = null
}

function ensureInitialPanelPosition() {
  if (!open.value || viewport.width <= 640) return
  restorePanelPosition()
  if (panelPosition.x !== null) return
  const panelWidth = Math.min(430, viewport.width - 20)
  const panelHeight = Math.min(760, viewport.height - 20)
  const next = defaultPanelPosition(panelWidth, panelHeight)
  applyPanelPosition(next.left, next.top, false)
}

function clampButtonPosition(x, y, width = buttonSize().width, height = buttonSize().height) {
  const safeWidth = Math.min(width, Math.max(0, viewport.width - EDGE_MARGIN * 2))
  const safeHeight = Math.min(height, Math.max(0, viewport.height - EDGE_MARGIN * 2))
  return {
    x: Math.min(Math.max(EDGE_MARGIN, x), Math.max(EDGE_MARGIN, viewport.width - safeWidth - EDGE_MARGIN)),
    y: Math.min(Math.max(EDGE_MARGIN, y), Math.max(EDGE_MARGIN, viewport.height - safeHeight - EDGE_MARGIN)),
  }
}

function defaultButtonPosition() {
  const compact = viewport.width <= 640
  const backToTop = compact
    ? { right: 14, bottom: 74, size: 40, gap: 16 }
    : { right: 22, bottom: 86, size: 42, gap: 24 }
  return clampButtonPosition(
    viewport.width - backToTop.right - backToTop.size - backToTop.gap - BUTTON_WIDTH,
    viewport.height - backToTop.bottom - backToTop.size - backToTop.gap - BUTTON_HEIGHT,
  )
}

function applyPosition(x, y, persist = false) {
  const next = clampButtonPosition(x, y)
  position.x = next.x
  position.y = next.y
  if (persist) localStorage.setItem(POSITION_KEY, JSON.stringify(next))
}

function resetPosition(showMessage = true) {
  const next = defaultButtonPosition()
  applyPosition(next.x, next.y, true)
  panelPosition.x = null
  panelPosition.y = null
  localStorage.removeItem(PANEL_POSITION_KEY)
  if (open.value) nextTick(ensureInitialPanelPosition)
  if (showMessage) ElMessage.success('AI 助手位置已恢复默认')
}

function restorePosition() {
  viewport.width = window.innerWidth
  viewport.height = window.innerHeight
  try {
    const saved = JSON.parse(localStorage.getItem(POSITION_KEY) || 'null')
    if (saved && Number.isFinite(Number(saved.x)) && Number.isFinite(Number(saved.y))) {
      position.x = Number(saved.x)
      position.y = Number(saved.y)
      return
    }
  } catch {}
  resetPosition(false)
}

function startDrag(event) {
  if (event.button !== undefined && event.button !== 0) return
  const size = buttonSize()
  const anchor = displayedPosition.value
  dragState = { pointerId: event.pointerId, startX: event.clientX, startY: event.clientY, originX: anchor.x, originY: anchor.y, width: size.width, height: size.height, moved: false }
  try { event.currentTarget.setPointerCapture(event.pointerId) } catch {}
}

function onDragMove(event) {
  if (!dragState || event.pointerId !== dragState.pointerId) return
  const dx = event.clientX - dragState.startX
  const dy = event.clientY - dragState.startY
  if (!dragState.moved && Math.hypot(dx, dy) < 5) return
  dragState.moved = true
  dragging.value = true
  const next = clampButtonPosition(dragState.originX + dx, dragState.originY + dy, dragState.width, dragState.height)
  position.x = next.x
  position.y = next.y
}

function snapToEdge(width, height) {
  let x = displayedPosition.value.x
  let y = displayedPosition.value.y
  if (x <= SNAP_THRESHOLD) x = EDGE_MARGIN
  if (x + width >= viewport.width - SNAP_THRESHOLD) x = viewport.width - width - EDGE_MARGIN
  if (y <= SNAP_THRESHOLD) y = EDGE_MARGIN
  if (y + height >= viewport.height - SNAP_THRESHOLD) y = viewport.height - height - EDGE_MARGIN
  applyPosition(x, y, true)
}

function endDrag(event) {
  if (!dragState || event.pointerId !== dragState.pointerId) return
  try { event.currentTarget.releasePointerCapture(event.pointerId) } catch {}
  const wasMoved = dragState.moved
  const width = dragState.width
  const height = dragState.height
  dragState = null
  dragging.value = false
  if (wasMoved) {
    snapToEdge(width, height)
    return
  }
  if (event.detail <= 1) toggleOpen()
}

function cancelDrag() {
  dragState = null
  dragging.value = false
}

function startPanelDrag(event) {
  if (viewport.width <= 640) return
  if (event.button !== undefined && event.button !== 0) return
  if (event.target?.closest?.('button, .head-actions')) return
  if (!panelRef.value) return
  const rect = panelRef.value.getBoundingClientRect()
  panelDragState = {
    pointerId: event.pointerId, startX: event.clientX, startY: event.clientY,
    originX: rect.left, originY: rect.top, width: rect.width, height: rect.height, moved: false,
  }
  try { event.currentTarget.setPointerCapture(event.pointerId) } catch {}
}

function onPanelDragMove(event) {
  if (!panelDragState || event.pointerId !== panelDragState.pointerId) return
  const dx = event.clientX - panelDragState.startX
  const dy = event.clientY - panelDragState.startY
  if (!panelDragState.moved && Math.hypot(dx, dy) < 4) return
  panelDragState.moved = true
  panelDragging.value = true
  const next = clampPanelPosition(panelDragState.originX + dx, panelDragState.originY + dy, panelDragState.width, panelDragState.height)
  panelPosition.x = next.x
  panelPosition.y = next.y
}

function snapPanelToEdge(width, height) {
  let x = panelPosition.x
  let y = panelPosition.y
  if (x <= SNAP_THRESHOLD) x = 10
  if (x + width >= viewport.width - SNAP_THRESHOLD) x = viewport.width - width - 10
  if (y <= SNAP_THRESHOLD) y = 10
  if (y + height >= viewport.height - SNAP_THRESHOLD) y = viewport.height - height - 10
  applyPanelPosition(x, y, true)
}

function endPanelDrag(event) {
  if (!panelDragState || event.pointerId !== panelDragState.pointerId) return
  try { event.currentTarget.releasePointerCapture(event.pointerId) } catch {}
  const wasMoved = panelDragState.moved
  const { width, height } = panelDragState
  panelDragState = null
  panelDragging.value = false
  if (wasMoved) snapPanelToEdge(width, height)
}

function cancelPanelDrag() {
  panelDragState = null
  panelDragging.value = false
}

function handleResize() {
  viewport.width = window.innerWidth
  viewport.height = window.innerHeight
}

async function toggleOpen() {
  viewport.width = window.innerWidth
  viewport.height = window.innerHeight
  const opening = !open.value
  open.value = opening
  if (opening) {
    await aiStore.restore(userStore)
    await nextTick()
    nextTick(() => {
      ensureInitialPanelPosition()
      scrollBottom()
    })
    if (userStore.isLoggedIn) aiStore.loadSessions(userStore)
  }
}

async function loadSessions() {
  await aiStore.loadSessions(userStore)
}

function toggleHistory() {
  showHistory.value = !showHistory.value
  if (showHistory.value) loadSessions()
}

function newChat() {
  aiStore.startNewTopic(userStore)
  input.value = ''
  showHistory.value = false
}

async function loadSession(session) {
  try {
    await aiStore.loadSession(session.id, userStore)
    showHistory.value = false
    await scrollBottom()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '历史会话加载失败')
  }
}

async function send(preset) {
  const question = (preset || input.value || '').trim()
  if (!question || loading.value) return
  input.value = ''
  loading.value = true
  showHistory.value = false
  aiStore.appendMessage({ key: key(), role: 'user', content: question }, userStore)
  const assistant = {
    key: key(),
    role: 'assistant',
    content: '',
    citations: [],
    chart: [],
    mode: '',
    model: '',
    messageId: 0,
    feedback: 0,
    streaming: true,
    error: '',
    retryQuestion: question,
    noRelevantNews: false,
  }
  aiStore.appendMessage(assistant, userStore)
  const target = messages.value[messages.value.length - 1]
  await scrollBottom()
  try {
    await streamAiChat({ question, sessionId: sessionId.value || undefined }, {
      onMeta(meta) {
        if (meta.sessionId) aiStore.registerBackendSession(meta.sessionId, userStore)
        target.messageId = meta.messageId || 0
        target.citations = meta.citations || []
        target.chart = meta.chart || []
        target.mode = meta.mode
        target.model = meta.model
        target.noRelevantNews = Boolean(meta.noRelevantNews)
        aiStore.persist(userStore)
      },
      onDelta(delta) {
        target.content += delta
        if (!userStore.isLoggedIn) aiStore.persist(userStore)
        scrollBottom()
      },
      onDone() {
        target.streaming = false
        aiStore.persist(userStore)
      },
    })
    target.streaming = false
    if (!target.content) target.content = '本次未生成有效回答，请重试。'
    aiStore.persist(userStore)
    if (userStore.isLoggedIn) aiStore.loadSessions(userStore)
  } catch (e) {
    target.streaming = false
    target.error = e.message || '网络异常，请稍后重试'
    aiStore.persist(userStore)
  } finally {
    loading.value = false
    await scrollBottom()
  }
}

function retryMessage(index) {
  const message = messages.value[index]
  const question = message?.retryQuestion
  if (!question) return
  messages.value.splice(index, 1)
  send(question)
}

async function clearChat() {
  try {
    await aiStore.clearCurrent(userStore)
    showHistory.value = false
    ElMessage.success('对话已清空')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '清空失败')
  }
}

async function copyMessage(message) {
  try {
    await navigator.clipboard.writeText(message.content || '')
    ElMessage.success('已复制回答')
  } catch (e) {
    ElMessage.warning('复制失败，请手动选择文本')
  }
}

async function setFeedback(message, value) {
  const next = message.feedback === value ? 0 : value
  message.feedback = next
  if (!userStore.isLoggedIn || !message.messageId) {
    ElMessage.info(userStore.isLoggedIn ? '发送新消息后可提交反馈' : '登录后可保存反馈')
    return
  }
  try {
    await feedbackAiMessage(message.messageId, next)
    ElMessage.success(next === 1 ? '感谢认可' : next === -1 ? '已记录改进意见' : '已取消评价')
  } catch (e) {
    ElMessage.error('反馈提交失败')
  }
}

function goNews(id) {
  if (!id) return
  showHistory.value = false
  open.value = false
  aiStore.persist(userStore)
  router.push(`/news/${id}`)
}

function renderText(value) {
  return String(value || '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/\[([0-9]+)\]/g, '<sup class="cite-mark">[$1]</sup>')
    .replace(/\n/g, '<br/>')
}

function chartWidth(value, chart) {
  const max = Math.max(1, ...chart.map((item) => Number(item.value) || 0))
  return `${Math.max(8, Math.round((Number(value) || 0) * 100 / max))}%`
}

function formatNumber(value) {
  const number = Number(value) || 0
  return number >= 10000 ? `${(number / 10000).toFixed(1)}万` : String(number)
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(5, 16)
}

function scrollBottom() {
  return nextTick(() => {
    const el = messageListRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

watch(open, (value) => {
  document.body.classList.toggle('ai-chat-open', value)
  if (value) nextTick(ensureInitialPanelPosition)
})

watch(() => [userStore.isLoggedIn, userStore.userInfo?.id, userStore.loginEpoch], () => {
  open.value = false
  showHistory.value = false
})

onMounted(() => {
  nextTick(restorePosition)
  aiStore.restore(userStore)
  window.addEventListener('resize', handleResize)
  window.addEventListener('keydown', handleEscape)
})

function handleEscape(event) {
  if (event.key === 'Escape' && open.value) open.value = false
}

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('keydown', handleEscape)
})
</script>

<style scoped>
.ai-chat-root { position: fixed; z-index: 1800; width: 110px; height: 54px; }
.floating-btn {
  position: relative; z-index: 1;
  width: 110px;
  min-width: 62px;
  height: 54px;
  padding: 0 18px;
  border: none;
  border-radius: 27px;
  color: #fff;
  background: linear-gradient(135deg, #1d4ed8 0%, #6d28d9 55%, #db2777 100%);
  box-shadow: 0 12px 30px rgba(79, 70, 229, 0.4);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  font-weight: 700;
  cursor: grab;
  touch-action: none;
  user-select: none;
  transition: transform 0.2s, box-shadow 0.2s;
}
.floating-btn:hover { transform: translateY(-2px); box-shadow: 0 16px 35px rgba(79, 70, 229, 0.48); }
.floating-btn svg { width: 23px; height: 23px; }
.floating-btn.active { min-width: 48px; width: 48px; height: 48px; padding: 0; border-radius: 50%; }
.floating-btn.dragging { cursor: grabbing; transform: scale(1.05); transition: none; box-shadow: 0 18px 38px rgba(79,70,229,.5); }
.pulse {
  position: absolute; inset: -5px; border-radius: inherit;
  border: 2px solid rgba(124, 58, 237, 0.55); animation: pulse 2s infinite;
}
@keyframes pulse { 0% { transform: scale(.94); opacity: .9; } 70% { transform: scale(1.12); opacity: 0; } 100% { opacity: 0; } }

.ai-panel {
  position: fixed; z-index: 2;
  right: auto;
  bottom: auto;
  width: min(430px, calc(100vw - 32px));
  height: min(760px, calc(100vh - 96px));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 20px;
  background: #fff;
  border: 1px solid rgba(99, 102, 241, 0.18);
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.28);
}
.chat-head {
  position: relative; z-index: 6;
  flex-shrink: 0; padding: 14px 14px 12px 16px;
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  color: #fff; background: linear-gradient(120deg, #172554, #1d4ed8 58%, #6d28d9);
  cursor: grab; user-select: none; touch-action: none;
}
.chat-head.is-dragging { cursor: grabbing; }
.chat-head .head-actions, .chat-head .icon-btn { cursor: pointer; }
.head-brand { display: flex; align-items: center; gap: 10px; min-width: 0; }
.head-icon { width: 36px; height: 36px; border-radius: 11px; display: grid; place-items: center; background: rgba(255,255,255,.16); }
.head-icon svg { width: 22px; height: 22px; }
.head-title { display: flex; align-items: center; gap: 7px; font-size: 15px; font-weight: 800; }
.head-sub { margin-top: 3px; font-size: 11px; color: rgba(255,255,255,.72); }
.head-actions { display: flex; align-items: center; gap: 4px; }
.icon-btn { width: 30px; height: 30px; border: none; border-radius: 8px; background: transparent; color: rgba(255,255,255,.82); cursor: pointer; display: grid; place-items: center; }
.icon-btn:hover, .icon-btn.active { background: rgba(255,255,255,.16); color: #fff; }
.icon-btn svg { width: 18px; height: 18px; }

.history-mask {
  position: absolute; z-index: 4; top: 61px; right: 0; bottom: 0; left: 0;
  background: rgba(15, 23, 42, .28); backdrop-filter: blur(1px);
}
.history-panel {
  position: absolute; z-index: 5; top: 61px; bottom: 0; left: 0;
  width: min(278px, 78%); padding: 12px; display: flex; flex-direction: column;
  background: #f8fafc; border-right: 1px solid #dbe2ef;
  box-shadow: 14px 0 34px rgba(15, 23, 42, .18);
}
.history-title-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; margin-bottom: 10px; }
.history-title { font-size: 13px; font-weight: 800; color: #334155; }
.history-title-row small { display: block; margin-top: 3px; color: #94a3b8; font-size: 10px; }
.history-close { width: 26px; height: 26px; border: none; border-radius: 8px; background: #e2e8f0; color: #475569; font-size: 18px; line-height: 1; cursor: pointer; }
.history-close:hover { background: #cbd5e1; color: #0f172a; }
.history-list { flex: 1; min-height: 0; overflow-y: auto; padding-right: 2px; }
.history-empty { padding: 12px; color: #94a3b8; font-size: 12px; text-align: center; }
.history-item { width: 100%; border: none; background: transparent; padding: 8px 9px; border-radius: 8px; display: flex; justify-content: space-between; gap: 8px; text-align: left; cursor: pointer; color: #334155; }
.history-item:hover, .history-item.active { background: #e0e7ff; color: #3730a3; }
.history-item span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12px; }
.history-item small { flex-shrink: 0; color: #94a3b8; font-size: 10px; }
.new-chat-btn { width: 100%; margin-top: 10px; padding: 9px; border: 1px dashed #818cf8; border-radius: 9px; background: #fff; color: #4f46e5; font-weight: 700; cursor: pointer; }
.new-chat-btn:hover { background: #eef2ff; }
.history-drawer-enter-active, .history-drawer-leave-active { transition: transform .24s ease; }
.history-drawer-enter-from, .history-drawer-leave-to { transform: translateX(-105%); }
.history-mask-enter-active, .history-mask-leave-active { transition: opacity .2s ease; }
.history-mask-enter-from, .history-mask-leave-to { opacity: 0; }

.chat-body { position: relative; z-index: 1; flex: 1; overflow-y: auto; padding: 16px 14px 8px; background: linear-gradient(180deg, #f8faff 0%, #f5f3ff 100%); }
.welcome { padding: 25px 8px 12px; text-align: center; }
.welcome-badge { display: flex; justify-content: center; margin-bottom: 12px; }
.welcome h3 { margin: 0 0 8px; color: #1e293b; font-size: 18px; }
.welcome p { margin: 0 auto 18px; max-width: 330px; color: #64748b; font-size: 12px; line-height: 1.7; }
.quick-chips { display: flex; flex-wrap: wrap; justify-content: center; gap: 8px; }
.quick-chips button, .footer-chips button {
  border: 1px solid #c7d2fe; background: #fff; color: #4338ca; border-radius: 999px;
  padding: 7px 11px; font-size: 12px; cursor: pointer; transition: .2s;
}
.quick-chips button:hover, .footer-chips button:hover { background: #eef2ff; border-color: #818cf8; }

.message-row { display: flex; gap: 8px; margin-bottom: 15px; }
.message-row.user { justify-content: flex-end; }
.msg-avatar { flex-shrink: 0; width: 28px; height: 28px; border-radius: 9px; display: grid; place-items: center; color: #fff; font-size: 10px; font-weight: 800; background: linear-gradient(135deg,#2563eb,#7c3aed); }
.message-main { max-width: calc(100% - 36px); }
.message-row.user .message-main { max-width: 88%; }
.message-meta { display: flex; align-items: center; gap: 6px; margin: 0 0 5px 2px; }
.mode-pill { padding: 2px 6px; border-radius: 5px; font-size: 10px; font-weight: 700; }
.mode-pill.model { color: #166534; background: #dcfce7; }
.mode-pill.local { color: #92400e; background: #fef3c7; }
.model-name { color: #94a3b8; font-size: 10px; }
.message-bubble { position: relative; padding: 10px 12px; border-radius: 4px 14px 14px 14px; background: #fff; border: 1px solid #e2e8f0; color: #334155; box-shadow: 0 3px 12px rgba(15,23,42,.05); }
.message-row.user .message-bubble { color: #fff; background: linear-gradient(135deg, #2563eb, #4f46e5); border: none; border-radius: 14px 4px 14px 14px; }
.message-text { font-size: 13px; line-height: 1.75; word-break: break-word; }
.message-text :deep(.cite-mark) { color: #4f46e5; font-weight: 700; margin: 0 1px; }
.message-row.user .message-text :deep(.cite-mark) { color: #fde68a; }
.typing-cursor { display: inline-block; width: 7px; height: 14px; margin-left: 2px; vertical-align: -2px; background: #6366f1; animation: blink .8s infinite; }
@keyframes blink { 50% { opacity: 0; } }
.no-result-note { margin-bottom: 7px; padding: 6px 8px; border-radius: 7px; background: #fff7ed; color: #9a3412; font-size: 11px; }
.message-error { margin-top: 8px; padding-top: 7px; border-top: 1px dashed #fca5a5; display: flex; align-items: center; justify-content: space-between; gap: 8px; color: #b91c1c; font-size: 11px; }
.message-error button { border: none; background: #fee2e2; color: #b91c1c; border-radius: 6px; padding: 4px 8px; cursor: pointer; }

.mini-chart { margin-top: 8px; padding: 10px; border-radius: 12px; background: #0f172a; color: #e2e8f0; }
.chart-title { font-size: 11px; color: #93c5fd; margin-bottom: 8px; font-weight: 700; }
.chart-row { display: grid; grid-template-columns: 110px 1fr 42px; align-items: center; gap: 7px; margin-top: 6px; font-size: 10px; }
.chart-label { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.chart-track { height: 6px; background: rgba(255,255,255,.12); border-radius: 999px; overflow: hidden; }
.chart-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg,#22d3ee,#818cf8); }
.chart-row b { text-align: right; font-weight: 600; color: #bfdbfe; }

.citation-list { margin-top: 9px; }
.citation-card { width: 100%; display: flex; align-items: center; gap: 8px; padding: 8px; margin-top: 5px; border: 1px solid #e2e8f0; border-radius: 10px; background: #fff; text-align: left; cursor: pointer; }
.citation-card:hover { border-color: #a5b4fc; background: #f5f7ff; }
.citation-index { flex-shrink: 0; width: 22px; height: 22px; border-radius: 7px; display: grid; place-items: center; background: #eef2ff; color: #4338ca; font-size: 11px; font-weight: 800; }
.citation-info { min-width: 0; flex: 1; }
.citation-info strong { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12px; color: #1e293b; }
.citation-info small { color: #94a3b8; font-size: 10px; }
.citation-arrow { color: #94a3b8; font-size: 20px; }
.message-actions { margin-top: 5px; display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.disclaimer { color: #b45309; font-size: 10px; }
.action-right { display: flex; gap: 4px; }
.action-right button { border: none; background: transparent; color: #64748b; font-size: 11px; padding: 2px 5px; border-radius: 5px; cursor: pointer; }
.action-right button:hover, .action-right button.chosen { background: #eef2ff; color: #4338ca; }

.chat-footer { flex-shrink: 0; padding: 9px 12px 10px; background: #fff; border-top: 1px solid #e2e8f0; }
.quick-bar { min-height: 28px; display: flex; align-items: center; justify-content: flex-end; gap: 7px; margin-bottom: 7px; }
.footer-chips { flex: 1; min-width: 0; display: flex; gap: 5px; overflow-x: auto; scrollbar-width: none; }
.footer-chips::-webkit-scrollbar { display: none; }
.footer-chips button { flex-shrink: 0; padding: 4px 8px; font-size: 10px; }
.new-topic-btn { flex-shrink: 0; height: 28px; padding: 0 10px; border: 1px solid #a5b4fc; border-radius: 999px; background: #eef2ff; color: #4338ca; font-size: 10px; font-weight: 700; cursor: pointer; }
.new-topic-btn:hover { border-color: #6366f1; background: #e0e7ff; }
.input-shell { min-height: 52px; display: flex; align-items: center; gap: 7px; padding: 7px 7px 7px 14px; border: 1px solid #cbd5e1; border-radius: 14px; background: #f8fafc; }
.input-shell:focus-within { border-color: #818cf8; box-shadow: 0 0 0 3px rgba(99,102,241,.12); }
.input-shell textarea { flex: 1; display: block; height: 36px; min-height: 36px; max-height: 90px; margin: 0; padding: 8px 0; border: none; outline: none; resize: none; background: transparent; color: #1e293b; font: inherit; font-size: 13px; line-height: 20px; box-sizing: border-box; }
.input-shell textarea::placeholder { color: #94a3b8; line-height: 20px; }
.send-btn { flex-shrink: 0; min-width: 58px; height: 36px; display: inline-flex; align-items: center; justify-content: center; border: none; border-radius: 10px; color: #fff; background: linear-gradient(135deg,#2563eb,#7c3aed); font-weight: 700; cursor: pointer; }
.send-btn:disabled { opacity: .45; cursor: not-allowed; }
.loader { display: inline-block; width: 14px; height: 14px; border: 2px solid rgba(255,255,255,.4); border-top-color: #fff; border-radius: 50%; animation: spin .7s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.footer-note { margin-top: 6px; display: flex; justify-content: space-between; gap: 8px; color: #94a3b8; font-size: 10px; }

.ai-panel-enter-active, .ai-panel-leave-active { transition: opacity .2s ease, transform .2s ease; transform-origin: right bottom; }
.ai-panel-enter-from, .ai-panel-leave-to { opacity: 0; transform: translateY(12px) scale(.96); }

@media (max-width: 640px) {
  .ai-chat-root.is-open { left: 0 !important; top: 0 !important; right: 0; bottom: 0; width: auto; height: auto; }
  .ai-panel {
    position: fixed; inset: 0; width: 100vw; height: 100vh; max-height: none;
    border-radius: 0; border: none;
  }
  .floating-btn { height: 50px; }
  .ai-chat-root.is-open .floating-btn { position: fixed; right: 14px; bottom: 14px; z-index: 3; }
  .chat-body { padding-bottom: 70px; }
  .footer-note { display: none; }
}
</style>
