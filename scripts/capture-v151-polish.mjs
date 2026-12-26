import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9349
const ROOT = process.cwd()
const OUT = path.join(ROOT, 'docs', 'screenshots', 'v151-polish')
const PROFILE = path.join(ROOT, 'tmp', 'chrome-v151-polish')
await fs.mkdir(OUT, { recursive: true })
await fs.rm(PROFILE, { recursive: true, force: true })
await fs.mkdir(PROFILE, { recursive: true })

const chrome = spawn(CHROME, [
  '--headless=new', '--remote-debugging-port=' + PORT, '--user-data-dir=' + PROFILE, '--disable-gpu',
  '--hide-scrollbars', '--no-first-run', '--no-default-browser-check', '--window-size=1440,1000', 'about:blank',
], { stdio: 'ignore' })
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function targets() {
  for (let i = 0; i < 80; i++) {
    try { const res = await fetch('http://127.0.0.1:' + PORT + '/json/list'); if (res.ok) return res.json() } catch {}
    await sleep(180)
  }
  throw new Error('Chrome DevTools 未就绪')
}
const list = await targets()
const page = list.find((item) => item.type === 'page') || list[0]
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((resolve, reject) => { ws.addEventListener('open', resolve, { once: true }); ws.addEventListener('error', reject, { once: true }) })
let seq = 0
const pending = new Map()
ws.addEventListener('message', (event) => {
  const message = JSON.parse(event.data)
  if (!message.id) return
  const item = pending.get(message.id)
  if (!item) return
  pending.delete(message.id)
  message.error ? item.reject(new Error(message.error.message)) : item.resolve(message.result)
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
async function viewport(width, height) { await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: width <= 640 }) }
async function goto(url, wait = 850) {
  await send('Page.navigate', { url: BASE + url })
  for (let i = 0; i < 120; i++) { try { if (await evaluate('document.readyState') === 'complete') break } catch {} await sleep(100) }
  await sleep(wait)
}
async function waitFor(expression, timeout = 15000, label = expression) {
  const start = Date.now()
  while (Date.now() - start < timeout) {
    try { if (await evaluate('Boolean(' + expression + ')')) return true } catch {}
    await sleep(150)
  }
  throw new Error('等待超时：' + label)
}
async function screenshot(name) {
  const shot = await send('Page.captureScreenshot', { format: 'png', fromSurface: true })
  await fs.writeFile(path.join(OUT, name), Buffer.from(shot.data, 'base64'))
  console.log('saved ' + name)
}
async function clickText(selector, text, index = 0) {
  const ok = await evaluate('(() => { const list = Array.from(document.querySelectorAll(' + JSON.stringify(selector) + ')); const visible = list.filter((el) => el.offsetParent !== null || el.getClientRects().length); const matched = visible.filter((el) => (el.textContent || "").replace(/\\s+/g, " ").includes(' + JSON.stringify(text) + ')); const el = matched[' + index + ']; if (!el) return false; el.click(); return true; })()')
  if (!ok) throw new Error('未找到可点击元素：' + selector + ' / ' + text)
}
async function setInput(placeholderPart, value) {
  const ok = await evaluate('(() => { const el = Array.from(document.querySelectorAll("input,textarea")).find((node) => (node.placeholder || "").includes(' + JSON.stringify(placeholderPart) + ')); if (!el) return false; const proto = el.tagName === "TEXTAREA" ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype; const setter = Object.getOwnPropertyDescriptor(proto, "value").set; setter.call(el, ' + JSON.stringify(value) + '); el.dispatchEvent(new Event("input", { bubbles: true })); el.dispatchEvent(new Event("change", { bubbles: true })); return true; })()')
  if (!ok) throw new Error('未找到输入框：' + placeholderPart)
}
async function visibleDialog() {
  return evaluate('(() => { const d = Array.from(document.querySelectorAll(".el-dialog")).filter((el) => el.getClientRects().length).pop(); return d ? d.innerText : ""; })()')
}
async function closeVisibleDialog() {
  await evaluate('(() => { const dialogs = Array.from(document.querySelectorAll(".el-dialog")).filter((el) => el.getClientRects().length); const dialog = dialogs[dialogs.length - 1]; const btn = dialog?.querySelector(".el-dialog__headerbtn"); if (btn) btn.click(); return Boolean(btn); })()')
  await sleep(350)
}
async function confirmMessageBox() {
  await waitFor('document.querySelector(".el-message-box")', 6000, '确认弹框')
  const ok = await evaluate('(() => { const box = document.querySelector(".el-message-box"); const btn = box.querySelector(".el-message-box__btns .el-button--primary") || Array.from(box.querySelectorAll(".el-message-box__btns button")).pop(); if (!btn) return false; btn.click(); return true; })()')
  if (!ok) throw new Error('确认弹框按钮未找到')
  await sleep(600)
}
async function mouseClick(x, y) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 })
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', buttons: 0, clickCount: 1 })
  await sleep(220)
}
async function clickSelector(selector, index = 0) {
  const point = await evaluate('(() => { const el = Array.from(document.querySelectorAll(' + JSON.stringify(selector) + ')).filter((node) => node.getClientRects().length)[' + index + ']; if (!el) return null; const r = el.getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2 }; })()')
  if (!point) throw new Error('未找到鼠标点击元素：' + selector)
  await mouseClick(point.x, point.y)
}
async function dragMouse(x1, y1, x2, y2) {
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1 })
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', buttons: 1, clickCount: 1 })
  for (let i = 1; i <= 16; i++) {
    const x = x1 + (x2 - x1) * i / 16
    const y = y1 + (y2 - y1) * i / 16
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y, button: 'left', buttons: 1 })
    await sleep(18)
  }
  await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', buttons: 0, clickCount: 1 })
  await sleep(350)
}
async function loginAs(username, password = '123456') {
  const res = await fetch(BASE + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }) })
  if (!res.ok) throw new Error('登录失败：' + username)
  const data = (await res.json()).result
  const info = { id: data.id, username: data.username, realName: data.realName, roleCode: data.roleCode }
  await evaluate('localStorage.setItem("token", ' + JSON.stringify(data.token) + '); localStorage.setItem("userInfo", ' + JSON.stringify(JSON.stringify(info)) + '); true')
  return { token: data.token, info }
}
async function clearLogin() { await evaluate('localStorage.removeItem("token"); localStorage.removeItem("userInfo"); true') }

