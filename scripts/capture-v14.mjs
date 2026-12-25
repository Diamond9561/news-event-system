import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const BASE = 'http://localhost:18080'
const CHROME = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const PORT = 9333
const ROOT = process.cwd()
const V14_DIR = path.join(ROOT, 'docs', 'screenshots', 'v14')
const AI_DIR = path.join(ROOT, 'docs', 'screenshots', 'ai')
const PROFILE_DIR = path.join(ROOT, 'tmp', 'chrome-v14')

await fs.mkdir(V14_DIR, { recursive: true })
await fs.mkdir(AI_DIR, { recursive: true })
await fs.rm(PROFILE_DIR, { recursive: true, force: true })
await fs.mkdir(PROFILE_DIR, { recursive: true })

const chrome = spawn(CHROME, [
  '--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${PROFILE_DIR}`,
  '--disable-gpu', '--hide-scrollbars', '--no-first-run', '--no-default-browser-check',
  '--disable-background-networking', '--window-size=1920,1080', 'about:blank',
], { stdio: 'ignore' })

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function waitJson(url, timeout = 15000) {
  const start = Date.now()
  while (Date.now() - start < timeout) {
    try {
      const res = await fetch(url)
      if (res.ok) return res.json()
    } catch {}
    await sleep(200)
  }
  throw new Error(`Chrome DevTools 未就绪：${url}`)
}

const targets = await waitJson(`http://127.0.0.1:${PORT}/json/list`)
const target = targets.find((item) => item.type === 'page') || targets[0]
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((resolve, reject) => {
  ws.addEventListener('open', resolve, { once: true })
  ws.addEventListener('error', reject, { once: true })
})

let commandId = 0
const pending = new Map()
ws.addEventListener('message', (event) => {
  const message = JSON.parse(event.data)
  if (!message.id) return
  const entry = pending.get(message.id)
  if (!entry) return
  pending.delete(message.id)
  if (message.error) entry.reject(new Error(`${message.error.message} (${entry.method})`))
  else entry.resolve(message.result)
})

function send(method, params = {}) {
  const id = ++commandId
  return new Promise((resolve, reject) => {
    pending.set(id, { resolve, reject, method })
    ws.send(JSON.stringify({ id, method, params }))
  })
}

async function evaluate(expression) {
  const result = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
  if (result.exceptionDetails) throw new Error(result.exceptionDetails.text || '页面脚本执行失败')
  return result.result?.value
}

async function setViewport(width, height) {
  await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false })
}

async function goto(url, waitMs = 900) {
  await send('Page.navigate', { url: `${BASE}${url}` })
  const start = Date.now()
  while (Date.now() - start < 15000) {
    try {
      if (await evaluate('document.readyState') === 'complete') break
    } catch {}
    await sleep(120)
  }
  await sleep(waitMs)
}

async function waitFor(expression, timeout = 12000, label = expression) {
  const start = Date.now()
  while (Date.now() - start < timeout) {
    try {
      if (await evaluate(`Boolean(${expression})`)) return true
    } catch {}
    await sleep(150)
  }
  throw new Error(`等待页面元素超时：${label}`)
}

async function clickText(selector, text, index = 0) {
  const code = `(() => { const nodes = Array.from(document.querySelectorAll(${JSON.stringify(selector)})); const matched = nodes.filter((el) => (el.textContent || '').includes(${JSON.stringify(text)})); const el = matched[${index}]; if (!el) return false; el.click(); return true; })()`
  const clicked = await evaluate(code)
  if (!clicked) throw new Error(`未找到可点击元素：${selector} / ${text}`)
}

