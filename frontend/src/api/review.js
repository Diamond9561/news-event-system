import request from '@/utils/request'

export function getPendingList() {
  return request.get('/review/pending')
}

export function approveNews(newsId) {
  return request.post(`/review/${newsId}/approve`)
}

export function rejectNews(newsId, data) {
  return request.post(`/review/${newsId}/reject`, data)
}

export function offlineNews(newsId, data) {
  return request.post(`/review/${newsId}/offline`, data || {})
}

export function getReviewRecords(newsId) {
  return request.get(`/review/records/${newsId}`)
}