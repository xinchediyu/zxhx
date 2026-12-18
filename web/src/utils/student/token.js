/**
 * C 端 token 存储（02 D3 双端分离，键 student_token）。
 * 「记住登录状态」：勾选 → localStorage，不勾 → sessionStorage（与 B 端 admin/token 同构）。
 */
const STORAGE_KEY = 'student_token'

export function getStudentToken() {
  return localStorage.getItem(STORAGE_KEY) || sessionStorage.getItem(STORAGE_KEY) || ''
}

export function setStudentToken(token, remember = true) {
  removeStudentToken()
  const store = remember ? localStorage : sessionStorage
  store.setItem(STORAGE_KEY, token)
}

export function removeStudentToken() {
  localStorage.removeItem(STORAGE_KEY)
  sessionStorage.removeItem(STORAGE_KEY)
}
