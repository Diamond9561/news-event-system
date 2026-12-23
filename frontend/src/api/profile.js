import request from '@/utils/request'

export function getProfile() {
  return request.get('/profile')
}

export function updateProfile(data) {
  return request.put('/profile', data)
}

export function changePassword(data) {
  return request.put('/profile/password', data)
}

export function getLoginRecords() {
  return request.get('/profile/logins')
}

export function getViewHistory() {
  return request.get('/profile/history')
}

export function clearViewHistory() {
  return request.delete('/profile/history')
}

export function getAdminOverview() {
  return request.get('/profile/admin/overview')
}

export function getAnalystStats() {
  return request.get('/profile/analyst/stats')
}
