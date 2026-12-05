import api from './api'

export const reviewService = {
  getProductReviews: async (productId, params) => {
    const response = await api.get(`/products/${productId}/reviews`, { params })
    return response.data
  },

  getMyReview: async (productId) => {
    const response = await api.get(`/products/${productId}/reviews/me`)
    return response.data
  },

  createReview: async (productId, reviewData) => {
    const response = await api.post(`/products/${productId}/reviews`, reviewData)
    return response.data
  },

  updateReview: async (productId, reviewId, reviewData) => {
    const response = await api.put(`/products/${productId}/reviews/${reviewId}`, reviewData)
    return response.data
  },

  deleteReview: async (productId, reviewId) => {
    const response = await api.delete(`/products/${productId}/reviews/${reviewId}`)
    return response.data
  },
}
