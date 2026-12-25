import request from '@/utils/request'

export function listAdPositions() {
  return request.get('/ad/positions')
}

export function pageAdPositions(params: any) {
  return request.get('/ad/positions/page', { params })
}

export function saveAdPosition(data: any) {
  return request.post('/ad/positions', data)
}

export function updateAdPosition(data: any) {
  return request.put('/ad/positions', data)
}

export function deleteAdPosition(id: number) {
  return request.delete(`/ad/positions/${id}`)
}

export function pageAds(params: any) {
  return request.get('/ad/page', { params })
}

export function getAd(id: number) {
  return request.get(`/ad/${id}`)
}

export function saveAd(data: any) {
  return request.post('/ad', data)
}

export function updateAd(data: any) {
  return request.put('/ad', data)
}

export function deleteAd(id: number) {
  return request.delete(`/ad/${id}`)
}

export function listPlacements(positionId?: number, storeId?: number) {
  return request.get('/ad/placements', { params: { positionId, storeId } })
}

export function batchPlacements(data: any) {
  return request.post('/ad/placements/batch', data)
}

export function deletePlacement(id: number) {
  return request.delete(`/ad/placements/${id}`)
}

export function getActiveAds(storeId?: number) {
  return request.get('/ad/active', { params: { storeId } })
}