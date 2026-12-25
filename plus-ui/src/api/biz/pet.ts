import request from '@/utils/request'

export function getPetPage(params: any) {
  return request.get('/pet/page', { params })
}

export function getPetList(params?: any) {
  return request.get('/pet/list', { params })
}

export function getPetDetail(id: number) {
  return request.get(`/pet/${id}`)
}

export function createPet(data: any) {
  return request.post('/pet', data)
}

export function updatePet(data: any) {
  return request.put('/pet', data)
}

export function deletePet(id: number) {
  return request.delete(`/pet/${id}`)
}

export function syncSharedPets() {
  return request.post('/pet/sync-shared')
}
