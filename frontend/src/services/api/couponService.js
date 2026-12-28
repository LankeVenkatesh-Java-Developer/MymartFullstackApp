import api from './api'

export const couponService = {
  getCoupons: async () => {
    const response = await api.get('/admin/coupons')
    return response.data
  },

  getCoupon: async (id) => {
    const response = await api.get(`/admin/coupons/${id}`)
    return response.data
  },

  createCoupon: async (coupon) => {
    const response = await api.post('/admin/coupons', coupon)
    return response.data
  },

  updateCoupon: async (id, coupon) => {
    const response = await api.put(`/admin/coupons/${id}`, coupon)
    return response.data
  },

  toggleCoupon: async (id) => {
    const response = await api.patch(`/admin/coupons/${id}/toggle`)
    return response.data
  },

  deleteCoupon: async (id) => {
    const response = await api.delete(`/admin/coupons/${id}`)
    return response.data
  },
}
