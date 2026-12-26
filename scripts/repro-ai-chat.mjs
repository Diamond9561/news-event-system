import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const ROOT = process.cwd()
const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9352
const PROFILE = path.join(ROOT, 'tmp', 'chrome-ai-repro')
const OUT = path.join(ROOT, 'tmp')
const OUT_DOCS = path.join(ROOT, 'docs', 'screenshots', 'ai-hotfix')
await fs.rm(PROFILE, { recursive: true, force: true })
await fs.mkdir(PROFILE, { recursive: true })
await fs.mkdir(OUT_DOCS, { recursive: true })

const chrome = spawn(CHROME, [
  '--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${PROFILE}`, '--disable-gpu',
  '--hide-scrollbars', '--no-first-run', '--no-default-browser-check', '--window-size=1440,900', 'about:blank',
], { stdio: 'ignore' })
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function targets() {
  for (let i = 0; i < 80; i++) {
    try { const res = await fetch(`http://127.0.0.1:${PORT}/json/list`); if (res.ok) return res.json() } catch {}
    await sleep(150)
  }
  throw new Error('Chrome DevTools 未就绪')
}

const list = await targets()
const page = list.find((item) => item.type === 'page') || list[0]
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((resolve, reject) => { ws.addEventListener('open', resolve, { once: true }); ws.addEventListener('error', reject, { once: true }) })
let seq = 0
const pending = new Map()
const errors = []
const requests = []
const apiResponses = []
ws.addEventListener('message', (event) => {
  const message = JSON.parse(event.data)
  if (message.id) {
    const item = pending.get(message.id)
    if (!item) return
    pending.delete(message.id)
    message.error ? item.reject(new Error(message.error.message)) : item.resolve(message.result)
    return
  }
  if (message.method === 'Runtime.exceptionThrown') errors.push({ type: 'exception', text: message.params.exceptionDetails?.exception?.description || message.params.exceptionDetails?.text })
  if (message.method === 'Runtime.consoleAPICalled' && ['error', 'warning'].includes(message.params.type)) errors.push({ type: `console.${message.params.type}`, text: message.params.args?.map((arg) => arg.value || arg.description).join(' ') })
  if (message.method === 'Log.entryAdded' && ['error', 'warning'].includes(message.params.entry.level)) errors.push({ type: `log.${message.params.entry.level}`, text: message.params.entry.text, url: message.params.entry.url })
  if (message.method === 'Network.responseReceived' && message.params.response.status >= 400) requests.push({ url: message.params.response.url, status: message.params.response.status })
  if (message.method === 'Network.responseReceived' && message.params.response.url.includes('/api/ai/')) apiResponses.push({ url: message.params.response.url, status: message.params.response.status })
  if (message.method === 'Network.loadingFailed') requests.push({ url: message.params.requestId, error: message.params.errorText })
})

