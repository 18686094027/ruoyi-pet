import request from '@/utils/request'

export function getVaccinePage(params: any) { return request.get('/health/vaccine/page', { params }) }
export function createVaccine(data: any) { return request.post('/health/vaccine', data) }
export function updateVaccine(data: any) { return request.put('/health/vaccine', data) }
export function deleteVaccine(id: number) { return request.delete('/health/vaccine/' + id) }

export function getDewormPage(params: any) { return request.get('/health/deworm/page', { params }) }
export function createDeworm(data: any) { return request.post('/health/deworm', data) }
export function updateDeworm(data: any) { return request.put('/health/deworm', data) }
export function deleteDeworm(id: number) { return request.delete('/health/deworm/' + id) }

export function getWeightPage(params: any) { return request.get('/health/weight/page', { params }) }
export function createWeight(data: any) { return request.post('/health/weight', data) }

export function getHealthRecordPage(params: any) { return request.get('/health/record/page', { params }) }
export function createHealthRecord(data: any) { return request.post('/health/record', data) }
export function updateHealthRecord(data: any) { return request.put('/health/record', data) }
export function deleteHealthRecord(id: number) { return request.delete('/health/record/' + id) }

export function getExpiringVaccines(days: number) { return request.get('/health/vaccine/expiring', { params: { days } }) }
export function getExpiringDeworms(days: number) { return request.get('/health/deworm/expiring', { params: { days } }) }