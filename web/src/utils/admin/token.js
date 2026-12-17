/**
 * B 端 token 存储（02 D3 双端分离，键 admin_token）。
 * 「记住登录状态」：勾选 → localStorage（关浏览器仍有效），不勾 → sessionStorage（关浏览器失效）。
 * 登录/守卫/axios 拦截器统一走这里，避免三处各读各的。
 */
const STORAGE_KEY = 'admin_token'

export function getAdminToken() {
  return localStorage.getItem(STORAGE_KEY) || sessionStorage.getItem(STORAGE_KEY) || ''
}

export function setAdminToken(token, remember = true) {
  removeAdminToken()
  const store = remember ? localStorage : sessionStorage
  store.setItem(STORAGE_KEY, token)
}

export function removeAdminToken() {
  localStorage.removeItem(STORAGE_KEY)
  sessionStorage.removeItem(STORAGE_KEY)
}
