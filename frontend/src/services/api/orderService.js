import api from './api'

export const orderService = {
  createOrder: async (orderData) => {
    const response = await api.post('/orders', orderData)
    return response.data
  },

  getOrders: async (params) => {
    const response = await api.get('/orders', { params })
    return response.data
  },

  getOrderById: async (id) => {
    const response = await api.get(`/orders/${id}`)
    return response.data
  },

  updateOrderStatus: async (id, status) => {
    const response = await api.put(`/orders/${id}/status`, { status })
    return response.data
  },

  cancelOrder: async (id, reason) => {
    const response = await api.post(`/orders/${id}/cancel`, { reason })
    return response.data
  },

  getOrderHistory: async () => {
    const response = await api.get('/orders/history')
    return response.data
  },

  getOrderTracking: async (id) => {
    const response = await api.get(`/orders/${id}/tracking`)
    return response.data
  },

  getAdminOrders: async (params) => {
    const response = await api.get('/admin/orders', { params })
    return response.data
  },

  updateOrderAdmin: async (id, orderData) => {
    const response = await api.put(`/admin/orders/${id}`, orderData)
    return response.data
  },
}
