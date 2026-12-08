import api from './api'

export const productService = {
  getProducts: async (params) => {
    const response = await api.get('/products', { params })
    return response.data
  },

  getAdminProducts: async (params) => {
    const response = await api.get('/admin/products', { params })
    return response.data
  },

  getProductById: async (id) => {
    const response = await api.get(`/products/${id}`)
    return response.data
  },

  getAdminProductById: async (id) => {
    const response = await api.get(`/admin/products/${id}`)
    return response.data
  },

  getProductBySlug: async (slug) => {
    const response = await api.get(`/products/slug/${slug}`)
    return response.data
  },

  createProduct: async (productData) => {
    const response = await api.post('/products', productData)
    return response.data
  },

  updateProduct: async (id, productData) => {
    const response = await api.put(`/products/${id}`, productData)
    return response.data
  },

  deleteProduct: async (id) => {
    const response = await api.delete(`/products/${id}`)
    return response.data
  },

  searchProducts: async (query) => {
    const response = await api.get('/products/search', { params: { q: query } })
    return response.data
  },

  getFeaturedProducts: async () => {
    const response = await api.get('/products/featured')
    return response.data
  },

  getTrendingProducts: async () => {
    const response = await api.get('/products/trending')
    return response.data
  },

  getBestSellers: async () => {
    const response = await api.get('/products/best-sellers')
    return response.data
  },

  getLatestArrivals: async () => {
    const response = await api.get('/products/latest')
    return response.data
  },

  getSpecialOffers: async () => {
    const response = await api.get('/products/offers')
    return response.data
  },

  uploadProductImage: async (id, file, primary = false) => {
    const formData = new FormData()
    formData.append('file', file)
    const response = await api.post(`/products/${id}/images`, formData, {
      params: { primary },
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return response.data
  },

  removeProductImage: async (id, url) => {
    const response = await api.delete(`/products/${id}/images`, { params: { url } })
    return response.data
  },

  setPrimaryProductImage: async (id, url) => {
    const response = await api.put(`/products/${id}/images/primary`, { url })
    return response.data
  },

  uploadImage: async (file, directory = 'misc') => {
    const formData = new FormData()
    formData.append('file', file)
    const response = await api.post('/uploads/images', formData, {
      params: { directory },
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return response.data
  },
}