function send(method, params = {}) {
  const id = ++seq
  return new Promise((resolve, reject) => { pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })) })
}
async function evaluate(expression) {
  const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (res.exceptionDetails) throw new Error(res.exceptionDetails.exception?.description || res.exceptionDetails.text || '页面脚本错误')
  return res.result?.value
}
async function waitFor(expression, timeout = 15000) {
  const started = Date.now()
  while (Date.now() - started < timeout) {
    try { if (await evaluate(`Boolean(${expression})`)) return } catch {}
    await sleep(120)
  }
  throw new Error(`等待超时：${expression}`)
}
async function goto(url, delay = 900) {
  await send('Page.navigate', { url: BASE + url })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(delay)
}
async function clickSelector(selector) {
  const point = await evaluate(`(() => { const el=document.querySelector(${JSON.stringify(selector)}); if(!el) return null; const r=el.getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()`)
  if (!point) throw new Error(`找不到 ${selector}`)
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: point.x, y: point.y })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: point.x, y: point.y, button: 'left', buttons: 1, clickCount: 1 })
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: point.x, y: point.y, button: 'left', buttons: 0, clickCount: 1 })
  await sleep(600)
}
async function loginAs(username, password = '123456') {
  const response = await fetch(`${BASE}/api/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }) })
  if (!response.ok) throw new Error(`登录失败：${username} (${response.status})`)
  const user = (await response.json()).result
  await evaluate(`localStorage.setItem('token', ${JSON.stringify(user.token)}); localStorage.setItem('userInfo', ${JSON.stringify(JSON.stringify({ id: user.id, username: user.username, realName: user.realName, roleCode: user.roleCode }))}); true`)
  return { id: user.id, username: user.username, realName: user.realName, roleCode: user.roleCode }
}
async function dragMouse(x1, y1, x2, y2) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1 })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', buttons: 1, clickCount: 1 })
  for (let i = 1; i <= 12; i++) {
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1 + (x2 - x1) * i / 12, y: y1 + (y2 - y1) * i / 12, button: 'left', buttons: 1 })
    await sleep(18)
  }
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', buttons: 0, clickCount: 1 })
  await sleep(350)
}
async function captureTo(name, directory = OUT) {
  const shot = await send('Page.captureScreenshot', { format: 'png', fromSurface: true })
  await fs.writeFile(path.join(directory, name), Buffer.from(shot.data, 'base64'))
}
async function snapshot(name) {
  const data = await evaluate(`(() => {
    const root=document.querySelector('.ai-chat-root'), panel=document.querySelector('.ai-panel'), app=document.querySelector('#app'), btn=document.querySelector('.floating-btn')
    const rect=(el)=>{ if(!el) return null; const r=el.getBoundingClientRect(); return {x:r.x,y:r.y,width:r.width,height:r.height,display:getComputedStyle(el).display,visibility:getComputedStyle(el).visibility,opacity:getComputedStyle(el).opacity,position:getComputedStyle(el).position,zIndex:getComputedStyle(el).zIndex,background:getComputedStyle(el).backgroundColor,transform:getComputedStyle(el).transform} }
    return { url:location.href, title:document.title, bodyClass:document.body.className, text:(document.body.innerText||'').slice(0,500), appHtml:app?.innerHTML.length||0, root:rect(root), panel:rect(panel), button:rect(btn), html:rect(document.documentElement), body:rect(document.body), viewport:{w:innerWidth,h:innerHeight,dpr:devicePixelRatio}, scroll:{w:document.documentElement.scrollWidth,h:document.documentElement.scrollHeight}, storage:{button:localStorage.getItem('ai_chat_button_position'),panel:localStorage.getItem('ai_chat_panel_position')}, centerElement:document.elementFromPoint(innerWidth/2,innerHeight/2)?.className || document.elementFromPoint(innerWidth/2,innerHeight/2)?.tagName }
  })()`)
  await captureTo(`${name}.png`)
  return data
}

const report = { cases: [] }
try {
  await send('Page.enable'); await send('Runtime.enable'); await send('Log.enable'); await send('Network.enable')
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })
  const login = await fetch(`${BASE}/api/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: 'admin', password: '123456' }) })
  const user = (await login.json()).result
  await goto('/')
  await evaluate(`localStorage.setItem('token', ${JSON.stringify(user.token)}); localStorage.setItem('userInfo', ${JSON.stringify(JSON.stringify({ id: user.id, username: user.username, realName: user.realName, roleCode: user.roleCode }))}); true`)

  for (const test of [
    { name: 'fresh', button: null, panel: null },
    { name: 'stale-button', button: { x: 99999, y: -99999 }, panel: null },
    { name: 'stale-both', button: { x: 1990, y: 1100 }, panel: { x: -5000, y: 9000 } },
    { name: 'malformed', button: 'not-json', panel: '{"x":"bad","y":null}' },
  ]) {
    await goto('/')
    await evaluate(`(() => { const b=${JSON.stringify(test.button)}; const p=${JSON.stringify(test.panel)}; if(b===null) localStorage.removeItem('ai_chat_button_position'); else localStorage.setItem('ai_chat_button_position', typeof b==='string'?b:JSON.stringify(b)); if(p===null) localStorage.removeItem('ai_chat_panel_position'); else localStorage.setItem('ai_chat_panel_position', typeof p==='string'?p:JSON.stringify(p)); return true; })()`)
    await goto('/', 1200)
    await waitFor('document.querySelector(".ai-chat-root .floating-btn")', 15000)
    const before = await snapshot(`ai-${test.name}-before`)
    await clickSelector('.ai-chat-root .floating-btn')
    const after = await snapshot(`ai-${test.name}-after`)
    report.cases.push({ test: test.name, before, after })
  }

  const roles = ['admin', 'editor', 'reviewer', 'analyst', 'user']
  const routesByRole = {
    admin: ['/', '/news', '/category/1', '/news/1', '/events/1', '/profile', '/admin/dashboard', '/admin/users', '/admin/logs', '/admin/operations', '/admin/access', '/admin/ai-stats', '/admin/sources', '/admin/tags', '/admin/categories'],
    editor: ['/admin/editor', '/admin/news', '/admin/events', '/profile'],
    reviewer: ['/admin/review', '/admin/operations', '/profile'],
    analyst: ['/admin/analytics', '/profile'],
    user: ['/', '/news', '/category/1', '/news/1', '/events/1', '/profile', '/favorites'],
  }
  report.roles = []
  for (const role of roles) {
    const errorStart = errors.length
    const requestStart = requests.length
    const apiStart = apiResponses.length
    await goto('/')
    const account = await loginAs(role)
    await evaluate(`localStorage.removeItem('ai_chat_button_position'); localStorage.removeItem('ai_chat_panel_position'); true`)
    await goto('/', 1000)
    await waitFor('document.querySelector(".ai-chat-root .floating-btn")', 15000)
    await clickSelector('.ai-chat-root .floating-btn')
    await waitFor('document.querySelector(".ai-panel .chat-head")', 8000)
    await clickSelector('.quick-chips button')
    await waitFor('document.querySelector(".message-row.assistant .disclaimer, .message-row.assistant .message-error")', 45000)
    const answer = await evaluate(`(() => { const rows=[...document.querySelectorAll('.message-row.assistant')]; const row=rows[rows.length-1]; return { text:row?.querySelector('.message-text')?.innerText || '', mode:row?.querySelector('.mode-pill')?.textContent.trim() || '', model:row?.querySelector('.model-name')?.textContent.trim() || '', citations:row?.querySelectorAll('.citation-card').length || 0, error:row?.querySelector('.message-error')?.innerText || '' }; })()`)
    const headPoint = await evaluate(`(() => { const r=document.querySelector('.chat-head .head-brand').getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()`)
    const panelBeforeDrag = await evaluate(`(() => { const r=document.querySelector('.ai-panel').getBoundingClientRect(); return {x:r.x,y:r.y,width:r.width,height:r.height}; })()`)
    await dragMouse(headPoint.x, headPoint.y, headPoint.x - 110, headPoint.y + 35)
    const panelAfterDrag = await evaluate(`(() => { const r=document.querySelector('.ai-panel').getBoundingClientRect(); return {x:r.x,y:r.y,width:r.width,height:r.height,viewport:{w:innerWidth,h:innerHeight}}; })()`)
    await clickSelector('.head-actions button[title="关闭"]')
    await waitFor('!document.querySelector(".ai-panel")', 6000)
    await clickSelector('.ai-chat-root .floating-btn')
    await waitFor('document.querySelector(".ai-panel")', 6000)
    const panelReopened = await evaluate(`(() => { const r=document.querySelector('.ai-panel').getBoundingClientRect(); const body=getComputedStyle(document.body); return {x:r.x,y:r.y,bodyOpacity:body.opacity,bodyVisible:body.visibility,storage:localStorage.getItem('ai_chat_panel_position')}; })()`)
    await captureTo(`ai-chat-${role}.png`, OUT_DOCS)
    const siteSmoke = []
    for (const route of routesByRole[role]) {
      await goto(route, 700)
      await waitFor('document.querySelector("#app") && document.querySelector("#app").innerText.trim().length > 80', 15000)
      siteSmoke.push(await evaluate(`(() => ({ route:location.pathname+location.search, textLength:document.querySelector('#app').innerText.trim().length, bodyOpacity:getComputedStyle(document.body).opacity, bodyVisibility:getComputedStyle(document.body).visibility, appChildren:document.querySelector('#app').children.length, horizontalOverflow:document.documentElement.scrollWidth > innerWidth + 2 }))()`))
    }
    report.roles.push({
      role,
      account,
      answer,
      panelBeforeDrag,
      panelAfterDrag,
      panelReopened,
      dragMoved: Math.abs(panelAfterDrag.x - panelBeforeDrag.x) > 20 || Math.abs(panelAfterDrag.y - panelBeforeDrag.y) > 20,
      dragInViewport: panelAfterDrag.x >= 0 && panelAfterDrag.y >= 0 && panelAfterDrag.x + panelAfterDrag.width <= panelAfterDrag.viewport.w && panelAfterDrag.y + panelAfterDrag.height <= panelAfterDrag.viewport.h,
      positionPersisted: Math.abs(panelReopened.x - panelAfterDrag.x) < 2 && Math.abs(panelReopened.y - panelAfterDrag.y) < 2,
      errors: errors.slice(errorStart),
      failedRequests: requests.slice(requestStart),
      apiResponses: apiResponses.slice(apiStart),
      siteSmoke,
    })
  }
  report.errors = errors
  report.requests = requests
  report.apiResponses = apiResponses
  await fs.writeFile(path.join(OUT, 'ai-repro-report.json'), JSON.stringify(report, null, 2))
  await fs.writeFile(path.join(OUT_DOCS, 'verification.json'), JSON.stringify({
    rootCause: 'Vue scoped CSS compiled :global(body.ai-chat-open) .back-to-top into body.ai-chat-open, hiding the whole body when AI chat opened.',
    fix: 'Moved body.ai-chat-open .back-to-top into an unscoped style block so only the back-to-top button is hidden.',
    localStorageCases: report.cases.map((item) => ({ test: item.test, bodyOpacity: item.after.body.opacity, panelVisible: Boolean(item.after.panel) && item.after.panel.opacity === '1', errors: errors.length })),
    roles: report.roles.map((item) => ({ role: item.role, answer: item.answer, bodyOpacity: item.panelReopened.bodyOpacity, dragMoved: item.dragMoved, dragInViewport: item.dragInViewport, positionPersisted: item.positionPersisted, errors: item.errors, failedRequests: item.failedRequests, apiResponses: item.apiResponses, siteSmoke: item.siteSmoke })),
    errors,
    requests,
    apiResponses,
  }, null, 2))
  console.log(JSON.stringify({ cases: report.cases.map((item) => ({ test: item.test, after: item.after })), errors, requests }, null, 2))
} finally {
  try { ws.close() } catch {}
  chrome.kill()
}
