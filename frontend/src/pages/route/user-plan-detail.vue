<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="detail">
      <view class="card header-card">
        <text class="title">{{ detail.title }}</text>
        <view class="meta-row">
          <text class="tag">{{ detail.cityName }}</text>
          <text class="tag">{{ detail.days }}天</text>
          <text v-if="detail.source" class="tag">{{ detail.source === 'deepseek' ? 'AI生成' : '规则生成' }}</text>
        </view>
        <text v-if="detail.summary" class="muted summary-text">{{ detail.summary }}</text>
        <text v-if="detail.createdTime" class="muted time-text">创建时间：{{ detail.createdTime }}</text>
      </view>

      <!-- #ifdef H5 -->
      <view v-if="mapStops.length" class="card map-card">
        <view class="sub-title">路线地图</view>
        <view class="map-debug" v-if="showDebug">
          <text class="debug-text">amapKeyReady: {{ amapKeyConfigured }} | stops: {{ stopsCount }} | validStops: {{ validMapStopsCount }} | mode: {{ mapMode }} | containerReady: {{ containerReady }} | containerSize: {{ containerSize }} | containerTag: {{ containerTag }} | containerNodeType: {{ containerNodeType }}</text>
          <text v-if="errorDetail" class="debug-text" style="margin-top:6rpx;color:#c0392b">error: {{ errorDetail }}</text>
        </view>
        <text class="map-status-text">{{ amapStatusText }}</text>
        <view v-show="mapMode === 'amap'" ref="userPlanAmapWrapper" class="user-plan-amap-wrapper">
          <div id="user-plan-amap-container" ref="userPlanAmapContainer" class="user-plan-amap-container" />
        </view>
        <view v-show="mapMode !== 'amap'" class="simulated-map">
          <view class="sim-map-bg">
            <view v-for="(stop, idx) in mapStops" :key="idx" class="sim-marker" :style="simMarkerStyle(idx)" @click="selectMarker(idx)">
              <view class="sim-marker-dot" :class="{ active: selectedMarker === idx }">{{ idx + 1 }}</view>
              <view class="sim-marker-label">{{ stop.name }}</view>
            </view>
            <view v-if="mapStops.length > 1" class="sim-route-line" />
          </view>
          <view v-if="mapStops[selectedMarker]" class="marker-info">
            <view class="marker-name">{{ mapStops[selectedMarker].name }}</view>
            <view class="muted">第{{ mapStops[selectedMarker].dayNo }}天 / 第{{ mapStops[selectedMarker].stopOrder }}站</view>
            <view v-if="mapStops[selectedMarker].address" class="muted">{{ mapStops[selectedMarker].address }}</view>
            <view v-if="mapStops[selectedMarker].description" class="muted">{{ mapStops[selectedMarker].description }}</view>
            <view v-if="mapStops[selectedMarker].checkinTip" class="checkin-tip">{{ mapStops[selectedMarker].checkinTip }}</view>
            <view class="stop-links">
              <text v-if="mapStops[selectedMarker].spotId" class="link" @click="goSpot(mapStops[selectedMarker].spotId)">查看景点详情</text>
              <text v-else-if="mapStops[selectedMarker].amapPoiId" class="link muted-link">来自高德地图地点</text>
            </view>
          </view>
        </view>
      </view>
      <!-- #endif -->
      <!-- #ifdef APP-PLUS -->
      <view class="map-card">
        <view class="sub-title">路线地图</view>
        <map v-if="nativeMapReady" class="native-map" :latitude="nativeMapCenter.latitude" :longitude="nativeMapCenter.longitude" :markers="nativeMarkers" :polyline="nativePolylines" :include-points="nativeIncludePoints" :scale="13" show-location />
        <view v-else-if="mapError" class="map-error">暂无可用地图坐标</view>
        <view v-else class="map-error">地图加载中...</view>
      </view>
      <!-- #endif -->

      <view v-for="day in detail.dailyPlans" :key="day.dayNo" class="card day-card">
        <view class="sub-title">{{ day.title }}</view>
        <text v-if="day.summary" class="muted day-summary">{{ day.summary }}</text>

        <view v-if="day.stops && day.stops.length" class="stops-list">
          <view v-for="stop in day.stops" :key="stop.id" class="stop-item">
            <view class="stop-header">
              <view class="stop-order">{{ stop.stopOrder }}</view>
              <view class="stop-info">
                <view class="stop-name">{{ stop.name }}</view>
                <view v-if="stop.address" class="muted stop-address">{{ stop.address }}</view>
              </view>
            </view>

            <view v-if="stop.startTime || stop.endTime" class="stop-time">
              <text v-if="stop.startTime">{{ stop.startTime }}</text>
              <text v-if="stop.startTime && stop.endTime"> - </text>
              <text v-if="stop.endTime">{{ stop.endTime }}</text>
              <text v-if="stop.stayMinutes" class="stay-info">（约{{ stop.stayMinutes }}分钟）</text>
            </view>

            <image
              v-if="getStopImage(stop)"
              class="stop-image"
              :src="resolveImageUrl(getStopImage(stop))"
              mode="aspectFill"
              @click="handlePreviewImage(getStopImage(stop), userPlanPreviewImages)"
            />

            <view v-if="stop.description" class="muted stop-desc">{{ stop.description }}</view>

            <view v-if="stop.checkinTip" class="checkin-tip">{{ stop.checkinTip }}</view>

            <view class="stop-links">
              <text v-if="stop.spotId" class="link" @click="goSpot(stop.spotId)">查看景点详情</text>
              <text v-else-if="stop.amapPoiId" class="link muted-link">来自高德地图地点</text>
            </view>
          </view>
        </view>
        <EmptyState v-else text="当天暂无站点" />
      </view>

      <view v-if="detail.transfers && detail.transfers.length" class="card transfer-card">
        <view class="sub-title">交通信息</view>
        <view v-for="transfer in detail.transfers" :key="transfer.id" class="transfer-item">
          <view class="transfer-route">
            <text class="transfer-name">{{ transfer.fromName }}</text>
            <text class="transfer-arrow">→</text>
            <text class="transfer-name">{{ transfer.toName }}</text>
          </view>
          <view class="transfer-info">
            <text class="tag">{{ transfer.mode }}</text>
            <text v-if="transfer.distance" class="tag">{{ transfer.distance }}</text>
            <text v-if="transfer.duration" class="tag">{{ transfer.duration }}</text>
          </view>
          <view v-if="transfer.summary" class="muted transfer-summary">{{ transfer.summary }}</view>
          <view v-if="transfer.steps && transfer.steps.length" class="transfer-steps">
            <view v-for="(step, idx) in transfer.steps" :key="idx" class="step-line">{{ step }}</view>
          </view>
        </view>
      </view>
    </view>
    <EmptyState v-else text="路线不存在或已删除" />
  </view>
