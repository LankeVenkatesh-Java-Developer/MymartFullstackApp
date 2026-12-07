import api from './api'

export const paymentGatewayService = {
  getSettings: async () => {
    const response = await api.get('/admin/payment-gateway/settings')
    return response.data
  },

  saveSettings: async (settings) => {
    const response = await api.put('/admin/payment-gateway/settings', settings)
    return response.data
  },

  createSettings: async (settings) => {
    const response = await api.post('/admin/payment-gateway/settings', settings)
    return response.data
  },

  toggleGateway: async (enabled) => {
    const response = await api.patch('/admin/payment-gateway/toggle', null, {
      params: { enabled },
    })
    return response.data
  },

  testConnection: async () => {
    const response = await api.post('/admin/payment-gateway/test-connection')
    return response.data
  },
}
