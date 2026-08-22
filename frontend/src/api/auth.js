import request from '@/utils/request'

export const authApi = {
  login(data) {
    return request({
      url: '/api/auth/login',
      method: 'post',
      data
    })
  },
  
  register(data) {
    return request({
      url: '/api/auth/register',
      method: 'post',
      data
    })
  },
  
  getCurrentUser() {
    return request({
      url: '/api/users/me',
      method: 'get'
    })
  }
}
