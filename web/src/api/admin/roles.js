import adminHttp from '@/utils/admin/request'

/** B-B12-11~15 角色管理（04 §4.11） */
export function listRoles() {
  return adminHttp.get('/admin/roles')
}

export function createRole(data) {
  return adminHttp.post('/admin/roles', data)
}

export function updateRole(id, data) {
  return adminHttp.put(`/admin/roles/${id}`, data)
}

export function deleteRole(id, confirm) {
  return adminHttp.delete(`/admin/roles/${id}`, { params: { confirm } })
}

/** 菜单分配（menu_ids 全量覆盖 + 幂等键） */
export function assignRoleMenus(id, menuIds, idempotencyKey) {
  return adminHttp.put(
    `/admin/roles/${id}/menus`,
    { menu_ids: menuIds },
    { headers: { 'Idempotency-Key': idempotencyKey } }
  )
}
