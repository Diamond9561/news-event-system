import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const ROOT = process.cwd()
const BASE = process.env.AI_BASE || 'http://localhost:18080'
const OUT = path.resolve(ROOT, process.env.AI_OUT || 'docs/screenshots/ai-login-isolation')
const CHROME = process.env.CHROME_PATH || 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = Number(process.env.CDP_PORT || 9370)
const PROFILE = path.join(ROOT, 'tmp', `chrome-ai-isolation-${PORT}`)
const ADMIN_QUESTION = '看看当前新闻热度排行'
const EDITOR_QUESTION = '算力枢纽有什么最新进展？'

await fs.rm(PROFILE, { recursive: true, force: true })
await fs.mkdir(PROFILE, { recursive: true })
await fs.mkdir(OUT, { recursive: true })

const chrome = spawn(CHROME, [
  '--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${PROFILE}`, '--disable-gpu',
  '--hide-scrollbars', '--no-first-run', '--no-default-browser-check', '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' })

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function targets() {
  for (let i = 0; i < 80; i += 1) {
    try {
      const response = await fetch(`http://127.0.0.1:${PORT}/json/list`)
      if (response.ok) return response.json()
    } catch {}
    await sleep(150)
  }
  throw new Error('Chrome DevTools 未就绪')
}

const list = await targets()
const page = list.find((item) => item.type === 'page') || list[0]
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((resolve, reject) => {
  ws.addEventListener('open', resolve, { once: true })
  ws.addEventListener('error', reject, { once: true })
})

let seq = 0
const pending = new Map()
const runtimeErrors = []
const failedRequests = []

ws.addEventListener('message', (event) => {
  const message = JSON.parse(event.data)
  if (message.id) {
    const item = pending.get(message.id)
    if (!item) return
    pending.delete(message.id)
    if (message.error) item.reject(new Error(message.error.message))
    else item.resolve(message.result)
    return
  }
  if (message.method === 'Runtime.exceptionThrown') {
    runtimeErrors.push(message.params.exceptionDetails?.exception?.description || message.params.exceptionDetails?.text)
  }
  if (message.method === 'Runtime.consoleAPICalled' && message.params.type === 'error') {
    runtimeErrors.push(message.params.args?.map((arg) => arg.value || arg.description).join(' '))
  }
  if (message.method === 'Network.responseReceived' && message.params.response.status >= 400) {
    failedRequests.push({ url: message.params.response.url, status: message.params.response.status })
  }
})

function send(method, params = {}) {
  const id = ++seq
  return new Promise((resolve, reject) => {
    pending.set(id, { resolve, reject })
    ws.send(JSON.stringify({ id, method, params }))
  })
}

async function evaluate(expression) {
  const response = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (response.exceptionDetails) throw new Error(response.exceptionDetails.exception?.description || response.exceptionDetails.text || '页面脚本错误')
  return response.result?.value
}

async function waitFor(expression, timeout = 15000) {
  const started = Date.now()
  while (Date.now() - started < timeout) {
    try { if (await evaluate(`Boolean(${expression})`)) return true } catch {}
    await sleep(120)
  }
  throw new Error(`等待超时：${expression}`)
}

async function goto(url, delay = 800) {
  await send('Page.navigate', { url: BASE + url })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(delay)
}

async function capture(name) {
  const shot = await send('Page.captureScreenshot', { format: 'png', fromSurface: true })
  await fs.writeFile(path.join(OUT, name), Buffer.from(shot.data, 'base64'))
}

async function clickAt(x, y) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 })
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', buttons: 0, clickCount: 1 })
}

async function clickElement(selector, index = 0) {
  const point = await evaluate(`(() => {
    const el=[...document.querySelectorAll(${JSON.stringify(selector)})].filter((node)=>node.getClientRects().length)[${index}]
    if(!el) return null
    const r=el.getBoundingClientRect()
    return { x:r.left+r.width/2, y:r.top+r.height/2 }
  })()`)
  if (!point) throw new Error(`找不到可点击元素：${selector}[${index}]`)
  await clickAt(point.x, point.y)
  await sleep(500)
}

async function setInput(selector, value) {
  await evaluate(`(() => {
    const el=document.querySelector(${JSON.stringify(selector)})
    if(!el) throw new Error('missing input')
    const proto=el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype
    Object.getOwnPropertyDescriptor(proto,'value').set.call(el,${JSON.stringify(value)})
    el.dispatchEvent(new Event('input',{bubbles:true}))
    el.dispatchEvent(new Event('change',{bubbles:true}))
    return true
  })()`)
}

