export const CATEGORY_THEMES = {
  news: { primary: '#1f5fa8', soft: '#e8f1fb', accent: '#3b82f6', label: '新闻资讯' },
  politics: { primary: '#c62828', soft: '#fff0ef', accent: '#ef4444', label: '时政' },
  diplomacy: { primary: '#9f1239', soft: '#fff1f4', accent: '#e11d48', label: '外交' },
  international: { primary: '#334155', soft: '#eef2f7', accent: '#64748b', label: '国际' },
  economy: { primary: '#d36b00', soft: '#fff5e8', accent: '#f59e0b', label: '经济' },
  technology: { primary: '#1d4ed8', soft: '#eef4ff', accent: '#3b82f6', label: '科技' },
  society: { primary: '#0f766e', soft: '#e9f8f5', accent: '#14b8a6', label: '社会' },
  culture: { primary: '#7e22ce', soft: '#f7efff', accent: '#a855f7', label: '文化' },
  sports: { primary: '#0e7490', soft: '#e7f8fb', accent: '#06b6d4', label: '体育' },
  ecology: { primary: '#2f855a', soft: '#ebf8f1', accent: '#22c55e', label: '生态' },
}

export function categoryTheme(code) {
  return CATEGORY_THEMES[code] || CATEGORY_THEMES.news
}

export function formatCompact(value) {
  const number = Number(value) || 0
  if (number >= 10000) return `${(number / 10000).toFixed(number >= 100000 ? 0 : 1)}万`
  return String(number)
}

export function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}
