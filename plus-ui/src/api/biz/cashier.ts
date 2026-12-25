import request from '@/utils/request'

export function searchMember(keyword: string, pageNum = 1, pageSize = 10) {
  return request.get('/cashier/member/search', { params: { keyword, pageNum, pageSize } })
}

export function getCashierProductList(keyword?: string, productType?: number, pageNum = 1, pageSize = 50) {
  return request.get('/cashier/product/list', { params: { keyword, productType, pageNum, pageSize } })
}

export function hangList() {
  return request.get('/cashier/hang/list')
}

export function saveHang(data: any) {
  return request.post('/cashier/hang', data)
}

export function deleteHang(id: number) {
  return request.delete('/cashier/hang/' + id)
}

export function getHang(id: number) {
  return request.get('/cashier/hang/' + id)
}

export function checkout(data: any) {
  return request.post('/cashier/checkout', data)
}

export function getCashierLiveList(keyword?: string) {
  return request.get('/cashier/live/list', { params: { keyword } })
}

export function getQrCode(channel?: number) {
  return request.get('/cashier/qr-code', { params: { channel } })
}
