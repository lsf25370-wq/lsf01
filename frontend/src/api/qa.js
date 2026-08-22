import request from '@/utils/request'

export const qaApi = {
  ask(data) {
    return request({
      url: '/api/qa/ask',
      method: 'post',
      data
    })
  }
}
