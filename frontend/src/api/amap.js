import { request } from '../utils/request'

export function searchAmapPois(params) {
  return request({
    url: '/api/amap/pois/search',
    params
  })
}

export function geocodeAmap(params) {
  return request({
    url: '/api/amap/geocode',
    params
  })
}

export function planAmapRoute(data) {
  return request({
    url: '/api/amap/route/plan',
    method: 'POST',
    data
  })
}

export function searchAmapTips(params) {
  return request({
    url: '/api/amap/tips',
    params
  })
}