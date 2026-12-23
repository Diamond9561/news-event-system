import request from '@/utils/request'

export function getEventList(params) {
  return request.get('/events', { params })
}

export function getEventDetail(id) {
  return request.get(`/events/${id}`)
}

export function createEvent(data) {
  return request.post('/events', data)
}

export function updateEvent(id, data) {
  return request.put(`/events/${id}`, data)
}

export function deleteEvent(id) {
  return request.delete(`/events/${id}`)
}