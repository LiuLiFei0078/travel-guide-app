import { request } from '../utils/request'

export function getSpots(params) {
  return request({
    url: '/api/spots',
    data: params
  })
}

export const getSpotList = getSpots

export function getSpotDetail(id) {
  return request({
    url: `/api/spots/${id}`
  })
}

export function createSpot(data) {
  return request({
    url: '/api/spots',
    method: 'POST',
    data
  })
}

export function updateSpot(id, data) {
  return request({
    url: `/api/spots/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteSpot(id) {
  return request({
    url: `/api/spots/${id}`,
    method: 'DELETE'
  })
}

export function completeSpotInfo(data) {
  return request({
    url: '/api/spots/complete',
    method: 'POST',
    data
  })
}
