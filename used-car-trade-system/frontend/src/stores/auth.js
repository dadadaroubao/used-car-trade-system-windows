import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('used-car-token') || '',
    user: JSON.parse(localStorage.getItem('used-car-user') || 'null'),
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.role === 'ADMIN',
  },
  actions: {
    setSession(payload) {
      this.token = payload.token
      this.user = payload.user
      localStorage.setItem('used-car-token', payload.token)
      localStorage.setItem('used-car-user', JSON.stringify(payload.user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('used-car-token')
      localStorage.removeItem('used-car-user')
    },
  },
})
