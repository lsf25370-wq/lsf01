import request from '@/utils/request'

export const qaApi = {
  ask(data) {
    return request({
      url: '/api/qa/ask',
      method: 'post',
      data
    })
  },
  conversations() {
    return request({
      url: '/api/qa/conversations',
      method: 'get'
    })
  },
  history(conversationId) {
    return request({
      url: `/api/qa/conversations/${conversationId}`,
      method: 'get'
    })
  },
  clear(conversationId) {
    return request({
      url: `/api/qa/conversations/${conversationId}`,
      method: 'delete'
    })
  }
}
