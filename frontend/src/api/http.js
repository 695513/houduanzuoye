import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截：带上 token
http.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截：统一处理 code 与 401
http.interceptors.response.use(
  response => {
    const body = response.data
    if (body.code !== 0) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message))
    }
    return body.data
  },
  error => {
    const status = error.response?.status
    const message = error.response?.data?.message

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      ElMessage.warning('登录已失效，请重新登录')
      // 带上当前地址，重新登录后回到原来那一页（Login.vue 已经会读 redirect）
      const current = router.currentRoute.value
      if (current.name !== 'login') {
        router.push({ path: '/login', query: { redirect: current.fullPath } })
      }
    } else if (status === 403) {
      ElMessage.error(message || '没有操作权限')
      router.push('/403')
    } else {
      ElMessage.error(message || '网络异常，请稍后再试')
    }
    return Promise.reject(error)
  }
)

export default http
