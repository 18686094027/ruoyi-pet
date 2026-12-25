import request from '@/utils/request'

export function getMemberPage(params: any) {
  return request.get('/member/page', { params })
}

export function getMemberList() {
  return request.get('/member/list')
}

export function getMemberDetail(id: number, params?: any) {
  return request.get(`/member/${id}`, { params })
}

export function createMember(data: any, params?: any) {
  return request.post('/member', data, { params })
}

export function updateMember(data: any) {
  return request.put('/member', data)
}

export function deleteMember(id: number) {
  return request.delete(`/member/${id}`)
}

export function doRechargeMember(id: number, data: any) {
  return request.post(`/member/${id}/recharge`, data)
}

export function doDeductMember(id: number, data: any) {
  return request.post(`/member/${id}/deduct`, data)
}

export function getMemberBalanceLogs(id: number, params?: any) {
  return request.get(`/member/${id}/balance-logs`, { params })
}

export function getRechargeOrders(params: any) {
  return request.get('/member/recharge-orders', { params })
}

export function getMemberByPhone(phone: string) {
  return request.get('/member/by-phone', { params: { phone } })
}

export function shareMemberToStore(id: number, storeId?: number, tenantId?: number) {
  const params: any = {}
    if (storeId != null) params.storeId = storeId
  if (tenantId != null) params.tenantId = tenantId
  return request.post(`/member/${id}/share-to-store`, null, { params })
}

export function getMemberStoreAccounts(id: number) {
  return request.get(`/member/${id}/store-accounts`)
}
