import request from '@/utils/request'

export function getInventoryPage(params: any) {
  return request.get('/inventory/page', { params })
}

export function getInventoryWarning() {
  return request.get('/inventory/warning')
}

export function getInventoryStats() {
  return request.get('/inventory/stats')
}

export function getInventoryRecords(params?: any) {
  return request.get('/inventory/records', { params })
}

export function stockIn(id: number, quantity: number, price?: number, remark?: string) {
  return request.post('/inventory/' + id + '/stock-in', null, { params: { quantity, price, remark } })
}

export function stockOut(id: number, quantity: number, remark?: string) {
  return request.post('/inventory/' + id + '/stock-out', null, { params: { quantity, remark } })
}

export function createInventory(data: any) {
  return request.post('/inventory', data)
}

export function updateInventory(data: any) {
  return request.put('/inventory', data)
}

export function deleteInventory(id: number) {
  return request.delete('/inventory/' + id)
}

export function getProductStock(productId: number, warehouseId?: number) {
  return request.get('/inventory/product-stock', { params: { productId, warehouseId } })
}

export function getAvailableForOut(warehouseId?: number, productId?: number) {
  return request.get('/inventory/available-for-out', { params: { warehouseId, productId } })
}

export function getWarehousePage(params: any) {
  return request.get('/warehouse/page', { params })
}

export function getWarehouseList() {
  return request.get('/warehouse/list')
}

export function getWarehouseScope() {
  return request.get('/warehouse/scope')
}

export function createWarehouse(data: any) {
  return request.post('/warehouse', data)
}

export function updateWarehouse(data: any) {
  return request.put('/warehouse', data)
}

export function deleteWarehouse(id: number) {
  return request.delete('/warehouse/' + id)
}

export function getSupplierPage(params: any) {
  return request.get('/supplier/page', { params })
}

export function getSupplierList() {
  return request.get('/supplier/list')
}

export function createSupplier(data: any) {
  return request.post('/supplier', data)
}

export function updateSupplier(data: any) {
  return request.put('/supplier', data)
}

export function deleteSupplier(id: number) {
  return request.delete('/supplier/' + id)
}

export function getSupplierByCode(code: string) {
  return request.get('/supplier/by-code', { params: { code } })
}

export function getStockInPage(params: any) {
  return request.get('/stock-in/page', { params })
}

export function getStockInById(id: number) {
  return request.get('/stock-in/' + id)
}

export function createStockIn(data: any) {
  return request.post('/stock-in', data)
}

export function updateStockIn(data: any) {
  return request.put('/stock-in', data)
}

export function deleteStockIn(id: number) {
  return request.delete('/stock-in/' + id)
}

export function approveStockIn(id: number) {
  return request.post('/stock-in/' + id + '/approve')
}

export function rejectStockIn(id: number, reason?: string) {
  return request.post('/stock-in/' + id + '/reject', null, { params: { reason } })
}

export function getStockOutPage(params: any) {
  return request.get('/stock-out/page', { params })
}

export function getStockOutById(id: number) {
  return request.get('/stock-out/' + id)
}

export function createStockOut(data: any) {
  return request.post('/stock-out', data)
}

export function updateStockOut(data: any) {
  return request.put('/stock-out', data)
}

export function deleteStockOut(id: number) {
  return request.delete('/stock-out/' + id)
}

export function approveStockOut(id: number) {
  return request.post('/stock-out/' + id + '/approve')
}

export function rejectStockOut(id: number, reason?: string) {
  return request.post('/stock-out/' + id + '/reject', null, { params: { reason } })
}
