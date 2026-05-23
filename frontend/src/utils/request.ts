import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import router from '@/router'

let isRedirectingToLogin = false

const service = axios.create({
  baseURL: '/',
  timeout: 30000,
  paramsSerializer: (params) => {
    const parts: string[] = []
    Object.entries(params).forEach(([key, val]) => {
      if (val === undefined || val === null) return
      if (Array.isArray(val)) {
        val.forEach(v => parts.push(`${key}=${encodeURIComponent(v)}`))
      } else {
        parts.push(`${key}=${encodeURIComponent(String(val))}`)
      }
    })
    return parts.join('&')
  }
})

service.interceptors.request.use(
  config => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['Authorization'] = `Bearer ${userStore.token}`
    }
    return config
  },
  error => Promise.reject(error)
)

service.interceptors.response.use(
  response => {
    const { code, message, data } = response.data
    if (code === 200) {
      return data
    }
    ElMessage.error(message || '请求失败')
    return Promise.reject(new Error(message))
  },
  error => {
    const status = error.response?.status
    if (status === 401) {
      if (!isRedirectingToLogin) {
        isRedirectingToLogin = true
        const userStore = useUserStore()
        userStore.logout()
        router.push('/login').then(() => { isRedirectingToLogin = false })
        ElMessage.error('登录已过期，请重新登录')
      }
    } else if (status === 403) {
      ElMessage.error('权限不足')
    } else {
      ElMessage.error(error.response?.data?.message || '网络请求失败')
    }
    return Promise.reject(error)
  }
)

export default service
