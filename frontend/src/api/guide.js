import { request } from '../utils/request'

export function getGuides(params) {
  return request({
    url: '/api/guides',
    data: params
  })
}

export const getGuideList = getGuides

export function getGuideDetail(id) {
  return request({
    url: `/api/guides/${id}`
  })
}

export function createGuide(data) {
  return request({
    url: '/api/guides',
    method: 'POST',
    data
  })
}

export function updateGuide(id, data) {
  return request({
    url: `/api/guides/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteGuide(id) {
  return request({
    url: `/api/guides/${id}`,
    method: 'DELETE'
  })
}
