import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '',
  timeout: 60000
})

service.interceptors.request.use(
  config => {
    const authStore = useAuthStore()
    const token = authStore.getToken()
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

service.interceptors.response.use(
  response => {
    const res = response.data
    // Some APIs return code directly, some wrap in ApiResponse
    if (res.code && res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  error => {
    if (error.response) {
      const { status, data } = error.response
      const msg = data?.message || ''
      
      if (status === 401) {
        // Only clear auth & redirect if it's a token expiry, NOT a login failure
        const isAuthEndpoint = error.config.url.includes('/api/auth/')
        if (!isAuthEndpoint) {
          const authStore = useAuthStore()
          authStore.logout()
          ElMessage.error('登录已过期，请重新登录')
          window.location.href = '/login'
          return Promise.reject(error)
        }
        // Login/register endpoint returning 401 = bad credentials, just show msg
        ElMessage.error(msg || '用户名或密码错误')
        return Promise.reject(error)
      }
      
      if (status === 400) ElMessage.error(msg || '请求参数错误')
      else if (status === 403) {
        const authStore = useAuthStore()
        authStore.logout()
        ElMessage.error('登录已过期，请重新登录')
        window.location.href = '/login'
        return Promise.reject(error)
      }
      else if (status === 404) ElMessage.error('资源不存在')
      else if (status === 500) ElMessage.error(msg || '服务器内部错误')
      else ElMessage.error(msg || '请求失败')
    } else {
      ElMessage.error('网络异常，请检查连接')
    }
    return Promise.reject(error)
  }
)

export default service
