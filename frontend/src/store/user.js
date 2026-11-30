import { reactive } from 'vue'
import { authApi } from '../api'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null')
  } catch (e) {
    return null
  }
}

export const userStore = reactive({
  token: localStorage.getItem('token') || '',
  user: readUser(),

  get permissions() {
    return this.user?.permissions || []
  },

  get roles() {
    return this.user?.roles || []
  },

  has(permCode) {
    return this.permissions.includes(permCode)
  },

  hasRole(roleCode) {
    return this.roles.includes(roleCode)
  },

  isAdmin() {
    return this.hasRole('SUPER_ADMIN')
  },

  async login(username, password) {
    const data = await authApi.login({ username, password })
    this.token = data.token
    this.user = data.user
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data.user))
    return data
  },

  async refreshMe() {
    const data = await authApi.me()
    this.user = data
    localStorage.setItem('user', JSON.stringify(data))
    return data
  },

  async logout() {
    try {
      await authApi.logout()
    } finally {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
