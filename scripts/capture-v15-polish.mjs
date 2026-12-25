import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9346
const ROOT = process.cwd()
const OUT = path.join(ROOT, 'docs', 'screenshots', 'v15-polish')
const PROFILE = path.join(ROOT, 'tmp', 'chrome-v15-polish')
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

  // 问题 1：事件名称打开完整详情，关联新闻跳转后可返回详情
  await loginAs('editor')
  await goto('/admin/events', 1000)
  await waitFor('document.querySelectorAll(".plain-title-link").length >= 20', 15000, '事件列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.textContent.includes("红海航运安全局势")).click(); true')
  await waitFor('document.querySelector(".event-detail-drawer .detail-hero img") && document.querySelectorAll(".related-news-grid button").length > 0 && document.querySelectorAll(".event-detail-timeline article").length > 0 && document.querySelectorAll(".participant-detail-list article").length > 0', 15000, '事件详情完整内容')
  checks.eventDetail = await evaluate('({ title: document.querySelector(".detail-hero h2")?.textContent, facts: document.querySelectorAll(".detail-facts span").length, background: document.querySelectorAll(".detail-section .detail-paragraphs")[0]?.querySelectorAll("p").length, progress: document.querySelectorAll(".detail-section .detail-paragraphs")[1]?.querySelectorAll("p").length, news: document.querySelectorAll(".related-news-grid button").length, timeline: document.querySelectorAll(".event-detail-timeline article").length, participants: document.querySelectorAll(".participant-detail-list article").length, editButton: Array.from(document.querySelectorAll(".detail-drawer-footer button")).some((el) => el.textContent.includes("编辑事件")) })')
  await sleep(450)
  await screenshot('event-detail-drawer.png')
  await evaluate('document.querySelector(".related-news-grid button").click(); true')
  await waitFor('location.pathname.startsWith("/news/") && document.querySelector(".article-card")', 15000, '关联新闻详情')
  await waitFor('document.querySelector(".page-back-button")', 8000, '新闻详情返回按钮')
  checks.eventNewsJump = await evaluate('({ path: location.pathname, backText: document.querySelector(".page-back-button")?.textContent.trim() })')
  await sleep(350); await screenshot('event-related-news.png')
  await evaluate('document.querySelector(".page-back-button").click(); true')
  await waitFor('location.pathname === "/admin/events" && document.querySelector(".event-detail-drawer .detail-hero")', 15000, '返回事件详情')
  checks.eventNewsBack = await evaluate('({ path: location.pathname + location.search, title: document.querySelector(".detail-hero h2")?.textContent })')
  await screenshot('event-detail-returned.png')

  // 问题 2：所有后台角色顶部“回到首页”与返回按钮
  checks.adminTopbars = {}
  for (const [role, path, file] of [
    ['editor', '/admin/news', 'admin-topbar-editor.png'],
    ['reviewer', '/admin/review', 'admin-topbar-reviewer.png'],
    ['admin', '/admin/dashboard', 'admin-topbar-admin.png'],
    ['analyst', '/admin/analytics', 'admin-topbar-analyst.png'],
  ]) {
    await loginAs(role)
    await goto(path, 900)
    await waitFor('document.querySelector(".topbar-right") && document.querySelector(".topbar-left .page-back-button")', 12000, role + ' 后台顶部按钮')
    checks.adminTopbars[role] = await evaluate('({ right: Array.from(document.querySelectorAll(".topbar-right > button")).map((el) => el.textContent.trim()), hasBack: Boolean(document.querySelector(".topbar-left .page-back-button")), order: Array.from(document.querySelectorAll(".topbar-right > button")).map((el) => el.textContent.trim()) })')
    await screenshot(file)
  }
  await clickText('.topbar-right button', '回到首页')
  await waitFor('location.pathname === "/"', 8000, '回到首页')
  checks.adminTopbars.homeClick = await evaluate('location.pathname')

  // 问题 3：我的稿件预览 -> 编辑 -> 返回原标签和滚动位置
  await loginAs('editor')
  await viewport(1440, 720)
  await goto('/profile?section=works&workTab=rejected', 1000)
  await waitFor('document.querySelectorAll(".work-table .work-title-link").length > 0', 15000, '被驳回稿件列表')
  await evaluate('window.scrollTo(0, document.documentElement.scrollHeight); true')
  await sleep(250)
  const sourceScroll = await evaluate('Math.round(scrollY)')
  await evaluate('document.querySelector(".work-table .work-title-link").click(); true')
  await waitFor('document.querySelector(".work-preview h2")', 12000, '稿件预览')
  await clickText('.el-dialog__footer button', '编辑并重提')
  await waitFor('location.pathname === "/admin/news" && document.querySelector(".news-edit-dialog-head .page-back-button")', 15000, '后台新闻编辑页')
  await sleep(400)
  checks.editReturn = { sourceScroll, adminBackText: await evaluate('document.querySelector(".news-edit-dialog-head .page-back-button")?.textContent.trim()') }
  await screenshot('admin-edit-back-button.png')
  await evaluate('document.querySelector(".news-edit-dialog-head .page-back-button").click(); true')
  await waitFor('location.pathname === "/profile" && document.querySelectorAll(".work-table .work-title-link").length > 0', 15000, '返回我的稿件')
  await sleep(750)
  checks.editReturn.after = await evaluate('({ path: location.pathname + location.search, activeTab: document.querySelector(".el-tabs__item.is-active")?.textContent.trim(), heading: document.querySelector(".section-head h3")?.textContent, scrollY: Math.round(scrollY), pageBack: Boolean(document.querySelector(".page-back-button")) })')
  await screenshot('profile-work-returned.png')
  await viewport(1440, 1000)

  // 通知跳转去修改后同样可返回通知列表
  await clickText('.profile-menu .el-menu-item', '消息通知')
  await waitFor('document.querySelectorAll(".notification-item").length > 0', 12000, '通知列表')
  await evaluate('(() => { const item = Array.from(document.querySelectorAll(".notification-item")).find((el) => el.textContent.includes("稿件被驳回")); const btn = Array.from(item?.querySelectorAll("button") || []).find((el) => el.textContent.includes("查看详情")); btn?.click(); return Boolean(btn); })()')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("驳回原因"))', 8000, '驳回通知详情')
  await clickText('.el-dialog__footer button', '去修改')
  await waitFor('location.pathname === "/admin/news" && document.querySelector(".news-edit-dialog-head .page-back-button")', 15000, '通知进入编辑')
  await screenshot('notification-edit-page.png')
  await evaluate('document.querySelector(".news-edit-dialog-head .page-back-button").click(); true')
  await waitFor('location.pathname === "/profile" && document.querySelectorAll(".notification-item").length > 0', 15000, '通知返回个人中心')
  checks.notificationReturn = await evaluate('({ path: location.pathname + location.search, heading: document.querySelector(".section-head h3")?.textContent, noticeCount: document.querySelectorAll(".notification-item").length })')

  // 问题 4：抽检草稿/待审/驳回各 3 条封面与图注
  const imageCases = [
    [9, 'draft', '芯片设计企业研发投入转向先进封装与芯粒', 'news-070.webp'],
    [10, 'draft', '天然气价格波动如何传导至欧洲高耗能企业成本', 'news-140.webp'],
    [19, 'draft', '欧洲电价随气价起伏 电网备用与工业用电成本受关注', 'hero-green-ecology.webp'],
    [7, 'pending', '欧洲电网扩建审批与并网排队拖慢新能源接入', 'news-126.webp'],
    [16, 'pending', '芯片设备交付周期偏长 关键零部件与客户验证拖慢进度', 'news-035.webp'],
    [47, 'pending', '22个自贸试验区叠加海南封关，制度型开放如何接续', 'news-012.webp'],
    [11, 'rejected', '红海航线复航取决于安全评估与保险条件', 'category-international-shipping.webp'],
    [40, 'rejected', '县域被确定为城乡融合切入点，土地与公共服务配套改革如何衔接', 'category-rural.webp'],
    [61, 'rejected', '国发〔2024〕3号部署“高效办成一件事”，跨部门数据共享仍是堵点', 'category-livelihood.webp'],
  ]
  checks.imageChecks = []
  for (const [id, status, title, expected] of imageCases) {
    await goto('/admin/news', 700)
    await setInput('标题或摘要', title)
    await clickText('button', '查询')
    await waitFor('Array.from(document.querySelectorAll(".news-title-link")).some((el) => el.textContent.includes(' + JSON.stringify(title.slice(0, 12)) + '))', 12000, '配图新闻 ' + id)
    await evaluate('Array.from(document.querySelectorAll(".news-title-link")).find((el) => el.textContent.includes(' + JSON.stringify(title.slice(0, 12)) + ')).click(); true')
    await waitFor('document.querySelector(".news-detail-cover") && document.querySelector(".news-detail-caption")', 12000, '新闻封面 ' + id)
    const actual = await evaluate('({ src: document.querySelector(".news-detail-cover")?.getAttribute("src"), caption: document.querySelector(".news-detail-caption")?.textContent.trim() })')
    checks.imageChecks.push({ id, status, expected, actual, matched: String(actual.src || "").endsWith("/" + expected) })
    await sleep(300)
    await screenshot('image-check-' + status + '-' + id + '.png')
    await evaluate('document.querySelector(".el-drawer__close-btn")?.click(); true')
    await sleep(250)
  }

  // 问题 5/6：运营管理各标签详情、长反馈展开、普通标题样式
  await loginAs('admin')
  await goto('/admin/operations', 1000)
  await waitFor('document.querySelectorAll(".comment-expand-cell").length > 0', 12000, '评论列表')
  await clickText('.el-tabs__item', '举报处理')
  await waitFor('document.querySelectorAll(".plain-title-link").length > 0', 12000, '举报处理列表')
  checks.plainTitleStyle = await evaluate('(() => { const link = document.querySelector(".plain-title-link"); const td = link.closest("td"); const a = getComputedStyle(link), b = getComputedStyle(td); return { color: a.color, tdColor: b.color, weight: a.fontWeight, tdWeight: b.fontWeight, cursor: a.cursor, text: link.textContent.trim() }; })()')
  await screenshot('ops-reports-plain-titles.png')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('document.querySelector(".detail-quote .full-text") && document.querySelector(".reportVisible, .el-dialog .detail-stack")', 8000, '举报内容详情')
  checks.reportDetail = await visibleDialog()
  await sleep(450)
  await screenshot('ops-report-detail.png')
  await closeVisibleDialog()

  await clickText('.el-tabs__item', '系统公告')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("系统公告")', 8000, '公告标签')
  await waitFor('Array.from(document.querySelectorAll(".plain-title-link")).some((el) => el.getClientRects().length)', 12000, '公告列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('document.querySelector(".announcement-preview .announcement-body p") && document.querySelector(".announcement-preview .detail-badges")', 8000, '公告详情')
  checks.announcementPreview = await evaluate('document.querySelector(".announcement-preview")?.innerText.slice(0, 500)')
  await sleep(450)
  await screenshot('ops-announcement-detail.png')
  await closeVisibleDialog()

  await clickText('.el-tabs__item', '首页轮播')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("首页轮播")', 8000, '轮播标签')
  await waitFor('Array.from(document.querySelectorAll(".plain-title-link")).some((el) => el.getClientRects().length)', 12000, '轮播列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('document.querySelector(".banner-preview .detail-meta-grid") && document.querySelector(".banner-news-entry button")', 8000, '轮播详情')
  checks.bannerPreview = await evaluate('({ text: document.querySelector(".banner-preview")?.innerText, hasImage: Boolean(document.querySelector(".banner-preview img")), hasLinkButton: Boolean(document.querySelector(".banner-news-entry button")) })')
  await sleep(450)
  await screenshot('ops-banner-detail.png')
  await evaluate('document.querySelector(".banner-news-entry button").click(); true')
  await waitFor('location.pathname.startsWith("/news/") && document.querySelector(".page-back-button")', 12000, '轮播关联新闻')
  await evaluate('document.querySelector(".page-back-button").click(); true')
  await waitFor('location.pathname === "/admin/operations" && location.search.includes("tab=banners") && document.querySelector(".el-tabs__item.is-active")?.textContent.includes("首页轮播")', 12000, '返回轮播标签')
  checks.bannerBack = await evaluate('({ path: location.pathname + location.search, activeTab: document.querySelector(".el-tabs__item.is-active")?.textContent.trim() })')
  await screenshot('ops-banner-returned-tab.png')

  await clickText('.el-tabs__item', '用户反馈')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("用户反馈")', 8000, '反馈标签')
  await waitFor('document.querySelectorAll(".expandable-text").length >= 4', 12000, '反馈列表')
  const feedbackBefore = await evaluate('(() => { const wrap = Array.from(document.querySelectorAll(".expandable-text")).find((el) => el.textContent.includes("近期使用个人中心")); if (!wrap) return null; const row = wrap.closest("tr"); const before = row.getBoundingClientRect().height; return { before, clamped: wrap.querySelector(".expandable-text-body")?.classList.contains("clamped"), button: wrap.querySelector(".expandable-toggle")?.textContent.trim() }; })()')
  await screenshot('ops-feedback-collapsed.png')
  await evaluate('(() => { const wrap = Array.from(document.querySelectorAll(".expandable-text")).find((el) => el.textContent.includes("近期使用个人中心")); wrap?.querySelector(".expandable-toggle")?.click(); return true; })()')
  await sleep(250)
  checks.feedbackExpand = await evaluate('(() => { const wrap = Array.from(document.querySelectorAll(".expandable-text")).find((el) => el.textContent.includes("近期使用个人中心")); const row = wrap.closest("tr"); return { before: ' + JSON.stringify(feedbackBefore?.before || 0) + ', after: Math.round(row.getBoundingClientRect().height), expanded: wrap.classList.contains("expanded"), button: wrap.querySelector(".expandable-toggle")?.textContent.trim(), clamped: wrap.querySelector(".expandable-text-body")?.classList.contains("clamped") }; })()')
  await screenshot('ops-feedback-expanded.png')

  await clickText('.el-tabs__item', '敏感词')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("敏感词")', 8000, '敏感词标签')
  await waitFor('Array.from(document.querySelectorAll(".plain-title-link")).some((el) => el.getClientRects().length)', 12000, '敏感词列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("敏感词详情"))', 8000, '敏感词详情')
  await sleep(450)
  await screenshot('ops-sensitive-detail.png')
  await closeVisibleDialog()

  await clickText('.el-tabs__item', '数据字典')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("数据字典")', 8000, '数据字典标签')
  await waitFor('Array.from(document.querySelectorAll(".plain-title-link")).some((el) => el.getClientRects().length)', 12000, '数据字典列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("数据字典详情"))', 8000, '字典详情')
  await sleep(450)
  await screenshot('ops-dict-detail.png')
  await closeVisibleDialog()

  await clickText('.el-tabs__item', '数据备份')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("数据备份")', 8000, '数据备份标签')
  await waitFor('Array.from(document.querySelectorAll(".plain-title-link")).some((el) => el.getClientRects().length)', 12000, '备份列表')
  await evaluate('Array.from(document.querySelectorAll(".plain-title-link")).find((el) => el.getClientRects().length).click(); true')
  await waitFor('Array.from(document.querySelectorAll(".el-dialog")).some((el) => el.getClientRects().length && el.innerText.includes("备份记录详情"))', 8000, '备份详情')
  await sleep(450)
  await screenshot('ops-backup-detail.png')
  await closeVisibleDialog()

  await clickText('.el-tabs__item', '评论审核')
  await waitFor('document.querySelector(".el-tabs__item.is-active")?.textContent.includes("评论审核")', 8000, '评论标签')
  await waitFor('document.querySelectorAll(".ops-news-link").length > 0', 12000, '评论标题链接')
  checks.commentTitleStyle = await evaluate('(() => { const link = document.querySelector(".ops-news-link"); const td = link.closest("td"); const a = getComputedStyle(link), b = getComputedStyle(td); return { color: a.color, tdColor: b.color, weight: a.fontWeight, tdWeight: b.fontWeight }; })()')
  await screenshot('ops-comment-plain-title.png')

  // 问题 7：首页长评论弹窗、新闻跳转与返回原滚动位置
  await clearLogin()
  await goto('/', 1100)
  await waitFor('document.querySelectorAll(".comment-item.clickable").length >= 2', 15000, '首页最新评论')
  const homeBefore = await evaluate('(() => { const item = Array.from(document.querySelectorAll(".comment-item.clickable")).find((el) => el.textContent.includes("运维数据")); if (!item) return null; item.scrollIntoView({ block: "center" }); const p = item.querySelector("p"); return { scrollY: Math.round(scrollY), clientHeight: p.clientHeight, scrollHeight: p.scrollHeight, textLength: p.textContent.length, clamped: p.scrollHeight > p.clientHeight }; })()')
  await sleep(250)
  await screenshot('home-long-comment-list.png')
  await evaluate('Array.from(document.querySelectorAll(".comment-item.clickable")).find((el) => el.textContent.includes("运维数据"))?.click(); true')
  await waitFor('document.querySelector(".comment-detail-content") && document.querySelector(".comment-detail-news button")', 8000, '首页评论详情弹框')
  checks.homeComment = await evaluate('({ contentLength: document.querySelector(".comment-detail-content")?.textContent.length, content: document.querySelector(".comment-detail-content")?.textContent, meta: document.querySelector(".comment-detail-meta")?.innerText, news: document.querySelector(".comment-detail-news button")?.textContent.trim() })')
  await sleep(450)
  await screenshot('home-comment-detail.png')
  await evaluate('document.querySelector(".comment-detail-news button").click(); true')
  await waitFor('location.pathname.startsWith("/news/") && document.querySelector(".page-back-button")', 15000, '评论所属新闻详情')
  checks.commentNewsDetail = await evaluate('({ path: location.pathname, backText: document.querySelector(".page-back-button")?.textContent.trim(), title: document.querySelector(".article-head h1")?.textContent })')
  await screenshot('home-comment-news-back.png')
  await evaluate('document.querySelector(".page-back-button").click(); true')
  await waitFor('location.pathname === "/" && document.querySelectorAll(".comment-item.clickable").length >= 2', 15000, '从新闻返回首页')
  await sleep(850)
  checks.homeComment.return = await evaluate('({ scrollY: Math.round(scrollY), commentVisible: Boolean(Array.from(document.querySelectorAll(".comment-item.clickable")).find((el) => { const r = el.getBoundingClientRect(); return r.top >= 0 && r.bottom <= innerHeight && el.textContent.includes("运维数据"); })) })')
  await screenshot('home-comment-returned.png')

  // 统一返回按钮覆盖所有主要前台目的地
  await loginAs('user')
  checks.backButtons = {}
  for (const [name, path, file] of [
    ['newsList', '/news', 'back-news-list.png'],
    ['category', '/category/1', 'back-category.png'],
    ['newsDetail', '/news/82', 'back-news-detail.png'],
    ['eventList', '/events', 'back-event-list.png'],
    ['eventDetail', '/events/1', 'back-event-detail.png'],
    ['favorites', '/favorites', 'back-favorites.png'],
    ['profile', '/profile', 'back-profile.png'],
  ]) {
    await goto(path, 800)
    await waitFor('document.querySelector(".page-back-button")', 12000, name + ' 返回按钮')
    checks.backButtons[name] = await evaluate('({ path: location.pathname, text: document.querySelector(".page-back-button")?.textContent.trim() })')
    if (['category', 'newsDetail', 'eventDetail'].includes(name)) await screenshot(file)
  }

  await fs.writeFile(path.join(OUT, 'verification.json'), JSON.stringify({ checks, homeBefore }, null, 2), 'utf8')
  console.log('VERIFICATION_JSON ' + path.join(OUT, 'verification.json'))
} finally {
  try { ws.close() } catch {}
  chrome.kill()
}
