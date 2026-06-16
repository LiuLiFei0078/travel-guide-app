import { isAdmin, isLogin } from './auth'

export function requireAdmin() {
  if (!isLogin()) {
    uni.showToast({ title: '请先登录管理员账号', icon: 'none' })
    uni.navigateTo({ url: '/pages/admin/login' })
    return false
  }

  if (!isAdmin()) {
    uni.showToast({ title: '无管理员权限', icon: 'none' })
    setTimeout(() => {
      uni.switchTab({ url: '/pages/mine/index' })
    }, 500)
    return false
  }

  return true
}
