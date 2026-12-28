import api from './api'

export const announcementService = {
  // Public
  getAnnouncements: async () => {
    const response = await api.get('/announcements')
    return response.data
  },

  // Admin
  getAdminAnnouncements: async () => {
    const response = await api.get('/admin/announcements')
    return response.data
  },

  createAnnouncement: async (announcementData) => {
    const response = await api.post('/admin/announcements', announcementData)
    return response.data
  },

  updateAnnouncement: async (id, announcementData) => {
    const response = await api.put(`/admin/announcements/${id}`, announcementData)
    return response.data
  },

  setAnnouncementStatus: async (id, active) => {
    const response = await api.patch(`/admin/announcements/${id}/status`, { active })
    return response.data
  },

  deleteAnnouncement: async (id) => {
    const response = await api.delete(`/admin/announcements/${id}`)
    return response.data
  },
}