const checks = {}
try {
  await send('Page.enable'); await send('Runtime.enable')
  await viewport(1440, 720)
  await goto('/')

  // 问题 1：个人中心和后台列表标题统一样式
  await loginAs('editor')
  await goto('/profile?section=works&workTab=rejected', 1000)
  await waitFor('document.querySelector(".work-title-link")', 15000, '我的稿件标题')
  checks.versionLabels = await evaluate('({ footer:document.querySelector(".footer-bottom span:last-child")?.textContent.trim() || "", profile:[...document.querySelectorAll(".el-tag")].map((item)=>item.textContent.trim()).find((text)=>text.startsWith("v1.")) || "" })')
  checks.titleStyle = await evaluate('(() => { const link=document.querySelector(".work-title-link"); const td=link.closest("td"); const a=getComputedStyle(link), b=getComputedStyle(td); return { color:a.color, tdColor:b.color, weight:a.fontWeight, tdWeight:b.fontWeight, backgroundSize:a.backgroundSize, text:link.textContent.trim() }; })()')
  const titlePoint = await evaluate('(() => { const r=document.querySelector(".work-title-link").getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()')
  await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: titlePoint.x, y: titlePoint.y })
  await sleep(250)
  checks.titleStyle.hover = await evaluate('(() => { const s=getComputedStyle(document.querySelector(".work-title-link")); return { color:s.color, backgroundSize:s.backgroundSize }; })()')
  await screenshot('profile-work-title-hover.png')

  await goto('/admin/news', 900)
  await waitFor('document.querySelector(".news-title-link")', 12000, '新闻管理标题')
  checks.adminNewsTitleStyle = await evaluate('(() => { const link=document.querySelector(".news-title-link"); const td=link.closest("td"); const a=getComputedStyle(link), b=getComputedStyle(td); return { color:a.color, tdColor:b.color, weight:a.fontWeight, tdWeight:b.fontWeight, backgroundSize:a.backgroundSize }; })()')

  // 问题 2：滚动到评论区后从固定顶栏右侧返回运营管理
  await loginAs('admin')
  await goto('/admin/operations', 1000)
  await clickText('.el-radio-button', '已通过')
  await waitFor('document.querySelectorAll(".ops-news-link").length > 0', 12000, '已通过评论')
  await evaluate('window.scrollTo(0, 240); true')
  await sleep(250)
  checks.sourceBefore = await evaluate('({ scrollY: Math.round(scrollY), active: document.querySelector(".el-tabs__item.is-active")?.textContent.trim(), status: document.querySelector(".el-radio-button.is-active")?.textContent.trim() })')
  await evaluate('document.querySelector(".ops-news-link").click(); true')
  await waitFor('location.pathname.startsWith("/news/") && document.querySelector(".article-card")', 15000, '评论所属新闻')
  await evaluate('window.scrollTo(0, document.documentElement.scrollHeight); true')
  await sleep(500)
  checks.stickyBack = await evaluate('(() => { const top=document.querySelector(".top-bar").getBoundingClientRect(); const btn=document.querySelector(".page-back-button").getBoundingClientRect(); const topBtn=document.querySelector(".page-back-button"); const inTopRight=btn.left > innerWidth*0.65 && btn.top >= top.top && btn.bottom <= top.bottom; return { scrollY:Math.round(scrollY), top:Math.round(top.top), button:{left:Math.round(btn.left),top:Math.round(btn.top),bottom:Math.round(btn.bottom),text:topBtn.textContent.trim()}, visible:Boolean(topBtn.getClientRects().length), inTopRight }; })()')
  await screenshot('news-bottom-sticky-back.png')
  await evaluate('document.querySelector(".page-back-button").click(); true')
  await waitFor('location.pathname === "/admin/operations" && document.querySelectorAll(".ops-news-link").length > 0', 15000, '返回运营管理')
  await sleep(750)
  checks.sourceAfter = await evaluate('({ path:location.pathname+location.search, scrollY:Math.round(scrollY), active:document.querySelector(".el-tabs__item.is-active")?.textContent.trim(), status:document.querySelector(".el-radio-button.is-active")?.textContent.trim() })')
  await screenshot('operations-return-restored.png')

  // 问题 3：长页面右下角回顶，与 AI 按钮上下排列
  await goto('/news/82', 900)
  await waitFor('document.querySelector(".article-card")', 12000, '新闻详情')
  checks.backTopBefore = await evaluate('Boolean(document.querySelector(".back-to-top"))')
  await evaluate('window.scrollTo(0, document.documentElement.scrollHeight); true')
  await sleep(500)
  checks.backTop = await evaluate('(() => { const top=document.querySelector(".back-to-top")?.getBoundingClientRect(); const ai=document.querySelector(".floating-btn")?.getBoundingClientRect(); const overlap=top&&ai ? !(top.right<ai.left||top.left>ai.right||top.bottom<ai.top||top.top>ai.bottom) : null; return { scrollY:Math.round(scrollY), topButton:top&&{left:Math.round(top.left),top:Math.round(top.top),bottom:Math.round(top.bottom)}, aiButton:ai&&{left:Math.round(ai.left),top:Math.round(ai.top),bottom:Math.round(ai.bottom)}, overlap, title:document.querySelector(".back-to-top")?.title }; })()')
  await screenshot('news-detail-bottom-backtop.png')
  await evaluate('document.querySelector(".back-to-top").click(); true')
  await sleep(1300)
  checks.backTopAfter = await evaluate('({ scrollY:Math.round(scrollY), hidden:!document.querySelector(".back-to-top") })')
  await screenshot('news-detail-backtop-finished.png')

  // 问题 4：研判工作台高度关注事件和图表明细
  await loginAs('analyst')
  await goto('/admin/analytics', 1200)
  await waitFor('document.querySelectorAll(".high-focus-item").length > 0', 15000, '高度关注事件')
  checks.analyticsBefore = await evaluate('({ cards:document.querySelectorAll(".high-focus-item").length, chartButtons:document.querySelectorAll(".chart-card-head button").length })')
  await screenshot('analytics-high-focus.png')
  await evaluate('document.querySelector(".high-focus-item").click(); true')
  await waitFor('location.pathname.startsWith("/events/") && document.querySelector(".background-text p") && document.querySelector(".event-news-card")', 15000, '研判事件详情')
  checks.eventFromAnalytics = await evaluate('({ path:location.pathname, title:document.querySelector(".hero-content h1")?.textContent, background:document.querySelectorAll(".background-text p").length, news:document.querySelectorAll(".event-news-card").length, backText:document.querySelector(".page-back-button")?.textContent.trim(), backInTop:Boolean(document.querySelector(".top-bar .page-back-button")) })')
  await screenshot('analytics-event-detail.png')
  await evaluate('document.querySelector(".page-back-button").click(); true')
  await waitFor('location.pathname === "/admin/analytics" && document.querySelectorAll(".high-focus-item").length > 0', 15000, '返回研判工作台')
  await evaluate('document.querySelector(".chart-card-head button").click(); true')
  await waitFor('document.querySelector(".chart-detail-box")', 8000, '图表明细')
  await sleep(450)
  checks.chartDetail = await visibleDialog()
  await screenshot('analytics-chart-detail.png')
  await closeVisibleDialog()
  await evaluate('window.scrollTo(0, 520); true')
  await sleep(350)
  checks.adminBackTop = await evaluate('(() => { const b=document.querySelector(".back-to-top"); if(!b) return null; const r=b.getBoundingClientRect(); return { text:b.title, right:Math.round(r.right), bottom:Math.round(r.bottom), fixed:getComputedStyle(b).position }; })()')
  await screenshot('admin-analytics-backtop.png')

  // 全站 245 个最终图片引用全部通过浏览器解码为 1280x720
  const auditCsv = await fs.readFile(path.join(ROOT, 'docs', 'v1.5.2全量图片核对清单.csv'), 'utf8')
  const names = [...new Set([...auditCsv.matchAll(/(?:news|event|banner)-\d+\.webp/g)].map((match) => match[0]))]
  checks.newImageSizes = await evaluate('(async () => { const names=' + JSON.stringify(names) + '; const results=await Promise.all(names.map((name)=>new Promise((resolve)=>{const img=new Image();img.onload=()=>resolve({name,width:img.naturalWidth,height:img.naturalHeight,ok:img.naturalWidth===1280&&img.naturalHeight===720});img.onerror=()=>resolve({name,width:0,height:0,ok:false});img.src="/images/demo/"+name;}))); return {total:results.length,bad:results.filter((x)=>!x.ok)}; })()')

  await fs.writeFile(path.join(OUT, 'verification.json'), JSON.stringify(checks, null, 2), 'utf8')
  console.log('VERIFICATION_JSON ' + path.join(OUT, 'verification.json'))
} finally {
  try { ws.close() } catch {}
  chrome.kill()
}
