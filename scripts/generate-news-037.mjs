import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'

const chromePath = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
const port = 9334
const root = process.cwd()
const targetFile = path.join(root, 'frontend', 'public', 'images', 'demo', 'news-037.webp')
const profile = path.join(root, 'tmp', 'chrome-news-037')
await fs.rm(profile, { recursive: true, force: true })
await fs.mkdir(profile, { recursive: true })

const chrome = spawn(chromePath, [
  '--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${profile}`,
  '--disable-gpu', '--no-first-run', 'about:blank',
], { stdio: 'ignore' })

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
async function waitTargets() {
  for (let i = 0; i < 60; i++) {
    try {
      const res = await fetch(`http://127.0.0.1:${port}/json/list`)
      if (res.ok) return res.json()
    } catch {}
    await sleep(200)
  }
  throw new Error('Chrome DevTools 启动超时')
}

const targets = await waitTargets()
const target = targets.find((item) => item.type === 'page') || targets[0]
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((resolve, reject) => {
  ws.addEventListener('open', resolve, { once: true })
  ws.addEventListener('error', reject, { once: true })
})

let id = 0
const pending = new Map()
ws.addEventListener('message', (event) => {
  const msg = JSON.parse(event.data)
  if (!msg.id) return
  const p = pending.get(msg.id)
  if (!p) return
  pending.delete(msg.id)
  msg.error ? p.reject(new Error(msg.error.message)) : p.resolve(msg.result)
})
function send(method, params = {}) {
  const current = ++id
  return new Promise((resolve, reject) => {
    pending.set(current, { resolve, reject })
    ws.send(JSON.stringify({ id: current, method, params }))
  })
}

