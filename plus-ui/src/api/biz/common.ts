import request from '@/utils/request'

export function generateCode(type: string) {
  return request({
    url: '/common/code/' + type,
    method: 'get'
  })
}