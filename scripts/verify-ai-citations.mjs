import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const ROOT = process.cwd()
const BASE = process.env.AI_BASE || 'http://localhost:18080'
const OUT = path.resolve(ROOT, process.env.AI_OUT || 'docs/screenshots/ai-citations-fix')
const CHROME = process.env.CHROME_PATH || 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = Number(process.env.CDP_PORT || 9360)
const PROFILE = path.join(ROOT, 'tmp', `chrome-ai-citations-${PORT}`)
const QUESTION = process.env.AI_QUESTION || '湿地保护有哪些新报道？'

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
  if (response.exceptionDetails) {
    throw new Error(response.exceptionDetails.exception?.description || response.exceptionDetails.text || '页面脚本错误')
  }
  return response.result?.value
}

async function waitFor(expression, timeout = 15000) {
  const started = Date.now()
  let lastError = null
  while (Date.now() - started < timeout) {
    try {
      if (await evaluate(`Boolean(${expression})`)) return true
    } catch (error) {
      lastError = error
    }
    await sleep(120)
  }
  if (lastError) throw lastError
  throw new Error(`等待超时：${expression}`)
}

async function goto(url, delay = 900) {
  await send('Page.navigate', { url: BASE + url })
  await waitFor('document.readyState === "complete"', 15000)
  await sleep(delay)
}

async function capture(name) {
  const shot = await send('Page.captureScreenshot', { format: 'png', fromSurface: true })
  await fs.writeFile(path.join(OUT, name), Buffer.from(shot.data, 'base64'))
}

async function mouseClick(x, y) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 })
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', buttons: 0, clickCount: 1 })
}

async function clickElement(selector, index = 0, allowClip = false) {
  const point = await evaluate(`(() => {
    const elements=[...document.querySelectorAll(${JSON.stringify(selector)})].filter((node)=>node.getClientRects().length)
    const el=elements[${index}]
    if(!el) return null
    const r=el.getBoundingClientRect()
    const inside=r.left>=0&&r.top>=0&&r.right<=innerWidth&&r.bottom<=innerHeight
    const center={x:r.left+r.width/2,y:r.top+r.height/2}
    const clipped={x:Math.min(innerWidth-2,Math.max(2,center.x)),y:Math.min(innerHeight-2,Math.max(2,center.y))}
    return { ...center, rect:{left:r.left,top:r.top,right:r.right,bottom:r.bottom,width:r.width,height:r.height}, inside, clickPoint:${allowClip ? 'clipped' : 'center'} }
  })()`)
  if (!point) throw new Error(`找不到可点击元素：${selector}[${index}]`)
  const target = point.clickPoint || point
  await mouseClick(target.x, target.y)
  await sleep(500)
  return point
}

async function drag(x1, y1, x2, y2) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1 })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', buttons: 1, clickCount: 1 })
  for (let i = 1; i <= 12; i += 1) {
    await send('Input.dispatchMouseEvent', {
      type: 'mouseMoved', x: x1 + (x2 - x1) * i / 12, y: y1 + (y2 - y1) * i / 12, button: 'left', buttons: 1,
    })
    await sleep(18)
  }
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', buttons: 0, clickCount: 1 })
  await sleep(350)
}

