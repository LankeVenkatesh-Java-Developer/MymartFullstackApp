import api from './api'

export const cartService = {
  getCart: async () => {
    const response = await api.get('/cart')
    return response.data
  },

  addToCart: async (productId, quantity) => {
    const response = await api.post('/cart/items', { productId, quantity })
    return response.data
  },

  updateCartItem: async (itemId, quantity) => {
    const response = await api.put(`/cart/items/${itemId}`, { quantity })
    return response.data
  },

  removeFromCart: async (itemId) => {
    const response = await api.delete(`/cart/items/${itemId}`)
    return response.data
  },

  clearCart: async () => {
    const response = await api.delete('/cart')
    return response.data
  },

  applyCoupon: async (couponCode) => {
    const response = await api.post('/cart/coupon', { couponCode })
    return response.data
  },

  removeCoupon: async () => {
    const response = await api.delete('/cart/coupon')
    return response.data
  },
}
