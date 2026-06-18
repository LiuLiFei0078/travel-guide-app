import { request } from '../utils/request'

export function register(data) {
  return request({
    url: '/api/users/register',
    method: 'POST',
    data
  })
}

export function login(data) {
  return request({
    url: '/api/users/login',
    method: 'POST',
    data
  })
}

export function getUserDetail(id) {
  return request({
    url: `/api/users/${id}`
  })
}

export function updateUser(id, data) {
  return request({
    url: `/api/users/${id}`,
    method: 'PUT',
    data
  })
}

export function updatePassword(id, data) {
  return request({
    url: `/api/users/${id}/password`,
    method: 'PUT',
    data
  })
}

export function resetPasswordByPhone(data) {
  return request({
    url: '/api/users/reset-password-by-phone',
    method: 'POST',
    data
  })
}
