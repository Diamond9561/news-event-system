import request from '@/utils/request'

export function getCategoryList(params) {
  return request.get('/categories', { params })
}

export function getCategoryTheme(id) {
  return request.get(`/categories/${id}/theme`)
}

export function createCategory(data) {
  return request.post('/categories', data)
}

export function updateCategory(id, data) {
  return request.put(`/categories/${id}`, data)
}

export function deleteCategory(id) {
  return request.delete(`/categories/${id}`)
}
