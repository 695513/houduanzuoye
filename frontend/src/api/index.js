import http from './http'

export const authApi = {
  login: data => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout'),
  me: () => http.get('/auth/me')
}

export const deviceApi = {
  page: params => http.get('/devices', { params }),
  detail: id => http.get(`/devices/${id}`),
  create: data => http.post('/devices', data),
  update: (id, data) => http.put(`/devices/${id}`, data),
  remove: id => http.delete(`/devices/${id}`),
  categories: () => http.get('/categories')
}

export const borrowApi = {
  create: (data, idempotencyKey) => http.post('/borrows', data,
    idempotencyKey ? { headers: { 'Idempotency-Key': idempotencyKey } } : undefined),
  mine: params => http.get('/borrows/mine', { params }),
  pageAll: params => http.get('/borrows', { params }),
  approve: id => http.put(`/borrows/${id}/approve`),
  reject: (id, reason) => http.put(`/borrows/${id}/reject`, { reason }),
  pickup: id => http.put(`/borrows/${id}/pickup`),
  giveBack: id => http.put(`/borrows/${id}/return`),
  renew: id => http.put(`/borrows/${id}/renew`),
  markOverdue: () => http.post('/borrows/overdue/mark'),
  cancel: id => http.put(`/borrows/${id}/cancel`),
  applyReturn: id => http.put(`/borrows/${id}/return-apply`),
  acceptReturn: id => http.put(`/borrows/${id}/return-accept`),
  rejectReturn: id => http.put(`/borrows/${id}/return-reject`)
}

export const repairApi = {
  create: data => http.post('/repairs', data),
  mine: params => http.get('/repairs/mine', { params }),
  pageAll: params => http.get('/repairs', { params }),
  assign: (id, assigneeId) => http.put(`/repairs/${id}/assign`, { assigneeId }),
  complete: (id, repairResult) => http.put(`/repairs/${id}/complete`, { repairResult }),
  close: id => http.put(`/repairs/${id}/close`)
}

export const systemApi = {
  users: params => http.get('/users', { params }),
  updateStatus: (id, status) => http.patch(`/users/${id}/status`, { status }),
  assignRoles: (id, ids) => http.put(`/users/${id}/roles`, { ids }),
  repairers: () => http.get('/users/repairers'),
  roles: () => http.get('/roles'),
  permissions: () => http.get('/permissions'),
  assignPermissions: (id, ids) => http.put(`/roles/${id}/permissions`, { ids }),
  logs: params => http.get('/logs', { params })
}