async function screenshot(relativePath, fullPage = false) {
  const file = path.join(ROOT, relativePath)
  await fs.mkdir(path.dirname(file), { recursive: true })
  if (fullPage) {
    await evaluate('window.scrollTo(0, 0); true')
    await sleep(180)
  }
  let params = { format: 'png', fromSurface: true, captureBeyondViewport: fullPage }
  if (fullPage) {
    const metrics = await send('Page.getLayoutMetrics')
    const size = metrics.cssContentSize || metrics.contentSize
    params.clip = { x: 0, y: 0, width: Math.ceil(size.width), height: Math.ceil(size.height), scale: 1 }
  }
  const shot = await send('Page.captureScreenshot', params)
  await fs.writeFile(file, Buffer.from(shot.data, 'base64'))
  const stat = await fs.stat(file)
  console.log(`saved ${relativePath} (${stat.size} bytes)`)
}

async function loginAs(username) {
  const response = await fetch(`${BASE}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password: '123456' }),
  })
  if (!response.ok) throw new Error(`登录失败：${username}`)
  const payload = await response.json()
  const data = payload.result
  const info = { id: data.id, username: data.username, realName: data.realName, roleCode: data.roleCode }
  await evaluate(`localStorage.setItem('token', ${JSON.stringify(data.token)}); localStorage.setItem('userInfo', ${JSON.stringify(JSON.stringify(info))}); true`)
  return { token: data.token, info }
}

async function clearLogin() {
  try { await evaluate('localStorage.removeItem("token"); localStorage.removeItem("userInfo"); true') } catch {}
}

async function apiGet(pathname, token) {
  const response = await fetch(`${BASE}/api${pathname}`, { headers: { Authorization: `Bearer ${token}` } })
  if (!response.ok) throw new Error(`API ${pathname} -> ${response.status}`)
  return (await response.json()).result
}

try {
  await send('Page.enable')
  await send('Runtime.enable')
  await send('Network.enable')

  await setViewport(1920, 1080)
  await goto('/')
  await clearLogin()
  await goto('/', 1200)
  await waitFor(`document.querySelector('.hero-layout') && document.querySelectorAll('.headline-item').length >= 8`, 15000, '首页轮播')
  await screenshot('docs/screenshots/v14/v14-nav-1920.png')
  await screenshot('docs/screenshots/v14/v14-home.png', true)

  await setViewport(1366, 900)
  await goto('/', 1200)
  await waitFor(`document.querySelector('.hero-layout') && document.querySelector('.top-bar')`, 15000, '1366 首页导航')
  await screenshot('docs/screenshots/v14/v14-nav-1366.png')

  await setViewport(1920, 1080)
  await goto('/category/9', 1100)
  await waitFor(`document.querySelector('.lead-story')`, 15000, '生态分类页')
  await screenshot('docs/screenshots/v14/v14-category-ecology.png', true)

  await goto('/news/82', 1000)
  await waitFor(`document.querySelector('.article-card') && document.querySelector('.comment-section')`, 15000, '新闻详情页')
  await screenshot('docs/screenshots/v14/v14-news-detail.png', true)

  await goto('/events/4', 1000)
  await waitFor(`document.querySelector('.event-hero') && document.querySelector('.timeline-panel')`, 15000, '事件详情页')
  await screenshot('docs/screenshots/v14/v14-event-detail.png', true)

  const analyst = await loginAs('analyst')
  await goto('/admin/analytics', 1600)
  await waitFor(`document.querySelector('.geo-board') && document.querySelectorAll('canvas').length >= 4`, 18000, '研判分析大屏')
  await sleep(900)
  await screenshot('docs/screenshots/v14/v14-analytics.png', true)

  await setViewport(1440, 1000)
  const editor = await loginAs('editor')
  const drafts = await apiGet('/news?status=draft&pageSize=10', editor.token)
  const draftId = drafts.records[0].id
  await goto(`/admin/news?edit=${draftId}`, 1000)
  await waitFor(`document.body.innerText.includes('AI 编辑助手') && document.querySelector('.el-dialog')`, 15000, '编辑页 AI 工具')
  await clickText('button', 'AI 生成摘要')
  await waitFor(`document.querySelector('.ai-mode') && Array.from(document.querySelectorAll('textarea')).some((el) => (el.placeholder || '').includes('请输入摘要') && el.value.trim().length > 20)`, 15000, 'AI 摘要生成')
  await sleep(400)
  await clickText('button', 'AI 提取要点')
  await waitFor(`Array.from(document.querySelectorAll('textarea')).some((el) => (el.placeholder || '').includes('每行一条要点') && el.value.trim().length > 10)`, 15000, 'AI 要点生成')
  await sleep(400)
  await screenshot('docs/screenshots/ai/ai-01-summary-keypoints.png')
  await clickText('button', 'AI 智能分类与标签推荐')
  await waitFor(`document.querySelector('.ai-recommend-box')`, 15000, 'AI 分类标签推荐')
  await sleep(450)
  await screenshot('docs/screenshots/ai/ai-02-category-tags.png')

  const reviewer = await loginAs('reviewer')
  const pending = await apiGet('/news?status=pending&pageSize=10', reviewer.token)
  const pendingId = pending.records[0].id
  await setViewport(1440, 1300)
  await goto(`/admin/review?newsId=${pendingId}`, 1000)
  await waitFor(`document.querySelector('.ai-review-box') && document.querySelector('.el-drawer')`, 15000, '审核页 AI 辅助区')
  await clickText('.ai-review-box button', 'AI 生成建议')
  await waitFor(`document.querySelector('.ai-review-meta') && document.querySelector('.ai-adopt-row')`, 15000, 'AI 审核结果')
  await sleep(350)
  await screenshot('docs/screenshots/ai/ai-03-review-assist.png')

  await loginAs('analyst')
  await setViewport(1440, 1000)
  await goto('/events/4', 900)
  await waitFor(`document.querySelector('.event-hero')`, 12000, '分析员事件页')
  await clickText('button', 'AI 研判报告')
  await waitFor(`document.querySelector('.ai-report-panel') && document.querySelectorAll('.report-sections article').length === 5`, 20000, 'AI 研判报告')
  await sleep(500)
  await screenshot('docs/screenshots/ai/ai-04-event-report.png', true)

  await loginAs('user')
  await setViewport(1440, 1100)
  await goto('/', 1000)
  await waitFor(`document.querySelector('.ai-chat-root .floating-btn')`, 12000, 'AI 助手悬浮按钮')
  await clickText('.floating-btn', 'AI 问答')
  await waitFor(`document.querySelector('.ai-panel') && document.querySelectorAll('.quick-chips button').length >= 3`, 10000, 'AI 问答面板')
  await clickText('.quick-chips button', '看看当前新闻热度排行')
  await waitFor(`document.querySelector('.message-actions') && !document.querySelector('.typing-cursor')`, 40000, 'AI 流式回答完成')
  await sleep(500)
  await screenshot('docs/screenshots/ai/ai-05-chat-assistant.png')

  await goto('/profile', 900)
  await waitFor(`document.querySelector('.profile-menu')`, 15000, '个人中心')
  await clickText('.profile-menu .el-menu-item', '积分与等级')
  await waitFor(`document.querySelector('.points-hero')`, 15000, '积分等级板块')
  await sleep(450)
  await screenshot('docs/screenshots/v14/v14-profile-points.png', true)

  await loginAs('admin')
  await setViewport(1920, 1080)
  await goto('/admin/ai-stats', 1600)
  await waitFor(`document.querySelectorAll('canvas').length >= 2 && document.querySelector('.metric-card')`, 18000, 'AI 调用统计')
  await sleep(700)
  await screenshot('docs/screenshots/v14/v14-admin-ai-stats.png', true)

  await goto('/admin/operations', 1000)
  await waitFor(`document.querySelector('.ops-tabs')`, 15000, '运营管理')
  await screenshot('docs/screenshots/v14/v14-admin-operations.png', true)

  await goto('/admin/access', 1300)
  await waitFor(`document.querySelector('.menu-tree') && document.querySelectorAll('.el-table__row').length > 2`, 18000, '菜单与权限')
  await screenshot('docs/screenshots/v14/v14-admin-access.png', true)

  console.log('全部截图完成')
} finally {
  try { ws.close() } catch {}
  try { chrome.kill() } catch {}
}
