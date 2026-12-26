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
const OUT_SESSION = path.join(ROOT, 'docs', 'screenshots', 'ai-session-fix')
await fs.rm(PROFILE, { recursive: true, force: true })
await fs.mkdir(PROFILE, { recursive: true })
await fs.mkdir(OUT_DOCS, { recursive: true })
await fs.mkdir(OUT_SESSION, { recursive: true })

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
async function clickSelector(selector, index = 0) {
  const point = await evaluate(`(() => { const el=[...document.querySelectorAll(${JSON.stringify(selector)})].filter((node)=>node.getClientRects().length)[${index}]; if(!el) return null; const r=el.getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()`)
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
    const beforeNewTopic = await evaluate(`(() => { const b=document.querySelector('.new-topic-btn'); const r=b.getBoundingClientRect(); const hit=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2); return { messages:document.querySelectorAll('.message-row').length, welcome:Boolean(document.querySelector('.welcome')), buttons:[...document.querySelectorAll('.new-topic-btn')].map((b)=>({text:b.innerText,rect:b.getBoundingClientRect().toJSON()})), hit:{tag:hit?.tagName,cls:hit?.className,text:hit?.innerText?.slice(0,40)} }; })()`)
    await clickSelector('.new-topic-btn')
    await sleep(300)
    const afterNewTopic = await evaluate(`({ messages:document.querySelectorAll('.message-row').length, welcome:Boolean(document.querySelector('.welcome')), quickChips:document.querySelectorAll('.quick-chips button').length, storage:Object.keys(localStorage).filter((k)=>k.startsWith('ai_chat_')).map((k)=>[k,localStorage.getItem(k)]) })`)
    console.log('NEW_TOPIC_DEBUG', JSON.stringify({ role, beforeNewTopic, afterNewTopic }))
    await waitFor('document.querySelector(".quick-chips button")', 6000)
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

  const sessionFlow = {}
  await goto('/')
  await loginAs('admin')
  await evaluate(`(() => { Object.keys(localStorage).filter((key)=>key.startsWith('ai_chat_active_session:')||key.startsWith('ai_chat_new_topic:')).forEach((key)=>localStorage.removeItem(key)); localStorage.removeItem('ai_chat_button_position'); localStorage.removeItem('ai_chat_panel_position'); return true; })()`)
  await goto('/', 900)
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelector(".new-topic-btn")', 8000)
  await clickSelector('.new-topic-btn')
  await waitFor('document.querySelector(".quick-chips button") && document.querySelectorAll(".message-row").length === 0', 6000)
  await clickSelector('.quick-chips button')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 45000)
  sessionFlow.questionState = await evaluate(`(() => ({ question:document.querySelector('.message-row.user .message-text')?.innerText || '', answer:document.querySelector('.message-row.assistant .message-text')?.innerText || '', citations:document.querySelectorAll('.message-row.assistant .citation-card').length, sessionStorage:Object.keys(localStorage).filter((key)=>key.startsWith('ai_chat_active_session:')).map((key)=>[key,localStorage.getItem(key)]) }))()`)
  await captureTo('01-question-with-citations.png', OUT_SESSION)

  await clickSelector('.message-row.assistant .citation-card', 0)
  await waitFor('location.pathname.startsWith("/news/")', 8000)
  const firstNews = await evaluate(`({ path:location.pathname, title:document.querySelector('.article-head h1')?.innerText || '' })`)
  await captureTo('02-citation-1-news.png', OUT_SESSION)
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 12000)
  sessionFlow.afterFirstJump = await evaluate(`(() => ({ messages:document.querySelectorAll('.message-row').length, citations:document.querySelectorAll('.message-row.assistant .citation-card').length, question:document.querySelector('.message-row.user .message-text')?.innerText || '' }))()`)
  await captureTo('03-session-restored-after-jump.png', OUT_SESSION)

  await send('Page.reload', { ignoreCache: true })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(1000)
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 12000)
  sessionFlow.afterRefresh = await evaluate(`(() => ({ messages:document.querySelectorAll('.message-row').length, citations:document.querySelectorAll('.message-row.assistant .citation-card').length, question:document.querySelector('.message-row.user .message-text')?.innerText || '' }))()`)
  await captureTo('04-session-restored-after-refresh.png', OUT_SESSION)

  await clickSelector('.head-actions button[title="历史会话"]')
  await waitFor('document.querySelector(".history-panel")', 6000)
  sessionFlow.historyDrawer = await evaluate(`(() => { const panel=document.querySelector('.history-panel').getBoundingClientRect(); const chat=document.querySelector('.ai-panel').getBoundingClientRect(); return { items:document.querySelectorAll('.history-item').length, x:panel.x, y:panel.y, width:panel.width, height:panel.height, vertical:panel.height>panel.width, insidePanel:panel.left>=chat.left-1&&panel.bottom<=chat.bottom+1 }; })()`)
  await captureTo('05-history-drawer.png', OUT_SESSION)
  await clickSelector('.head-actions button[title="历史会话"]')
  await waitFor('!document.querySelector(".history-panel")', 4000)
  await clickSelector('.head-actions button[title="历史会话"]')
  await waitFor('document.querySelector(".history-panel .history-item")', 6000)
  await clickSelector('.history-item', 0)
  await waitFor('!document.querySelector(".history-panel") && document.querySelectorAll(".message-row").length >= 2', 6000)
  sessionFlow.historySelected = await evaluate(`({ messages:document.querySelectorAll('.message-row').length, citations:document.querySelectorAll('.message-row.assistant .citation-card').length, drawerClosed:!document.querySelector('.history-panel') })`)

  await clickSelector('.message-row.assistant .citation-card', 1)
  await waitFor('location.pathname.startsWith("/news/")', 8000)
  const secondNews = await evaluate(`({ path:location.pathname, title:document.querySelector('.article-head h1')?.innerText || '' })`)
  await captureTo('06-citation-2-news.png', OUT_SESSION)
  sessionFlow.citations = { first: firstNews, second: secondNews, different: firstNews.path !== secondNews.path }

  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelector(".new-topic-btn") && document.querySelectorAll(".message-row").length >= 2', 10000)
  sessionFlow.newTopicLayout = await evaluate(`(() => { const chips=document.querySelector('.footer-chips').getBoundingClientRect(); const button=document.querySelector('.new-topic-btn').getBoundingClientRect(); const input=document.querySelector('.input-shell').getBoundingClientRect(); return { text:document.querySelector('.new-topic-btn').innerText.trim(), rightOfChips:button.left>=chips.right-1, aboveInput:button.bottom<=input.top+1 }; })()`)
  await clickSelector('.new-topic-btn')
  await waitFor('document.querySelectorAll(".message-row").length === 0 && document.querySelector(".quick-chips button")', 6000)
  sessionFlow.newTopic = await evaluate(`({ messages:document.querySelectorAll('.message-row').length, welcome:Boolean(document.querySelector('.welcome')), newTopicPending:Object.keys(localStorage).some((key)=>key.startsWith('ai_chat_new_topic:')) })`)
  await captureTo('07-new-topic-empty.png', OUT_SESSION)
  await send('Page.reload', { ignoreCache: true })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(900)
  await clickSelector('.ai-chat-root .floating-btn')
  await sleep(800)
  sessionFlow.newTopicAfterRefresh = await evaluate(`({ messages:document.querySelectorAll('.message-row').length, welcome:Boolean(document.querySelector('.welcome')) })`)

  // 游客：仅依赖 localStorage 恢复并支持连续引用跳转
  await evaluate(`localStorage.removeItem('token'); localStorage.removeItem('userInfo'); localStorage.removeItem('ai_chat_guest_state'); true`)
  await goto('/', 900)
  await clickSelector('.ai-chat-root .floating-btn')
  await clickSelector('.quick-chips button')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 45000)
  await clickSelector('.message-row.assistant .citation-card', 0)
  await waitFor('location.pathname.startsWith("/news/")', 8000)
  const guestFirst = await evaluate('location.pathname')
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 8000)
  await send('Page.reload', { ignoreCache: true })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(900)
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 2', 8000)
  sessionFlow.guestAfterRefresh = await evaluate(`({ messages:document.querySelectorAll('.message-row').length, citations:document.querySelectorAll('.message-row.assistant .citation-card').length, guestStorage:Boolean(localStorage.getItem('ai_chat_guest_state')) })`)
  await captureTo('08-guest-refresh-restored.png', OUT_SESSION)
  await clickSelector('.message-row.assistant .citation-card', 1)
  await waitFor('location.pathname.startsWith("/news/")', 8000)
  const guestSecond = await evaluate('location.pathname')
  sessionFlow.guestCitations = { first: guestFirst, second: guestSecond, different: guestFirst !== guestSecond }

  // 默认定位、回顶避让、输入框对齐、恢复默认与窗口缩放
  await goto('/')
  await loginAs('admin')
  await evaluate(`localStorage.removeItem('ai_chat_button_position'); localStorage.removeItem('ai_chat_panel_position'); true`)
  await goto('/', 900)
  const defaultButton = await evaluate(`(() => { const r=document.querySelector('.floating-btn').getBoundingClientRect(); return { rightGap:innerWidth-r.right, bottomGap:innerHeight-r.bottom, left:r.left, top:r.top, width:r.width, height:r.height }; })()`)
  await evaluate('scrollTo(0, 1200); true')
  await sleep(500)
  const topButtonSpacing = await evaluate(`(() => { const ai=document.querySelector('.floating-btn').getBoundingClientRect(); const top=document.querySelector('.back-to-top')?.getBoundingClientRect(); return top ? { aiRight:ai.right, backLeft:top.left, gap:top.left-ai.right, overlap:!(ai.right<=top.left||top.right<=ai.left||ai.bottom<=top.top||top.bottom<=ai.top) } : null; })()`)
  await captureTo('09-default-position.png', OUT_SESSION)
  await evaluate('scrollTo(0, 0); true')
  await clickSelector('.ai-chat-root .floating-btn')
  await waitFor('document.querySelector(".input-shell textarea")', 6000)
  const inputLayout = await evaluate(`(() => { const input=document.querySelector('.input-shell textarea').getBoundingClientRect(); const send=document.querySelector('.send-btn').getBoundingClientRect(); const shell=document.querySelector('.input-shell').getBoundingClientRect(); const style=getComputedStyle(document.querySelector('.input-shell textarea')); return { inputHeight:input.height, sendHeight:send.height, inputCenter:input.top+input.height/2, sendCenter:send.top+send.height/2, shellCenter:shell.top+shell.height/2, paddingTop:style.paddingTop, paddingBottom:style.paddingBottom, lineHeight:style.lineHeight }; })()`)
  await captureTo('10-input-alignment.png', OUT_SESSION)
  const floatPoint = await evaluate(`(() => { const r=document.querySelector('.floating-btn').getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()`)
  await dragMouse(floatPoint.x, floatPoint.y, floatPoint.x - 240, floatPoint.y - 180)
  await clickSelector('.head-actions button[title="恢复按钮默认位置"]')
  await sleep(500)
  const restoredOpen = await evaluate(`(() => { const r=document.querySelector('.floating-btn').getBoundingClientRect(); return { rightGap:innerWidth-r.right, bottomGap:innerHeight-r.bottom }; })()`)
  await send('Emulation.setDeviceMetricsOverride', { width: 900, height: 640, deviceScaleFactor: 1, mobile: false })
  await sleep(500)
  const resized = await evaluate(`(() => { const btn=document.querySelector('.floating-btn').getBoundingClientRect(); const panel=document.querySelector('.ai-panel').getBoundingClientRect(); const inside=(r)=>r.left>=0&&r.top>=0&&r.right<=innerWidth+1&&r.bottom<=innerHeight+1; return { viewport:{w:innerWidth,h:innerHeight}, button:{left:btn.left,right:btn.right,top:btn.top,bottom:btn.bottom}, panel:{left:panel.left,right:panel.right,top:panel.top,bottom:panel.bottom}, buttonInside:inside(btn), panelInside:inside(panel) }; })()`)
  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })
  await sleep(300)
  sessionFlow.layout = { defaultButton, topButtonSpacing, inputLayout, restoredOpen, resized }

  report.sessionFlow = sessionFlow
  report.errors = errors
  report.requests = requests
  report.apiResponses = apiResponses
  await fs.writeFile(path.join(OUT, 'ai-repro-report.json'), JSON.stringify(report, null, 2))
  await fs.writeFile(path.join(OUT_DOCS, 'verification.json'), JSON.stringify({
    rootCause: 'Vue scoped CSS compiled :global(body.ai-chat-open) .back-to-top into body.ai-chat-open, hiding the whole body when AI chat opened.',
    fix: 'Moved body.ai-chat-open .back-to-top into an unscoped style block so only the back-to-top button is hidden.',
    localStorageCases: report.cases.map((item) => ({ test: item.test, bodyOpacity: item.after.body.opacity, panelVisible: Boolean(item.after.panel) && item.after.panel.opacity === '1', errors: errors.length })),
    roles: report.roles.map((item) => ({ role: item.role, answer: item.answer, bodyOpacity: item.panelReopened.bodyOpacity, dragMoved: item.dragMoved, dragInViewport: item.dragInViewport, positionPersisted: item.positionPersisted, errors: item.errors, failedRequests: item.failedRequests, apiResponses: item.apiResponses, siteSmoke: item.siteSmoke })),
    sessionFlow: report.sessionFlow,
    errors,
    requests,
    apiResponses,
  }, null, 2))
  console.log(JSON.stringify({ cases: report.cases.map((item) => ({ test: item.test, after: item.after })), errors, requests }, null, 2))
} finally {
  try { ws.close() } catch {}
  chrome.kill()
}
