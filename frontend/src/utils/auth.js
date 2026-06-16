const USER_STORAGE_KEY = 'travel_user'

export function setCurrentUser(user) {
  if (!user) {
    clearCurrentUser()
    return
  }
  uni.setStorageSync(USER_STORAGE_KEY, user)
}

export function getCurrentUser() {
  try {
    return uni.getStorageSync(USER_STORAGE_KEY) || null
  } catch (error) {
    return null
  }
}

export function getCurrentUserId() {
  const user = getCurrentUser()
  if (!user) return null
  return user.id || user.userId || null
}

export function isLogin() {
  return getCurrentUserId() !== null
}

export function isAdmin() {
  const user = getCurrentUser()
  return !!user && user.role === 'admin'
}

export function clearCurrentUser() {
  uni.removeStorageSync(USER_STORAGE_KEY)
}
