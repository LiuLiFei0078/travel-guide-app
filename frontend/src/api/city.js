import { request } from '../utils/request'

export function getCities(params) {
  return request({
    url: '/api/cities',
    data: params
  })
}

export function getCityDetail(id) {
  return request({
    url: `/api/cities/${id}`
  })
}
