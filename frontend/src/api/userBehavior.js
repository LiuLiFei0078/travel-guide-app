import { request } from '../utils/request'

export function recordUserBehavior(data) {
  return request({
    url: '/api/user-behaviors',
    method: 'POST',
    data
  })
}

export function getUserBehaviorProfile(userId) {
  return request({
    url: `/api/user-behaviors/profile?userId=${encodeURIComponent(userId)}`
  })
}
