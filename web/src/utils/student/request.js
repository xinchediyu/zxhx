import axios from 'axios'
import { getStudentToken, removeStudentToken } from './token'

/**
 * C 端 axios 实例（02 §2.1：双端独立会话，双实例双拦截器 D3）。
 * token 经 ./token 统一读取（remember 双存储键），与后台互不通用。
 */
const studentHttp = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

studentHttp.interceptors.request.use((config) => {
  const token = getStudentToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * 统一响应处理：HTTP 2xx 且 code=0 → 返回 data；
 * 其余按 04 §2.1 结构抛出业务错误（含 fieldErrors），401 清会话跳登录。
 */
studentHttp.interceptors.response.use(
  (response) => {
    const { code, message, data, fieldErrors } = response.data ?? {}
    if (code === 0) {
      return data
    }
    const error = new Error(message || '请求失败')
    error.code = code
    error.fieldErrors = fieldErrors
    if (code === 10001 || code === 10002) {
      removeStudentToken()
      window.location.hash = ''
      window.location.href = '/#/student/login'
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
        removeStudentToken()
        window.location.href = '/#/student/login'
      }
      return Promise.reject(error)
    }
    return Promise.reject(err)
  }
)

export default studentHttp
