import request from '@/utils/request'

export function getSalesOverview(params?: any) { return request.get('/report/sales/overview', { params }) }
export function getSalesTrend(params: any) { return request.get('/report/sales/trend', { params }) }
export function getPayMethodStats(params?: any) { return request.get('/report/sales/pay-method', { params }) }
export function getProductRank(params: any) { return request.get('/report/sales/product-rank', { params }) }

export function getInventoryOverview() { return request.get('/report/inventory/overview') }
export function getLowStockWarning() { return request.get('/report/inventory/low-stock') }
export function getStockFlowReport(params: any) { return request.get('/report/inventory/flow', { params }) }

export function getMemberOverview() { return request.get('/report/member/overview') }
export function getRechargeStats(params: any) { return request.get('/report/member/recharge', { params }) }
export function getRfmStats() { return request.get('/report/member/rfm') }

export function getStaffRank(params: any) { return request.get('/report/staff/performance', { params }) }
export function getStaffPerformance(staffId: number, startTime: string, endTime: string) {
  return request.get('/report/staff/performance', { params: { staffId, startTime, endTime } })
}
