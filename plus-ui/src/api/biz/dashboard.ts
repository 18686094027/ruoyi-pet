import request from '@/utils/request'

export function getDashboardStats() {
  return request.get('/cashier/dashboard/stats')
}

export function getRecentOrders() {
  return request.get('/cashier/dashboard/recent-orders')
}

export function getSalesTrend(days: number = 7) {
  return request.get('/cashier/dashboard/sales-trend', { params: { days } })
}

export function getDashboardTodos() {
  return request.get('/cashier/dashboard/todos')
}
