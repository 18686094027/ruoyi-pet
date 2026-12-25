import request from '@/utils/request'

export function getRoomPage(params: any) { return request.get('/boarding/room/page', { params }) }
export function getRoomList() { return request.get('/boarding/room/list') }
export function createRoom(data: any) { return request.post('/boarding/room', data) }
export function updateRoom(data: any) { return request.put('/boarding/room', data) }
export function deleteRoom(id: number) { return request.delete('/boarding/room/' + id) }

export function getBoardingOrderPage(params: any) { return request.get('/boarding/order/page', { params }) }
export function getBoardingOrderById(id: number) { return request.get('/boarding/order/' + id) }
export function createBoardingOrder(data: any) { return request.post('/boarding/order', data) }
export function updateBoardingOrder(data: any) { return request.put('/boarding/order', data) }
export function deleteBoardingOrder(id: number) { return request.delete('/boarding/order/' + id) }
export function checkIn(id: number) { return request.post('/boarding/order/' + id + '/check-in') }
export function checkOut(id: number) { return request.post('/boarding/order/' + id + '/check-out') }
export function getBoardingTrack(id: number) { return request.get('/boarding/order/' + id + '/track') }
export function calcFee(roomId: number, startTime: string, endTime: string, feeType: number) {
  return request.get('/boarding/order/calc-fee', { params: { roomId, startTime, endTime, feeType } })
}

export function getRecordPage(params: any) { return request.get('/boarding/record/page', { params }) }
export function createRecord(data: any) { return request.post('/boarding/record', data) }
export function updateRecord(data: any) { return request.put('/boarding/record', data) }
export function deleteRecord(id: number) { return request.delete('/boarding/record/' + id) }
