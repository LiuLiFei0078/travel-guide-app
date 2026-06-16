import { request } from '../utils/request'

export function getPublicUserNoteList(params) {
  return request({
    url: '/api/user-notes',
    data: params
  })
}

export function getUserNoteDetail(id) {
  return request({
    url: `/api/user-notes/${id}`
  })
}

export function getMyUserNoteList(params) {
  return request({
    url: '/api/user-notes/my',
    data: params
  })
}

export function createUserNote(data) {
  return request({
    url: '/api/user-notes',
    method: 'POST',
    data
  })
}

export function updateUserNote(id, data) {
  return request({
    url: `/api/user-notes/${id}`,
    method: 'PUT',
    data
  })
}

export function deleteUserNote(id, userId) {
  return request({
    url: `/api/user-notes/${id}?userId=${userId}`,
    method: 'DELETE'
  })
}

export function getAdminUserNoteList(params) {
  return request({
    url: '/api/user-notes/admin',
    data: params
  })
}

export function approveUserNote(id, adminUserId) {
  return request({
    url: `/api/user-notes/admin/${id}/approve?adminUserId=${adminUserId}`,
    method: 'PUT'
  })
}

export function rejectUserNote(id, data, adminUserId) {
  return request({
    url: `/api/user-notes/admin/${id}/reject?adminUserId=${adminUserId}`,
    method: 'PUT',
    data
  })
}

export function adminDeleteUserNote(id, adminUserId) {
  return request({
    url: `/api/user-notes/admin/${id}?adminUserId=${adminUserId}`,
    method: 'DELETE'
  })
}
