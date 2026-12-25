import request from '@/utils/request'

export interface DictType {
  id?: number
  tenantId?: number
  typeCode: string
  typeName: string
  description?: string
  sort?: number
  status?: number
}

export interface DictData {
  id?: number
  tenantId?: number
  typeCode: string
  dictLabel: string
  dictValue: string
  cssClass?: string
  listClass?: string
  isDefault?: number
  sort?: number
  status?: number
  remark?: string
}

export function getDictTypePage(params: { pageNum: number; pageSize: number; keyword?: string; status?: number }) {
  return request.get('/system/dict/type/list', { params })
}

export function getDictTypeList(status?: number) {
  return request.get('/system/dict/type/list', { params: status !== undefined ? { status } : {} })
}

export function getDictTypeById(id: number) {
  return request.get(`/system/dict/type/${id}`)
}

export function createDictType(data: DictType) {
  return request.post('/system/dict/type', data)
}

export function updateDictType(data: DictType) {
  return request.put('/system/dict/type', data)
}

export function deleteDictType(id: number) {
  return request.delete(`/system/dict/type/${id}`)
}

export function getDictDataPage(params: { pageNum: number; pageSize: number; typeCode?: string; keyword?: string; status?: number }) {
  return request.get('/system/dict/data/list', { params })
}

export function getDictDataListByType(typeCode: string) {
  return request.get(`/system/dict/data/type/${typeCode}`)
}

export function getDictDataById(id: number) {
  return request.get(`/system/dict/data/${id}`)
}

export function createDictData(data: DictData) {
  return request.post('/system/dict/data', data)
}

export function updateDictData(data: DictData) {
  return request.put('/system/dict/data', data)
}

export function deleteDictData(id: number) {
  return request.delete(`/system/dict/data/${id}`)
}
