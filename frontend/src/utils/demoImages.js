export const FALLBACK_IMAGE = '/images/demo/fallback.svg'

export const DEMO_IMAGES = [
  { label: '首页轮播-航天（示意图）', value: '/images/demo/hero-aerospace.webp' },
  { label: '首页轮播-高铁（示意图）', value: '/images/demo/hero-high-speed-rail.webp' },
  { label: '首页轮播-生态（示意图）', value: '/images/demo/hero-green-ecology.webp' },
  { label: '首页轮播-科技（示意图）', value: '/images/demo/hero-tech-innovation.webp' },
  { label: '分类配图-时政（示意图）', value: '/images/demo/category-politics.webp' },
  { label: '分类配图-经济（示意图）', value: '/images/demo/category-economy.webp' },
  { label: '分类配图-文化（示意图）', value: '/images/demo/category-culture.webp' },
  { label: '分类配图-乡村振兴（示意图）', value: '/images/demo/category-rural.webp' },
  { label: '分类配图-体育（示意图）', value: '/images/demo/category-sports.webp' },
  { label: '分类配图-民生（示意图）', value: '/images/demo/category-livelihood.webp' },
  { label: '分类配图-气候（示意图）', value: '/images/demo/category-climate.webp' },
  { label: '分类配图-国际航运（示意图）', value: '/images/demo/category-international-shipping.webp' },
]

export function imageFallback(event) {
  const target = event?.target
  if (target && !target.dataset.fallbackApplied) {
    target.dataset.fallbackApplied = '1'
    target.src = FALLBACK_IMAGE
  }
}
