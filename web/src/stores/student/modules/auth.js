import { defineStore } from 'pinia'
import { login as apiLogin, register as apiRegister, logout as apiLogout, fetchProfile } from '@/api/student/auth'
import { getStudentToken, setStudentToken, removeStudentToken } from '@/utils/student/token'

/**
 * C 端会话 store（D3：与后台会话完全独立）。
 */
export const useStudentStore = defineStore('student', {
  state: () => ({
    token: getStudentToken(),
    profile: null,
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    /** remember 决定 token 落 localStorage 还是 sessionStorage（登录页「记住登录状态」） */
    async login(username, password, remember = true) {
      const data = await apiLogin({ username, password })
      this.token = data.token
      setStudentToken(data.token, remember)
      this.profile = data.student
      return data
    },
    /** C-A1-01 注册即登录：直接落会话 */
    async register(payload) {
      const data = await apiRegister(payload)
      this.token = data.token
      setStudentToken(data.token, true)
      this.profile = data.student
      return data
    },
    async loadProfile() {
      this.profile = await fetchProfile()
      return this.profile
    },
    async logout() {
      try {
        await apiLogout()
      } finally {
        this.token = ''
        this.profile = null
        removeStudentToken()
      }
    },
  },
})
