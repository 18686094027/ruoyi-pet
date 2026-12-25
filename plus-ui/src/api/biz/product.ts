import request from '@/utils/request'

export function getProductPage(params: any) {
  return request.get('/product/page', { params })
}

export function getProductList(params?: any) {
  return request.get('/product/list', { params })
}

export function getProductCategoryList() {
  return request.get('/product-category/list')
}

export function getProductDetail(id: number) {
  return request.get(`/product/${id}`)
}

export function createProduct(data: any) {
  return request.post('/product', data)
}

export function updateProduct(data: any) {
  return request.put('/product', data)
}

export function deleteProduct(id: number) {
  return request.delete(`/product/${id}`)
}

export function getProductByBarcode(barcode: string) {
  return request.get('/product/by-barcode', { params: { barcode } })
}