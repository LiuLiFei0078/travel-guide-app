import { request } from '../utils/request'

export function getCities(params) {
  return request({
    url: '/api/cities',
    data: params
  })
}

export const getCityList = getCities

export function getCityDetail(id) {
  return request({
    url: `/api/cities/${id}`
  })
}

export function createCity(data) {
  return request({
    url: '/api/cities',
    method: 'POST',
    data
  })
}

export function completeCityInfo(data) {
  return request({
    url: '/api/cities/complete',
    method: 'POST',
    data
  })
}

export function updateCity(id, data) {
  return request({
    url: `/api/cities/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteCity(id) {
  return request({
    url: `/api/cities/${id}`,
    method: 'DELETE'
  })
}
