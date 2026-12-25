import request from '@/utils/request'

export function getCouponPage(params: any) { return request.get('/marketing/coupon/page', { params }) }
export function createCoupon(data: any) { return request.post('/marketing/coupon', data) }
export function updateCoupon(data: any) { return request.put('/marketing/coupon', data) }
export function deleteCoupon(id: number) { return request.delete('/marketing/coupon/' + id) }
export function issueCoupon(couponId: number, memberIds: number[]) { return request.post('/marketing/coupon/issue', { couponId, memberIds }) }
export function receiveCoupon(couponId: number) { return request.post('/marketing/coupon/receive/' + couponId) }
export function redeemCoupon(id: number) { return request.post('/marketing/coupon/redeem/' + id) }

export function getActivityPage(params: any) { return request.get('/marketing/activity/page', { params }) }
export function createActivity(data: any) { return request.post('/marketing/activity', data) }
export function updateActivity(data: any) { return request.put('/marketing/activity', data) }
export function deleteActivity(id: number) { return request.delete('/marketing/activity/' + id) }
export function startActivity(id: number) { return request.post('/marketing/activity/' + id + '/start') }
export function endActivity(id: number) { return request.post('/marketing/activity/' + id + '/end') }

export function getPointsRulePage(params: any) { return request.get('/marketing/points-rule/page', { params }) }
export function createPointsRule(data: any) { return request.post('/marketing/points-rule', data) }
export function updatePointsRule(data: any) { return request.put('/marketing/points-rule', data) }
export function deletePointsRule(id: number) { return request.delete('/marketing/points-rule/' + id) }

export function getPointsExchangePage(params: any) { return request.get('/marketing/points-exchange/page', { params }) }
export function createPointsExchange(data: any) { return request.post('/marketing/points-exchange', data) }
export function deletePointsExchange(id: number) { return request.delete('/marketing/points-exchange/' + id) }
export function exchangePoints(id: number) { return request.post('/marketing/points-exchange/' + id + '/exchange') }