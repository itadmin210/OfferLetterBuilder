import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 180000,
  headers: { 'Content-Type': 'application/json' },
})

export async function getApiHealth() {
  const { data } = await api.get('/health')
  return data
}

export async function generateOfferLetter(payload) {
  const { data } = await api.post('/offer-letters', payload)
  return data
}

export async function fetchGeneratedFile(url) {
  // The backend returns root-relative URLs including /api while this client base URL already ends in /api.
  const endpoint = url.startsWith('/api/') ? url.slice(4) : url
  const { data } = await api.get(endpoint, { responseType: 'blob' })
  return data
}

export default api
