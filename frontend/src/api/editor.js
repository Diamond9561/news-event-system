import request from '@/utils/request'

export function getEditorStats() {
  return request.get('/editor/news/stats')
}

export function previewNewsImport(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/editor/news/import/preview', formData, { timeout: 30000 })
}

export function commitNewsImport(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/editor/news/import/commit', formData, { timeout: 60000 })
}
