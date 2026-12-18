import adminHttp from '@/utils/admin/request'

/** B-B12-05~10 用户管理（04 §4.11）；请求体字段按契约 snake_case */
export function listUsers(params) {
  return adminHttp.get('/admin/users', { params })
}

export function createUser(data) {
  return adminHttp.post('/admin/users', data)
}

export function updateUser(id, data) {
  return adminHttp.put(`/admin/users/${id}`, data)
}

export function deleteUser(id, confirm) {
  return adminHttp.delete(`/admin/users/${id}`, { params: { confirm } })
}

export function restoreUser(id, idempotencyKey) {
  return adminHttp.post(`/admin/users/${id}/restore`, null, {
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

export function resetUserPassword(id, idempotencyKey) {
  return adminHttp.post(`/admin/users/${id}/password/reset`, null, {
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}