async function loginViaUi(username) {
  await goto('/login', 600)
  await waitFor('document.querySelector("input[placeholder=\\"请输入用户名\\"]")', 8000)
  await setInput('input[placeholder="请输入用户名"]', username)
  await setInput('input[placeholder="请输入密码"]', '123456')
  await clickElement('.submit-btn')
  await waitFor('location.pathname !== "/login" && Boolean(localStorage.getItem("token"))', 10000)
  await sleep(700)
  return evaluate(`({ path:location.pathname, epoch:localStorage.getItem('auth_login_epoch')||'', userId:JSON.parse(localStorage.getItem('userInfo')||'null')?.id||null, role:JSON.parse(localStorage.getItem('userInfo')||'null')?.roleCode||'' })`)
}

async function logoutViaUi() {
  await clickElement('.action-link--quit')
  await waitFor('!localStorage.getItem("token") && !document.querySelector(".ai-panel")', 8000)
  await sleep(250)
  return evaluate(`({ token:localStorage.getItem('token'), epoch:localStorage.getItem('auth_login_epoch'), path:location.pathname })`)
}

async function openAssistant() {
  await clickElement('.floating-btn')
  await waitFor('document.querySelector(".ai-panel") && document.querySelector(".new-topic-btn")', 8000)
  await sleep(300)
}

async function closeAssistant() {
  await clickElement('.floating-btn')
  await waitFor('!document.querySelector(".ai-panel")', 6000)
}

async function chatState() {
  return evaluate(`(() => ({
    messages:document.querySelectorAll('.message-row').length,
    questions:[...document.querySelectorAll('.message-row.user .message-text')].map((el)=>el.innerText.trim()),
    answers:[...document.querySelectorAll('.message-row.assistant .message-text')].map((el)=>el.innerText.trim()),
    citations:document.querySelectorAll('.message-row.assistant .citation-card').length,
    welcome:Boolean(document.querySelector('.welcome')),
    panel:Boolean(document.querySelector('.ai-panel')),
  }))()`)
}

async function sendQuestion(question) {
  await setInput('.input-shell textarea', question)
  await clickElement('.send-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 5 && !document.querySelector(".typing-cursor")', 60000)
  await sleep(250)
  return chatState()
}

async function historyTitles() {
  await clickElement('.head-actions button[title="历史会话"]')
  await waitFor('document.querySelector(".history-panel")', 6000)
  await sleep(350)
  const titles = await evaluate(`[...document.querySelectorAll('.history-item span')].map((el)=>el.innerText.trim())`)
  return titles
}

async function closeHistory() {
  if (await evaluate('Boolean(document.querySelector(".history-panel"))')) {
    await clickElement('.history-close')
    await waitFor('!document.querySelector(".history-panel")', 4000)
  }
}

const report = {
  base: BASE,
  adminQuestion: ADMIN_QUESTION,
  editorQuestion: EDITOR_QUESTION,
  runtimeErrors,
  failedRequests,
}

