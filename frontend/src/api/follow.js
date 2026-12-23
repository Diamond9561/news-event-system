import request from '@/utils/request'

export function getFollows() {
  return request.get('/follows')
}

export function checkFollow(targetType, targetId) {
  return request.get('/follows/check', { params: { targetType, targetId } })
}

export function addFollow(targetType, targetId, special = false) {
  return request.post('/follows', { targetType, targetId, special })
}

export function updateFollow(id, special) {
  return request.put(`/follows/${id}`, { special })
}

export function markFollowRead(id) {
  return request.put(`/follows/${id}/read`)
}

export function removeFollow(id) {
  return request.delete(`/follows/${id}`)
}
