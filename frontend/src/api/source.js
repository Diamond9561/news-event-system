import request from '@/utils/request'

export function getSourceList(params) {
  return request.get('/sources', { params })
}

export function createSource(data) {
  return request.post('/sources', data)
}

export function updateSource(id, data) {
  return request.put(`/sources/${id}`, data)
}

export function deleteSource(id) {
  return request.delete(`/sources/${id}`)
}
