import adminHttp from '@/utils/admin/request'

/** B12 系统认证接口（04 B-B12-01/02/03） */
export function login(data) {
  return adminHttp.post('/admin/auth/login', data)
}

export function logout() {
  return adminHttp.post('/admin/auth/logout')
}

export function fetchMe() {
  return adminHttp.get('/admin/auth/me')
}

/** B-B12-04 修改本人密码（会话保持有效） */
export function changePassword(data) {
  return adminHttp.put('/admin/auth/password', data)
}
