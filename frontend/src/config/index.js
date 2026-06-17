const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  if (url.startsWith('/uploads')) return BASE_URL + url
  return url
}

export { BASE_URL, resolveImageUrl }
