import adminHttp from '@/utils/admin/request'

/** B-B12-16~19 菜单管理（04 §4.11，树形不分页） */
export function menuTree() {
  return adminHttp.get('/admin/menus')
}

export function createMenu(data) {
  return adminHttp.post('/admin/menus', data)
}

export function updateMenu(id, data) {
  return adminHttp.put(`/admin/menus/${id}`, data)
}

export function deleteMenu(id, confirm) {
  return adminHttp.delete(`/admin/menus/${id}`, { params: { confirm } })
}
