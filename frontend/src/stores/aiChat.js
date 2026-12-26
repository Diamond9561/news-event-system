import { defineStore } from 'pinia'
import { ref } from 'vue'
import { clearAiSession, getAiSessionMessages, getAiSessions } from '@/api/ai'

const GUEST_STATE_KEY = 'ai_chat_guest_state'
const ACTIVE_SESSION_PREFIX = 'ai_chat_active_session:'
const NEW_TOPIC_PREFIX = 'ai_chat_new_topic:'

function parseArray(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

function mapRemoteMessage(item) {
  return {
    key: `m-${item.id}`,
    messageId: item.id,
    role: item.role,
    content: item.content,
    citations: parseArray(item.citationsJson),
    chart: parseArray(item.chartJson),
    mode: item.mode,
    model: item.mode === 'MODEL' ? '在线模型' : 'local-v1',
    feedback: item.feedback || 0,
    streaming: false,
    error: '',
  }
}

function hydrateMessages(value) {
  return Array.isArray(value) ? value.map((item) => ({
    ...item,
    citations: Array.isArray(item.citations) ? item.citations : [],
    chart: Array.isArray(item.chart) ? item.chart : [],
    streaming: false,
    error: '',
  })) : []
}

export const useAiChatStore = defineStore('aiChat', () => {
  const messages = ref([])
  const sessionId = ref(null)
  const sessions = ref([])
  const ready = ref(false)
  let boundScope = ''
  let restorePromise = null
  let restoreVersion = 0

  function scopeFor(userStore) {
    if (!userStore.isLoggedIn) return 'guest'
    const identity = userStore.userInfo?.id || userStore.userInfo?.username || userStore.token
    return `user:${identity}`
  }

  function boundKeyFor(userStore, scope = scopeFor(userStore)) {
    return `${scope}|${userStore.loginEpoch || ''}`
  }

  function activeKey(scope, userStore) {
    const loginEpoch = userStore.loginEpoch || 'anonymous'
    return `${ACTIVE_SESSION_PREFIX}${scope}:${loginEpoch}`
  }
  function newTopicKey(scope) { return NEW_TOPIC_PREFIX + scope }

  function persistGuest() {
    localStorage.setItem(GUEST_STATE_KEY, JSON.stringify({
      messages: messages.value,
      updatedAt: Date.now(),
    }))
  }

  function persistSession(scope, userStore) {
    if (!userStore.isLoggedIn) return
    const key = activeKey(scope, userStore)
    if (sessionId.value) {
      localStorage.setItem(key, String(sessionId.value))
      localStorage.removeItem(newTopicKey(scope))
    } else {
      localStorage.removeItem(key)
    }
  }

  async function loadSessions(userStore) {
    if (!userStore.isLoggedIn) {
      sessions.value = []
      return []
    }
    try {
      const res = await getAiSessions()
      sessions.value = res.result || []
    } catch {
      sessions.value = []
    }
    return sessions.value
  }

  async function loadSession(id, userStore, expectedVersion = null) {
    if (!id || !userStore.isLoggedIn) return false
    if (expectedVersion === null) restoreVersion += 1
    const res = await getAiSessionMessages(id)
    if (expectedVersion !== null && expectedVersion !== restoreVersion) return false
    const scope = scopeFor(userStore)
    sessionId.value = Number(id)
    messages.value = (res.result || []).map(mapRemoteMessage)
    boundScope = boundKeyFor(userStore, scope)
    ready.value = true
    persistSession(scope, userStore)
    return true
  }

  async function restore(userStore, force = false) {
    const scope = scopeFor(userStore)
    const binding = boundKeyFor(userStore, scope)
    if (!force && boundScope === binding && ready.value) return
    if (!force && restorePromise && boundScope === binding) return restorePromise

    const version = ++restoreVersion
    boundScope = binding
    ready.value = false
    messages.value = []
    sessionId.value = null
    sessions.value = []

    restorePromise = (async () => {
      if (!userStore.isLoggedIn) {
        try {
          const saved = JSON.parse(localStorage.getItem(GUEST_STATE_KEY) || 'null')
          messages.value = hydrateMessages(saved?.messages)
        } catch {
          messages.value = []
        }
        ready.value = true
        return
      }

      await loadSessions(userStore)
      if (version !== restoreVersion) return
      const savedId = Number(localStorage.getItem(activeKey(scope, userStore)) || 0)
      if (savedId) {
        try {
          await loadSession(savedId, userStore, version)
        } catch {
          localStorage.removeItem(activeKey(scope, userStore))
          messages.value = []
          sessionId.value = null
        }
      }
      if (version === restoreVersion) ready.value = true
    })()

    try {
      await restorePromise
    } finally {
      restorePromise = null
    }
  }

  function registerBackendSession(id, userStore) {
    if (!id || !userStore.isLoggedIn) return
    sessionId.value = Number(id)
    persistSession(scopeFor(userStore), userStore)
    boundScope = boundKeyFor(userStore)
    ready.value = true
  }

  function appendMessage(message, userStore) {
    messages.value.push(message)
    if (!userStore.isLoggedIn) persistGuest()
  }

  function persist(userStore) {
    if (userStore.isLoggedIn) {
      persistSession(scopeFor(userStore), userStore)
    } else {
      persistGuest()
    }
  }

  function startNewTopic(userStore) {
    restoreVersion += 1
    const scope = scopeFor(userStore)
    messages.value = []
    sessionId.value = null
    if (userStore.isLoggedIn) {
      localStorage.removeItem(activeKey(scope, userStore))
      localStorage.setItem(newTopicKey(scope), '1')
    } else {
      localStorage.removeItem(GUEST_STATE_KEY)
    }
    boundScope = boundKeyFor(userStore, scope)
    ready.value = true
  }

  async function clearCurrent(userStore) {
    restoreVersion += 1
    if (sessionId.value && userStore.isLoggedIn) await clearAiSession(sessionId.value)
    messages.value = []
    persist(userStore)
    if (userStore.isLoggedIn) await loadSessions(userStore)
  }

  return {
    messages,
    sessionId,
    sessions,
    ready,
    restore,
    loadSessions,
    loadSession,
    registerBackendSession,
    appendMessage,
    persist,
    startNewTopic,
    clearCurrent,
  }
})
