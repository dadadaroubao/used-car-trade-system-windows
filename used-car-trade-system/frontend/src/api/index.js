import http from './http'

export const authApi = {
  login: (payload) => http.post('/api/auth/login', payload),
  register: (payload) => http.post('/api/auth/register', payload),
}

export const carApi = {
  list: (params) => http.get('/api/cars', { params }),
  detail: (id) => http.get(`/api/cars/${id}`),
  create: (payload) => http.post('/api/cars', payload),
  update: (id, payload) => http.put(`/api/cars/${id}`, payload),
  buy: (id) => http.post(`/api/cars/${id}/buy`),
  mine: () => http.get('/api/cars/mine'),
  favorites: () => http.get('/api/cars/favorites'),
  favoriteToggle: (id) => http.post(`/api/cars/${id}/favorite`),
  tradeRecords: (params) => http.get('/api/cars/trade-records', { params }),
}

export const fileApi = {
  upload(file) {
    const formData = new FormData()
    formData.append('file', file)
    return http.post('/api/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
}

export const orderApi = {
  createInquiry: (payload) => http.post('/api/orders/inquiry', payload),
  mine: () => http.get('/api/orders/mine'),
}

export const analyticsApi = {
  dashboard: () => http.get('/api/analytics/dashboard'),
  recommendations: () => http.get('/api/recommendations/me'),
  predictPrice: (payload) => http.post('/api/predict/price', payload),
}

export const adminApi = {
  pendingCars: () => http.get('/api/admin/cars/pending'),
  reviewCar: (id, payload) => http.post(`/api/admin/cars/${id}/review`, payload),
  tradeRecords: (params) => http.get('/api/admin/trade-records', { params }),
}
