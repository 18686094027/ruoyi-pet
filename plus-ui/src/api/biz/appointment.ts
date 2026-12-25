import request from '@/utils/request'

export function getAppointmentPage(params: any) {
  return request.get('/appointment/page', { params })
}

export function getTodayStats() {
  return request.get('/appointment/stats/today')
}

export function getAppointmentDetail(id: number) {
  return request.get(`/appointment/${id}`)
}

export function createAppointment(data: any) {
  return request.post('/appointment', data)
}

export function updateAppointment(data: any) {
  return request.put('/appointment', data)
}

export function deleteAppointment(id: number) {
  return request.delete(`/appointment/${id}`)
}
export function getAppointmentListForOrder() {
  return request.get('/appointment/list-for-order')
}
