import { request } from '../utils/request'

export function getSpots(params) {
  return request({
    url: '/api/spots',
    data: params
  })
}

export function getSpotDetail(id) {
  return request({
    url: `/api/spots/${id}`
  })
}
