import request from '@/utils/request'

export function getUserPage(params: any) {
  return request.get('/system/user/page', { params })
}

export function getUserList(params?: any) {
  return request.get('/system/user/list', { params })
}

export function getUserDetail(id: number) {
  return request.get(`/system/user/${id}`)
}

export function createUser(data: any) {
  return request.post('/system/user', data)
}

export function updateUser(data: any) {
  return request.put('/system/user', data)
}

export function deleteUser(id: number) {
  return request.delete(`/system/user/${id}`)
}

export function updateUserStatus(id: number, status: number) {
  return request.put(`/system/user/${id}/status`, null, { params: { status } })
}

export function resetUserPassword(id: number) {
  return request.put(`/system/user/${id}/reset-password`)
}

export function getRoleList(params?: any) {
  return request.get('/system/role/list', { params })
}

export function getRoleDetail(id: number) {
  return request.get(`/system/role/${id}`)
}

export function createRole(data: any) {
  return request.post('/system/role', data)
}

export function updateRole(data: any) {
  return request.put('/system/role', data)
}

export function deleteRole(id: number) {
  return request.delete(`/system/role/${id}`)
}

export function getRoleMenuIds(roleId: number) {
  return request.get(`/system/role/${roleId}/menu-ids`)
}

export function assignRoleMenus(roleId: number, menuIds: number[]) {
  return request.post(`/system/role/${roleId}/menus`, menuIds)
}

export function getMenuList() {
  return request.get('/system/menu/list')
}

export function getMenuDetail(id: number) {
  return request.get(`/system/menu/${id}`)
}

export function createMenu(data: any) {
  return request.post('/system/menu', data)
}

export function updateMenu(data: any) {
  return request.put('/system/menu', data)
}

export function deleteMenu(id: number) {
  return request.delete(`/system/menu/${id}`)
}

export async function getStoreList(params?: any) {
  const res: any = await request.get('/system/dept/list', { params: { ...params, deptCategory: 'shop' } })
  const list = Array.isArray(res.data) ? res.data : []
  const mapped = list.map((d: any) => ({
    ...d,
    id: d.deptId ?? d.id,
    storeName: d.deptName ?? d.storeName
  }))
  return { ...res, data: mapped }
}
