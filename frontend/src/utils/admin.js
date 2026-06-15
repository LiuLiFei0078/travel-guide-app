export function getResultRecords(result) {
  if (!result) return []
  if (Array.isArray(result)) return result
  if (result.records) return result.records
  if (result.data && result.data.records) return result.data.records
  if (result.list) return result.list
  if (result.data && Array.isArray(result.data)) return result.data
  return []
}

export function getResultTotal(result) {
  if (!result) return 0
  if (typeof result.total === 'number') return result.total
  if (result.data && typeof result.data.total === 'number') return result.data.total
  const records = getResultRecords(result)
  return records.length
}

export function normalizeNumber(value, defaultValue = 0) {
  if (value === '' || value === null || value === undefined) {
    return defaultValue
  }
  const num = Number(value)
  return isNaN(num) ? defaultValue : num
}

export function normalizeNullableNumber(value) {
  if (value === '' || value === null || value === undefined) {
    return null
  }
  const num = Number(value)
  return isNaN(num) ? null : num
}

export function showError(error, defaultMessage = '操作失败') {
  let message = defaultMessage
  if (error && typeof error === 'object') {
    if (error.message) {
      message = error.message
    } else if (error.errmsg) {
      message = error.errmsg
    } else if (error.data && error.data.message) {
      message = error.data.message
    }
  } else if (error && typeof error === 'string') {
    message = error
  }
  uni.showToast({ title: message, icon: 'none', duration: 2000 })
}

export function confirmDelete(title = '确认删除', content = '确定要删除吗？') {
  return new Promise((resolve) => {
    uni.showModal({
      title,
      content,
      confirmColor: '#d64545',
      success: (res) => {
        resolve(res.confirm)
      }
    })
  })
}

export function fillDemoImage(randomId, width = 800, height = 500) {
  return `https://picsum.photos/${width}/${height}?random=${randomId}`
}

export function getRandomId() {
  return Date.now() + Math.random().toString(36).substr(2, 9)
}