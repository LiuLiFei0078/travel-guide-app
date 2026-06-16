import { request } from '../utils/request'

export function getRoutes(params) {
  return request({
    url: '/api/routes',
    data: params
  })
}

export const getRouteList = getRoutes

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

export function createRoute(data) {
  return request({
    url: '/api/routes',
    method: 'POST',
    data
  })
}

export function updateRoute(id, data) {
  return request({
    url: `/api/routes/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteRoute(id) {
  return request({
    url: `/api/routes/${id}`,
    method: 'DELETE'
  })
}

export function createRouteDetail(routeId, data) {
  return request({
    url: `/api/routes/${routeId}/details`,
    method: 'POST',
    data
  })
}

export function updateRouteDetail(detailId, data) {
  return request({
    url: `/api/routes/details/${detailId}`,
    method: 'PUT',
    data
  })
}

export function deleteRouteDetail(detailId) {
  return request({
    url: `/api/routes/details/${detailId}`,
    method: 'DELETE'
  })
}

export function saveOfficialRouteFromAi(data) {
  return request({
    url: '/api/routes/save-from-ai',
    method: 'POST',
    data
  })
}
