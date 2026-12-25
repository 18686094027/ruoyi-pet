import request from '@/utils/request'

export function getStockCheckPage(params: any) { return request.get('/stock-check/page', { params }) }
export function createStockCheck(data: any) { return request.post('/stock-check', data) }
export function updateStockCheck(data: any) { return request.put('/stock-check', data) }
export function deleteStockCheck(id: number) { return request.delete('/stock-check/' + id) }
export function confirmStockCheck(id: number) { return request.post('/stock-check/' + id + '/confirm') }
export function cancelStockCheck(id: number) { return request.post('/stock-check/' + id + '/cancel') }
export function getStockCheckDetails(id: number) { return request.get('/stock-check/' + id + '/details') }
export function updateStockCheckDetail(data: any) { return request.put('/stock-check/detail', data) }

export function getStockTransferPage(params: any) { return request.get('/stock-transfer/page', { params }) }
export function createStockTransfer(data: any) { return request.post('/stock-transfer', data) }
export function deleteStockTransfer(id: number) { return request.delete('/stock-transfer/' + id) }
export function cancelStockTransfer(id: number) { return request.post('/stock-transfer/' + id + '/cancel') }
export function getStockTransferDetails(id: number) { return request.get('/stock-transfer/' + id + '/details') }
export function confirmTransferOut(id: number) { return request.post('/stock-transfer/' + id + '/confirm-out') }
export function confirmTransferIn(id: number) { return request.post('/stock-transfer/' + id + '/confirm-in') }