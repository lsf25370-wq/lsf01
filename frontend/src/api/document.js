import request from '@/utils/request'

export const documentApi = {
  upload(formData) {
    return request({
      url: '/api/documents/upload',
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },
  
  list() {
    return request({
      url: '/api/documents',
      method: 'get'
    })
  },
  
  getAll() {
    return request({
      url: '/api/documents/all',
      method: 'get'
    })
  },
  
  get(id) {
    return request({
      url: `/api/documents/${id}`,
      method: 'get'
    })
  },
  
  update(id, description) {
    return request({
      url: `/api/documents/${id}`,
      method: 'put',
      params: { description }
    })
  },
  
  delete(id) {
    return request({
      url: `/api/documents/${id}`,
      method: 'delete'
    })
  }
}
