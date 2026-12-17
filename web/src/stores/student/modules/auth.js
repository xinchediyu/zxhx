import { defineStore } from 'pinia'
import { login as apiLogin, logout as apiLogout, fetchProfile } from '@/api/student/auth'

/**
 * C 端会话 store（D3：与后台会话完全独立）。
 */
export const useStudentStore = defineStore('student', {
  state: () => ({
    token: localStorage.getItem('student_token') || '',
    profile: null,
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    async login(username, password) {
      const data = await apiLogin({ username, password })
      this.token = data.token
      localStorage.setItem('student_token', data.token)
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
        localStorage.removeItem('student_token')
      }
    },
  },
})
