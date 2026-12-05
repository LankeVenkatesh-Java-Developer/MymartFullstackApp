import api from './api'

export const reportService = {
  generateProductReport: async (params) => {
    const response = await api.get('/reports/products', { params })
    return response.data
  },

  generateCategoryReport: async (params) => {
    const response = await api.get('/reports/categories', { params })
    return response.data
  },

  generateCustomerReport: async (params) => {
    const response = await api.get('/reports/customers', { params })
    return response.data
  },

  generateOrderReport: async (params) => {
    const response = await api.get('/reports/orders', { params })
    return response.data
  },

  generateRevenueReport: async (params) => {
    const response = await api.get('/reports/revenue', { params })
    return response.data
  },

  generateInventoryReport: async (params) => {
    const response = await api.get('/reports/inventory', { params })
    return response.data
  },

  downloadReport: async (reportType, params) => {
    const response = await api.get(`/reports/download/${reportType}`, { 
      params,
      responseType: 'blob'
    })
    return response.data
  },
}
