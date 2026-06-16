import { request } from '../utils/request'

export function saveUserRoutePlanFromAi(data) {
  if (!data || data.userId == null || data.userId === '') {
    return Promise.reject(new Error('userId is required'))
  }
  return request({
    url: '/api/user-route-plans/save-from-ai',
    method: 'POST',
    data
  })
}

export function getMyUserRoutePlans(params) {
  if (!params || params.userId == null || params.userId === '') {
    return Promise.reject(new Error('userId is required'))
  }
  return request({
    url: '/api/user-route-plans/my',
    params
  })
}

export function getUserRoutePlanDetail(id, userId) {
  if (userId == null || userId === '') {
    return Promise.reject(new Error('userId is required'))
  }
  return request({
    url: `/api/user-route-plans/${id}`,
    params: { userId }
  })
}

export function deleteUserRoutePlan(id, userId) {
  if (userId == null || userId === '') {
    return Promise.reject(new Error('userId is required'))
  }
  return request({
    url: `/api/user-route-plans/${id}`,
    method: 'DELETE',
    params: { userId }
  })
}