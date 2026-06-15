import { BASE_URL } from '../config'

function showToast(title) {
  if (typeof uni !== 'undefined' && uni.showToast) {
    uni.showToast({
      title,
      icon: 'none'
    })
  }
}

export function request(options = {}) {
  const {
    url,
    method = 'GET',
    data = {},
    header = {}
  } = options

  return new Promise((resolve, reject) => {
    uni.request({
      url: `${BASE_URL}${url}`,
      method,
      data,
      header,
      success: (response) => {
        const body = response.data || {}
        if (body.code === 200) {
          resolve(body.data)
          return
        }

        const message = body.message || '请求失败'
        showToast(message)
        reject({
          message,
          response
        })
      },
      fail: (error) => {
        showToast('网络请求失败')
        reject({
          message: '网络请求失败',
          error
        })
      }
    })
  })
}
