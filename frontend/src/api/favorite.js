import { request } from '../utils/request'

function toQuery(params = {}) {
  return Object.keys(params)
    .filter((key) => params[key] !== undefined && params[key] !== null && params[key] !== '')
    .map((key) => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
    .join('&')
}

export function getFavorites(params) {
  return request({
    url: '/api/favorites',
    data: params
  })
}

export function addFavorite(data) {
  return request({
    url: '/api/favorites',
    method: 'POST',
    data
  })
}

export function removeFavorite(params) {
  const query = toQuery(params)
  return request({
    url: `/api/favorites${query ? `?${query}` : ''}`,
    method: 'DELETE'
  })
}

export function checkFavorite(params) {
  return request({
    url: '/api/favorites/check',
    data: params
  })
}
