import { request } from '../utils/request'

export function getGuides(params) {
  return request({
    url: '/api/guides',
    data: params
  })
}

export function getGuideDetail(id) {
  return request({
    url: `/api/guides/${id}`
  })
}