try {
  await send('Runtime.enable')
  const drawing = String.raw`(() => {
    const c = document.createElement('canvas')
    c.width = 1280
    c.height = 720
    const g = c.getContext('2d')

    // 天空与远景
    const sky = g.createLinearGradient(0, 0, 0, 360)
    sky.addColorStop(0, '#6f9fca')
    sky.addColorStop(.52, '#b9d5e7')
    sky.addColorStop(1, '#f5dfb4')
    g.fillStyle = sky
    g.fillRect(0, 0, 1280, 380)

    const sun = g.createRadialGradient(1020, 105, 5, 1020, 105, 190)
    sun.addColorStop(0, 'rgba(255,250,218,.98)')
    sun.addColorStop(.18, 'rgba(255,230,165,.72)')
    sun.addColorStop(1, 'rgba(255,221,150,0)')
    g.fillStyle = sun
    g.fillRect(790, 0, 470, 360)

    // 云层
    function cloud(cx, cy, scale, alpha) {
      g.save(); g.globalAlpha = alpha; g.fillStyle = '#eef5f7'
      for (let i = 0; i < 9; i++) {
        g.beginPath()
        g.ellipse(cx + (i - 4) * 32 * scale, cy + Math.sin(i * 1.8) * 11 * scale, 55 * scale, 24 * scale, 0, 0, Math.PI * 2)
        g.fill()
      }
      g.restore()
    }
    cloud(190, 95, 1.25, .68)
    cloud(520, 125, .82, .5)
    cloud(780, 72, .72, .42)

    // 远山与树线
    g.fillStyle = '#7e9ca4'
    g.beginPath(); g.moveTo(0, 300)
    for (let x = 0; x <= 1280; x += 32) g.lineTo(x, 284 + Math.sin(x * .014) * 18 + Math.sin(x * .031) * 8)
    g.lineTo(1280, 370); g.lineTo(0, 370); g.closePath(); g.fill()
    g.fillStyle = '#55756a'
    g.beginPath(); g.moveTo(0, 323)
    for (let x = 0; x <= 1280; x += 12) g.lineTo(x, 321 + Math.sin(x * .09) * 5 + Math.sin(x * .23) * 3)
    g.lineTo(1280, 378); g.lineTo(0, 378); g.closePath(); g.fill()

    // 夕阳下的农田底色
    const field = g.createLinearGradient(0, 340, 0, 720)
    field.addColorStop(0, '#9daf5d')
    field.addColorStop(.42, '#6e9b48')
    field.addColorStop(1, '#41733a')
    g.fillStyle = field
    g.fillRect(0, 342, 1280, 400)

    // 透视农田垄行
    const vx = 660, vy = 335
    for (let i = -24; i <= 28; i++) {
      const bottomX = vx + i * 78
      g.strokeStyle = i % 2 ? 'rgba(40,87,37,.52)' : 'rgba(176,199,91,.35)'
      g.lineWidth = Math.max(3, 15 - Math.abs(i) * .22)
      g.beginPath(); g.moveTo(vx + i * 5, vy); g.lineTo(bottomX, 735); g.stroke()
    }

    // 作物行列
    for (let i = -12; i <= 15; i++) {
      for (let j = 0; j < 20; j++) {
        const t = Math.pow(j / 19, 1.65)
        const y = 355 + t * 365
        const x = vx + (i * 42) * (.12 + t * 2.5)
        const h = 3 + t * 16
        g.strokeStyle = 'rgba(26,92,45,.52)'
        g.lineWidth = .8 + t * 1.2
        g.beginPath(); g.moveTo(x, y); g.lineTo(x - h * .22, y - h); g.stroke()
        g.beginPath(); g.moveTo(x, y); g.lineTo(x + h * .25, y - h * .92); g.stroke()
      }
    }

    // 远处农舍与树
    g.fillStyle = '#e9d7b0'; g.fillRect(928, 321, 104, 46)
    g.fillStyle = '#8e4938'; g.beginPath(); g.moveTo(914, 322); g.lineTo(980, 287); g.lineTo(1046, 322); g.closePath(); g.fill()
    g.fillStyle = '#4f6f48'; g.beginPath(); g.arc(1110, 321, 35, 0, Math.PI * 2); g.arc(1138, 326, 29, 0, Math.PI * 2); g.fill()

    // 中心支轴喷灌机（斜向透视）
    const p0 = { x: 96, y: 437 }, p1 = { x: 1208, y: 287 }
    g.save()
    g.shadowColor = 'rgba(30,44,34,.3)'; g.shadowBlur = 7; g.shadowOffsetY = 6

    // 车轮塔架
    const towers = [.06, .22, .39, .56, .73, .9]
    towers.forEach((t, index) => {
      const x = p0.x + (p1.x - p0.x) * t
      const y = p0.y + (p1.y - p0.y) * t
      const scale = .72 + t * .62
      g.strokeStyle = '#6c7c81'; g.lineWidth = 7 * scale; g.lineCap = 'round'
      g.beginPath(); g.moveTo(x, y); g.lineTo(x - 20 * scale, y + 103 * scale); g.moveTo(x, y); g.lineTo(x + 22 * scale, y + 103 * scale); g.stroke()
      g.strokeStyle = 'rgba(210,225,226,.8)'; g.lineWidth = 2 * scale
      for (let k = 0; k < 4; k++) {
        const yy = y + k * 25 * scale
        g.beginPath(); g.moveTo(x - k * 5 * scale, yy); g.lineTo(x + 22 * scale - k * 4 * scale, yy + 16 * scale); g.stroke()
      }
      g.fillStyle = '#202b2e'; g.beginPath(); g.ellipse(x - 21 * scale, y + 104 * scale, 17 * scale, 30 * scale, -.08, 0, Math.PI * 2); g.fill()
      g.fillStyle = '#66777b'; g.beginPath(); g.arc(x - 21 * scale, y + 104 * scale, 7 * scale, 0, Math.PI * 2); g.fill()
    })

    // 主输水管和三角桁架
    g.strokeStyle = '#aebdc0'; g.lineWidth = 17; g.beginPath(); g.moveTo(p0.x, p0.y); g.lineTo(p1.x, p1.y); g.stroke()
    g.strokeStyle = '#e4eded'; g.lineWidth = 5; g.beginPath(); g.moveTo(p0.x, p0.y - 5); g.lineTo(p1.x, p1.y - 3); g.stroke()
    g.strokeStyle = 'rgba(95,113,118,.86)'; g.lineWidth = 2
    for (let i = 0; i < 48; i++) {
      const t1 = i / 48, t2 = (i + 1) / 48
      const x1 = p0.x + (p1.x - p0.x) * t1, y1 = p0.y + (p1.y - p0.y) * t1
      const x2 = p0.x + (p1.x - p0.x) * t2, y2 = p0.y + (p1.y - p0.y) * t2
      g.beginPath(); g.moveTo(x1, y1 - 14); g.lineTo(x2, y2 + 13); g.moveTo(x1, y1 + 13); g.lineTo(x2, y2 - 14); g.stroke()
    }
    g.restore()

    // 喷灌水雾
    g.save()
    g.globalCompositeOperation = 'screen'
    const mist = g.createLinearGradient(300, 300, 760, 620)
    mist.addColorStop(0, 'rgba(225,247,255,.26)'); mist.addColorStop(.45, 'rgba(205,241,255,.42)'); mist.addColorStop(1, 'rgba(225,247,255,0)')
    g.fillStyle = mist
    g.beginPath(); g.moveTo(242, 379); g.quadraticCurveTo(430, 535, 768, 564); g.lineTo(1225, 482); g.quadraticCurveTo(760, 404, 242, 379); g.fill()
    for (let i = 0; i < 220; i++) {
      const t = i / 219
      const x = 190 + t * 970
      const y = 390 - t * 102 + 34 + Math.sin(i * 2.3) * 18
      const dropY = y + 20 + (i % 7) * 12
      g.fillStyle = 'rgba(225,249,255,.44)'
      g.beginPath(); g.arc(x, dropY, .8 + (i % 3) * .55, 0, Math.PI * 2); g.fill()
      if (i % 3 === 0) {
        g.strokeStyle = 'rgba(224,247,255,.22)'; g.lineWidth = 1
        g.beginPath(); g.moveTo(x, y + 8); g.quadraticCurveTo(x + 15, y + 28, x + 3, y + 48 + (i % 4) * 8); g.stroke()
      }
    }
    g.restore()

    // 前景滴灌管带与滴头
    for (let row = 0; row < 5; row++) {
      const yBase = 548 + row * 35
      g.strokeStyle = row % 2 ? 'rgba(38,42,42,.9)' : 'rgba(25,43,47,.9)'
      g.lineWidth = 5 - row * .35
      g.beginPath(); g.moveTo(0, yBase + 5); g.bezierCurveTo(300, yBase - 9, 780, yBase + 12, 1280, yBase - 15); g.stroke()
      g.strokeStyle = 'rgba(170,213,216,.55)'; g.lineWidth = 1.2
      g.beginPath(); g.moveTo(0, yBase + 3); g.bezierCurveTo(300, yBase - 11, 780, yBase + 10, 1280, yBase - 17); g.stroke()
      for (let x = 45 + row * 21; x < 1280; x += 96 + row * 11) {
        const y = yBase + Math.sin(x * .006 + row) * 4
        g.fillStyle = '#eafcff'; g.beginPath(); g.arc(x, y + 2, 2.6, 0, Math.PI * 2); g.fill()
        const glint = g.createRadialGradient(x, y + 5, 0, x, y + 5, 17)
        glint.addColorStop(0, 'rgba(225,250,255,.72)'); glint.addColorStop(1, 'rgba(225,250,255,0)')
        g.fillStyle = glint; g.beginPath(); g.arc(x, y + 6, 17, 0, Math.PI * 2); g.fill()
      }
    }

    // 画面前景水滴与光晕
    for (let i = 0; i < 80; i++) {
      const x = (i * 173 + 39) % 1280, y = 470 + (i * 71) % 230
      g.fillStyle = 'rgba(220,248,255,' + (.12 + (i % 5) * .04) + ')'
      g.beginPath(); g.ellipse(x, y, 1.1 + (i % 3) * .7, 3.6 + (i % 4), -.25, 0, Math.PI * 2); g.fill()
    }

    // 轻微暗角，增强画面层次
    const vignette = g.createRadialGradient(640, 380, 250, 640, 380, 760)
    vignette.addColorStop(.55, 'rgba(4,20,22,0)'); vignette.addColorStop(1, 'rgba(4,20,22,.34)')
    g.fillStyle = vignette; g.fillRect(0, 0, 1280, 720)

    return c.toDataURL('image/webp', .92)
  })()`

  const result = await send('Runtime.evaluate', { expression: drawing, returnByValue: true })
  if (result.exceptionDetails) throw new Error(result.exceptionDetails.text || '绘图失败')
  const dataUrl = result.result.value
  const base64 = dataUrl.split(',')[1]
  await fs.mkdir(path.dirname(targetFile), { recursive: true })
  await fs.writeFile(targetFile, Buffer.from(base64, 'base64'))
  console.log(`saved ${targetFile}`)
} finally {
  try { ws.close() } catch {}
  try { chrome.kill() } catch {}
}
