import axios from 'axios'

const api = axios.create({ baseURL: '', timeout: 15000 })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('parkflow_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('parkflow_token')
      localStorage.removeItem('parkflow_user')
    }
    const status = error.response?.status
    const messages = {400:'Invalid request. Please check the submitted information.',401:'Session expired or invalid credentials.',404:'The requested record was not found.',409:'This operation conflicts with the current record state.',500:'The server encountered an unexpected error.',503:'Downstream parking service is currently unavailable.'}
    error.userMessage = error.response?.data?.message || messages[status] || error.message || 'Unable to reach the backend API.'
    return Promise.reject(error)
  }
)

export const authApi = { login: (credentials) => api.post('/api/auth/login', credentials) }
export const slotApi = { list: () => api.get('/api/slots'), get: (id) => api.get(`/api/slots/${id}`), create: (data) => api.post('/api/slots', data), update: (id, data) => api.put(`/api/slots/${id}`, data), remove: (id) => api.delete(`/api/slots/${id}`), setAvailability: (id, available) => api.patch(`/api/slots/${id}/availability?available=${available}`) }
export const bookingApi = { list: () => api.get('/api/bookings'), get: (id) => api.get(`/api/bookings/${id}`), create: (data) => api.post('/api/bookings', data), cancel: (id) => api.patch(`/api/bookings/${id}/cancel`) }
export const paymentApi = { list: () => api.get('/api/payments'), get: (id) => api.get(`/api/payments/${id}`), byBooking: (bookingId) => api.get(`/api/payments/booking/${bookingId}`), create: (data) => api.post('/api/payments', data) }
export default api
