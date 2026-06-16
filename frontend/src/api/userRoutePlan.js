import { request } from '../utils/request'

export function saveUserRoutePlanFromAi(data) {
  return request({
    url: '/api/user-route-plans/save-from-ai',
    method: 'POST',
    data
  })
}

export function getMyUserRoutePlans(params) {
  return request({
    url: '/api/user-route-plans/my',
    params
  })
}

export function getUserRoutePlanDetail(id, userId) {
  return request({
    url: `/api/user-route-plans/${id}`,
    params: { userId }
  })
}

export function deleteUserRoutePlan(id, userId) {
  return request({
    url: `/api/user-route-plans/${id}`,
    method: 'DELETE',
    params: { userId }
  })
}