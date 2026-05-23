import request from '@/utils/request'

export const orderApi = {
  estimate: (data: any) => request.post('/api/order/estimate', data),
  create: (data: any) => request.post('/api/order/create', data),
  pay: (id: number) => request.post(`/api/order/${id}/pay`),
  cancel: (id: number, reason?: string) => request.put(`/api/order/${id}/cancel`, { reason }),
  confirm: (id: number) => request.put(`/api/order/${id}/confirm`),
  review: (id: number, data: { rating: number; content: string }) =>
    request.post(`/api/order/${id}/review`, data),
  detail: (id: number) => request.get(`/api/order/${id}`),
  myOrders: (params?: any) => request.get('/api/user/orders', { params }),
  track: (id: number) => request.get(`/api/order/${id}/track`),
  uploadTrack: (id: number, data: any) => request.post(`/api/order/${id}/track`, data),
  notifications: () => request.get('/api/order/notifications'),
  markRead: (id: number) => request.put(`/api/order/notifications/${id}/read`),

  // 配送员
  driverOrders: (params?: any) => request.get('/api/driver/orders', { params }),
  nearbyOrders: (maxDistKm?: number) =>
    request.get('/api/driver/nearby-orders', { params: { maxDistKm: maxDistKm ?? 10 } }),
  reject: (id: number, reason?: string) =>
    request.put(`/api/driver/orders/${id}/reject`, { reason }),
  accept: (id: number) => request.put(`/api/driver/orders/${id}/accept`),
  pickup: (id: number) => request.put(`/api/driver/orders/${id}/pickup`),
  startDeliver: (id: number) => request.put(`/api/driver/orders/${id}/delivering`),
  finish: (id: number) => request.put(`/api/driver/orders/${id}/finish`),

  // 管理员
  adminOrders: (params?: any) => request.get('/api/admin/orders', { params }),
  adminDispatch: (id: number, driverId: number) =>
    request.put(`/api/admin/orders/${id}/dispatch`, { driverId }),
  adminClose: (id: number, reason?: string) =>
    request.put(`/api/admin/orders/${id}/close`, { reason })
}
