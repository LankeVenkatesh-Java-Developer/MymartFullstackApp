import api from './api'

export const bannerService = {
  // Public
  getBanners: async () => {
    const response = await api.get('/banners')
    return response.data
  },

  // Admin
  getAdminBanners: async () => {
    const response = await api.get('/admin/banners')
    return response.data
  },

  createBanner: async (bannerData) => {
    const response = await api.post('/admin/banners', bannerData)
    return response.data
  },

  updateBanner: async (id, bannerData) => {
    const response = await api.put(`/admin/banners/${id}`, bannerData)
    return response.data
  },

  setBannerStatus: async (id, active) => {
    const response = await api.patch(`/admin/banners/${id}/status`, { active })
    return response.data
  },

  deleteBanner: async (id) => {
    const response = await api.delete(`/admin/banners/${id}`)
    return response.data
  },
}
