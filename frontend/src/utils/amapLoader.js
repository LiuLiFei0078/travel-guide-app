let amapPromise = null

const AMAP_SCRIPT_ID = 'amap-js-api-2'
const AMAP_PLUGINS = [
  'AMap.Scale',
  'AMap.ToolBar',
  'AMap.Geocoder',
  'AMap.Driving',
  'AMap.Transfer',
  'AMap.Walking',
  'AMap.Riding'
]

function getAmapKey() {
  return import.meta.env.VITE_AMAP_JS_KEY || ''
}

function getSecurityCode() {
  return import.meta.env.VITE_AMAP_SECURITY_JS_CODE || ''
}

export function hasAmapKey() {
  return Boolean(getAmapKey())
}

export function loadAmap() {
  if (typeof window === 'undefined') {
    return Promise.reject(new Error('当前环境不支持高德地图'))
  }

  if (window.AMap) {
    return Promise.resolve(window.AMap)
  }

  if (amapPromise) {
    return amapPromise
  }

  const key = getAmapKey()
  if (!key) {
    return Promise.reject(new Error('未配置高德地图 Key'))
  }

  const securityJsCode = getSecurityCode()
  if (securityJsCode) {
    window._AMapSecurityConfig = {
      securityJsCode
    }
  }

  amapPromise = new Promise((resolve, reject) => {
    const existingScript = document.getElementById(AMAP_SCRIPT_ID)
    if (existingScript) {
      existingScript.addEventListener('load', () => resolve(window.AMap))
      existingScript.addEventListener('error', () => reject(new Error('高德地图脚本加载失败')))
      return
    }

    const script = document.createElement('script')
    script.id = AMAP_SCRIPT_ID
    script.async = true
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(key)}&plugin=${AMAP_PLUGINS.join(',')}`
    script.onload = () => {
      if (window.AMap) {
        resolve(window.AMap)
        return
      }
      reject(new Error('高德地图初始化失败'))
    }
    script.onerror = () => reject(new Error('高德地图脚本加载失败'))
    document.head.appendChild(script)
  }).catch((error) => {
    amapPromise = null
    throw error
  })

  return amapPromise
}
