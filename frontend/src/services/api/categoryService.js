import api from './api'

export const categoryService = {
  getCategories: async (params) => {
    const response = await api.get('/categories', { params })
    return response.data
  },

  getAdminCategories: async (params) => {
    const response = await api.get('/admin/categories', { params })
    return response.data
  },

  getCategoryOptions: async () => {
    const response = await api.get('/admin/categories/options')
    return response.data
  },

  getCategoryById: async (id) => {
    const response = await api.get(`/categories/${id}`)
    return response.data
  },

  createCategory: async (categoryData) => {
    const response = await api.post('/categories', categoryData)
    return response.data
  },

  updateCategory: async (id, categoryData) => {
    const response = await api.put(`/categories/${id}`, categoryData)
    return response.data
  },

  deleteCategory: async (id) => {
    const response = await api.delete(`/categories/${id}`)
    return response.data
  },

  getCategoryTree: async () => {
    const response = await api.get('/categories/tree')
    return response.data
  },

  getFeaturedCategories: async () => {
    const response = await api.get('/categories/featured')
    return response.data
  },
}
