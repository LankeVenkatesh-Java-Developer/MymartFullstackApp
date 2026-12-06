import api from './api'

export const emailService = {
  getSettings: async () => {
    const response = await api.get('/admin/email/settings')
    return response.data
  },

  saveSettings: async (settings) => {
    const response = await api.put('/admin/email/settings', settings)
    return response.data
  },

  testConnection: async () => {
    const response = await api.post('/admin/email/test-connection')
    return response.data
  },

  sendTestEmail: async (to) => {
    const response = await api.post('/admin/email/test-email', { to })
    return response.data
  },
}
