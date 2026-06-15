import { request } from '../utils/request'

export function getRoutes(params) {
  return request({
    url: '/api/routes',
    data: params
  })
}

export function getRouteDetail(id) {
  return request({
    url: `/api/routes/${id}`
  })
}

export function getRouteDetails(id) {
  return request({
    url: `/api/routes/${id}/details`
  })
}
