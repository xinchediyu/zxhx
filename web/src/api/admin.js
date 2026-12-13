import axios from 'axios'

/**
 * B 端 axios 实例（02 §2.1：与学员端会话独立，D3）。
 * token 存储键 admin_token。
 */
const adminHttp = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

adminHttp.interceptors.request.use((config) => {
  const token = localStorage.getItem('admin_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

adminHttp.interceptors.response.use(
  (response) => {
    const { code, message, data, fieldErrors } = response.data ?? {}
    if (code === 0) {
      return data
    }
    const error = new Error(message || '请求失败')
    error.code = code
    error.fieldErrors = fieldErrors
    if (code === 10001 || code === 10002) {
      localStorage.removeItem('admin_token')
      window.location.href = '/#/admin/login'
    }
    return Promise.reject(error)
  },
  (err) => {
    const payload = err.response?.data
    if (payload && typeof payload === 'object' && payload.code) {
      const error = new Error(payload.message || '请求失败')
      error.code = payload.code
      error.fieldErrors = payload.fieldErrors
      error.status = err.response.status
      if (error.code === 10001 || error.code === 10002) {
        localStorage.removeItem('admin_token')
        window.location.href = '/#/admin/login'
      }
      return Promise.reject(error)
    }
    return Promise.reject(err)
  }
)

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

export default adminHttp
