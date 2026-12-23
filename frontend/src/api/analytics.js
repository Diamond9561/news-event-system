import request from '@/utils/request'

export function getAnalyticsOverview() {
  return request.get('/analytics')
}

export function recordAnalyticsExport(fileName) {
  return request.post('/analytics/export-record', { fileName })
}
