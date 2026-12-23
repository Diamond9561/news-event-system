import request from '@/utils/request'

export function getProfile() {
  return request.get('/profile')
}
