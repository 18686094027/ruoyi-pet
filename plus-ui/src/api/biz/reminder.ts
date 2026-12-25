import request from '@/utils/request'

export function getReminderPage(params: any) { return request.get('/reminder/message/page', { params }) }
export function getUnreadCount() { return request.get('/reminder/message/unread-count') }
export function markRead(ids: number[]) { return request.post('/reminder/message/read', ids) }
export function markAllRead() { return request.post('/reminder/message/read-all') }
export function deleteReminder(id: number) { return request.delete('/reminder/message/' + id) }

export function getSettingPage(params: any) { return request.get('/reminder/setting/page', { params }) }
export function getSettingList() { return request.get('/reminder/setting/list') }
export function createSetting(data: any) { return request.post('/reminder/setting', data) }
export function updateSetting(data: any) { return request.put('/reminder/setting', data) }
export function deleteSetting(id: number) { return request.delete('/reminder/setting/' + id) }
export function triggerReminder(type: string) { return request.post('/reminder/trigger/' + type) }