const TAB_BAR_PAGES = ['/pages/home/index', '/pages/search/index', '/pages/mine/index']

function normalizeUrl(url = '') {
  if (!url) {
    return ''
  }
  return url.startsWith('/') ? url : `/${url}`
}

function normalizeQuery(query = '') {
  return query
    .split('&')
    .filter(Boolean)
    .sort()
    .join('&')
}

function splitUrl(url = '') {
  const normalized = normalizeUrl(url)
  const [path, query = ''] = normalized.split('?')
  const normalizedQuery = normalizeQuery(query)
  return {
    path,
    full: normalizedQuery ? `${path}?${normalizedQuery}` : path
  }
}

function currentPageUrl() {
  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
  const current = pages[pages.length - 1]
  if (!current) {
    return ''
  }

  const route = normalizeUrl(current.route || '')
  const options = current.options || {}
  const query = Object.keys(options)
    .sort()
    .map((key) => `${key}=${options[key]}`)
    .join('&')
  return query ? `${route}?${query}` : route
}

export function safeNavigateTo(url) {
  if (!url) {
    return
  }

  const target = splitUrl(url)
  if (TAB_BAR_PAGES.includes(target.path)) {
    uni.switchTab({ url: target.path })
    return
  }

  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
  const current = splitUrl(currentPageUrl())
  if (current.full === target.full) {
    return
  }

  if (current.path === target.path || pages.length >= 8) {
    uni.redirectTo({ url })
    return
  }

  uni.navigateTo({ url })
}

export function safeBack(fallback = '/pages/home/index') {
  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
  if (pages.length > 1) {
    uni.navigateBack()
    return
  }

  const target = splitUrl(fallback)
  if (TAB_BAR_PAGES.includes(target.path)) {
    uni.switchTab({ url: target.path })
    return
  }

  uni.redirectTo({ url: fallback })
}
