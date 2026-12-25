import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9341
const ROOT = process.cwd()
const OUT = path.join(ROOT, 'docs', 'screenshots', 'v14-enhance')
const PROFILE = path.join(ROOT, 'tmp', 'chrome-v14-enhance')
await fs.mkdir(OUT, { recursive: true })
await fs.rm(PROFILE, { recursive: true, force: true })
await fs.mkdir(PROFILE, { recursive: true })

const chrome = spawn(CHROME, [
  '--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${PROFILE}`, '--disable-gpu',
  '--hide-scrollbars', '--no-first-run', '--no-default-browser-check', '--window-size=1440,1000', 'about:blank',
], { stdio: 'ignore' })
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function targets() {
  for (let i = 0; i < 80; i++) {
    try { const res = await fetch(`http://127.0.0.1:${PORT}/json/list`); if (res.ok) return res.json() } catch {}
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
  if (res.exceptionDetails) throw new Error(res.exceptionDetails.text || '页面脚本错误')
  return res.result?.value
}
async function viewport(width, height) { await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false }) }
async function goto(url, wait = 850) {
  await send('Page.navigate', { url: `${BASE}${url}` })
  for (let i = 0; i < 100; i++) { try { if (await evaluate('document.readyState') === 'complete') break } catch {} await sleep(100) }
  await sleep(wait)
}
async function waitFor(expression, timeout = 15000, label = expression) {
  const start = Date.now()
  while (Date.now() - start < timeout) {
    try { if (await evaluate(`Boolean(${expression})`)) return true } catch {}
    await sleep(150)
  }
  throw new Error(`等待超时：${label}`)
}
async function clickText(selector, text, index = 0) {
  const ok = await evaluate(`(() => { const list = Array.from(document.querySelectorAll(${JSON.stringify(selector)})); const visible = list.filter((el) => el.offsetParent !== null || el.getClientRects().length); const matched = visible.filter((el) => (el.textContent || '').replace(/\\s+/g, ' ').includes(${JSON.stringify(text)})); const el = matched[${index}]; if (!el) return false; el.click(); return true; })()`)
  if (!ok) throw new Error(`未找到可点击元素：${selector} / ${text}`)
}
async function clickAllText(selector, text) {
  const count = await evaluate(`(() => { const list = Array.from(document.querySelectorAll(${JSON.stringify(selector)})).filter((el) => el.getClientRects().length && (el.textContent || '').replace(/\\s+/g, ' ').includes(${JSON.stringify(text)})); for (const el of list) el.dispatchEvent(new MouseEvent('click', { bubbles:true, cancelable:true })); return list.length; })()`)
  if (!count) throw new Error(`未找到批量可点击元素：${selector} / ${text}`)
}
async function clickRowButton(rowText, buttonText, rowSelector = 'tr, .notification-item, .security-setting-row') {
  const ok = await evaluate(`(() => { const rows = Array.from(document.querySelectorAll(${JSON.stringify(rowSelector)})); const row = rows.find((el) => (el.textContent || '').includes(${JSON.stringify(rowText)})); if (!row) return false; const btn = Array.from(row.querySelectorAll('button, .el-button')).find((el) => (el.textContent || '').includes(${JSON.stringify(buttonText)})); if (!btn) return false; btn.click(); return true; })()`)
  if (!ok) throw new Error(`未找到行内按钮：${rowText} -> ${buttonText}`)
}
async function setInput(placeholderPart, value) {
  const ok = await evaluate(`(() => { const el = Array.from(document.querySelectorAll('input,textarea')).find((node) => (node.placeholder || '').includes(${JSON.stringify(placeholderPart)})); if (!el) return false; const setter = Object.getOwnPropertyDescriptor(el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype, 'value').set; setter.call(el, ${JSON.stringify(value)}); el.dispatchEvent(new Event('input', { bubbles: true })); el.dispatchEvent(new Event('change', { bubbles: true })); return true; })()`)
  if (!ok) throw new Error(`未找到输入框：${placeholderPart}`)
}
async function closeVisibleDialog() {
  await evaluate(`(() => { const dialogs = Array.from(document.querySelectorAll('.el-dialog')).filter((el) => el.getClientRects().length); const dialog = dialogs[dialogs.length - 1]; const btn = dialog?.querySelector('.el-dialog__headerbtn'); if (btn) btn.click(); return Boolean(btn); })()`)
  await sleep(300)
}
async function screenshot(name, fullPage = false) {
  if (fullPage) { await evaluate('window.scrollTo(0,0); true'); await sleep(150) }
  const params = { format: 'png', fromSurface: true, captureBeyondViewport: fullPage }
  if (fullPage) { const metrics = await send('Page.getLayoutMetrics'); const size = metrics.cssContentSize || metrics.contentSize; params.clip = { x: 0, y: 0, width: Math.ceil(size.width), height: Math.ceil(size.height), scale: 1 } }
  const shot = await send('Page.captureScreenshot', params)
  const file = path.join(OUT, name)
  await fs.writeFile(file, Buffer.from(shot.data, 'base64'))
  console.log(`saved ${name}`)
}
async function loginAs(username, password = '123456') {
  const res = await fetch(`${BASE}/api/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username, password }) })
  if (!res.ok) throw new Error(`登录失败：${username}`)
  const data = (await res.json()).result
  const info = { id: data.id, username: data.username, realName: data.realName, roleCode: data.roleCode }
  await evaluate(`localStorage.setItem('token', ${JSON.stringify(data.token)}); localStorage.setItem('userInfo', ${JSON.stringify(JSON.stringify(info))}); true`)
  return { token: data.token, info }
}
async function clearLogin() { await evaluate('localStorage.removeItem("token"); localStorage.removeItem("userInfo"); true') }

const checks = {}
try {
  await send('Page.enable'); await send('Runtime.enable')
  await viewport(1440, 1000)
  await goto('/')

  if (!process.env.START_STAGE) {
  // 1. 四个有后台权限角色的菜单图标
  for (const [user, url, file, menuText] of [
    ['editor', '/admin/editor', 'menu-editor.png', '采编工作台'],
    ['reviewer', '/admin/review', 'menu-reviewer.png', '审核工作台'],
    ['admin', '/admin/dashboard', 'menu-admin.png', '系统管理'],
    ['analyst', '/admin/analytics', 'menu-analyst.png', '研判工作台'],
  ]) {
    await loginAs(user)
    await goto(url, 1100)
    await waitFor(`document.querySelector('.sidebar-menu') && document.querySelectorAll('.admin-menu-icon svg').length >= 2`, 15000, `${user} 后台菜单图标`)
    const iconCount = await evaluate(`document.querySelectorAll('.admin-menu-icon').length`)
    const centered = await evaluate(`Array.from(document.querySelectorAll('.admin-menu-icon')).every((box) => { const b = box.getBoundingClientRect(); const svg = box.querySelector('svg')?.getBoundingClientRect(); return svg && svg.left >= b.left && svg.right <= b.right && svg.top >= b.top && svg.bottom <= b.bottom; })`)
    checks[`${user}Menu`] = { menuText, iconCount, centered }
    await screenshot(file)
  }

  // 2. 编辑新闻审核记录时间线
  await loginAs('editor')
  await goto('/admin/news', 900)
  await waitFor(`document.querySelector('input[placeholder*="标题或摘要"]')`, 12000, '新闻管理搜索框')
  await setInput('标题或摘要', '非洲光带')
  await clickText('button', '查询')
  await waitFor(`Array.from(document.querySelectorAll('.el-table__row')).some((row) => row.textContent.includes('非洲光带'))`, 15000, '新闻管理搜索结果')
  await clickRowButton('非洲光带', '审核记录', '.el-table__row')
  await waitFor(`document.querySelector('.el-drawer .review-timeline .timeline-row')`, 15000, '审核记录时间线')
  checks.editorReviewTimeline = await evaluate(`Array.from(document.querySelectorAll('.el-drawer .timeline-row .action-label')).map((el) => el.textContent)`)
  await screenshot('editor-review-timeline.png')

  // 3. 审核抽屉左右对照 + 审核历史
  await loginAs('reviewer')
  await goto('/admin/review', 900)
  await waitFor(`document.querySelectorAll('.el-table__row').length > 0`, 15000, '待审列表')
  await clickText('.el-table__row button', '详情核对')
  await waitFor(`document.querySelector('.comparison-checklist') && document.querySelectorAll('.compare-column').length === 2 && document.querySelector('.drawer-audit-footer')`, 15000, '左右对照审核抽屉')
  await waitFor(`document.querySelectorAll('.review-history-section .timeline-row').length > 0`, 12000, '待审稿件审核历史')
  await sleep(350)
  checks.comparison = await evaluate(`({ checks: document.querySelectorAll('.check-item').length, columns: document.querySelectorAll('.compare-column').length, hasFooter: Boolean(document.querySelector('.drawer-audit-footer')), history: document.querySelectorAll('.review-history-section .timeline-row').length })`)
  await screenshot('reviewer-comparison-drawer.png')
  await evaluate(`document.querySelector('.el-drawer__close-btn')?.click(); true`)
  await sleep(400)
  await clickText('.el-tabs__item', '我的审核记录')
  await waitFor(`document.querySelectorAll('.my-records-timeline .timeline-row').length > 0`, 15000, '我的审核记录')
  const statsText = await evaluate(`Array.from(document.querySelectorAll('.review-stats .stat-card')).map((el) => el.innerText.replace(/\\s+/g, ' ')).join(' | ')`)
  checks.reviewerRecords = { statsText, timelineRows: await evaluate(`document.querySelectorAll('.my-records-timeline .timeline-row').length`), totalText: await evaluate(`document.querySelector('.records-total')?.textContent`) }
  await screenshot('reviewer-my-records.png')

  // 4. 事件状态后台与前台筛选
  await loginAs('editor')
  await goto('/admin/events', 900)
  await waitFor(`document.querySelectorAll('.el-table__row').length >= 20`, 15000, '事件管理列表')
  checks.eventAdmin = await evaluate(`Array.from(document.querySelectorAll('.el-table__row')).reduce((map,row)=>{ const tags=Array.from(row.querySelectorAll('.el-tag')).map(x=>x.textContent.trim()); const status=tags.find(x=>['追踪中','阶段性完成','已结束','暂停追踪'].includes(x)); if(status) map[status]=(map[status]||0)+1; return map; }, {})`)
  await screenshot('admin-events-statuses.png')
  await clearLogin()
  await goto('/events?status=ended', 1000)
  await waitFor(`document.querySelectorAll('.event-card').length === 4`, 10000, '已结束事件筛选')
  checks.eventFrontEnded = await evaluate(`Array.from(document.querySelectorAll('.event-card')).map((el)=>el.innerText.replace(/\\s+/g,' '))`)
  await screenshot('front-events-ended-filter.png')

  // 5. 通知详情：驳回与通过
  await loginAs('editor')
  await goto('/profile', 800)
  await clickText('.profile-menu .el-menu-item', '消息通知')
  await waitFor(`document.querySelectorAll('.notification-item').length > 0`, 12000, '编辑通知列表')
  await clickRowButton('稿件被驳回', '查看详情', '.notification-item')
  await waitFor(`document.querySelector('.notification-detail .review-result-badge.rejected')`, 12000, '驳回通知详情')
  checks.rejectedNotice = await evaluate(`document.querySelector('.notification-detail')?.innerText`)
  await screenshot('notification-rejected-detail.png')
  await closeVisibleDialog()
  await goto('/profile', 700)
  await clickText('.profile-menu .el-menu-item', '消息通知')
  await waitFor(`document.querySelectorAll('.notification-item').length > 0`, 12000, '编辑通知列表刷新')
  await clickRowButton('稿件审核通过', '查看详情', '.notification-item')
  await waitFor(`document.querySelector('.notification-detail .review-result-badge.approved')`, 12000, '通过通知详情')
  checks.approvedNotice = await evaluate(`document.querySelector('.notification-detail')?.innerText`)
  await screenshot('notification-approved-detail.png')
  await closeVisibleDialog()
  checks.editorUnreadBadge = await evaluate(`(() => { const item = Array.from(document.querySelectorAll('.profile-menu .el-menu-item')).find((el) => el.textContent.includes('消息通知')); const pill = item?.querySelector('.menu-unread-pill'); if (!pill) return null; const a = pill.getBoundingClientRect(), b = item.getBoundingClientRect(); return { text: pill.textContent.trim(), centerDiff: Math.round((a.top + a.height/2) - (b.top + b.height/2)) }; })()`)

  // 6. 导入报告
  await clickText('.profile-menu .el-menu-item', '我的导入记录')
  await waitFor(`document.querySelectorAll('.el-table__row').length === 3`, 12000, '导入记录')
  await clickText('.el-table__row button', '查看报告')
  await waitFor(`document.body.innerText.includes('2026年12月时政稿件批次.csv') && document.querySelector('.el-dialog')`, 12000, '导入报告详情')
  checks.importReport = await evaluate(`({ title: document.querySelector('.el-dialog__title')?.textContent, statuses: Array.from(document.querySelectorAll('.el-dialog .el-table__row .el-tag')).map((el)=>el.textContent.trim()) })`)
  await screenshot('profile-import-report.png')
  await closeVisibleDialog()

  // 7. 个人中心公告完整正文
  await clickText('.profile-menu .el-menu-item', '系统公告')
  await waitFor(`document.querySelectorAll('.announcement-card').length >= 7`, 12000, '系统公告列表')
  await clickText('.announcement-card.clickable', 'v1.4 综合升级上线公告')
  await waitFor(`document.querySelector('.announcement-detail .announcement-full-content p')`, 12000, '公告详情')
  checks.announcement = await evaluate(`({ title: document.querySelector('.announcement-detail h3')?.textContent, paragraphs: document.querySelectorAll('.announcement-detail .announcement-full-content p').length, meta: document.querySelector('.announcement-detail-meta')?.innerText })`)
  await screenshot('profile-announcement-detail.png')
  await closeVisibleDialog()
  }

  // 8. 管理员运营管理 8 个标签页
  if (!process.env.START_STAGE || process.env.START_STAGE === 'ops') {
  await loginAs('admin')
  await goto('/admin/operations', 900)
  const tabChecks = {}
  for (const [tab, countExpression, file, detailAction] of [
    ['评论审核', `document.querySelectorAll('.el-table__row').length >= 10`, 'ops-comments.png', '查看'],
    ['举报处理', `document.querySelectorAll('.el-table__row').length >= 8`, 'ops-reports.png', '查看并处理'],
    ['系统公告', `document.querySelectorAll('.el-table__row').length >= 10`, 'ops-announcements.png', '查看'],
    ['首页轮播', `document.querySelectorAll('.el-table__row').length >= 8`, 'ops-banners.png', '查看'],
    ['敏感词', `document.querySelectorAll('.el-table__row').length >= 16`, 'ops-sensitive.png', '编辑'],
    ['数据字典', `document.querySelectorAll('.el-table__row').length >= 35`, 'ops-dicts.png', '编辑'],
    ['用户反馈', `document.querySelectorAll('.el-table__row').length >= 10`, 'ops-feedback.png', '查看/回复'],
    ['数据备份', `document.querySelectorAll('.el-table__row').length >= 3`, 'ops-backups.png', '查看'],
  ]) {
    await clickText('.el-tabs__item', tab)
    await sleep(700)
    await waitFor(countExpression, 12000, `${tab}数据`)
    tabChecks[tab] = await evaluate(`document.querySelectorAll('.el-table__row').length`)
    if (detailAction) {
      await clickAllText('.ops-tabs .el-table__row button', detailAction)
      await waitFor(`Array.from(document.querySelectorAll('.el-dialog')).some((el) => el.getClientRects().length)`, 10000, `${tab}详情`)
      await sleep(450)
      if (tab === '评论审核') {
        checks.commentDetail = await evaluate(`(() => { const d=Array.from(document.querySelectorAll('.el-dialog')).find((el)=>el.getClientRects().length); return d?.innerText.includes('跳转新闻详情定位评论') && d?.innerText.length > 100; })()`)
      }
      if (tab === '举报处理') {
        checks.reportDetail = await evaluate(`(() => { const d=Array.from(document.querySelectorAll('.el-dialog')).find((el)=>el.getClientRects().length); return { text: d?.innerText.includes('被举报对象'), hasContent: d?.querySelector('.full-text')?.textContent.length > 10 }; })()`)
        await screenshot('ops-report-detail.png')
      }
      if (tab === '用户反馈') {
        checks.feedbackDetail = await evaluate(`(() => { const d=Array.from(document.querySelectorAll('.el-dialog')).find((el)=>el.getClientRects().length); return { user: d?.innerText.includes('反馈人'), contact: d?.innerText.includes('联系方式'), full: d?.querySelector('.full-text')?.textContent.length > 10 }; })()`)
        await screenshot('ops-feedback-detail.png')
      }
      if (tab === '系统公告') {
        checks.announcementAdminPreview = await evaluate(`document.querySelectorAll('.announcement-body p').length >= 4`)
        await closeVisibleDialog()
      } else if (tab === '首页轮播') {
        checks.bannerPreview = await evaluate(`Boolean(document.querySelector('.banner-preview img'))`)
        await closeVisibleDialog()
      } else if (tab === '敏感词' || tab === '数据字典') {
        await closeVisibleDialog()
      } else if (tab === '数据备份') {
        checks.backupDetail = await evaluate(`Array.from(document.querySelectorAll('.el-dialog')).find((el)=>el.getClientRects().length)?.innerText.includes('备份路径')`)
        await closeVisibleDialog()
      } else if (tab === '评论审核') {
        await closeVisibleDialog()
      } else if (tab === '举报处理' || tab === '用户反馈') {
        await closeVisibleDialog()
      }
    }
    if (file) await screenshot(file)
  }
  checks.operationsTabs = tabChecks
  }

  // 9. AI 悬浮按钮拖动、刷新持久化与面板跟随
  if (!process.env.START_STAGE || process.env.START_STAGE === 'ops' || process.env.START_STAGE === 'ai') {
  await clearLogin()
  await goto('/', 900)
  await waitFor(`document.querySelector('.ai-chat-root .floating-btn')`, 12000, 'AI 悬浮按钮')
  const dragTo = async (targetX, targetY) => {
    await evaluate(`(() => { const btn = document.querySelector('.floating-btn'); const r = btn.getBoundingClientRect(); const cx = r.left + r.width/2, cy = r.top + r.height/2; btn.dispatchEvent(new PointerEvent('pointerdown', { bubbles:true, pointerId:21, button:0, clientX:cx, clientY:cy })); btn.dispatchEvent(new PointerEvent('pointermove', { bubbles:true, pointerId:21, buttons:1, clientX:cx + (${targetX} - r.left), clientY:cy + (${targetY} - r.top) })); btn.dispatchEvent(new PointerEvent('pointerup', { bubbles:true, pointerId:21, button:0, clientX:cx + (${targetX} - r.left), clientY:cy + (${targetY} - r.top) })); return true; })()`)
    await sleep(350)
  }
  await dragTo(8, 900)
  checks.aiDragLeftBottom = await evaluate(`(() => { const r = document.querySelector('.floating-btn').getBoundingClientRect(); return { x: Math.round(r.left), y: Math.round(r.top), saved: localStorage.getItem('ai_chat_button_position') }; })()`)
  await screenshot('ai-button-left-bottom.png')
  await goto('/', 900)
  await waitFor(`document.querySelector('.floating-btn')`, 12000, '刷新后 AI 按钮')
  checks.aiDragLeftAfterReload = await evaluate(`(() => { const r = document.querySelector('.floating-btn').getBoundingClientRect(); return { x: Math.round(r.left), y: Math.round(r.top) }; })()`)
  await dragTo(1400, 8)
  await goto('/', 900)
  await waitFor(`document.querySelector('.floating-btn')`, 12000, '右上角刷新后 AI 按钮')
  checks.aiDragRightTopAfterReload = await evaluate(`(() => { const r = document.querySelector('.floating-btn').getBoundingClientRect(); return { x: Math.round(r.left), y: Math.round(r.top), saved: localStorage.getItem('ai_chat_button_position') }; })()`)
  await screenshot('ai-button-right-top-refreshed.png')
  await evaluate(`(() => { const btn = document.querySelector('.floating-btn'); const r = btn.getBoundingClientRect(); btn.dispatchEvent(new PointerEvent('pointerdown', { bubbles:true, pointerId:22, button:0, clientX:r.left+20, clientY:r.top+20 })); btn.dispatchEvent(new PointerEvent('pointerup', { bubbles:true, pointerId:22, button:0, clientX:r.left+20, clientY:r.top+20 })); return true; })()`)
  await waitFor(`document.querySelector('.ai-panel')`, 10000, '拖动后单击打开面板')
  await sleep(500)
  checks.aiPanelNearButton = await evaluate(`(() => { const b=document.querySelector('.floating-btn').getBoundingClientRect(), p=document.querySelector('.ai-panel').getBoundingClientRect(); const gapX=Math.max(p.left-b.right,b.left-p.right,0), gapY=Math.max(p.top-b.bottom,b.top-p.bottom,0); return { open:true, inViewport:p.left>=0&&p.top>=0&&p.right<=innerWidth+1&&p.bottom<=innerHeight+1, gapX:Math.round(gapX), gapY:Math.round(gapY) }; })()`)
  await screenshot('ai-panel-follows-button.png')
  await evaluate(`document.querySelector('.head-actions .icon-btn:last-child')?.click(); true`)
  }

  // 10. 普通用户账号安全：先看概览、展开登录记录、弹框改密完整流程
  if (!process.env.START_STAGE || process.env.START_STAGE === 'security') {
  await loginAs('user')
  await goto('/profile', 800)
  await clickText('.profile-menu .el-menu-item', '账号安全')
  await waitFor(`document.querySelector('.security-overview') && document.querySelectorAll('.security-setting-row').length === 3`, 15000, '账号安全概览')
  checks.securityInitial = await evaluate(`({ overview: document.querySelector('.security-overview')?.innerText.replace(/\\s+/g,' '), rows: Array.from(document.querySelectorAll('.security-setting-row')).map((el)=>el.innerText.replace(/\\s+/g,' ')), hasInlinePasswordForm: Boolean(document.querySelector('section .password-form')) })`)
  await screenshot('security-user-overview.png')
  await clickRowButton('登录记录', '查看', '.security-setting-row')
  await waitFor(`document.querySelectorAll('.login-record-row').length > 0`, 12000, '登录记录展开')
  await sleep(500)
  checks.loginRecords = await evaluate(`({ count: document.querySelectorAll('.login-record-row').length, sample: document.querySelector('.login-record-row')?.innerText.replace(/\\s+/g,' ') })`)
  await screenshot('security-login-records.png')
  await clickRowButton('登录密码', '修改', '.security-setting-row')
  await waitFor(`document.querySelector('.password-form')`, 10000, '修改密码弹框')
  await sleep(450)
  await setInput('请输入当前登录密码', 'wrong-pass')
  await setInput('6-32 位，建议字母+数字组合', 'NewPass123!')
  await setInput('请再次输入新密码', 'NewPass456!')
  await waitFor(`document.body.innerText.includes('两次输入的新密码不一致') && document.body.innerText.includes('强')`, 5000, '强度与不一致提示')
  await sleep(250)
  checks.passwordDialog = await evaluate(`({ strength: document.querySelector('.password-strength .strength-head strong')?.textContent, mismatch: document.querySelector('.password-mismatch')?.textContent })`)
  await screenshot('security-password-dialog.png')
  await setInput('请输入当前登录密码', '123456')
  await setInput('请再次输入新密码', 'NewPass123!')
  await clickText('.el-dialog button', '确认修改')
  await waitFor(`!document.querySelector('.password-form') && document.querySelector('.security-overview')?.innerText.includes('高')`, 15000, '修改成功并更新概览')
  await sleep(500)
  checks.passwordChanged = await evaluate(`({ overview: document.querySelector('.security-overview')?.innerText.replace(/\\s+/g,' '), passwordRow: Array.from(document.querySelectorAll('.security-setting-row')).find((el)=>el.textContent.includes('登录密码'))?.innerText.replace(/\\s+/g,' ') })`)
  const profileCheck = await evaluate(`fetch('/api/profile', { headers:{ Authorization:'Bearer ' + localStorage.getItem('token') } }).then((r)=>r.json())`)
  const noticeCheck = await evaluate(`fetch('/api/notifications', { headers:{ Authorization:'Bearer ' + localStorage.getItem('token') } }).then((r)=>r.json())`)
  checks.passwordBackend = { time: profileCheck.result?.passwordUpdateTime, strength: profileCheck.result?.passwordStrength, level: profileCheck.result?.securityLevel, notification: noticeCheck.result?.list?.find((n)=>n.type==='PASSWORD_CHANGED')?.title || null }
  await screenshot('security-user-updated.png')
  }

  console.log('SUMMARY ' + JSON.stringify(checks))
} finally {
  try { ws.close() } catch {}
  try { chrome.kill() } catch {}
}
