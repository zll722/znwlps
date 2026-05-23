import request from '@/utils/request'

export const userApi = {
  getProfile: () => request.get('/api/user/profile'),
  updateProfile: (data: any) => request.put('/api/user/profile', data),
  listAddresses: () => request.get('/api/user/addresses'),
  addAddress: (data: any) => request.post('/api/user/addresses', data),
  updateAddress: (id: number, data: any) => request.put(`/api/user/addresses/${id}`, data),
  deleteAddress: (id: number) => request.delete(`/api/user/addresses/${id}`),

  // 配送员
  getDriverProfile: () => request.get('/api/driver/profile'),
  updateDriverProfile: (data: any) => request.put('/api/driver/profile', data),
  getMyVehicle: () => request.get('/api/driver/vehicle'),
  submitAuth: (data: any) => request.post('/api/driver/auth', data),
  reportLocation: (data: { lat: number; lng: number }) =>
    request.post('/api/driver/location', data),
  toggleOnline: (onlineStatus: number) =>
    request.put('/api/driver/online', { onlineStatus }),

  // 管理员
  adminUsers: (params?: any) => request.get('/api/admin/users', { params }),
  adminDrivers: (params?: any) => request.get('/api/admin/drivers', { params }),
  updateStatus: (id: number, status: number) =>
    request.put(`/api/admin/users/${id}/status`, { status }),
  auditDriver: (id: number, authStatus: number, remark?: string) =>
    request.put(`/api/admin/drivers/${id}/auth`, { authStatus, remark }),
  deleteDriver: (id: number) => request.delete(`/api/admin/drivers/${id}`),
  createUser: (data: any) => request.post('/api/admin/users', data),
  updateUser: (id: number, data: any) => request.put(`/api/admin/users/${id}`, data),
  deleteUser: (id: number) => request.delete(`/api/admin/users/${id}`),
  createDriver: (data: any) => request.post('/api/admin/drivers', data),
  updateDriver: (id: number, data: any) => request.put(`/api/admin/drivers/${id}`, data),
}
