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

/** C-A1-05 修改个人信息（仅 username/email/gender，缺省字段不修改） */
export function updateProfile(data) {
  return studentHttp.put('/student/profile', data)
}

/** C-A1-06 上传头像（JPG/PNG ≤2MB，multipart） */
export function uploadAvatar(file) {
  const form = new FormData()
  form.append('file', file)
  return studentHttp.post('/student/profile/avatar', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/** C-A1-07 修改密码（6~20 位；成功会话保持有效，Q-C 拍板） */
export function changePassword(oldPassword, newPassword) {
  return studentHttp.put('/student/profile/password', {
    old_password: oldPassword,
    new_password: newPassword,
  })
}
