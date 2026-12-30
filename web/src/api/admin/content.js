import adminHttp from '@/utils/admin/request'

/** B-B1-01~23 内容管理（04 §4.1，五类资源同构 CRUD + 状态流转）；字段按契约 snake_case */

// ---- 学科 ----
export function listSubjects(params) {
  return adminHttp.get('/admin/subjects', { params })
}
export function createSubject(data) {
  return adminHttp.post('/admin/subjects', data)
}
export function updateSubject(id, data) {
  return adminHttp.put(`/admin/subjects/${id}`, data)
}
export function deleteSubject(id, confirm) {
  return adminHttp.delete(`/admin/subjects/${id}`, { params: { confirm } })
}

// ---- 阶段 ----
export function listStages(params) {
  return adminHttp.get('/admin/stages', { params })
}
export function createStage(data) {
  return adminHttp.post('/admin/stages', data)
}
export function updateStage(id, data) {
  return adminHttp.put(`/admin/stages/${id}`, data)
}
export function deleteStage(id, confirm) {
  return adminHttp.delete(`/admin/stages/${id}`, { params: { confirm } })
}

// ---- 课程 ----
export function listCourses(params) {
  return adminHttp.get('/admin/courses', { params })
}
export function getCourse(id) {
  return adminHttp.get(`/admin/courses/${id}`)
}
export function createCourse(data) {
  return adminHttp.post('/admin/courses', data)
}
export function updateCourse(id, data) {
  return adminHttp.put(`/admin/courses/${id}`, data)
}
export function deleteCourse(id, confirm) {
  return adminHttp.delete(`/admin/courses/${id}`, { params: { confirm } })
}

// ---- 知识点 ----
export function listKnowledgePoints(params) {
  return adminHttp.get('/admin/knowledge-points', { params })
}
export function createKnowledgePoint(data) {
  return adminHttp.post('/admin/knowledge-points', data)
}
export function updateKnowledgePoint(id, data) {
  return adminHttp.put(`/admin/knowledge-points/${id}`, data)
}
export function deleteKnowledgePoint(id, confirm) {
  return adminHttp.delete(`/admin/knowledge-points/${id}`, { params: { confirm } })
}

// ---- 路线 ----
export function listRoutes(params) {
  return adminHttp.get('/admin/routes', { params })
}
export function getRoute(id) {
  return adminHttp.get(`/admin/routes/${id}`)
}
export function createRoute(data) {
  return adminHttp.post('/admin/routes', data)
}
export function updateRoute(id, data) {
  return adminHttp.put(`/admin/routes/${id}`, data)
}
export function deleteRoute(id, confirm) {
  return adminHttp.delete(`/admin/routes/${id}`, { params: { confirm } })
}

// ---- 状态流转（B-B1-23） ----
export function changeContentStatus(type, id, targetStatus) {
  return adminHttp.put(`/admin/content/${type}/${id}/status`, { target_status: targetStatus })
}
