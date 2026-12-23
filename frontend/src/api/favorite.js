import request from '@/utils/request'

export function addFavorite(eventId) {
  return request.post(`/favorites/${eventId}`)
}

export function removeFavorite(eventId) {
  return request.delete(`/favorites/${eventId}`)
}

export function getMyFavorites() {
  return request.get('/favorites/my')
}

export function checkFavorite(eventId) {
  return request.get(`/favorites/check/${eventId}`)
}