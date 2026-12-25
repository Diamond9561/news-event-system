export const FALLBACK_IMAGE = '/images/demo/fallback.svg'

export const DEMO_IMAGES = [
  { label: '300毫米集成电路晶圆（示意图）', value: '/images/demo/news-165.webp' },
  { label: '天然气处理与储运设施（示意图）', value: '/images/demo/news-166.webp' },
  { label: '高压输电铁塔与线路（示意图）', value: '/images/demo/news-167.webp' },
  { label: '农田水系与生态沟渠（示意图）', value: '/images/demo/news-168.webp' },
  { label: '智能制造实验室（示意图）', value: '/images/demo/news-169.webp' },
  { label: '洁净室晶圆生产设备（示意图）', value: '/images/demo/news-172.webp' },
  { label: '山地风电与光伏电站（示意图）', value: '/images/demo/news-174.webp' },
  { label: '中国空间站在轨飞行（示意图）', value: '/images/demo/news-176.webp' },
  { label: '粮食与农产品展示（示意图）', value: '/images/demo/news-181.webp' },
  { label: '风电场与光伏电站（示意图）', value: '/images/demo/news-190.webp' },
  { label: '乡村屋顶与庭院光伏（示意图）', value: '/images/demo/news-191.webp' },
  { label: '农田灌溉渠系（示意图）', value: '/images/demo/news-195.webp' },
]

export function imageFallback(event) {
  const target = event?.target
  if (target && !target.dataset.fallbackApplied) {
    target.dataset.fallbackApplied = '1'
    target.src = FALLBACK_IMAGE
  }
}
