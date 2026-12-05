import api from './api'

export const adminService = {
  getDashboardStats: async () => {
    const response = await api.get('/admin/dashboard/stats')
    return response.data
  },

  getRevenueChart: async (params) => {
    const response = await api.get('/admin/dashboard/revenue', { params })
    return response.data
  },

  getOrdersChart: async (params) => {
    const response = await api.get('/admin/dashboard/orders', { params })
    return response.data
  },

  getCategoryDistribution: async () => {
    const response = await api.get('/admin/dashboard/categories')
    return response.data
  },

  getTopSellingProducts: async (params) => {
    const response = await api.get('/admin/dashboard/top-products', { params })
    return response.data
  },

  getRecentOrders: async (params) => {
    const response = await api.get('/admin/dashboard/recent-orders', { params })
    return response.data
  },

  getRecentCustomers: async (params) => {
    const response = await api.get('/admin/dashboard/recent-customers', { params })
    return response.data
  },

  getLowStockProducts: async () => {
    const response = await api.get('/admin/dashboard/low-stock')
    return response.data
  },

  getCustomers: async (params) => {
    const response = await api.get('/admin/customers', { params })
    return response.data
  },

  updateCustomerStatus: async (id, status) => {
    const response = await api.put(`/admin/customers/${id}/status`, { status })
    return response.data
  },

  getCustomerOrders: async (customerId, params) => {
    const response = await api.get(`/admin/customers/${customerId}/orders`, { params })
    return response.data
  },
}
