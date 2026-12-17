import { defineStore } from 'pinia'
import { login as apiLogin, logout as apiLogout, fetchMe } from '@/api/admin/auth'

/**
 * B 端会话 store（D3：双端 token 分离）。
 */
export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: localStorage.getItem('admin_token') || '',
    user: null,
    roles: [],
    menus: [],
    permissionCodes: [],
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    async login(username, password) {
      const data = await apiLogin({ username, password })
      this.token = data.token
      localStorage.setItem('admin_token', data.token)
      this.user = data.user
      return data
    },
    /** B-B12-03：拉取当前用户与权限（菜单树渲染依据；字段按 04 契约 snake_case） */
    async loadMe() {
      const data = await fetchMe()
      this.user = data.user
      this.roles = data.roles ?? []
      this.menus = data.menus ?? []
      this.permissionCodes = data.permission_codes ?? []
      return data
    },
    async logout() {
      try {
        await apiLogout()
      } finally {
        this.token = ''
        this.user = null
        this.roles = []
        this.menus = []
        this.permissionCodes = []
        localStorage.removeItem('admin_token')
      }
    },
  },
})
