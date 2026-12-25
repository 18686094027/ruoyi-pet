import request from '@/utils/request'

export function getOrderPage(params: any) {
  return request.get('/order/page', { params })
}

export function getOrderDetail(id: number) {
  return request.get(`/order/${id}`)
}

export function createOrder(data: any) {
  return request.post('/order', data)
}

export function updateOrder(data: any) {
  return request.put('/order', data)
}

export function deleteOrder(id: number) {
  return request.delete(`/order/${id}`)
}