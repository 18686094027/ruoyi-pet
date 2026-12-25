import request from '@/utils/request'

export function getLivePetPage(params: any) { return request.get('/live/pet/page', { params }) }
export function getLivePetById(id: number) { return request.get('/live/pet/' + id) }
export function createLivePet(data: any) { return request.post('/live/pet', data) }
export function updateLivePet(data: any) { return request.put('/live/pet', data) }
export function deleteLivePet(id: number) { return request.delete('/live/pet/' + id) }

export function getLiveSalePage(params: any) { return request.get('/live/sale/page', { params }) }
export function createLiveSale(data: any) { return request.post('/live/sale', data) }
export function completeLiveSale(id: number) { return request.post('/live/sale/' + id + '/complete') }
export function cancelLiveSale(id: number) { return request.post('/live/sale/' + id + '/cancel') }

export function getLiveStats() { return request.get('/live/pet/stats') }