async function loginAs(username, password = '123456') {
  const response = await fetch(`${BASE}/api/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }),
  })
  if (!response.ok) throw new Error(`登录失败：${username} (${response.status})`)
  const user = (await response.json()).result
  await evaluate(`localStorage.setItem('token', ${JSON.stringify(user.token)}); localStorage.setItem('userInfo', ${JSON.stringify(JSON.stringify({ id: user.id, username: user.username, realName: user.realName, roleCode: user.roleCode }))}); true`)
  return user
}

async function layout() {
  return evaluate(`(() => {
    const rect=(el)=>{ if(!el) return null; const r=el.getBoundingClientRect(); const style=getComputedStyle(el); return { left:r.left, top:r.top, right:r.right, bottom:r.bottom, width:r.width, height:r.height, opacity:style.opacity, visibility:style.visibility, pointerEvents:style.pointerEvents, display:style.display } }
    const root=document.querySelector('.ai-chat-root')
    const button=document.querySelector('.floating-btn')
    const panel=document.querySelector('.ai-panel')
    const back=document.querySelector('.back-to-top')
    return {
      path:location.pathname,
      viewport:{ width:innerWidth, height:innerHeight },
      rootStyle:{ left:root?.style.left || '', top:root?.style.top || '' },
      root:rect(root),
      button:rect(button),
      panel:rect(panel),
      back:rect(back),
      scrollY:window.scrollY,
    }
  })()`)
}

function insideViewport(rect, viewport) {
  return Boolean(rect) && rect.left >= -0.5 && rect.top >= -0.5 && rect.right <= viewport.width + 0.5 && rect.bottom <= viewport.height + 0.5
}

function rectsOverlap(a, b) {
  return Boolean(a && b) && !(a.right <= b.left || b.right <= a.left || a.bottom <= b.top || b.bottom <= a.top)
}

function sameRect(a, b) {
  return Boolean(a && b)
    && Math.abs(a.left - b.left) <= 0.5
    && Math.abs(a.top - b.top) <= 0.5
    && Math.abs(a.width - b.width) <= 0.5
    && Math.abs(a.height - b.height) <= 0.5
}

const report = {
  base: BASE,
  question: QUESTION,
  startedAt: new Date().toISOString(),
  citations: [],
  defaultPosition: null,
  boundaryChecks: null,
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
  await loginAs('admin')
  await evaluate(`(() => {
    Object.keys(localStorage).filter((key)=>key.startsWith('ai_chat_active_session:')||key.startsWith('ai_chat_new_topic:')).forEach((key)=>localStorage.removeItem(key))
    localStorage.removeItem('ai_chat_button_position')
    localStorage.removeItem('ai_chat_panel_position')
    localStorage.removeItem('ai_chat_guest_state')
    return true
  })()`)
  await goto('/', 1100)
  await waitFor('document.querySelector(".floating-btn")', 12000)

  const initialLayout = await layout()
  const initialRoot = initialLayout.root
  await clickElement('.floating-btn')
  await waitFor('document.querySelector(".ai-panel") && document.querySelector(".new-topic-btn")', 8000)
  await clickElement('.new-topic-btn')
  await waitFor('document.querySelector(".quick-chips") && document.querySelectorAll(".message-row").length === 0', 6000)
  await evaluate(`(() => {
    const el=document.querySelector('.input-shell textarea')
    const setter=Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set
    setter.call(el, ${JSON.stringify(QUESTION)})
    el.dispatchEvent(new Event('input',{bubbles:true}))
    return true
  })()`)
  await clickElement('.send-btn')
  await waitFor('document.querySelectorAll(".message-row.assistant .citation-card").length >= 5 && !document.querySelector(".typing-cursor")', 60000)

  const conversation = await evaluate(`(() => ({
    question:document.querySelector('.message-row.user .message-text')?.innerText.trim() || '',
    answer:document.querySelector('.message-row.assistant .message-text')?.innerText.trim() || '',
    citations:[...document.querySelectorAll('.message-row.assistant .citation-card')].map((card)=>({
      title:card.querySelector('strong')?.innerText.trim() || '',
      meta:card.querySelector('small')?.innerText.trim() || '',
    })),
  }))()`)
  report.conversation = conversation
  await capture('01-question-with-citations.png')

  let previousPath = await evaluate('location.pathname')
  let initialPanel = null
  for (let i = 0; i < 5; i += 1) {
    const openedForThisCitation = i > 0
    if (openedForThisCitation) {
      await clickElement('.floating-btn', 0, true)
      await waitFor('document.querySelector(".ai-panel") && document.querySelectorAll(".message-row.assistant .citation-card").length >= 5', 12000)
    }

    const sessionState = await evaluate(`(() => ({
      question:document.querySelector('.message-row.user .message-text')?.innerText.trim() || '',
      answer:document.querySelector('.message-row.assistant .message-text')?.innerText.trim() || '',
      citations:document.querySelectorAll('.message-row.assistant .citation-card').length,
      questionCount:document.querySelectorAll('.message-row.user').length,
      assistantCount:document.querySelectorAll('.message-row.assistant').length,
    }))()`)
    const beforeClick = await layout()
    if (!initialPanel) initialPanel = beforeClick.panel
    const panelStable = sameRect(beforeClick.panel, initialPanel)
    const expectedTitle = conversation.citations[i]?.title || ''
    const clickTarget = await clickElement('.message-row.assistant .citation-card', i, true)

    let pathChanged = true
    try {
      await waitFor(`location.pathname.startsWith('/news/') && location.pathname !== ${JSON.stringify(previousPath)}`, 8000)
    } catch {
      pathChanged = false
    }
    await sleep(900)

    const pageState = await evaluate(`(() => ({
      path:location.pathname,
      heading:document.querySelector('.article-head h1')?.innerText.trim() || '',
      loading:Boolean(document.querySelector('.detail-page .el-loading-mask')),
      bodyOpacity:getComputedStyle(document.body).opacity,
    }))()`)
    const afterJump = await layout()
    const currentPath = pageState.path
    const titleMatches = expectedTitle ? pageState.heading === expectedTitle : false
    const rootStable = Math.abs(afterJump.root.left - initialRoot.left) <= 0.5 && Math.abs(afterJump.root.top - initialRoot.top) <= 0.5
    const buttonAtSameTopLeft = Math.abs(afterJump.button.left - beforeClick.button.left) <= 0.5 && Math.abs(afterJump.button.top - beforeClick.button.top) <= 0.5
    const buttonFullyVisible = insideViewport(afterJump.button, afterJump.viewport)
    const sessionRestored = sessionState.question === conversation.question
      && sessionState.answer === conversation.answer
      && sessionState.citations === 5
      && sessionState.questionCount === 1
      && sessionState.assistantCount === 1

    report.citations.push({
      index: i + 1,
      expectedTitle,
      clickInsideViewport: clickTarget.inside,
      beforeClick,
      pathBefore: previousPath,
      pathAfter: currentPath,
      pathChanged,
      heading: pageState.heading,
      titleMatches,
      sessionState,
      sessionRestored,
      afterJump,
      rootStable,
      buttonAtSameTopLeft,
      panelStable,
      buttonFullyVisible,
    })
    await capture(`0${i + 2}-citation-${i + 1}-news.png`)
    previousPath = currentPath
  }

  await clickElement('.floating-btn', 0, true)
  await waitFor('document.querySelector(".ai-panel") && document.querySelectorAll(".message-row.assistant .citation-card").length >= 5', 12000)
  report.sessionAfterFive = await evaluate(`(() => ({
    path:location.pathname,
    question:document.querySelector('.message-row.user .message-text')?.innerText.trim() || '',
    answer:document.querySelector('.message-row.assistant .message-text')?.innerText.trim() || '',
    citations:document.querySelectorAll('.message-row.assistant .citation-card').length,
  }))()`)
  await capture('07-session-restored-after-five.png')

  await evaluate('scrollTo(0, Math.max(600, document.documentElement.scrollHeight - innerHeight)); true')
  await sleep(500)
  await clickElement('.head-actions button[title="恢复按钮默认位置"]')
  await sleep(500)
  const defaultLayout = await layout()
  const hit = await evaluate(`(() => {
    const point=(selector)=>{ const el=document.querySelector(selector); if(!el) return null; const r=el.getBoundingClientRect(); const target=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2); return { tag:target?.tagName||'', className:target?.className||'', isTarget:Boolean(target?.closest?.(selector)) } }
    const back=document.querySelector('.back-to-top')
    const button=document.querySelector('.floating-btn')
    return { ai:hit('.floating-btn'), back:hit('.back-to-top'), hasBack:Boolean(back), hasButton:Boolean(button) }
    function hit(selector){ return point(selector) }
  })()`)
  const aiVisible = insideViewport(defaultLayout.button, defaultLayout.viewport)
    && defaultLayout.button.opacity !== '0' && defaultLayout.button.visibility !== 'hidden' && defaultLayout.button.pointerEvents !== 'none'
  const backVisible = insideViewport(defaultLayout.back, defaultLayout.viewport)
    && defaultLayout.back?.opacity !== '0' && defaultLayout.back?.visibility !== 'hidden' && defaultLayout.back?.pointerEvents !== 'none'
  report.defaultPosition = {
    layout: defaultLayout,
    aiVisible,
    backVisible,
    overlap: rectsOverlap(defaultLayout.button, defaultLayout.back),
    aiUpperLeftOfBack: Boolean(defaultLayout.back) && defaultLayout.button.right < defaultLayout.back.left && defaultLayout.button.bottom < defaultLayout.back.top,
    horizontalGap: defaultLayout.back ? defaultLayout.back.left - defaultLayout.button.right : null,
    verticalGap: defaultLayout.back ? defaultLayout.back.top - defaultLayout.button.bottom : null,
    hit,
  }
  await capture('08-default-position-both-buttons.png')

  await clickElement('.floating-btn', 0, true)
  await waitFor('!document.querySelector(".ai-panel")', 6000)
  const defaultClosed = await layout()
  const hitClosed = await evaluate(`(() => {
    const hit=(selector)=>{ const el=document.querySelector(selector); if(!el) return null; const r=el.getBoundingClientRect(); const target=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2); return { tag:target?.tagName||'', isTarget:Boolean(target?.closest?.(selector)) } }
    return { ai:hit('.floating-btn'), back:hit('.back-to-top') }
  })()`)
  report.defaultPosition.closed = {
    layout: defaultClosed,
    aiVisible: insideViewport(defaultClosed.button, defaultClosed.viewport)
      && defaultClosed.button.opacity !== '0' && defaultClosed.button.visibility !== 'hidden' && defaultClosed.button.pointerEvents !== 'none',
    backVisible: insideViewport(defaultClosed.back, defaultClosed.viewport)
      && defaultClosed.back?.opacity !== '0' && defaultClosed.back?.visibility !== 'hidden' && defaultClosed.back?.pointerEvents !== 'none',
    overlap: rectsOverlap(defaultClosed.button, defaultClosed.back),
    aiUpperLeftOfBack: Boolean(defaultClosed.back) && defaultClosed.button.right < defaultClosed.back.left && defaultClosed.button.bottom < defaultClosed.back.top,
    horizontalGap: defaultClosed.back ? defaultClosed.back.left - defaultClosed.button.right : null,
    verticalGap: defaultClosed.back ? defaultClosed.back.top - defaultClosed.button.bottom : null,
    hit: hitClosed,
  }
  await capture('09-default-position-closed.png')

  if (hitClosed.back?.isTarget) {
    await clickElement('.back-to-top')
    await sleep(900)
    report.defaultPosition.closed.backClickScrolledTop = (await evaluate('window.scrollY')) <= 2
  }

  // 将按钮拖出屏幕，确认打开、关闭、再次打开都仍完整位于视口内。
  await evaluate('scrollTo(0, 600); true')
  await sleep(300)
  await clickElement('.floating-btn', 0, true)
  await waitFor('document.querySelector(".ai-panel")', 6000)
  const dragStart = await layout()
  await drag(
    dragStart.button.left + dragStart.button.width / 2,
    dragStart.button.top + dragStart.button.height / 2,
    2200,
    1400,
  )
  const draggedOpen = await layout()
  await clickElement('.floating-btn', 0, true)
  await waitFor('!document.querySelector(".ai-panel")', 5000)
  const draggedClosed = await layout()
  await clickElement('.floating-btn', 0, true)
  await waitFor('document.querySelector(".ai-panel")', 5000)
  const draggedReopened = await layout()
  report.boundaryChecks = {
    draggedOpen,
    draggedClosed,
    draggedReopened,
    openInside: insideViewport(draggedOpen.button, draggedOpen.viewport),
    closedInside: insideViewport(draggedClosed.button, draggedClosed.viewport),
    reopenedInside: insideViewport(draggedReopened.button, draggedReopened.viewport),
  }

  await send('Emulation.setDeviceMetricsOverride', { width: 900, height: 640, deviceScaleFactor: 1, mobile: false })
  await sleep(500)
  const resized = await layout()
  report.boundaryChecks.resize = {
    layout: resized,
    buttonInside: insideViewport(resized.button, resized.viewport),
    panelInside: insideViewport(resized.panel, resized.viewport),
  }

  await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false })
  await sleep(450)
  const resizeRestored = await layout()
  report.boundaryChecks.resizeRestored = {
    layout: resizeRestored,
    preferredPositionUnaffected: Math.abs(resizeRestored.root.left - draggedOpen.root.left) <= 0.5
      && Math.abs(resizeRestored.root.top - draggedOpen.root.top) <= 0.5,
  }

  await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: false })
  await sleep(500)
  const mobileOpen = await layout()
  await clickElement('.head-actions button[title="恢复按钮默认位置"]')
  await sleep(350)
  await clickElement('.floating-btn')
  await waitFor('!document.querySelector(".ai-panel")', 6000)
  const mobileClosed = await layout()
  const mobileHit = await evaluate(`(() => {
    const hit=(selector)=>{ const el=document.querySelector(selector); if(!el) return null; const r=el.getBoundingClientRect(); const target=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2); return { tag:target?.tagName||'', isTarget:Boolean(target?.closest?.(selector)) } }
    return { ai:hit('.floating-btn'), back:hit('.back-to-top') }
  })()`)
  report.boundaryChecks.mobile = {
    open: mobileOpen,
    closed: mobileClosed,
    openButtonInside: insideViewport(mobileOpen.button, mobileOpen.viewport),
    openPanelInside: insideViewport(mobileOpen.panel, mobileOpen.viewport),
    closedButtonInside: insideViewport(mobileClosed.button, mobileClosed.viewport),
    closedBackInside: insideViewport(mobileClosed.back, mobileClosed.viewport),
    overlap: rectsOverlap(mobileClosed.button, mobileClosed.back),
    hit: mobileHit,
  }
  await capture('10-mobile-default-closed.png')
} catch (error) {
  report.fatalError = error.stack || String(error)
  await capture('failure-state.png').catch(() => {})
} finally {
  report.finishedAt = new Date().toISOString()
  const checks = {
    fiveCitations: report.citations.length === 5
      && report.citations.every((item) => item.pathChanged && item.titleMatches && item.clickInsideViewport),
    sessionsPreserved: report.citations.length === 5 && report.citations.every((item) => item.sessionRestored),
    buttonStable: report.citations.length === 5
      && report.citations.every((item) => item.rootStable && item.buttonAtSameTopLeft && item.panelStable),
    buttonInsideViewport: report.citations.length === 5 && report.citations.every((item) => item.buttonFullyVisible),
    defaultButtonsSeparate: Boolean(report.defaultPosition)
      && report.defaultPosition.aiVisible
      && report.defaultPosition.backVisible
      && !report.defaultPosition.overlap
      && report.defaultPosition.aiUpperLeftOfBack
      && report.defaultPosition.horizontalGap >= 12
      && report.defaultPosition.verticalGap >= 12
      && report.defaultPosition.hit.ai?.isTarget
      && report.defaultPosition.hit.back?.isTarget
      && report.defaultPosition.closed?.aiVisible
      && report.defaultPosition.closed?.backVisible
      && !report.defaultPosition.closed?.overlap
      && report.defaultPosition.closed?.aiUpperLeftOfBack
      && report.defaultPosition.closed?.horizontalGap >= 12
      && report.defaultPosition.closed?.verticalGap >= 12
      && report.defaultPosition.closed?.hit.ai?.isTarget
      && report.defaultPosition.closed?.hit.back?.isTarget,
    boundaryClamp: Boolean(report.boundaryChecks)
      && report.boundaryChecks.openInside
      && report.boundaryChecks.closedInside
      && report.boundaryChecks.reopenedInside
      && report.boundaryChecks.resize?.buttonInside
      && report.boundaryChecks.resize?.panelInside
      && report.boundaryChecks.resizeRestored?.preferredPositionUnaffected
      && report.boundaryChecks.mobile?.openButtonInside
      && report.boundaryChecks.mobile?.openPanelInside
      && report.boundaryChecks.mobile?.closedButtonInside
      && report.boundaryChecks.mobile?.closedBackInside
      && !report.boundaryChecks.mobile?.overlap
      && report.boundaryChecks.mobile?.hit.ai?.isTarget
      && report.boundaryChecks.mobile?.hit.back?.isTarget,
    noRuntimeErrors: runtimeErrors.length === 0,
  }
  report.checks = checks
  report.passed = Object.values(checks).every(Boolean) && !report.fatalError
  exitCode = report.passed ? 0 : 1
  await fs.writeFile(path.join(OUT, 'verification.json'), JSON.stringify(report, null, 2))
  console.log(JSON.stringify({ passed: report.passed, checks, citationSummary: report.citations.map((item) => ({
    index: item.index,
    pathChanged: item.pathChanged,
    titleMatches: item.titleMatches,
    clickInsideViewport: item.clickInsideViewport,
    rootStable: item.rootStable,
    buttonAtSameTopLeft: item.buttonAtSameTopLeft,
    panelStable: item.panelStable,
    buttonFullyVisible: item.buttonFullyVisible,
    rootLeft: item.afterJump.root?.left,
    rootTop: item.afterJump.root?.top,
    openRootLeft: item.beforeClick.root?.left,
    openRootTop: item.beforeClick.root?.top,
  })), defaultPosition: report.defaultPosition ? {
    aiVisible: report.defaultPosition.aiVisible,
    backVisible: report.defaultPosition.backVisible,
    overlap: report.defaultPosition.overlap,
    aiUpperLeftOfBack: report.defaultPosition.aiUpperLeftOfBack,
    horizontalGap: report.defaultPosition.horizontalGap,
    verticalGap: report.defaultPosition.verticalGap,
    hit: report.defaultPosition.hit,
    closed: report.defaultPosition.closed ? {
      aiVisible: report.defaultPosition.closed.aiVisible,
      backVisible: report.defaultPosition.closed.backVisible,
      overlap: report.defaultPosition.closed.overlap,
      aiUpperLeftOfBack: report.defaultPosition.closed.aiUpperLeftOfBack,
      horizontalGap: report.defaultPosition.closed.horizontalGap,
      verticalGap: report.defaultPosition.closed.verticalGap,
      hit: report.defaultPosition.closed.hit,
      backClickScrolledTop: report.defaultPosition.closed.backClickScrolledTop,
    } : null,
  } : null, boundaryChecks: report.boundaryChecks ? {
    openInside: report.boundaryChecks.openInside,
    closedInside: report.boundaryChecks.closedInside,
    reopenedInside: report.boundaryChecks.reopenedInside,
    resize: report.boundaryChecks.resize,
    resizeRestored: report.boundaryChecks.resizeRestored ? {
      preferredPositionUnaffected: report.boundaryChecks.resizeRestored.preferredPositionUnaffected,
      rootLeft: report.boundaryChecks.resizeRestored.layout.root.left,
      rootTop: report.boundaryChecks.resizeRestored.layout.root.top,
    } : null,
    mobile: report.boundaryChecks.mobile ? {
      openButtonInside: report.boundaryChecks.mobile.openButtonInside,
      openPanelInside: report.boundaryChecks.mobile.openPanelInside,
      closedButtonInside: report.boundaryChecks.mobile.closedButtonInside,
      closedBackInside: report.boundaryChecks.mobile.closedBackInside,
      overlap: report.boundaryChecks.mobile.overlap,
      hit: report.boundaryChecks.mobile.hit,
    } : null,
  } : null, fatalError: report.fatalError }, null, 2))
  try { ws.close() } catch {}
  chrome.kill()
}

process.exitCode = exitCode
