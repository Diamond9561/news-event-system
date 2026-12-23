import request from '@/utils/request'

export function getHomeOverview() {
  return request.get('/home/overview')
}
