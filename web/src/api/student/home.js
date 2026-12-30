import studentHttp from '@/utils/student/request'

/** C-A2-01 首页聚合（04 §3.2，匿名可调） */
export function getHome() {
  return studentHttp.get('/student/home')
}
