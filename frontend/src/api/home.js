import { request } from '../utils/request'

export function getHome() {
  return request({
    url: '/api/home'
  })
}
