import request from '@/utils/request'

export function getFinanceStatistics(params?: any) {
  return request.get('/finance/statistics', { params })
}

export function getFinanceFlow(params?: any) {
  return request.get('/finance/flow', { params })
}