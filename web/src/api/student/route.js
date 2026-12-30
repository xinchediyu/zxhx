import studentHttp from '@/utils/student/request'

/** C-A3-01~08 学习路线与课程（04 §3.3）；01/02/03 匿名可调 */

/** C-A3-01 路线列表（匿名可调） */
export function listRoutes(params) {
  return studentHttp.get('/student/routes', { params })
}

/** C-A3-02 路线详情（匿名可调，登录态附进度与加入状态） */
export function getRouteDetail(id) {
  return studentHttp.get(`/student/routes/${id}`)
}

/** C-A3-03 课程详情（匿名可调，失效课程 404） */
export function getCourseDetail(id) {
  return studentHttp.get(`/student/courses/${id}`)
}

/** C-A3-04 加入路线 */
export function joinRoute(id) {
  return studentHttp.post(`/student/routes/${id}/join`)
}

/** C-A3-05 退出路线 */
export function exitRoute(id) {
  return studentHttp.post(`/student/routes/${id}/exit`)
}

/** C-A3-06 我的在学路线 */
export function listMyRoutes(params) {
  return studentHttp.get('/student/my/routes', { params })
}

/** C-A3-07 标记课程已开始 */
export function markCourseStart(id) {
  return studentHttp.post(`/student/courses/${id}/progress/start`)
}

/** C-A3-08 标记课程已学完 */
export function markCourseComplete(id) {
  return studentHttp.post(`/student/courses/${id}/progress/complete`)
}
