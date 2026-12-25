import request from '@/utils/request'

export function getPendingList() {
  return request.get('/review/pending')
}

export function getReviewStats() {
  return request.get('/review/stats')
}

export function getMyReviewRecords() {
  return request.get('/review/my-records')
}

export function getMyReviewRecordsPage(params) {
  return request.get('/review/my-records/page', { params })
}

export function getRecheckList() {
  return request.get('/review/recheck')
}

export function approveNews(newsId, data) {
  return request.post(`/review/${newsId}/approve`, data || {})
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
