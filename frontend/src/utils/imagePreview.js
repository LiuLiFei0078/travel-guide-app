import { resolveImageUrl } from '../config'

function getImageValue(item) {
  if (!item) {
    return ''
  }
  if (typeof item === 'string') {
    return item
  }
  return item.url || item.imageUrl || item.image_url || item.coverImage || item.cover_image || item.checkinImage || item.checkin_image || item.image || ''
}

export function previewImage(current, list = []) {
  const currentUrl = resolveImageUrl(getImageValue(current))
  if (!currentUrl) {
    uni.showToast({
      title: '图片暂不可预览',
      icon: 'none'
    })
    return
  }

  const sourceList = list && list.length ? list : [current]
  const urls = Array.from(
    new Set(
      sourceList
        .map((item) => resolveImageUrl(getImageValue(item)))
        .concat(currentUrl)
        .filter(Boolean)
    )
  )

  uni.previewImage({
    urls: urls.length ? urls : [currentUrl],
    current: currentUrl
  })
}
