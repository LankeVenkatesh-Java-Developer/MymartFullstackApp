import api from './api'

export const adminPaymentService = {
  getPayments: async (params) => {
    const response = await api.get('/admin/payments', { params })
    return response.data
  },

  getPayment: async (id) => {
    const response = await api.get(`/admin/payments/${id}`)
    return response.data
  },

  getStatistics: async () => {
    const response = await api.get('/admin/payments/statistics')
    return response.data
  },

  refundPayment: async (id, refundData) => {
    const response = await api.post(`/admin/payments/${id}/refund`, refundData)
    return response.data
  },
}
