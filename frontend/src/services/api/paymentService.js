import api from './api'

export const paymentService = {
  initiatePayment: async (paymentData) => {
    const response = await api.post('/payments/create-order', paymentData)
    return response.data
  },

  verifyPayment: async (verifyData) => {
    const response = await api.post('/payments/verify', verifyData)
    return response.data
  },

  getPaymentById: async (id) => {
    const response = await api.get(`/payments/${id}`)
    return response.data
  },

  getPaymentStatus: async (id) => {
    const response = await api.get(`/payments/${id}/status`)
    return response.data
  },

  getPaymentsByOrder: async (orderId) => {
    const response = await api.get(`/payments/order/${orderId}`)
    return response.data
  },

  refundPayment: async (refundData) => {
    const response = await api.post('/payments/refund', refundData)
    return response.data
  },

  getPaymentMethods: async () => {
    const response = await api.get('/payments/methods')
    return response.data
  },

  getGatewayConfig: async () => {
    const response = await api.get('/payments/gateway-config')
    return response.data
  },

  getMyTransactions: async () => {
    const response = await api.get('/payments/my-transactions')
    return response.data
  },
}
