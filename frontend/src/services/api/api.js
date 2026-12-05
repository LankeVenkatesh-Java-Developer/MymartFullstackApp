import axios from 'axios'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
})

let isRefreshing = false
let refreshQueue = []

const processQueue = (error, token = null) => {
  refreshQueue.forEach(({ resolve, reject }) => {
    if (error) reject(error)
    else resolve(token)
  })
  refreshQueue = []
}

const clearAuthAndRedirect = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('user')
  if (!window.location.pathname.startsWith('/auth')) {
    window.location.href = '/auth/login'
  }
}

// Request interceptor to add auth token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    config.metadata = { startTime: new Date() }
    return config
  },
  (error) => Promise.reject(error)
)

// Response interceptor: refresh access token on 401, then retry once
api.interceptors.response.use(
  (response) => {
    const endTime = new Date()
    const duration = endTime - response.config.metadata?.startTime
    if (duration) {
      console.log(`${response.config.method?.toUpperCase()} ${response.config.url} - ${duration}ms`)
    }
    return response
  },
  async (error) => {
    const originalRequest = error.config

    if (error.response?.status === 401 && !originalRequest._retry) {
      const refreshToken = localStorage.getItem('refreshToken')
      const isAuthEndpoint = originalRequest.url?.includes('/auth/login') ||
        originalRequest.url?.includes('/auth/register') ||
        originalRequest.url?.includes('/auth/refresh-token')

      if (refreshToken && !isAuthEndpoint) {
        if (isRefreshing) {
          return new Promise((resolve, reject) => {
            refreshQueue.push({ resolve, reject })
          }).then((token) => {
            originalRequest.headers.Authorization = `Bearer ${token}`
            return api(originalRequest)
          })
        }

        originalRequest._retry = true
        isRefreshing = true

        try {
          const { data } = await axios.post(`${API_BASE_URL}/auth/refresh-token`, { refreshToken })
          const payload = data?.data || data
          const newToken = payload.accessToken || payload.token
          const newRefresh = payload.refreshToken
          if (newToken) {
            localStorage.setItem('token', newToken)
            if (newRefresh) localStorage.setItem('refreshToken', newRefresh)
            processQueue(null, newToken)
            originalRequest.headers.Authorization = `Bearer ${newToken}`
            return api(originalRequest)
          }
          throw new Error('No token in refresh response')
        } catch (refreshError) {
          processQueue(refreshError, null)
          clearAuthAndRedirect()
          return Promise.reject(refreshError)
        } finally {
          isRefreshing = false
        }
      }

      clearAuthAndRedirect()
    }

    if (error.response) {
      const { status, data } = error.response
      const message = data?.message || data?.error || `Request failed with status ${status}`
      switch (status) {
        case 400:
        case 409:
        case 422:
          console.error('Request error:', message)
          break
        case 403:
          console.error('Forbidden:', message)
          break
        case 404:
          console.error('Not found:', message)
          break
        case 429:
          console.error('Too many requests')
          break
        case 500:
          console.error('Server error:', message)
          break
        default:
          console.error('API error:', message)
      }
      error.apiMessage = message
    } else if (error.request) {
      error.apiMessage = 'Network error: unable to reach the server'
      console.error(error.apiMessage)
    } else {
      error.apiMessage = error.message
      console.error('Error:', error.message)
    }

    return Promise.reject(error)
  }
)

export default api
