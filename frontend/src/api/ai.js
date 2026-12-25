import request from '@/utils/request'

export function aiSummary(data) {
  return request.post('/ai/summary', data, { timeout: 40000 })
}
export function aiKeyPoints(data) {
  return request.post('/ai/key-points', data, { timeout: 40000 })
}
export function aiRecommend(data) {
  return request.post('/ai/recommend', data, { timeout: 40000 })
}
export function aiReviewAssist(newsId) {
  return request.post('/ai/review-assist', { newsId }, { timeout: 40000 })
}
export function aiEventReport(eventId) {
  return request.post(`/ai/event-report/${eventId}`, {}, { timeout: 60000 })
}
export function aiChat(data) {
  return request.post('/ai/chat', data, { timeout: 60000 })
}

export async function streamAiChat(data, handlers = {}) {
  const token = localStorage.getItem('token')
  const response = await fetch('/api/ai/chat/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(data),
  })
  if (!response.ok) {
    let message = `请求失败（${response.status}）`
    try {
      const json = await response.json()
      message = json.message || message
    } catch (e) {}
    throw new Error(message)
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let currentEvent = 'message'
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split(/\r?\n/)
    buffer = lines.pop() || ''
    for (const line of lines) {
      if (line.startsWith('event:')) {
        currentEvent = line.slice(6).trim()
      } else if (line.startsWith('data:')) {
        const raw = line.slice(5).trim()
        let payload = raw
        try { payload = JSON.parse(raw) } catch (e) {}
        if (currentEvent === 'meta' && handlers.onMeta) handlers.onMeta(payload)
        else if (currentEvent === 'delta' && handlers.onDelta) handlers.onDelta(payload.delta || '')
        else if (currentEvent === 'done' && handlers.onDone) handlers.onDone(payload)
      } else if (!line.trim()) {
        currentEvent = 'message'
      }
    }
  }
}

export function getAiSessions() {
  return request.get('/ai/chat/sessions')
}
export function getAiSessionMessages(sessionId) {
  return request.get(`/ai/chat/sessions/${sessionId}/messages`)
}
export function clearAiSession(sessionId) {
  return request.delete(`/ai/chat/sessions/${sessionId}/messages`)
}
export function deleteAiSession(sessionId) {
  return request.delete(`/ai/chat/sessions/${sessionId}`)
}
export function feedbackAiMessage(messageId, feedback) {
  return request.put(`/ai/chat/messages/${messageId}/feedback`, { feedback })
}
export function getAiStats() {
  return request.get('/ai/stats')
}
export function getAiTaskRecords(limit = 50) {
  return request.get('/v14/ai-task-records', { params: { limit } })
}
export function getAiRecentCitations() {
  return request.get('/ai/recent-citations')
}
