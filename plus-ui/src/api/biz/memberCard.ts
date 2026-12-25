import request from '@/utils/request'

export function getCardPackagePage(params: any) { return request.get('/member-card/package/page', { params }) }
export function getCardPackageList() { return request.get('/member-card/package/list') }
export function createCardPackage(data: any) { return request.post('/member-card/package', data) }
export function updateCardPackage(data: any) { return request.put('/member-card/package', data) }
export function deleteCardPackage(id: number) { return request.delete('/member-card/package/' + id) }

export function getMemberCardPage(params: any) { return request.get('/member-card/page', { params }) }
export function buyMemberCard(data: any) { return request.post('/member-card/buy', data) }
export function useMemberCard(id: number) { return request.post('/member-card/' + id + '/use') }
export function getMemberCardUseLog(params: any) { return request.get('/member-card/use-log', { params }) }