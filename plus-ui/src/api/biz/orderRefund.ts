import request from '@/utils/request'

export function getRefundPage(params: any) { return request.get('/order-refund/page', { params }) }
export function applyRefund(data: any) { return request.post('/order-refund', data) }
export function confirmRefund(id: number) { return request.post('/order-refund/' + id + '/confirm') }
export function rejectRefund(id: number, reason: string) {
  return request.post('/order-refund/' + id + '/reject', null, { params: { reason } })
}
