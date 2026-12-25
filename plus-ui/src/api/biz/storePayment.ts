import request from '@/utils/request'

export function getStorePaymentPage(params: any) {
  return request.get('/system/store-payment/page', { params })
}

export function getStorePaymentList(params: any) {
  return request.get('/system/store-payment/list', { params })
}

export function createStorePayment(data: any) {
  return request.post('/system/store-payment', data)
}

export function updateStorePayment(data: any) {
  return request.put('/system/store-payment', data)
}

export function deleteStorePayment(id: number) {
  return request.delete(`/system/store-payment/${id}`)
}

export function uploadLocalFile(data: FormData) {
  return request.post('/common/local-file/upload', data, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getQrCodeList(configId: number) {
  return request.get('/system/store-payment/qr-code/list', { params: { configId } })
}

export function addQrCode(data: any) {
  return request.post('/system/store-payment/qr-code', data)
}

export function updateQrCode(data: any) {
  return request.put('/system/store-payment/qr-code', data)
}

export function deleteQrCode(id: number) {
  return request.delete(`/system/store-payment/qr-code/${id}`)
}
