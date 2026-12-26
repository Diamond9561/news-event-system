export const FALLBACK_IMAGE = '/images/demo/fallback.svg'
export const IMAGE_ASSET_VERSION = '20261226-topic-audit-1'

export function versionedImage(source) {
  const path = source || FALLBACK_IMAGE
  if (/^(data:|blob:)/i.test(path) || /[?&]v=/.test(path)) return path
  return `${path}${path.includes('?') ? '&' : '?'}v=${IMAGE_ASSET_VERSION}`
}

export const DEMO_IMAGES = [
  { label: '集成电路芯片特写', value: '/images/demo/news-165.webp' },
  { label: '傍晚的天然气处理与储运设施', value: '/images/demo/news-166.webp' },
  { label: '蓝天下的电力线路与电杆', value: '/images/demo/news-167.webp' },
  { label: '农田水系与生态沟渠', value: '/images/demo/news-168.webp' },
  { label: '机器人与智能制造实验室', value: '/images/demo/news-169.webp' },
  { label: '洁净室内技术人员操作设备', value: '/images/demo/news-172.webp' },
  { label: '山地风力发电机组', value: '/images/demo/news-174.webp' },
  { label: '空间站在轨飞行', value: '/images/demo/news-176.webp' },
  { label: '粮食品类与粮食展示场景', value: '/images/demo/news-181.webp' },
  { label: '风电场与光伏电站', value: '/images/demo/news-190.webp' },
  { label: '乡村屋顶与庭院光伏', value: '/images/demo/news-191.webp' },
  { label: '农田灌溉渠系与耕地', value: '/images/demo/news-195.webp' },
]

export function imageFallback(event) {
  const target = event?.target
  if (target && !target.dataset.fallbackApplied) {
    target.dataset.fallbackApplied = '1'
    target.src = versionedImage(FALLBACK_IMAGE)
  }
}
