import request from '@/utils/request'

export function getComments(newsId) {
  return request.get(`/v14/news/${newsId}/comments`)
}
export function createComment(newsId, data) {
  return request.post(`/v14/news/${newsId}/comments`, data)
}
export function deleteComment(id) {
  return request.delete(`/v14/comments/${id}`)
}
export function getMyComments() {
  return request.get('/v14/comments/mine')
}
export function getManageComments(params) {
  return request.get('/v14/comments/manage', { params })
}
export function auditComment(id, auditStatus) {
  return request.put(`/v14/comments/${id}/audit`, { auditStatus })
}

export function getLikeState(targetType, targetId) {
  return request.get('/v14/likes', { params: { targetType, targetId } })
}
export function toggleLike(data) {
  return request.post('/v14/likes/toggle', data)
}

export function getEventTimeline(eventId) {
  return request.get(`/v14/events/${eventId}/timeline`)
}
export function getEventParticipants(eventId) {
  return request.get(`/v14/events/${eventId}/participants`)
}

export function getAnnouncements(limit = 6) {
  return request.get('/v14/announcements', { params: { limit } })
}
export function getManageAnnouncements() {
  return request.get('/v14/announcements/manage')
}
export function saveAnnouncement(id, data) {
  return id
    ? request.put(`/v14/announcements/${id}`, data)
    : request.post('/v14/announcements', data)
}
export function deleteAnnouncement(id) {
  return request.delete(`/v14/announcements/${id}`)
}

export function submitFeedback(data) {
  return request.post('/v14/feedback', data)
}
export function getMyFeedback() {
  return request.get('/v14/feedback/mine')
}
export function getManageFeedback() {
  return request.get('/v14/feedback/manage')
}
export function replyFeedback(id, data) {
  return request.put(`/v14/feedback/${id}/reply`, data)
}

export function getDicts(type) {
  return request.get('/v14/dicts', { params: type ? { type } : {} })
}
export function getManageDicts(type) {
  return request.get('/v14/dicts', { params: { type: type || undefined, all: true } })
}
export function saveDict(id, data) {
  return id ? request.put(`/v14/dicts/${id}`, data) : request.post('/v14/dicts', data)
}
export function deleteDict(id) {
  return request.delete(`/v14/dicts/${id}`)
}

export function getNewsAttachments(newsId) {
  return request.get(`/v14/news/${newsId}/attachments`)
}
export function uploadNewsAttachment(newsId, file) {
  const form = new FormData()
  form.append('file', file)
  return request.post(`/v14/news/${newsId}/attachments`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000,
  })
}
export function deleteNewsAttachment(id) {
  return request.delete(`/v14/news/attachments/${id}`)
}

export function getSearchHistory() {
  return request.get('/v14/search-history/mine')
}
export function getHotSearch() {
  return request.get('/v14/search-history/hot')
}
export function clearSearchHistory() {
  return request.delete('/v14/search-history/mine')
}

export function getNewsVersions(newsId) {
  return request.get(`/v14/news/${newsId}/versions`)
}
export function rollbackNewsVersion(newsId, versionId) {
  return request.post(`/v14/news/${newsId}/versions/${versionId}/rollback`)
}

export function getMyPoints() {
  return request.get('/v14/points/mine')
}
export function getPointsRecords() {
  return request.get('/v14/points-records/mine')
}

export function submitReport(data) {
  return request.post('/v14/reports', data)
}
export function getMyReports() {
  return request.get('/v14/reports/mine')
}
export function getManageReports(status) {
  return request.get('/v14/reports/manage', { params: status ? { status } : {} })
}
export function handleReport(id, data) {
  return request.put(`/v14/reports/${id}/handle`, data)
}

export function getActiveBanners() {
  return request.get('/v14/banners')
}
export function getManageBanners() {
  return request.get('/v14/banners/manage')
}
export function saveBanner(id, data) {
  return id ? request.put(`/v14/banners/${id}`, data) : request.post('/v14/banners', data)
}
export function deleteBanner(id) {
  return request.delete(`/v14/banners/${id}`)
}

export function getSensitiveWords() {
  return request.get('/v14/sensitive-words')
}
export function saveSensitiveWord(id, data) {
  return id ? request.put(`/v14/sensitive-words/${id}`, data) : request.post('/v14/sensitive-words', data)
}
export function deleteSensitiveWord(id) {
  return request.delete(`/v14/sensitive-words/${id}`)
}

export function getBackups() {
  return request.get('/v14/backups')
}
export function triggerBackup(remark = '管理员手动触发') {
  return request.post('/v14/backups/trigger', { remark })
}

export function getMyMenus() {
  return request.get('/v14/menus/my')
}
export function getFullMenus() {
  return request.get('/v14/menus')
}
export function getFlatMenus() {
  return request.get('/v14/menus/flat')
}
export function saveMenu(id, data) {
  return id ? request.put(`/v14/menus/${id}`, data) : request.post('/v14/menus', data)
}
export function deleteMenu(id) {
  return request.delete(`/v14/menus/${id}`)
}
export function getRoleMenus(roleId) {
  return request.get(`/v14/role-menus/${roleId}`)
}
export function assignRoleMenus(roleId, menuIds) {
  return request.put(`/v14/role-menus/${roleId}`, { menuIds })
}

export function getPermissions(module) {
  return request.get('/v14/permissions', { params: module ? { module } : {} })
}
export function savePermission(id, data) {
  return id ? request.put(`/v14/permissions/${id}`, data) : request.post('/v14/permissions', data)
}
export function deletePermission(id) {
  return request.delete(`/v14/permissions/${id}`)
}
export function getRolePermissions(roleId) {
  return request.get(`/v14/role-permissions/${roleId}`)
}
export function assignRolePermissions(roleId, permissionIds) {
  return request.put(`/v14/role-permissions/${roleId}`, { permissionIds })
}
