import { request } from '../utils/request'

export function getBannerList(params) {
  return request({
    url: '/api/banners',
    data: params
  })
}

export function getBannerDetail(id) {
  return request({
    url: `/api/banners/${id}`
  })
}

export function createBanner(data) {
  return request({
    url: '/api/banners',
    method: 'POST',
    data
  })
}

export function updateBanner(id, data) {
  return request({
    url: `/api/banners/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteBanner(id) {
  return request({
    url: `/api/banners/${id}`,
    method: 'DELETE'
  })
}
