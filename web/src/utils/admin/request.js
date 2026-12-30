import axios from 'axios'
import { getAdminToken, removeAdminToken } from './token'

/**
 * B 端 axios 实例（02 §2.1：与学员端会话独立，D3）。
 * token 经 ./token 统一读取（remember 双存储键）。
 */
const adminHttp = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

adminHttp.interceptors.request.use((config) => {
  const token = getAdminToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

adminHttp.interceptors.response.use(
  (response) => {
    // 文件下载（responseType=blob，如导入模板）：data 是 Blob 而非业务 JSON，直接放行给调用方
    if (response.config?.responseType === 'blob') {
      return response.data
    }
    const { code, message, data, fieldErrors } = response.data ?? {}
    if (code === 0) {
      return data
    }
    const error = new Error(message || '请求失败')
    error.code = code
    error.fieldErrors = fieldErrors
    if (code === 10001 || code === 10002) {
      removeAdminToken()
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
        removeAdminToken()
        window.location.href = '/#/admin/login'
      }
      return Promise.reject(error)
    }
    return Promise.reject(err)
  }
)

export default adminHttp
