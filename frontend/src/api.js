async function request(url, options = {}) {
  const token = localStorage.getItem('tea_eye_token')
  const headers = { ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers }
  if (!(options.body instanceof FormData)) headers['Content-Type'] = 'application/json'
  const response = await fetch(url, { ...options, headers })
  if (!response.ok) {
    const error = await response.json().catch(() => ({}))
    if (response.status === 401) {
      localStorage.removeItem('tea_eye_token')
      window.dispatchEvent(new CustomEvent('tea-eye-session-expired'))
    }
    throw new Error(error.message || `请求失败：${response.status}`)
  }
  if (response.status === 204) return null
  return response.json()
}
export const getDashboard = projectId => request(`/api/dashboard?projectId=${projectId}`)
export const getPlots = projectId => request(`/api/plots?projectId=${projectId}`)
export const getTasks = projectId => request(`/api/tasks?projectId=${projectId}`)
export const getTask = id => request(`/api/tasks/${id}`)
export const createTask = data => request('/api/tasks', { method:'POST', body:JSON.stringify(data) })
export const updateTaskStatus = (id, status) => request(`/api/tasks/${id}/status`, { method:'PATCH', body:JSON.stringify({ status }) })
export const deleteTask = id => request(`/api/tasks/${id}`, { method:'DELETE' })
export const getAlerts = projectId => request(`/api/alerts?projectId=${projectId}`)
export const reviewAlert = (id,data) => request(`/api/alerts/${id}/review`, { method:'PATCH', body:JSON.stringify(data) })
export const deleteAlert = id => request(`/api/alerts/${id}`, { method:'DELETE' })
export const login = data => request('/api/auth/login', { method:'POST', body:JSON.stringify(data) })
export const register = data => request('/api/auth/register', { method:'POST', body:JSON.stringify(data) })
export const getMe = () => request('/api/auth/me')
export const logout = () => request('/api/auth/logout', { method:'POST' })
export const getImages = projectId => request(`/api/images?projectId=${projectId}`)
export const uploadImage = (file, taskId) => { const body=new FormData();body.append('file',file);body.append('taskId',taskId);return request('/api/images',{method:'POST',body}) }
export const deleteImage = id => request(`/api/images/${id}`, { method:'DELETE' })
export const getMapData = projectId => request(`/api/map?projectId=${projectId}`)
export const createMapPlot = data => request('/api/map/plots', { method:'POST', body:JSON.stringify(data) })
export const updateMapPlot = (id,data) => request(`/api/map/plots/${id}`, { method:'PUT', body:JSON.stringify(data) })
export const deleteMapPlot = id => request(`/api/map/plots/${id}`, { method:'DELETE' })
export const createMapAlert = data => request('/api/map/alerts', { method:'POST', body:JSON.stringify(data) })
export const deleteMapAlert = id => request(`/api/map/alerts/${id}`, { method:'DELETE' })
export const getProjects = () => request('/api/projects')
export const createProject = data => request('/api/projects', { method:'POST', body:JSON.stringify(data) })
export const deleteProject = id => request(`/api/projects/${id}`, { method:'DELETE' })
export async function downloadTaskReport(projectId) {
  const token=localStorage.getItem('tea_eye_token')
  const response=await fetch(`/api/reports/tasks.csv?projectId=${projectId}`,{headers:{Authorization:`Bearer ${token}`}})
  if(!response.ok)throw new Error('导出失败')
  return response.blob()
}
