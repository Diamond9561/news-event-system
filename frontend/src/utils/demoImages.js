export const FALLBACK_IMAGE = '/images/demo/fallback.svg'

export const DEMO_IMAGES = [
  { label: '海岸发射场火箭升空（示意图）', value: '/images/demo/hero-aerospace.webp' },
  { label: '高速列车驶过跨江大桥（示意图）', value: '/images/demo/hero-high-speed-rail.webp' },
  { label: '山地风电、光伏与绿色山谷（示意图）', value: '/images/demo/hero-green-ecology.webp' },
  { label: '科研人员、机器人与芯片实验室（示意图）', value: '/images/demo/hero-tech-innovation.webp' },
  { label: '北京城市街道与政府建筑（示意图）', value: '/images/demo/category-politics.webp' },
  { label: '港口集装箱与金融区夜景（示意图）', value: '/images/demo/category-economy.webp' },
  { label: '分类配图-文化（示意图）', value: '/images/demo/category-culture.webp' },
  { label: '梯田环绕的乡村与白墙民居（示意图）', value: '/images/demo/category-rural.webp' },
  { label: '分类配图-体育（示意图）', value: '/images/demo/category-sports.webp' },
  { label: '社区居民公共活动场景（示意图）', value: '/images/demo/category-livelihood.webp' },
  { label: '暴雨中的城市内涝与应急排险（示意图）', value: '/images/demo/category-climate.webp' },
  { label: '夕阳下远洋集装箱货轮（示意图）', value: '/images/demo/category-international-shipping.webp' },
]

export function imageFallback(event) {
  const target = event?.target
  if (target && !target.dataset.fallbackApplied) {
    target.dataset.fallbackApplied = '1'
    target.src = FALLBACK_IMAGE
  }
}
