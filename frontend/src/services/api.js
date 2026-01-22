import axios from 'axios'

const API_BASE_URL = '/api'

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
})

// Request interceptor to add auth token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// Response interceptor to handle token refresh
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config
    
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true
      
      try {
        const refreshToken = localStorage.getItem('refreshToken')
        if (refreshToken) {
          const response = await axios.post(`${API_BASE_URL}/auth/refresh`, {
            refreshToken
          })
          
          const { accessToken, refreshToken: newRefreshToken } = response.data
          localStorage.setItem('accessToken', accessToken)
          localStorage.setItem('refreshToken', newRefreshToken)
          
          originalRequest.headers.Authorization = `Bearer ${accessToken}`
          return api(originalRequest)
        }
      } catch (refreshError) {
        localStorage.removeItem('accessToken')
        localStorage.removeItem('refreshToken')
        window.location.href = '/login'
      }
    }
    
    return Promise.reject(error)
  }
)

// Auth API
export const authAPI = {
  login: (email, password) => api.post('/auth/login', { email, password }),
  register: (email, password, fullName) => api.post('/auth/register', { email, password, fullName }),
  logout: () => api.post('/auth/logout'),
  me: () => api.get('/auth/me'),
  refresh: (refreshToken) => api.post('/auth/refresh', { refreshToken })
}

// Files API
export const filesAPI = {
  getAll: (folderId = null) => api.get('/files', { params: { folderId } }),
  getById: (id) => api.get(`/files/${id}`),
  initiateUpload: (data) => api.post('/files/upload/initiate', data),
  completeUpload: (id) => api.post(`/files/${id}/upload/complete`),
  delete: (id) => api.delete(`/files/${id}`),
  download: (id) => api.get(`/files/${id}/download`),
  star: (id) => api.post(`/files/${id}/star`),
  unstar: (id) => api.delete(`/files/${id}/star`),
  move: (id, folderId) => api.put(`/files/${id}/move`, { folderId }),
  rename: (id, name) => api.put(`/files/${id}/rename`, { name })
}

// Folders API
export const foldersAPI = {
  getAll: (parentId = null) => api.get('/folders', { params: { parentId } }),
  getById: (id) => api.get(`/folders/${id}`),
  create: (name, parentId = null) => api.post('/folders', { name, parentId }),
  delete: (id) => api.delete(`/folders/${id}`),
  star: (id) => api.post(`/folders/${id}/star`),
  unstar: (id) => api.delete(`/folders/${id}/star`),
  move: (id, parentId) => api.put(`/folders/${id}/move`, { parentId }),
  rename: (id, name) => api.put(`/folders/${id}/rename`, { name })
}

// Shares API
export const sharesAPI = {
  getSharedWithMe: () => api.get('/shares/with-me'),
  getSharedByMe: () => api.get('/shares/by-me'),
  share: (data) => api.post('/shares', data),
  removeShare: (id) => api.delete(`/shares/${id}`),
  createLink: (data) => api.post('/shares/link', data),
  getLink: (token) => api.get(`/shares/link/${token}`),
  deleteLink: (id) => api.delete(`/shares/link/${id}`)
}

// Trash API
export const trashAPI = {
  getAll: () => api.get('/trash'),
  restore: (id, type) => api.post(`/trash/${type}/${id}/restore`),
  permanentDelete: (id, type) => api.delete(`/trash/${type}/${id}`),
  emptyTrash: () => api.delete('/trash/empty')
}

// Search API
export const searchAPI = {
  search: (query) => api.get('/search', { params: { q: query } })
}

// Starred API
export const starredAPI = {
  getAll: () => api.get('/starred')
}

export default api
