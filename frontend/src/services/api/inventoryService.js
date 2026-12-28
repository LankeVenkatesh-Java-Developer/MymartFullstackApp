import api from './api'

export const inventoryService = {
  getTransactions: async (params = {}) => {
    const response = await api.get('/admin/inventory/transactions', { params })
    return response.data
  },

  getTransactionsByProduct: async (productId) => {
    const response = await api.get(`/admin/inventory/transactions/product/${productId}`)
    return response.data
  },

  getTransactionsByOrder: async (orderId) => {
    const response = await api.get(`/admin/inventory/transactions/order/${orderId}`)
    return response.data
  },

  adjustStock: async (adjustment) => {
    const response = await api.post('/admin/inventory/adjust', adjustment)
    return response.data
  },

  getLowStock: async (threshold = 5, limit) => {
    const response = await api.get('/admin/inventory/low-stock', {
      params: { threshold, ...(limit ? { limit } : {}) },
    })
    return response.data
  },
}
