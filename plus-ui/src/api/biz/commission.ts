import request from '@/utils/request'

export function getRulePage(params: any) { return request.get('/commission/rule/page', { params }) }
export function getRuleList() { return request.get('/commission/rule/list') }
export function createRule(data: any) { return request.post('/commission/rule', data) }
export function updateRule(data: any) { return request.put('/commission/rule', data) }
export function deleteRule(id: number) { return request.delete('/commission/rule/' + id) }

export function getRecordPage(params: any) { return request.get('/commission/record/page', { params }) }
export function calcByOrder(orderId: number) { return request.post('/commission/calc/order/' + orderId) }
export function calcByTime(startTime: string, endTime: string) {
  return request.post('/commission/calc/time', null, { params: { startTime, endTime } })
}
export function settleBatch(ids: number[]) { return request.post('/commission/settle', ids) }
export function getStaffCommission(staffId: number, startTime: string, endTime: string) {
  return request.get('/commission/staff', { params: { staffId, startTime, endTime } })
}