</template>

<script>
import { getUserRoutePlanDetail } from '../../api/userRoutePlan'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { getCurrentUserId } from '../../utils/auth'
import { hasAmapKey, loadAmap } from '../../utils/amapLoader'
import { safeNavigateTo } from '../../utils/navigation'
import { resolveImageUrl } from '../../config'
import { previewImage } from '../../utils/imagePreview'

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      nativeMapCenter: { latitude: 29.031673, longitude: 111.698497 },
      nativeMarkers: [],
      nativePolylines: [],
      nativeIncludePoints: [],
      nativeMapReady: false,
      mapError: false,
      refreshing: false,
      loading: false,
      detail: null,
      mapMode: 'mock',
      amapKeyConfigured: hasAmapKey(),
      amapStatusText: hasAmapKey() ? '高德地图加载中...' : '未配置高德地图 Key，当前使用模拟路线图',
      selectedMarker: 0,
      amapMap: null,
      amapMarkers: [],
      amapPolyline: null,
      amapInfoWindow: null,
      showDebug: false,
      containerReady: false,
      containerSize: '',
      containerTag: '',
      containerNodeType: '',
      errorDetail: ''
    }
  },
  computed: {
    stopsCount() {
      return this.detail && this.detail.stops ? this.detail.stops.length : 0
    },
    mapStops() {
      if (!this.detail || !this.detail.stops) return []
      return this.detail.stops.filter((s) => this.hasValidCoordinate(s))
    },
    validMapStops() {
      if (!this.detail || !this.detail.stops) return []
      return this.detail.stops
        .filter((s) => this.hasValidCoordinate(s))
        .filter((s) => {
          const lng = parseFloat(this.getStopLng(s))
          const lat = parseFloat(this.getStopLat(s))
          return !isNaN(lng) && !isNaN(lat) && lng >= -180 && lng <= 180 && lat >= -90 && lat <= 90
        })
    },
    validMapStopsCount() {
      return this.validMapStops.length
    },
    userPlanPreviewImages() {
      if (!this.detail || !this.detail.stops) return []
      return this.detail.stops
        .map((stop) => this.getStopImage(stop))
        .filter(Boolean)
    }
  },
  onLoad(options) {
    const id = options.id
    if (id) {
      this.loadDetail(id)
    }
  },
  onUnload() {
    this.destroyAmap()
  },
  onPullDownRefresh() {
    this.refreshPage()
  },
  methods: {
    resolveImageUrl,
    getStopImage(stop) {
      if (!stop) return ''
      return stop.image || stop.imageUrl || stop.image_url || stop.coverImage || stop.cover_image || stop.checkinImage || stop.checkin_image || ''
    },
    handlePreviewImage(current, list) {
      previewImage(current, list)
    },
    async loadDetail(id) {
      if (!id) {
        console.warn('[AI路线详情] 路线ID为空，已阻止请求')
        uni.showToast({ title: '路线ID不能为空', icon: 'none' })
        this.loading = false
        return
      }
      const userId = getCurrentUserId()
      if (!userId) {
        console.warn('[AI路线详情] 当前用户ID为空，已阻止请求')
        uni.showToast({ title: '请先登录后查看路线详情', icon: 'none' })
        safeNavigateTo('/pages/user/login')
        this.loading = false
        return
      }
      this.loading = true
      try {
        this.detail = await getUserRoutePlanDetail(id, userId)
        // #ifdef H5
        this.$nextTick(() => {
          this.initMap()
        })
        // #endif
        // #ifdef APP-PLUS
        this.$nextTick(() => { this.initNativeMap() })
        // #endif
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    getStopLng(stop) {
      if (!stop) return null
      let val = stop.longitude ?? stop.lng ?? stop.lon ?? stop.amapLongitude ?? stop.poiLongitude ?? null
      if (val == null && stop.location) {
        if (typeof stop.location === 'string' && stop.location.includes(',')) {
          val = stop.location.split(',')[0]
        } else if (typeof stop.location === 'object') {
          val = stop.location.lng ?? stop.location.longitude ?? null
        }
      }
      return val
    },
    getStopLat(stop) {
      if (!stop) return null
      let val = stop.latitude ?? stop.lat ?? stop.amapLatitude ?? stop.poiLatitude ?? null
      if (val == null && stop.location) {
        if (typeof stop.location === 'string' && stop.location.includes(',')) {
          val = stop.location.split(',')[1]
        } else if (typeof stop.location === 'object') {
          val = stop.location.lat ?? stop.location.latitude ?? null
        }
      }
      return val
    },
    hasValidCoordinate(stop) {
      const lng = this.getStopLng(stop)
      const lat = this.getStopLat(stop)
      return lng != null && lat != null && lng !== '' && lat !== ''
    },
    // #ifdef H5
    isHTMLElement(el) {
      return !!el && typeof el === 'object' && el.nodeType === 1 && typeof el.getBoundingClientRect === 'function'
    },
    getAmapContainer() {
      let ref = this.$refs.userPlanAmapContainer

      if (Array.isArray(ref)) {
        ref = ref[0]
      }

      // Vue/uni 组件代理
      if (ref && ref.$el) {
        ref = ref.$el
      }

      // 如果 ref 不是 HTMLElement，但有 $el 或 root element，继续解包
      if (ref && ref.$el) {
        ref = ref.$el
      }

      // 如果拿到的是 wrapper 或组件对象，尝试 querySelector
      if (ref && typeof ref.querySelector === 'function' && !this.isHTMLElement(ref)) {
        const inner = ref.querySelector('#user-plan-amap-container')
        if (inner) ref = inner
      }

      // fallback: 从 wrapper 里找内层 div
      if (!this.isHTMLElement(ref)) {
        let wrapper = this.$refs.userPlanAmapWrapper
        if (Array.isArray(wrapper)) wrapper = wrapper[0]
        if (wrapper && wrapper.$el) wrapper = wrapper.$el
        if (wrapper && typeof wrapper.querySelector === 'function') {
          const inner = wrapper.querySelector('#user-plan-amap-container')
          if (inner) ref = inner
        }
      }

      // 最后兜底 document 查询，但不是首选
      if (!this.isHTMLElement(ref) && typeof document !== 'undefined') {
        const dom = document.querySelector('#user-plan-amap-container')
        if (dom) ref = dom
      }

      return this.isHTMLElement(ref) ? ref : null
    },
    async initMap() {
      this.mapMode = 'mock'
      this.amapStatusText = ''
      this.containerReady = false
      this.containerSize = ''
      this.containerTag = ''
      this.containerNodeType = ''
      this.errorDetail = ''

      console.log('[我的AI路线地图诊断]', {
        hasAmapKey: hasAmapKey(),
        stopsCount: this.stopsCount,
        firstStop: this.detail && this.detail.stops && this.detail.stops[0]
          ? {
              name: this.detail.stops[0].name,
              longitude: this.detail.stops[0].longitude,
              latitude: this.detail.stops[0].latitude,
              lng: this.detail.stops[0].lng,
              lat: this.detail.stops[0].lat,
              location: this.detail.stops[0].location,
              hasValidCoord: this.hasValidCoordinate(this.detail.stops[0]),
              resolvedLng: this.getStopLng(this.detail.stops[0]),
              resolvedLat: this.getStopLat(this.detail.stops[0])
            }
          : null,
        validMapStopsCount: this.validMapStopsCount,
        validMapStops: this.validMapStops.slice(0, 3).map((s) => ({
          name: s.name,
          lng: this.getStopLng(s),
          lat: this.getStopLat(s)
        }))
      })

      if (!this.amapKeyConfigured) {
        this.amapStatusText = '未配置高德地图 Key，当前使用模拟路线图'
        return
      }
      const validStops = this.validMapStops
      if (validStops.length < 2) {
        this.amapStatusText = '有效坐标不足，当前使用模拟路线图'
        return
      }

      // 先让容器显示，再初始化
      this.mapMode = 'amap'
      this.amapStatusText = '高德地图加载中...'
      await this.$nextTick()
      await this.sleep(200)

      let container = this.getAmapContainer()
      if (!container) {
        await this.$nextTick()
        await this.sleep(300)
        container = this.getAmapContainer()
      }

      console.log('[我的AI路线地图] container诊断', {
        exists: !!container,
        nodeType: container && container.nodeType,
        tagName: container && container.tagName,
        className: container && container.className,
        width: container && container.offsetWidth,
        height: container && container.offsetHeight
      })

      if (!container) {
        console.warn('[AI路线详情] Map container HTMLElement not found')
        this.mapMode = 'mock'
        this.amapStatusText = '地图容器未就绪，当前使用模拟路线图'
        this.errorDetail = 'Map container HTMLElement not found'
        return
      }

      if (!this.isHTMLElement(container)) {
        console.warn('[AI路线详情] 容器不是 HTMLElement', {
          type: typeof container,
          nodeType: container.nodeType,
          tagName: container.tagName
        })
        this.mapMode = 'mock'
        this.amapStatusText = '地图容器类型异常，当前使用模拟路线图'
        this.errorDetail = 'Map container is not HTMLElement'
        return
      }

      this.containerReady = true
      this.containerTag = container.tagName || ''
      this.containerNodeType = String(container.nodeType || '')
      const cw = container.offsetWidth
      const ch = container.offsetHeight
      this.containerSize = `${cw}x${ch}`

      if (cw === 0 || ch === 0) {
        console.warn('[AI路线详情] AMap 容器尺寸为 0', { offsetWidth: cw, offsetHeight: ch })
        await this.sleep(300)
        const cw2 = container.offsetWidth
        const ch2 = container.offsetHeight
        this.containerSize = `${cw2}x${ch2}`
        if (cw2 === 0 || ch2 === 0) {
          this.mapMode = 'mock'
          this.amapStatusText = '高德地图容器尺寸为 0，当前使用模拟路线图'
          this.errorDetail = 'Map container size is 0'
          return
        }
      }

      try {
        const AMap = await loadAmap()
        this.destroyAmap()

        this.amapMap = new AMap.Map(container, {
          zoom: 12,
          resizeEnable: true,
          viewMode: '2D',
          center: [
            parseFloat(this.getStopLng(validStops[0])),
            parseFloat(this.getStopLat(validStops[0]))
          ]
        })

        this.renderAmapMarkers(AMap, validStops)
        this.renderAmapPolyline(AMap, validStops)

        if (this.amapMarkers.length > 1) {
          this.amapMap.setFitView(this.amapMarkers)
        }

        this.amapMap.resize()
        this.mapMode = 'amap'
        this.errorDetail = ''
        const missingCount = this.stopsCount - validStops.length
        this.amapStatusText = missingCount > 0
          ? `高德地图已启用，${missingCount} 个站点缺少坐标`
          : ''
      } catch (error) {
        const errMsg = error?.message || String(error)
        console.warn('[AI路线详情] 高德地图加载失败：', errMsg)
        this.mapMode = 'mock'
        this.amapStatusText = `高德地图加载失败：${errMsg}`
        this.errorDetail = errMsg
      }
    },
    sleep(ms) {
      return new Promise((resolve) => setTimeout(resolve, ms))
    },
    renderAmapMarkers(AMap, validStops) {
      this.amapMarkers.forEach((m) => {
        try { this.amapMap && this.amapMap.remove(m) } catch (e) { /* ignore */ }
      })
      this.amapMarkers = []
      validStops.forEach((stop, idx) => {
        const lng = parseFloat(this.getStopLng(stop))
        const lat = parseFloat(this.getStopLat(stop))
        const isFirst = idx === 0
        const isLast = idx === validStops.length - 1
        const role = isFirst ? 'start' : isLast ? 'end' : 'middle'
        const color = isFirst ? '#27ae60' : isLast ? '#e74c3c' : '#3498db'
        const content = `<div class="up-marker" style="background:${color};color:#fff;width:32px;height:32px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:700;box-shadow:0 2px 8px ${color}66">${idx + 1}</div>`
        const marker = new AMap.Marker({
          position: [lng, lat],
          content,
          offset: new AMap.Pixel(-16, -16),
          title: stop.name
        })
        marker._stopData = stop
        marker._stopIndex = idx
        marker.on('click', () => {
          this.openMarkerInfo(stop, idx, marker)
        })
        this.amapMap.add(marker)
        this.amapMarkers.push(marker)
      })
    },
    renderAmapPolyline(AMap, validStops) {
      if (this.amapPolyline) {
        try { this.amapMap && this.amapMap.remove(this.amapPolyline) } catch (e) { /* ignore */ }
        this.amapPolyline = null
      }
      if (validStops.length < 2) return
      const path = validStops.map((stop) => [
        parseFloat(this.getStopLng(stop)),
        parseFloat(this.getStopLat(stop))
      ])
      this.amapPolyline = new AMap.Polyline({
        path,
        strokeColor: '#1f7a6b',
        strokeOpacity: 0.58,
        strokeWeight: 5,
        strokeStyle: 'dashed'
      })
      this.amapMap.add(this.amapPolyline)
    },
    openMarkerInfo(stop, idx, marker) {
      this.selectedMarker = idx
      if (this.amapInfoWindow) {
        this.amapInfoWindow.close()
        this.amapInfoWindow = null
      }
      const parts = [
        stop.name ? `<strong>${stop.name}</strong>` : '',
        stop.dayNo && stop.stopOrder ? `第${stop.dayNo}天 / 第${stop.stopOrder}站` : '',
        stop.address || '',
        stop.description || '',
        stop.checkinTip || ''
      ].filter(Boolean)
      if (!parts.length) return
      const AMap = window.AMap
      if (!AMap) return
      this.amapInfoWindow = new AMap.InfoWindow({
        content: parts.join('<br>'),
        offset: new AMap.Pixel(0, -42)
      })
      this.amapInfoWindow.open(this.amapMap, marker.getPosition())
    },
    // #endif
    destroyAmap() {
      if (this.amapInfoWindow) {
        try { this.amapInfoWindow.close() } catch (e) { /* ignore */ }
        this.amapInfoWindow = null
      }
      if (this.amapMap) {
        try {
          this.amapMap.clearMap()
          this.amapMap.destroy()
        } catch (e) {
          /* ignore */
        }
        this.amapMap = null
      }
      this.amapMarkers = []
      this.amapPolyline = null
    },
    simMarkerStyle(idx) {
      if (!this.mapStops.length) return {}
      const total = this.mapStops.length
      const cols = Math.min(total, 4)
      const col = idx % cols
      const row = Math.floor(idx / cols)
      const rows = Math.ceil(total / cols)
      const left = ((col + 0.5) / cols) * 100
      const top = ((row + 0.5) / rows) * 100
      return { left: left + '%', top: top + '%' }
    },
    selectMarker(idx) {
      this.selectedMarker = idx
    },
    goSpot(id) {
      safeNavigateTo(`/pages/spot/detail?id=${id}`)
    },
    toNumber(value) {
      const n = Number(value)
      return Number.isFinite(n) ? n : null
    },
    getLng(item) {
      return this.toNumber(item.longitude ?? item.lng ?? item.amapLng ?? item.lon)
    },
    getLat(item) {
      return this.toNumber(item.latitude ?? item.lat ?? item.amapLat)
    },
    getValidStops() {
      const source = this.mapStops || this.detail?.stops || this.detail?.routeDetails || []
      return source
        .map((item, index) => {
          const longitude = this.getLng(item)
          const latitude = this.getLat(item)
          return {
            id: index + 1,
            title: item.name || item.spotName || item.title || `第${index + 1}站`,
            longitude,
            latitude
          }
        })
        .filter(item => item.longitude && item.latitude)
    },
    initNativeMap() {
      const validStops = this.getValidStops()
      console.log('[APP原生高德地图] validStops count:', validStops.length)
      if (!validStops.length) {
        this.nativeMapReady = false
        this.mapError = true
        return
      }
      this.nativeMapCenter = { latitude: validStops[0].latitude, longitude: validStops[0].longitude }
      this.nativeMarkers = validStops.map((item, index) => ({
        id: item.id,
        latitude: item.latitude,
        longitude: item.longitude,
        title: item.title,
        iconPath: '/static/map-marker.png',
        width: 32,
        height: 32,
        label: {
          content: String(index + 1),
          color: '#ffffff',
          fontSize: 12,
          anchorX: -8,
          anchorY: -32
        },
        callout: {
          content: item.title,
          color: '#111827',
          fontSize: 12,
          borderRadius: 6,
          padding: 8,
          display: 'BYCLICK'
        }
      }))
      this.nativeIncludePoints = validStops.map(item => ({
        latitude: item.latitude,
        longitude: item.longitude
      }))
      this.nativePolylines = validStops.length >= 2
        ? [{ points: validStops.map(item => ({ latitude: item.latitude, longitude: item.longitude })), color: '#1f7a6b', width: 5, dottedLine: false }]
        : []
      this.nativeMapReady = true
      this.mapError = false
    },
    async refreshPage() {
      if (this.refreshing) return
      this.refreshing = true
      try {
        await this.loadDetail()
        // #ifdef H5
        this.$nextTick(() => { this.initMap && this.initMap() })
        // #endif
        // #ifdef APP-PLUS
        this.$nextTick(() => { this.initNativeMap() })
        // #endif
        uni.showToast({ title: '已刷新', icon: 'success' })
      } catch (error) {
        console.error('刷新失败', error)
        uni.showToast({ title: '刷新失败', icon: 'none' })
      } finally {
        this.refreshing = false
        uni.stopPullDownRefresh()
      }
    }
  }
}
</script>

<style scoped>
.header-card {
  margin-bottom: 24rpx;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 16rpx;
}

.tag {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 22rpx;
}

.summary-text {
  display: block;
  margin-top: 16rpx;
  line-height: 1.5;
}

.time-text {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
}

.map-card {
  margin-bottom: 24rpx;
}

.map-debug {
  padding: 12rpx 16rpx;
  margin-top: 12rpx;
  border-radius: 8rpx;
  background: #fef9e7;
  border: 1rpx solid #f9e79f;
}

.debug-text {
  color: #7d6608;
  font-size: 21rpx;
  word-break: break-all;
  line-height: 1.5;
}

.map-status-text {
  display: block;
  margin-top: 12rpx;
  color: #9aa4b0;
  font-size: 24rpx;
}

.user-plan-amap-wrapper {
  width: 100%;
  height: 500rpx;
  margin-top: 20rpx;
  border-radius: 14rpx;
  overflow: hidden;
}

.user-plan-amap-container {
  width: 100%;
  height: 100%;
}

.simulated-map {
  margin-top: 20rpx;
}

.sim-map-bg {
  position: relative;
  height: 500rpx;
  border-radius: 14rpx;
  background: linear-gradient(135deg, #e8f5e9, #c8e6c9, #a5d6a7);
  overflow: hidden;
}

.sim-marker {
  position: absolute;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 2;
}

.sim-marker-dot {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: #1f7a6b;
  color: #ffffff;
  font-size: 22rpx;
  line-height: 48rpx;
  text-align: center;
  font-weight: 700;
  box-shadow: 0 4rpx 12rpx rgba(31, 122, 107, 0.4);
}

.sim-marker-dot.active {
  background: #e74c3c;
  transform: scale(1.2);
}

.sim-marker-label {
  margin-top: 6rpx;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
  background: rgba(255, 255, 255, 0.92);
  color: #151922;
  font-size: 20rpx;
  white-space: nowrap;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.1);
}

.sim-route-line {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 1;
  border: 4rpx dashed rgba(31, 122, 107, 0.3);
  border-radius: 14rpx;
}

.marker-info {
  margin-top: 20rpx;
  padding: 20rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
}

.marker-name {
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
  margin-bottom: 8rpx;
}

.day-card {
  margin-bottom: 18rpx;
}

.day-summary {
  display: block;
  margin-top: 10rpx;
}

.stops-list {
  margin-top: 16rpx;
}

.stop-item {
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef1f5;
}

.stop-item:last-child {
  border-bottom: none;
}

.stop-header {
  display: flex;
  gap: 16rpx;
  align-items: flex-start;
}

.stop-order {
  flex: 0 0 48rpx;
  height: 48rpx;
  border-radius: 50%;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 22rpx;
  line-height: 48rpx;
  text-align: center;
  font-weight: 700;
}

.stop-info {
  min-width: 0;
  flex: 1;
}

.stop-name {
  color: #151922;
  font-size: 29rpx;
  font-weight: 700;
}

.stop-address {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
}

.stop-time {
  margin-top: 12rpx;
  margin-left: 64rpx;
  color: #1f7a6b;
  font-size: 24rpx;
}

.stop-image {
  width: calc(100% - 64rpx);
  height: 260rpx;
  margin-top: 14rpx;
  margin-left: 64rpx;
  border-radius: 14rpx;
  background: #dfe5ec;
}

.stay-info {
  color: #7d8794;
  font-size: 22rpx;
}

.stop-desc {
  margin-top: 10rpx;
  margin-left: 64rpx;
  line-height: 1.4;
}

.checkin-tip {
  margin-top: 10rpx;
  margin-left: 64rpx;
  padding: 14rpx;
  border-radius: 12rpx;
  color: #5c6c45;
  background: #f3f6e8;
  font-size: 24rpx;
  line-height: 1.5;
}

.stop-links {
  margin-top: 10rpx;
  margin-left: 64rpx;
}

.link {
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.muted-link {
  color: #7d8794;
  font-weight: 400;
}

.transfer-card {
  margin-bottom: 24rpx;
}

.transfer-item {
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef1f5;
}

.transfer-item:last-child {
  border-bottom: none;
}

.transfer-route {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.transfer-name {
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.transfer-arrow {
  color: #1f7a6b;
  font-size: 28rpx;
  font-weight: 700;
}

.transfer-info {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 12rpx;
}

.transfer-summary {
  display: block;
  margin-top: 10rpx;
}

.transfer-steps {
  margin-top: 10rpx;
  padding: 14rpx;
  border-radius: 12rpx;
  background: #f6f7fb;
}

.step-line {
  color: #596575;
  font-size: 24rpx;
  line-height: 1.6;
}

.map-card {
  margin: 24rpx;
  background: #fff;
  border-radius: 18rpx;
  padding: 20rpx;
}
.native-map {
  width: 100%;
  height: 520rpx;
  border-radius: 16rpx;
  overflow: hidden;
  background: #f3f4f6;
}
.map-error {
  padding: 40rpx 20rpx;
  color: #999;
  font-size: 26rpx;
  text-align: center;
}
.action-row {
  display: flex;
  justify-content: flex-end;
  padding: 16rpx 24rpx;
}
</style>
