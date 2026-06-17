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

  const keyPrefix = key.length > 4 ? key.slice(0, 4) + '***' : '***'
  console.log('[amapLoader] 开始加载高德 JS API', {
    hasKey: true,
    keyPrefix,
    hasSecurityJsCode: Boolean(securityJsCode)
  })

  amapPromise = new Promise((resolve, reject) => {
    const existingScript = document.getElementById(AMAP_SCRIPT_ID)
    if (existingScript) {
      const onLoad = () => {
        if (window.AMap) {
          resolve(window.AMap)
          return
        }
        console.warn('[amapLoader] script 已存在但 window.AMap 不存在，请检查 Web端(JS API) Key、securityJsCode、域名白名单')
        reject(new Error('高德地图初始化失败'))
      }
      existingScript.addEventListener('load', onLoad)
      existingScript.addEventListener('error', () => reject(new Error('高德地图脚本加载失败')))
      return
    }

    const script = document.createElement('script')
    script.id = AMAP_SCRIPT_ID
    script.async = true
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(key)}&plugin=${AMAP_PLUGINS.join(',')}`
    script.onload = () => {
      if (window.AMap) {
        console.log('[amapLoader] 高德 JS API 加载成功')
        resolve(window.AMap)
        return
      }
      console.warn('[amapLoader] 脚本加载完成但 window.AMap 不存在，请检查 Web端(JS API) Key、securityJsCode、域名白名单')
      reject(new Error('高德地图初始化失败'))
    }
    script.onerror = (event) => {
      console.warn('[amapLoader] 脚本加载失败', {
        hasKey: true,
        keyPrefix,
        hasSecurityJsCode: Boolean(securityJsCode),
        eventType: event && event.type
      })
      if (!securityJsCode) {
        console.warn('[amapLoader] 未配置 VITE_AMAP_SECURITY_JS_CODE，高德 JS API 2.0 可能需要此配置')
      }
      reject(new Error('高德地图脚本加载失败'))
    }
    document.head.appendChild(script)
  }).catch((error) => {
    amapPromise = null
    throw error
  })

  return amapPromise
}
