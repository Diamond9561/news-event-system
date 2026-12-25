export const EVENT_STATUS_OPTIONS = [
  { value: 'tracking', label: '追踪中', tagType: 'success' },
  { value: 'phase_completed', label: '阶段性完成', tagType: 'primary' },
  { value: 'ended', label: '已结束', tagType: 'info' },
  { value: 'paused', label: '暂停追踪', tagType: 'warning' },
]

export function eventStatusMeta(status) {
  return EVENT_STATUS_OPTIONS.find((item) => item.value === status)
    || { value: status || 'tracking', label: status || '追踪中', tagType: 'info' }
}

export function eventStatusText(status) {
  return eventStatusMeta(status).label
}
