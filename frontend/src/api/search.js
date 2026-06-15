import { request } from '../utils/request'

export function searchTravel(params) {
  return request({
    url: '/api/search',
    data: params
  })
}
