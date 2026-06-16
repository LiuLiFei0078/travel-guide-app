import { request } from '../utils/request'

export function saveUserRoutePlanFromAi(data) {
  if (!data || data.userId == null || data.userId === '') {
    return Promise.reject(new Error('用户ID不能为空'))
  }
  return request({
    url: '/api/user-route-plans/save-from-ai',
    method: 'POST',
    data
  })
}

export function getMyUserRoutePlans(params) {
  if (!params || params.userId == null || params.userId === '') {
    return Promise.reject(new Error('用户ID不能为空'))
  }
  return request({
    url: '/api/user-route-plans/my',
    params
  })
}

export function getUserRoutePlanDetail(id, userId) {
  if (id == null || id === '') {
    return Promise.reject(new Error('路线ID不能为空'))
  }
  if (userId == null || userId === '') {
    return Promise.reject(new Error('用户ID不能为空'))
  }
  return request({
    url: `/api/user-route-plans/${id}`,
    params: { userId }
  })
}

export function deleteUserRoutePlan(id, userId) {
  if (id == null || id === '') {
    return Promise.reject(new Error('路线ID不能为空'))
  }
  if (userId == null || userId === '') {
    return Promise.reject(new Error('用户ID不能为空'))
  }
  return request({
    url: `/api/user-route-plans/${id}`,
    method: 'DELETE',
    params: { userId }
  })
}