import { BASE_URL } from '../config'

export function request(options = {}) {
  const {
    url,
    method = 'GET',
    data = {},
    params = {},
    header = {}
  } = options

  const isQueryMethod = method === 'GET' || method === 'DELETE'
  const requestData = isQueryMethod ? { ...data, ...params } : data

  return new Promise((resolve, reject) => {
    uni.request({
      url: `${BASE_URL}${url}`,
      method,
      data: requestData,
      header,
      success: (response) => {
        const body = response.data || {}
        if (body.code === 200) {
          resolve(body.data)
          return
        }
        const message = body.message || '请求失败'
        if (typeof uni !== 'undefined' && uni.showToast) {
          uni.showToast({ title: message, icon: 'none' })
        }
        reject({ message, response })
      },
      fail: (error) => {
        if (typeof uni !== 'undefined' && uni.showToast) {
          uni.showToast({ title: '网络请求失败', icon: 'none' })
        }
        reject({ message: '网络请求失败', error })
      }
    })
  })
}
