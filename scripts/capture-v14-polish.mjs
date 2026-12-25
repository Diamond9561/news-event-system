import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9345
const ROOT = process.cwd()
const OUT = path.join(ROOT, 'docs', 'screenshots', 'v14-polish')
const PROFILE = path.join(ROOT, 'tmp', 'chrome-v14-polish')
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
  await viewport(1440, 1000)
  await goto('/')

  // 问题 1：AI 面板拖动、吸附、持久化与按钮
  await loginAs('user')
  await goto('/', 1100)
  await evaluate('localStorage.removeItem("ai_chat_panel_position"); localStorage.removeItem("ai_chat_button_position"); location.reload(); true')
  await waitFor('document.querySelector(".floating-btn")', 15000, 'AI 悬浮按钮')
  await sleep(700)
  await clickSelector('.floating-btn')
  await waitFor('document.querySelector(".ai-panel")', 8000, 'AI 面板')
  const panelInfo = () => evaluate('(() => { const r = document.querySelector(".ai-panel").getBoundingClientRect(); return { left: Math.round(r.left), top: Math.round(r.top), width: Math.round(r.width), height: Math.round(r.height), saved: localStorage.getItem("ai_chat_panel_position") }; })()')
  const firstRect = await panelInfo()
  const vp = await evaluate('({ width: innerWidth, height: innerHeight })')
  const headerStart = { x: firstRect.left + 110, y: firstRect.top + 26 }
  const bottomLeftTarget = { x: headerStart.x + (10 - firstRect.left), y: headerStart.y + ((vp.height - firstRect.height - 10) - firstRect.top) }
  await dragMouse(headerStart.x, headerStart.y, bottomLeftTarget.x, bottomLeftTarget.y)
  const bottomLeft = await panelInfo()
  await screenshot('ai-panel-bottom-left.png')
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "关闭").click(); true')
  await sleep(350)
  await goto('/', 900)
  await clickSelector('.floating-btn')
  await waitFor('document.querySelector(".ai-panel")', 8000, 'AI 面板重开')
  await sleep(300)
  const bottomLeftReopen = await panelInfo()
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "历史会话")?.click(); true')
  await sleep(250)
  const historyOpen = await evaluate('Boolean(document.querySelector(".history-panel"))')
  await evaluate('document.querySelector(".new-chat-btn")?.click(); true')
  await sleep(200)
  const newChatWorks = await evaluate('Boolean(document.querySelector(".ai-panel")) && !document.querySelector(".history-panel")')
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "清空对话").click(); true')
  await sleep(250)
  const clearWorks = await evaluate('Boolean(document.querySelector(".ai-panel"))')
  const secondRect = await panelInfo()
  const headerStart2 = { x: secondRect.left + 110, y: secondRect.top + 26 }
  const topRightTarget = { x: headerStart2.x + ((vp.width - secondRect.width - 10) - secondRect.left), y: headerStart2.y + (10 - secondRect.top) }
  await dragMouse(headerStart2.x, headerStart2.y, topRightTarget.x, topRightTarget.y)
  const topRight = await panelInfo()
  await screenshot('ai-panel-top-right.png')
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "关闭").click(); true')
  await sleep(300)
  await goto('/', 800)
  await clickSelector('.floating-btn')
  await waitFor('document.querySelector(".ai-panel")', 8000, 'AI 面板二次重开')
  const topRightReopen = await panelInfo()
  checks.aiPanel = { firstRect, bottomLeft, bottomLeftReopen, topRight, topRightReopen, historyOpen, newChatWorks, clearWorks }
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "关闭").click(); true')
  await sleep(250)
  await viewport(390, 844)
  await goto('/', 700)
  await clickSelector('.floating-btn')
  await waitFor('document.querySelector(".ai-panel")', 8000, '移动端 AI 面板')
  checks.aiPanel.mobile = await panelInfo()
  await evaluate('Array.from(document.querySelectorAll(".chat-head button")).find((b) => b.title === "关闭").click(); true')
  await viewport(1440, 1000)

  // 问题 2：反馈概览、提交弹框和详情
  await loginAs('user')
  await goto('/profile', 800)
  await clickText('.profile-menu .el-menu-item', '意见反馈')
  await waitFor('document.querySelectorAll(".feedback-overview-card").length === 3 && document.querySelectorAll(".feedback-item.clickable").length > 0', 12000, '反馈概览')
  const feedbackBefore = await evaluate('({ overview: Array.from(document.querySelectorAll(".feedback-overview-card")).map((el) => el.innerText.replace(/\\s+/g, " ")), cards: document.querySelectorAll(".feedback-item.clickable").length, bareSubmitVisible: Array.from(document.querySelectorAll("textarea")).some((el) => (el.placeholder || "").includes("请描述具体场景") && el.getClientRects().length) })')
  await screenshot('feedback-overview.png')
  await clickText('button', '提交新反馈')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("提交新反馈"))', 7000, '反馈提交弹框')
  await setInput('用一句话', '建议在个人中心反馈列表增加处理进度筛选')
  await setInput('请描述具体场景', '当前反馈记录只能逐条查看。希望后续能按待处理、处理中、已回复筛选，方便快速定位尚未解决的问题。')
  await setInput('邮箱或电话', 'user@example.com')
  await screenshot('feedback-submit-dialog.png')
  await clickText('.el-dialog button', '提交反馈')
  await waitFor('!Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("提交新反馈"))', 10000, '反馈提交完成')
  await waitFor('Array.from(document.querySelectorAll(".feedback-item.clickable")).some((el) => el.innerText.includes("增加处理进度筛选"))', 8000, '反馈新增记录')
  checks.feedback = { before: feedbackBefore, afterCount: await evaluate('document.querySelectorAll(".feedback-item.clickable").length') }
  await screenshot('feedback-submitted.png')
  await evaluate('Array.from(document.querySelectorAll(".feedback-item.clickable")).find((el) => el.innerText.includes("增加处理进度筛选")).click(); true')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("反馈详情"))', 7000, '反馈详情弹框')
  checks.feedback.newDetail = await visibleDialog()
  await screenshot('feedback-detail-new.png')
  await closeVisibleDialog()
  const hasReplied = await evaluate('(() => { const el = Array.from(document.querySelectorAll(".feedback-item.clickable")).find((item) => item.querySelector(".has-reply")); if (!el) return false; el.click(); return true; })()')
  if (hasReplied) {
    await waitFor('document.querySelector(".feedback-detail-reply")', 7000, '已回复反馈详情')
    checks.feedback.replyDetail = await evaluate('document.querySelector(".feedback-detail-reply")?.innerText')
    await screenshot('feedback-detail-reply.png')
    await closeVisibleDialog()
  }

  // 问题 3：四个后台角色菜单间距
  await viewport(1366, 768)
  checks.menus = {}
  for (const [user, url, file] of [
    ['admin', '/admin/dashboard', 'menu-admin.png'],
    ['editor', '/admin/editor', 'menu-editor.png'],
    ['reviewer', '/admin/review', 'menu-reviewer.png'],
    ['analyst', '/admin/analytics', 'menu-analyst.png'],
  ]) {
    await loginAs(user)
    await goto(url, 1000)
    await waitFor('document.querySelectorAll(".sidebar-menu .admin-menu-icon").length >= 2 && document.querySelectorAll(".sidebar-menu .menu-label").length >= 2', 15000, user + '菜单')
    checks.menus[user] = await evaluate('(() => { const items = Array.from(document.querySelectorAll(".sidebar-menu .el-menu-item, .sidebar-menu .el-sub-menu__title")); const measured = items.map((item) => { const icon = item.querySelector(".admin-menu-icon"); const label = item.querySelector(".menu-label"); if (!icon || !label || !label.getClientRects().length) return null; const a = icon.getBoundingClientRect(), b = label.getBoundingClientRect(); const s = getComputedStyle(item); return { text: label.textContent.trim(), gap: Math.round(b.left - a.right), verticalDiff: Math.round(Math.abs((a.top + a.height / 2) - (b.top + b.height / 2))), paddingLeft: s.paddingLeft, paddingRight: s.paddingRight }; }).filter(Boolean); return { items: measured, minGap: Math.min(...measured.map((x) => x.gap)), maxVerticalDiff: Math.max(...measured.map((x) => x.verticalDiff)) }; })()')
    await screenshot(file)
  }
  await viewport(1440, 1000)

  // 问题 4：八条不同审核链
  await loginAs('reviewer')
  checks.reviewChains = []
  const chainCases = [
    [1, 'once'], [3, 'one-reject'], [15, 'two-rejects'], [58, 'three-rejects'],
    [7, 'pending'], [11, 'final-rejected'], [12, 'offline'], [78, 'three-rejects-b'],
  ]
  for (const [id, label] of chainCases) {
    await goto('/admin/review?newsId=' + id, 700)
    await waitFor('document.querySelector(".el-drawer .review-timeline .timeline-row")', 15000, '审核链 ' + id)
    await sleep(300)
    const chain = await evaluate('({ title: document.querySelector(".manuscript-column h2")?.textContent, actions: Array.from(document.querySelectorAll(".el-drawer .review-timeline .timeline-row")).map((row) => ({ action: row.querySelector(".action-label")?.textContent.trim(), comment: row.querySelector("p")?.textContent.trim(), actor: row.querySelector("small")?.textContent.trim(), time: row.querySelector("time")?.textContent.trim() })) })')
    checks.reviewChains.push({ id, label, ...chain })
    await screenshot('review-chain-' + String(id).padStart(2, '0') + '-' + label + '.png')
  }

  // 问题 5：新闻详情、版本对比与附件
  await loginAs('editor')
  await goto('/admin/news', 900)
  await setInput('标题或摘要', '中国空间站年度报告')
  await clickText('button', '查询')
  await waitFor('Array.from(document.querySelectorAll(".news-title-link")).some((el) => el.textContent.includes("中国空间站年度报告"))', 15000, '新闻管理搜索结果')
  await evaluate('Array.from(document.querySelectorAll(".news-title-link")).find((el) => el.textContent.includes("中国空间站年度报告")).click(); true')
  await waitFor('document.querySelector(".news-detail-drawer h2") && document.querySelectorAll(".news-fact-grid > div").length >= 6', 15000, '新闻完整详情')
  checks.newsDetail = await evaluate('({ title: document.querySelector(".news-detail-drawer h2")?.textContent, factCount: document.querySelectorAll(".news-fact-grid > div").length, paragraphs: document.querySelectorAll(".news-detail-block p").length, cover: Boolean(document.querySelector(".news-detail-cover")), link: Boolean(document.querySelector(".news-detail-block a")) })')
  await screenshot('news-detail-drawer.png')
  await clickText('.detail-footer-actions button', '版本 / 附件')
  await waitFor('document.querySelectorAll(".version-card").length >= 2', 15000, '新闻版本列表')
  checks.newsDetail.versionCount = await evaluate('document.querySelectorAll(".version-card").length')
  await evaluate('(() => { const cards = document.querySelectorAll(".version-card"); cards[cards.length - 1].querySelector(".version-actions button").click(); return true; })()')
  await waitFor('document.querySelector(".version-compare-panel") && document.querySelectorAll(".diff-row").length > 0', 10000, '版本差异')
  checks.newsDetail.diffCount = await evaluate('document.querySelectorAll(".diff-row").length')
  await screenshot('news-version-compare.png')
  await clickText('.version-tabs .el-tabs__item', '附件')
  await waitFor('document.querySelectorAll(".attachment-card").length >= 1', 10000, '新闻附件')
  checks.newsDetail.attachmentCount = await evaluate('document.querySelectorAll(".attachment-card").length')
  await screenshot('news-attachments.png')
  await clickText('.attachment-card button', '预览')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("附件预览"))', 7000, '附件预览')
  await screenshot('news-attachment-preview.png')
  await closeVisibleDialog()
  await evaluate('document.querySelector(".el-drawer__close-btn")?.click(); true')
  await sleep(350)

  // 问题 6：五个事件编辑内容与前台分段
  await goto('/admin/events', 1000)
  await waitFor('document.querySelectorAll(".el-table__row").length >= 25', 15000, '事件列表')
  checks.events = []
  for (let index = 0; index < 5; index++) {
    const opened = await evaluate('(() => { const row = document.querySelectorAll(".el-table__row")[' + index + ']; const btn = Array.from(row.querySelectorAll("button")).find((el) => el.textContent.includes("编辑")); if (!btn) return false; btn.click(); return true; })()')
    if (!opened) throw new Error('事件编辑按钮未找到：' + index)
    await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("事件背景"))', 8000, '事件编辑弹框')
    const item = await evaluate('(() => { const d = Array.from(document.querySelectorAll(".el-dialog")).find((el) => el.getClientRects().length && el.innerText.includes("事件背景")); const name = d.querySelector("input")?.value; const areas = Array.from(d.querySelectorAll("textarea")).map((el) => el.value); const count = (text) => String(text || "").split(/\\n+/).map((x) => x.trim()).filter(Boolean).length; return { name, backgroundParagraphs: count(areas[0]), progressParagraphs: count(areas[1]), backgroundLength: (areas[0] || "").length, progressLength: (areas[1] || "").length }; })()')
    checks.events.push(item)
    await sleep(550)
    await screenshot('event-rich-' + (index + 1) + '.png')
    await closeVisibleDialog()
  }
  await clearLogin()
  await goto('/events/1', 1000)
  await waitFor('document.querySelectorAll(".background-text p").length >= 4 && document.querySelectorAll(".progress-paragraphs p").length >= 3', 15000, '前台事件分段')
  checks.eventFront = await evaluate('({ background: document.querySelectorAll(".background-text p").length, progress: document.querySelectorAll(".progress-paragraphs p").length })')
  await screenshot('event-front-rich.png')

  // 问题 7：四个状态稿件预览
  await loginAs('editor')
  await goto('/profile', 800)
  await clickText('.profile-menu .el-menu-item', '我的稿件')
  await waitFor('document.querySelectorAll(".work-table .work-title-link").length > 0', 12000, '我的稿件')
  checks.workPreviews = []
  for (const tab of ['草稿', '待审', '被驳回', '已发布']) {
    await clickText('.el-tabs__item', tab)
    await sleep(350)
    await waitFor('document.querySelectorAll(".work-table .work-title-link").length > 0', 8000, tab + '稿件')
    await evaluate('document.querySelector(".work-table .work-title-link").click(); true')
    await waitFor('document.querySelector(".work-preview h2") && document.querySelector(".work-preview-meta")', 12000, tab + '稿件预览')
    if (tab === '待审' || tab === '被驳回') await waitFor('document.querySelectorAll(".work-preview .timeline-row").length > 0', 10000, tab + '审核记录')
    if (tab === '被驳回') await waitFor('!document.querySelector(".work-reject-loading") && !document.querySelector(".work-reject-box")?.innerText.includes("暂无驳回意见")', 10000, '驳回原因')
    await sleep(450)
    const preview = await evaluate('({ tab: ' + JSON.stringify(tab) + ', title: document.querySelector(".work-preview h2")?.textContent, status: Array.from(document.querySelectorAll(".work-preview-head .el-tag")).map((el) => el.textContent.trim()), paragraphs: document.querySelectorAll(".work-preview-block p").length, reject: document.querySelector(".work-reject-box")?.innerText || "", timeline: document.querySelectorAll(".work-preview .timeline-row").length, footerButtons: Array.from(document.querySelectorAll(".el-dialog__footer button")).filter((el) => el.getClientRects().length).map((el) => el.textContent.trim()) })')
    checks.workPreviews.push(preview)
    await screenshot('work-preview-' + ({ '草稿': 'draft', '待审': 'pending', '被驳回': 'rejected', '已发布': 'published' }[tab]) + '.png')
    await closeVisibleDialog()
  }

  // 问题 8：导入报告说明行内展开
  await clickText('.profile-menu .el-menu-item', '我的导入记录')
  await waitFor('document.querySelectorAll(".el-table__row").length === 3', 10000, '导入记录')
  await clickText('.el-table__row button', '查看报告')
  await waitFor('document.querySelector(".report-expandable-cell button")', 10000, '导入报告说明')
  const expandBefore = await evaluate('(() => { const cell = Array.from(document.querySelectorAll(".report-expandable-cell")).find((el) => el.querySelector("button")); const row = cell.closest("tr"); const before = row.getBoundingClientRect().height; cell.click(); return before; })()')
  await sleep(300)
  checks.importReportExpand = await evaluate('(() => { const cell = Array.from(document.querySelectorAll(".report-expandable-cell")).find((el) => el.classList.contains("expanded")); const row = cell.closest("tr"); return { before: ' + 0 + ', after: Math.round(row.getBoundingClientRect().height), expanded: cell.classList.contains("expanded"), button: cell.querySelector("button")?.textContent.trim(), clamped: Boolean(cell.querySelector("span.clamped")), visibleTooltip: Array.from(document.querySelectorAll(".el-popper")).some((el) => el.getClientRects().length) }; })()')
  checks.importReportExpand.before = Math.round(expandBefore)
  await screenshot('import-report-expanded.png')
  await closeVisibleDialog()

  // 问题 9：审核工作台三个标签页标题详情与操作
  await loginAs('reviewer')
  await goto('/admin/review', 900)
  await waitFor('document.querySelectorAll(".review-title-link").length > 0', 15000, '审核待审列表')
  await evaluate('document.querySelector(".review-title-link").click(); true')
  await waitFor('document.querySelector(".comparison-checklist") && document.querySelector(".drawer-audit-footer")', 15000, '待审详情')
  checks.reviewDetailPending = await evaluate('({ title: document.querySelector(".manuscript-column h2")?.textContent, footer: document.querySelector(".drawer-audit-footer")?.innerText, paragraphs: document.querySelectorAll(".manuscript-column .detail-block").length })')
  await screenshot('review-detail-pending.png')
  await clickText('.drawer-audit-footer button', '驳回并填写意见')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("驳回新闻"))', 7000, '驳回原因弹框')
  await clickText('.el-dialog button', '确认驳回')
  await sleep(250)
  checks.reviewDetailPending.rejectRequired = await evaluate('Array.from(document.querySelectorAll(".el-form-item__error")).some((el) => el.textContent.includes("请填写驳回意见"))')
  await closeVisibleDialog()
  await clickText('.drawer-audit-footer button', '通过并发布')
  await confirmMessageBox()
  await sleep(800)
  await goto('/admin/review', 900)
  await waitFor('document.querySelectorAll(".review-title-link").length > 0', 15000, '审核已发布入口')
  await clickText('.review-stats .stat-card', '待审核').catch(() => {})
  await clickText('.el-tabs__item', '已发布新闻')
  await waitFor('document.querySelectorAll(".review-title-link").length > 0', 15000, '已发布列表')
  await waitFor('Array.from(document.querySelectorAll(".review-title-link")).some((el) => el.getClientRects().length)', 12000, '已发布标题可见')
  await evaluate('Array.from(document.querySelectorAll(".review-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('document.querySelector(".drawer-readonly-footer")', 15000, '已发布详情下线操作')
  checks.reviewDetailPublished = await evaluate('({ title: document.querySelector(".manuscript-column h2")?.textContent, footer: document.querySelector(".drawer-readonly-footer")?.innerText })')
  await screenshot('review-detail-published.png')
  await clickText('.drawer-readonly-footer button', '下线该稿件')
  await confirmMessageBox()
  await sleep(800)
  await goto('/admin/review', 900)
  await clickText('.el-tabs__item', '我的审核记录')
  await waitFor('document.querySelectorAll(".timeline-news-title.clickable").length > 0', 15000, '我的审核记录时间线')
  await evaluate('document.querySelector(".timeline-news-title.clickable").click(); true')
  await waitFor('document.querySelector(".manuscript-column h2") && document.querySelector(".el-drawer .detail-body")', 15000, '审核记录标题详情')
  checks.reviewDetailMine = await evaluate('({ title: document.querySelector(".manuscript-column h2")?.textContent, status: document.querySelector(".el-drawer .detail-body")?.innerText.includes("正文内容"), facts: Boolean(document.querySelector(".original-facts")) })')
  await screenshot('review-detail-my-record.png')

  // 问题 10：运营评论展开、新闻定位与长文本
  await loginAs('admin')
  await goto('/admin/operations', 1000)
  await waitFor('document.querySelectorAll(".comment-expand-cell").length > 0', 15000, '评论审核列表')
  await clickText('.el-radio-button', '已通过')
  await sleep(800)
  await waitFor('document.querySelectorAll(".comment-expand-cell").length > 0', 12000, '已通过评论')
  const expandedInfo = await evaluate('(() => { const cells = Array.from(document.querySelectorAll(".comment-expand-cell")); const cell = cells.sort((a, b) => b.innerText.length - a.innerText.length)[0]; const row = cell.closest("tr"); const before = row.getBoundingClientRect().height; cell.click(); return { before, length: cell.innerText.length, news: row.querySelector(".ops-news-link")?.textContent.trim(), index: Array.from(document.querySelectorAll(".el-table__row")).indexOf(row) }; })()')
  await sleep(300)
  checks.operations = await evaluate('(() => { const cell = document.querySelector(".comment-expand-cell.expanded"); const row = cell?.closest("tr"); return { before: ' + 0 + ', after: row ? Math.round(row.getBoundingClientRect().height) : 0, expanded: Boolean(cell), button: cell?.querySelector("button")?.textContent.trim(), clamped: Boolean(cell?.querySelector("span.clamped")), blackTooltip: Array.from(document.querySelectorAll(".el-popper")).some((el) => el.getClientRects().length) }; })()')
  checks.operations.before = Math.round(expandedInfo.before)
  checks.operations.contentLength = expandedInfo.length
  await screenshot('ops-comment-expanded.png')
  await evaluate('(() => { const row = document.querySelector(".comment-expand-cell.expanded")?.closest("tr"); row?.querySelector(".ops-news-link")?.click(); return true; })()')
  await waitFor('location.pathname.startsWith("/news/")', 10000, '评论所属新闻跳转')
  await waitFor('Boolean(document.querySelector(".comment-item.highlighted, .reply-item.highlighted"))', 15000, '评论定位高亮')
  checks.operations.highlighted = await evaluate('({ url: location.pathname + location.search, highlightedText: document.querySelector(".comment-item.highlighted, .reply-item.highlighted")?.innerText.slice(0, 120) })')
  await screenshot('ops-comment-news-highlight.png')
  await goto('/admin/operations', 900)
  await clickText('.el-tabs__item', '举报处理')
  await waitFor('document.querySelectorAll(".el-table__row").length > 0', 12000, '举报列表')
  await screenshot('ops-reports-expandable.png')
  await clickText('.el-tabs__item', '敏感词')
  await waitFor('document.querySelectorAll(".el-table__row").length > 0', 12000, '敏感词列表')
  await screenshot('ops-sensitive-review.png')

  await fs.writeFile(path.join(OUT, 'verification.json'), JSON.stringify(checks, null, 2), 'utf8')
  console.log('VERIFICATION_JSON ' + path.join(OUT, 'verification.json'))
} finally {
  try { ws.close() } catch {}
  chrome.kill()
}

