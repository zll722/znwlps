import request from '@/utils/request'

export const statApi = {
  overview: () => request.get('/api/admin/stat/overview'),
  orderStat: (days = 7) => request.get('/api/admin/stat/orders', { params: { days } }),
  driverRank: (limit = 10) => request.get('/api/admin/stat/drivers', { params: { limit } }),
  revenue: (days = 30) => request.get('/api/admin/stat/revenue', { params: { days } }),
  heatmap: () => request.get('/api/admin/stat/heatmap'),
  driverPerformance: () => request.get('/api/driver/stat/performance')
}

export const adminApi = {
  warehouses: (params?: any) => request.get('/api/admin/warehouses', { params }),
  addWarehouse: (data: any) => request.post('/api/admin/warehouses', data),
  updateWarehouse: (id: number, data: any) => request.put(`/api/admin/warehouses/${id}`, data),
  deleteWarehouse: (id: number) => request.delete(`/api/admin/warehouses/${id}`),
  warehouseStock: (id: number) => request.get(`/api/admin/warehouses/${id}/stock`),
  warehouseInStockOrders: (id: number) => request.get(`/api/admin/warehouses/${id}/in-stock-orders`),
  inoutRecords: (params?: any) => request.get('/api/admin/inout-records', { params }),

  vehicles: (params?: any) => request.get('/api/admin/vehicles', { params }),
  addVehicle: (data: any) => request.post('/api/admin/vehicles', data),
  updateVehicle: (id: number, data: any) => request.put(`/api/admin/vehicles/${id}`, data),
  deleteVehicle: (id: number) => request.delete(`/api/admin/vehicles/${id}`),
  bindDriver: (id: number, driverId: number) =>
    request.post(`/api/admin/vehicles/${id}/bind`, { driverId }),
  unbindDriver: (id: number) => request.delete(`/api/admin/vehicles/${id}/bind`),

  dispatchLogs: (params?: any) => request.get('/api/admin/dispatch/logs', { params }),
  dispatchRules: () => request.get('/api/admin/dispatch/rules'),
  updateRule: (id: number, data: any) => request.put(`/api/admin/dispatch/rules/${id}`, data),
  manualDispatch: (orderId: number) => request.post(`/api/admin/dispatch/manual/${orderId}`),

  aiForecast: (days = 30) => request.get('/api/admin/ai/forecast', { params: { days } }),
  aiAnomalyAnalysis: (id: number) => request.post(`/api/admin/ai/anomaly-analysis/${id}`),
  anomalies: (status?: number) => request.get('/api/admin/ai/anomalies', { params: { status } }),
  handleAnomaly: (id: number, data: any) => request.put(`/api/admin/ai/anomalies/${id}/handle`, data),

  announcements: () => request.get('/api/admin/announcements'),
  sendAnnouncement: (data: any) => request.post('/api/admin/announcements', data),
  updateAnnouncement: (id: number, data: any) => request.put(`/api/admin/announcements/${id}`, data),
  deleteAnnouncement: (id: number) => request.delete(`/api/admin/announcements/${id}`),

  uploadFile: (file: File, dir = 'common') => {
    const form = new FormData()
    form.append('file', file)
    form.append('dir', dir)
    return request.post('/api/file/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
