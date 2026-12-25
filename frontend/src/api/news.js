import request from '@/utils/request'

export function getNewsPage(params) {
  return request.get('/news', { params })
}

export function getNewsDetail(id) {
  return request.get(`/news/${id}`)
}

export function createNews(data) {
  return request.post('/news', data)
}

export function updateNews(id, data) {
  return request.put(`/news/${id}`, data)
}

export function submitNews(id) {
  return request.post(`/news/${id}/submit`)
}

export function deleteNews(id) {
  return request.delete(`/news/${id}`)
}
