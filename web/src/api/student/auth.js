import studentHttp from '@/utils/student/request'

/** A1 登录态接口（04 C-A1-02/03/04） */
export function login(data) {
  return studentHttp.post('/student/auth/login', data)
}

/** C-A1-01 注册（201 注册即登录） */
export function register(data) {
  return studentHttp.post('/student/auth/register', data)
}

export function logout() {
  return studentHttp.post('/student/auth/logout')
}

export function fetchProfile() {
  return studentHttp.get('/student/profile')
}
