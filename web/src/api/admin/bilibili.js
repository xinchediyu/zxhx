import adminHttp from '@/utils/admin/request'

/** B-B2-01~08 B 站课程库（04 §4.2）；字段按契约 snake_case */

export function listVideos(params) {
  return adminHttp.get('/admin/bilibili-videos', { params })
}

export function createVideo(data) {
  return adminHttp.post('/admin/bilibili-videos', data)
}

export function updateVideo(id, data) {
  return adminHttp.put(`/admin/bilibili-videos/${id}`, data)
}

export function deleteVideo(id, confirm) {
  return adminHttp.delete(`/admin/bilibili-videos/${id}`, { params: { confirm } })
}

/** 批量导入预检（multipart file） */
export function previewImport(file) {
  const form = new FormData()
  form.append('file', file)
  return adminHttp.post('/admin/bilibili-videos/import/preview', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/** 批量导入确认（幂等键） */
export function commitImport(batchId, idempotencyKey) {
  return adminHttp.post(
    '/admin/bilibili-videos/import/commit',
    { batch_id: batchId },
    { headers: { 'Idempotency-Key': idempotencyKey } },
  )
}

/** 导入模板下载（返回 blob） */
export function downloadImportTemplate() {
  return adminHttp.get('/admin/bilibili-videos/import/template', { responseType: 'blob' })
}

/** 失效检测-单个 */
export function recheckVideo(id) {
  return adminHttp.post(`/admin/bilibili-videos/${id}/recheck`)
}

/** 失效检测-全量 */
export function recheckAllVideos() {
  return adminHttp.post('/admin/bilibili-videos/recheck')
}

/** 定时失效检测通知（进入管理端查询，读后即清） */
export function getRecheckNotice() {
  return adminHttp.get('/admin/bilibili-videos/recheck-notice')
}
