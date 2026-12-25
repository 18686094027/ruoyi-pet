import request from '@/utils/request'

export function getServiceItemPage(params: any) { return request.get('/service/item/page', { params }) }
export function getServiceItemList() { return request.get('/service/item/list') }
export function createServiceItem(data: any) { return request.post('/service/item', data) }
export function updateServiceItem(data: any) { return request.put('/service/item', data) }
export function updateServiceItemStatus(id: number, status: number) { return request.put('/service/item/' + id + '/status', null, { params: { status } }) }
export function deleteServiceItem(id: number) { return request.delete('/service/item/' + id) }

export function getSchedulePage(params: any) { return request.get('/service/schedule/page', { params }) }
export function getScheduleCalendar(date: string) { return request.get('/service/schedule/calendar', { params: { date } }) }
export function getTodayStaff() { return request.get('/service/schedule/today-staff') }
export function getStaffList(roleKey?: string) { return request.get('/service/schedule/staff-list', { params: { roleKey } }) }
export function createSchedule(data: any) { return request.post('/service/schedule', data) }
export function batchSchedule(data: any) { return request.post('/service/schedule/batch', data) }
export function updateSchedule(data: any) { return request.put('/service/schedule', data) }
export function deleteSchedule(id: number) { return request.delete('/service/schedule/' + id) }

export function getServiceOrderPage(params: any) { return request.get('/service/order/page', { params }) }
export function createServiceOrder(data: any) { return request.post('/service/order', data) }
export function updateServiceOrder(data: any) { return request.put('/service/order', data) }
export function startService(id: number) { return request.post('/service/order/' + id + '/start') }
export function finishService(id: number) { return request.post('/service/order/' + id + '/finish') }
export function cancelService(id: number) { return request.post('/service/order/' + id + '/cancel') }
export function deleteServiceOrder(id: number) { return request.delete('/service/order/' + id) }