let exitCode = 0
try {
  await send('Page.enable')
  await send('Runtime.enable')
  await send('Network.enable')
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })

  await goto('/')
  await evaluate(`(() => {
    localStorage.clear()
    sessionStorage.clear()
    return true
  })()`)
  await goto('/', 700)

  report.adminLogin1 = await loginViaUi('admin')
  await goto('/', 800)
  await openAssistant()
  report.adminFresh = await chatState()
  await capture('01-admin-fresh-after-login.png')
  await closeAssistant()
  await openAssistant()
  report.adminStillFreshAfterToggle = await chatState()
  report.adminAfterQuestion = await sendQuestion(ADMIN_QUESTION)
  await capture('02-admin-conversation.png')
  await closeAssistant()
  await openAssistant()
  report.adminAfterReopen = await chatState()
  await goto('/news/99', 900)
  await openAssistant()
  report.adminAfterPageReload = await chatState()
  await capture('03-admin-same-login-reload-restored.png')
  await closeAssistant()
  report.adminLogout = await logoutViaUi()

  report.editorLogin = await loginViaUi('editor')
  report.epochChangedAdminToEditor = report.adminLogin1.epoch !== report.editorLogin.epoch
  await goto('/', 800)
  await openAssistant()
  report.editorFresh = await chatState()
  report.editorHistoryBeforeChat = await historyTitles()
  await capture('04-editor-fresh-after-account-switch.png')
  await closeHistory()
  report.editorAfterQuestion = await sendQuestion(EDITOR_QUESTION)
  await capture('05-editor-conversation.png')
  await closeAssistant()
  await openAssistant()
  report.editorAfterReopen = await chatState()
  await closeAssistant()
  report.editorLogout = await logoutViaUi()

  report.adminLogin2 = await loginViaUi('admin')
  report.epochChangedEditorToAdmin = report.editorLogin.epoch !== report.adminLogin2.epoch
  report.epochChangedAdminRelogin = report.adminLogin1.epoch !== report.adminLogin2.epoch
  await goto('/', 800)
  await openAssistant()
  report.adminReloginFresh = await chatState()
  await capture('06-admin-fresh-after-relogin.png')
  report.adminHistoryAfterRelogin = await historyTitles()
  await capture('07-admin-history-list.png')
  await closeHistory()

  const adminHistoryIndex = report.adminHistoryAfterRelogin.indexOf(ADMIN_QUESTION)
  if (adminHistoryIndex < 0) throw new Error('管理员历史会话中找不到此前的热度排行问答')
  await clickElement('.head-actions button[title="历史会话"]')
  await waitFor('document.querySelector(".history-panel")', 6000)
  await clickElement('.history-item', adminHistoryIndex)
  await waitFor('!document.querySelector(".history-panel") && document.querySelectorAll(".message-row.assistant .citation-card").length >= 5', 10000)
  report.adminLoadedHistory = await chatState()
  await capture('08-admin-history-selected.png')
} catch (error) {
  report.fatalError = error.stack || String(error)
  await capture('failure-state.png').catch(() => {})
} finally {
  const checks = {
    adminStartsFreshAfterLogin: report.adminFresh?.messages === 0 && report.adminFresh?.welcome,
    sameLoginReopenAndReloadKeepConversation: report.adminAfterReopen?.citations === 5
      && report.adminAfterReopen?.questions?.[0] === ADMIN_QUESTION
      && report.adminAfterPageReload?.citations === 5
      && report.adminAfterPageReload?.questions?.[0] === ADMIN_QUESTION,
    editorStartsFreshAfterAccountSwitch: report.editorFresh?.messages === 0 && report.editorFresh?.welcome,
    editorHistoryIsAccountScoped: Array.isArray(report.editorHistoryBeforeChat) && !report.editorHistoryBeforeChat.includes(ADMIN_QUESTION),
    editorSameLoginKeepsConversation: report.editorAfterReopen?.citations === 5 && report.editorAfterReopen?.questions?.[0] === EDITOR_QUESTION,
    reloginStartsFresh: report.adminReloginFresh?.messages === 0 && report.adminReloginFresh?.welcome,
    loginEpochChangesEveryLogin: Boolean(report.epochChangedAdminToEditor && report.epochChangedEditorToAdmin && report.epochChangedAdminRelogin),
    historyStillContainsOwnAccount: Array.isArray(report.adminHistoryAfterRelogin)
      && report.adminHistoryAfterRelogin.includes(ADMIN_QUESTION)
      && !report.adminHistoryAfterRelogin.includes(EDITOR_QUESTION),
    historyCanBeOpened: report.adminLoadedHistory?.questions?.[0] === ADMIN_QUESTION && report.adminLoadedHistory?.citations === 5,
    noRuntimeErrors: runtimeErrors.length === 0,
  }
  report.checks = checks
  report.passed = Object.values(checks).every(Boolean) && !report.fatalError
  exitCode = report.passed ? 0 : 1
  await fs.writeFile(path.join(OUT, 'verification.json'), JSON.stringify(report, null, 2))
  console.log(JSON.stringify({ passed: report.passed, checks, summary: {
    adminFresh: report.adminFresh,
    adminAfterQuestion: report.adminAfterQuestion ? { messages: report.adminAfterQuestion.messages, citations: report.adminAfterQuestion.citations, question: report.adminAfterQuestion.questions?.[0] } : null,
    adminAfterPageReload: report.adminAfterPageReload ? { messages: report.adminAfterPageReload.messages, citations: report.adminAfterPageReload.citations, question: report.adminAfterPageReload.questions?.[0] } : null,
    editorFresh: report.editorFresh,
    editorHistoryBeforeChat: report.editorHistoryBeforeChat,
    adminReloginFresh: report.adminReloginFresh,
    adminHistoryAfterRelogin: report.adminHistoryAfterRelogin,
    adminLoadedHistory: report.adminLoadedHistory ? { messages: report.adminLoadedHistory.messages, citations: report.adminLoadedHistory.citations, question: report.adminLoadedHistory.questions?.[0] } : null,
    epochsUnique: checks.loginEpochChangesEveryLogin,
    fatalError: report.fatalError,
  } }, null, 2))
  try { ws.close() } catch {}
  chrome.kill()
}

process.exitCode = exitCode
