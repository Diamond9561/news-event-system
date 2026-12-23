import request from '@/utils/request'

export function getAnalyticsOverview() {
  return request.get('/analytics')
}
