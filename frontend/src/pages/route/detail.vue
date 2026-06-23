<template>
  <view class="page route-detail-page">
    <LoadingState v-if="loading" />
    <view v-else-if="route">
      <view class="hero-image">
        <image v-if="route.coverImage" class="image-fill" :src="resolveImageUrl(route.coverImage)" mode="aspectFill" @click="handlePreviewImage(route.coverImage, routePreviewImages)" />
        <view v-else class="image-fill placeholder">暂无路线封面</view>
      </view>

      <view class="card route-head-card">
        <view class="detail-head">
          <view class="head-title-wrap">
            <view class="title head-title">{{ route.title }}</view>
            <view class="muted summary">{{ route.summary || '暂无摘要' }}</view>
          </view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favoriteButtonText }}</button>
        </view>
        <view class="meta-row">
          <text class="tag">{{ cityName || `城市 #${route.cityId || '-'}` }}</text>
          <text class="tag">{{ route.days || 1 }} 天</text>
          <text class="tag">{{ stops.length }} 站</text>
        </view>
      </view>

      <SectionTitle title="地图化路线" />
      <!-- #ifdef H5 -->
      <view v-if="stops.length" class="card amap-card">
        <view class="amap-status" :class="{ success: amapReady, warning: !amapReady }">
          {{ amapStatusText }}
        </view>
        <view v-if="amapKeyConfigured && !amapFailed" id="amap-route-map" class="amap-container" />
      </view>
      <view v-if="stops.length && !amapReady" class="card route-map-card">
        <view class="map-fallback-tip">{{ fallbackMapTip }}</view>
        <view class="map-bg" :style="{ height: mapHeight + 'rpx' }">
          <view v-for="line in routeLines" :key="line.key" class="route-line" :style="line.style" />
          <view v-for="marker in mapMarkers" :key="marker.key" class="route-marker" :class="{ active: marker.key === selectedStopKey }" :style="{ left: marker.left + '%', top: marker.top + '%' }" @click="selectStop(marker)">
            <view class="marker-dot">{{ marker.order }}</view>
            <view class="marker-label">{{ marker.spotName }}</view>
          </view>
        </view>
        <view class="map-hint">点击标记可定位到站点详情，路线连线表示推荐游玩顺序。</view>
      </view>
      <EmptyState v-else-if="!stops.length" text="暂无路线明细，请在管理后台添加站点。" />
      <!-- #endif -->
      <!-- #ifdef APP-PLUS -->
      <view class="map-card">
        <map v-if="nativeMapReady" class="native-map" :latitude="nativeMapCenter.latitude" :longitude="nativeMapCenter.longitude" :markers="nativeMarkers" :polyline="nativePolylines" :include-points="nativeIncludePoints" :scale="13" show-location />
        <view v-else-if="mapError" class="map-error">暂无可用地图坐标</view>
        <view v-else class="map-error">地图加载中...</view>
      </view>
      <!-- #endif -->

      <view v-if="stops.length" class="stops-section">
        <SectionTitle title="站点详情" />
        <template v-for="(stop, index) in stops" :key="stop.key">
          <view
            :id="stop.domId"
            class="card stop-card"
            :class="{ active: stop.key === selectedStopKey }"
          >
            <view class="stop-header">
              <view>
                <view class="day-label">第 {{ stop.dayNo }} 天 · 第 {{ stop.dayOrder }} 站</view>
                <view class="sub-title">{{ stop.title }}</view>
              </view>
              <view class="order-badge">{{ stop.order }}</view>
            </view>

            <view class="time-row">
              <text class="time-pill">{{ stop.timeRange }}</text>
              <text class="muted">{{ stop.description || '暂无节点说明' }}</text>
            </view>

            <image v-if="stop.image" class="spot-image" :src="resolveImageUrl(stop.image)" mode="aspectFill" @click="handlePreviewImage(stop.image, routePreviewImages)" />
            <view v-else class="spot-image image-placeholder">暂无景点图片</view>

            <view class="info-grid">
              <view class="info-item">
                <text class="info-label">地址</text>
                <text class="info-text">{{ stop.address || '暂无地址' }}</text>
              </view>
              <view class="info-item">
                <text class="info-label">开放时间</text>
                <text class="info-text">{{ stop.openTime || '暂无开放时间' }}</text>
              </view>
              <view class="info-item">
                <text class="info-label">门票</text>
                <text class="info-text">{{ stop.ticketPrice || '暂无门票信息' }}</text>
              </view>
            </view>

            <view class="muted spot-desc">{{ stop.spotDescription || '暂无景点简介' }}</view>

            <view v-if="stop.amapSource" class="amap-source-tag">
              <text class="amap-source-text">来自高德地图地点</text>
            </view>

            <view class="checkin-card">
              <image v-if="stop.checkinImage" class="checkin-image" :src="resolveImageUrl(stop.checkinImage)" mode="aspectFill" @click="handlePreviewImage(stop.checkinImage, routePreviewImages)" />
              <view class="checkin-body">
                <view class="checkin-title">{{ stop.spotName }} 推荐打卡位</view>
                <view v-if="stop.checkinTip" class="checkin-tip">{{ stop.checkinTip }}</view>
                <view v-else class="muted">建议选择景点入口、标志性建筑或视野开阔处拍照。</view>
                <view class="photo-tip">上午或傍晚光线更柔和，适合拍照。</view>
              </view>
            </view>

            <button
              v-if="stop.spotId"
              class="primary-btn spot-detail-btn"
              @click="goSpot(stop.spotId)"
            >
              查看景点详情
            </button>
          </view>

          <view v-if="index < stops.length - 1" class="card transport-card">
            <view class="transport-title">
              <text>从 {{ stop.spotName }} 到 {{ stops[index + 1].spotName }}</text>
              <text class="transport-sub">推荐交通</text>
            </view>

            <view v-if="hasSavedTransportInfo(index)" class="saved-transport">
              <view class="saved-transport-grid">
                <view class="saved-transport-item">
                  <text class="saved-label">方式</text>
                  <text class="saved-value">{{ getSavedTransportInfo(index).modeLabel }}</text>
                </view>
                <view v-if="getSavedTransportInfo(index).distance" class="saved-transport-item">
                  <text class="saved-label">距离</text>
                  <text class="saved-value">{{ formatDistance(getSavedTransportInfo(index).distance) }}</text>
                </view>
                <view v-if="getSavedTransportInfo(index).duration" class="saved-transport-item">
                  <text class="saved-label">时间</text>
                  <text class="saved-value">{{ formatDuration(getSavedTransportInfo(index).duration) }}</text>
                </view>
                <view v-if="getSavedTransportInfo(index).cost" class="saved-transport-item">
                  <text class="saved-label">费用</text>
                  <text class="saved-value">{{ formatCost(getSavedTransportInfo(index).cost) }}</text>
                </view>
              </view>
              <view v-if="getSavedTransportInfo(index).summary" class="saved-transport-summary">
                <text class="saved-label">路线说明</text>
                <text class="saved-summary-text">{{ getSavedTransportInfo(index).summary }}</text>
              </view>
            </view>

            <view v-if="hasSavedTransportInfo(index)" class="other-transport-toggle" @click="toggleOtherTransport(index)">
              <text>{{ otherTransportExpanded[index] ? '收起' : '其他交通方式' }}</text>
              <text class="toggle-arrow">{{ otherTransportExpanded[index] ? '▲' : '▼' }}</text>
            </view>

            <view v-if="!hasSavedTransportInfo(index) || otherTransportExpanded[index]">
              <view class="transport-options">
                <view
                  v-for="option in transportOptions"
                  :key="option.type"
                  class="transport-option"
                  :class="{ active: selectedTransport(stop, stops[index + 1]).type === option.type }"
                  @click="chooseTransport(stop, stops[index + 1], option)"
                >
                  <view class="transport-type">{{ option.label }}</view>
                  <view class="transport-meta">{{ option.time }} · {{ option.cost }}</view>
                  <view class="transport-desc">{{ option.desc }}</view>
                </view>
              </view>
              <view class="transport-result">
                <view class="transport-result-title">{{ transportResult(stop, stops[index + 1]).title }}</view>
                <view class="transport-result-line">{{ transportResult(stop, stops[index + 1]).meta }}</view>
                <view class="transport-result-desc">{{ transportResult(stop, stops[index + 1]).summary }}</view>
              </view>
            </view>
          </view>
        </template>
      </view>
    </view>
    <EmptyState v-else text="路线不存在" />
  </view>
</template>

<script>
import { getRouteDetail } from '../../api/route'
import { getCityDetail } from '../../api/city'
import { getSpotDetail } from '../../api/spot'
import { addFavorite, checkFavorite, removeFavorite } from '../../api/favorite'
import { recordUserBehavior } from '../../api/userBehavior'
import { hasAmapKey, loadAmap } from '../../utils/amapLoader'
import { resolveImageUrl } from '../../config'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import { getCurrentUserId } from '../../utils/auth'
import { safeNavigateTo } from '../../utils/navigation'
import { previewImage } from '../../utils/imagePreview'

const DEFAULT_CHECKIN_IMAGE = 'https://picsum.photos/800/500?random=route-checkin'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle
  },
  data() {
    return {
      id: '',
      loading: true,
      route: null,
      cityName: '',
      details: [],
      stops: [],
      favored: false,
      currentUserId: null,
      selectedStopKey: '',
      transportSelections: {},
      nativeMapCenter: { latitude: 29.031673, longitude: 111.698497 },
      nativeMarkers: [],
      nativePolylines: [],
      nativeIncludePoints: [],
      nativeMapReady: false,
      mapError: false,
      refreshing: false,
      transportOptions: [
        {
          type: 'driving',
          label: '打车/驾车',
          time: '15-25 分钟',
          cost: '20-35 元',
          desc: '适合赶时间或多人同行'
        },
        {
          type: 'transfer',
          label: '公交/地铁',
          time: '25-45 分钟',
          cost: '3-8 元',
          desc: '适合避开拥堵，费用低'
        },
        {
          type: 'walking',
          label: '步行',
          time: '20-60 分钟',
          cost: '0 元',
          desc: '适合距离较近、沿途观光'
        },
        {
          type: 'riding',
          label: '骑行',
          time: '15-40 分钟',
          cost: '0-10 元',
          desc: '适合中短距离和轻松游览'
        }
      ],
      amapKeyConfigured: hasAmapKey(),
      amapReady: false,
      amapFailed: false,
      amapStatusText: hasAmapKey() ? '高德地图加载中' : '未配置高德地图 Key，当前使用模拟路线图',
      amap: null,
      amapMap: null,
      amapMarkers: [],
      amapPolyline: null,
      amapInfoWindow: null,
      activeRouteService: null,
      geocoder: null,
      currentZoom: 12,
      transportResults: {},
      planningSegmentKey: '',
      otherTransportExpanded: {}
    }
  },
  computed: {
    favoriteButtonText() {
      if (!this.currentUserId) {
        return '登录后收藏'
      }
      return this.favored ? '取消收藏' : '收藏'
    },
    mapHeight() {
      const rows = Math.max(3, Math.ceil(this.stops.length / 2))
      return Math.min(760, 360 + rows * 80)
    },
    mapMarkers() {
      return this.stops.map((stop, index) => ({
        ...stop,
        ...this.markerPosition(index)
      }))
    },
    routeLines() {
      const markers = this.mapMarkers
      const lines = []
      for (let index = 0; index < markers.length - 1; index++) {
        const from = markers[index]
        const to = markers[index + 1]
        const dx = to.left - from.left
        const dy = to.top - from.top
        const length = Math.sqrt(dx * dx + dy * dy)
        const angle = Math.atan2(dy, dx) * 180 / Math.PI
        lines.push({
          key: `${from.key}-${to.key}`,
          style: {
            left: `${from.left}%`,
            top: `${from.top}%`,
            width: `${length}%`,
            transform: `rotate(${angle}deg)`
          }
        })
      }
      return lines
    },
    fallbackMapTip() {
      if (!this.amapKeyConfigured) {
        return '未配置高德地图 Key，当前使用模拟路线图'
      }
      if (this.amapFailed) {
        return '高德地图加载失败，当前使用模拟路线图'
      }
      if (!this.amapReady) {
        return '正在准备高德地图，模拟路线图可先查看'
      }
      return ''
    },
    routePreviewImages() {
      const images = []
      if (this.route?.coverImage) {
        images.push(this.route.coverImage)
      }
      this.stops.forEach((stop) => {
        if (stop.image) {
          images.push(stop.image)
        }
        if (stop.checkinImage) {
          images.push(stop.checkinImage)
        }
      })
      return images
    }
  },
  onLoad(options) {
    this.id = options.id
    this.loadDetail()
  },
  onShow() {
    this.currentUserId = getCurrentUserId()
    if (this.route) {
      this.loadFavoriteStatus()
    }
  },
  onPullDownRefresh() {
      this.refreshPage()
    },
  methods: {
    resolveImageUrl,
    handlePreviewImage(current, list) {
      previewImage(current, list)
    },
    async loadDetail() {
      this.loading = true
      try {
        const data = await getRouteDetail(this.id)
        this.route = data.route
        this.details = this.sortDetails(data.details || [])
        this.recordRouteBehavior('VIEW', 1)
        await Promise.all([this.loadCity(), this.enrichStops()])
        this.selectedStopKey = this.stops.length ? this.stops[0].key : ''
        this.$nextTick(() => {
          // #ifdef H5
          this.initAmap && this.initAmap()
          // #endif
          // #ifdef APP-PLUS
          this.initNativeMap()
          // #endif
        })
        await this.loadFavoriteStatus()
      } catch (error) {
        console.error(error)
        uni.showToast({ title: '路线加载失败', icon: 'none' })
      } finally {
        this.loading = false
      }
    },
    async loadCity() {
      this.cityName = ''
      if (!this.route || !this.route.cityId) {
        return
      }
      try {
        const city = await getCityDetail(this.route.cityId)
        this.cityName = city.name || ''
      } catch (error) {
        console.error(error)
      }
    },
    async enrichStops() {
      const stopDetails = this.details.filter((d) => (d.dayNo || 0) >= 1)
      const transferDetails = this.details.filter((d) => (d.dayNo || 0) === 0)

      const spotIds = [...new Set(stopDetails.map((item) => item.spotId).filter(Boolean))]
      const spotMap = {}
      await Promise.all(spotIds.map(async (spotId) => {
        try {
          spotMap[spotId] = await getSpotDetail(spotId)
        } catch (error) {
          console.error(error)
        }
      }))

      const transferMap = {}
      for (const td of transferDetails) {
        if (!td.title) continue
        const arrowIndex = td.title.indexOf(' -> ')
        if (arrowIndex < 0) continue
        const fromName = td.title.substring(0, arrowIndex).trim()
        transferMap[fromName] = {
          mode: td.transportMode || '',
          modeLabel: this.transportModeLabel(td.transportMode),
          distance: td.transportDistance || '',
          duration: td.transportDuration || '',
          cost: td.transportCost || '',
          summary: td.transportSummary || ''
        }
      }

      const dayCounters = {}
      this.stops = stopDetails.map((detail, index) => {
        const dayNo = detail.dayNo || 1
        dayCounters[dayNo] = (dayCounters[dayNo] || 0) + 1
        const spot = detail.spotId ? spotMap[detail.spotId] : null
        const spotName = spot?.name || detail.title || `路线站点 ${index + 1}`
        const image = detail.imageUrl || detail.coverImage || spot?.coverImage || ''
        const key = `${detail.id || index}-${detail.spotId || 'custom'}`
        const hasAmapPoi = !detail.spotId && !!detail.amapPoiId
        const lon = this.numberValue(spot?.longitude ?? spot?.lng ?? detail.longitude)
        const lat = this.numberValue(spot?.latitude ?? spot?.lat ?? detail.latitude)
        return {
          key,
          detailIndex: index,
          domId: `route-stop-${index}`,
          order: index + 1,
          dayNo,
          dayOrder: dayCounters[dayNo],
          spotId: detail.spotId,
          amapPoiId: detail.amapPoiId || null,
          amapSource: hasAmapPoi,
          title: detail.title || spotName,
          spotName,
          description: detail.description,
          timeRange: this.defaultTimeRange(dayCounters[dayNo]),
          image,
          checkinImage: image || DEFAULT_CHECKIN_IMAGE,
          spotDescription: spot?.description || detail.description || '',
          address: spot?.address || detail.address || '',
          openTime: spot?.openTime || '',
          ticketPrice: spot?.ticketPrice || '',
          longitude: lon,
          latitude: lat,
          lngLat: null,
          checkinTip: detail.checkinTip || '',
          savedTransport: transferMap[spotName] || null
        }
      })
    },
    numberValue(value) {
      if (value === undefined || value === null || value === '') {
        return null
      }
      const number = Number(value)
      return Number.isFinite(number) ? number : null
    },
    hasSavedTransportInfo(index) {
      if (index >= this.stops.length - 1) return false
      const currentStop = this.stops[index]
      const nextStop = this.stops[index + 1]
      if (currentStop.savedTransport) return true
      if (nextStop.savedTransport) return true
      const nextDetail = this.details.find((d) =>
        d.title === nextStop.spotName && (d.dayNo || 0) >= 1
      )
      if (nextDetail) {
        return !!(nextDetail.transportMode || nextDetail.transportDistance ||
                  nextDetail.transportDuration || nextDetail.transportCost ||
                  nextDetail.transportSummary)
      }
      return false
    },
    getSavedTransportInfo(index) {
      if (!this.hasSavedTransportInfo(index)) return null
      const currentStop = this.stops[index]
      const nextStop = this.stops[index + 1]
      if (currentStop.savedTransport) return currentStop.savedTransport
      if (nextStop.savedTransport) return nextStop.savedTransport
      const nextDetail = this.details.find((d) =>
        d.title === nextStop.spotName && (d.dayNo || 0) >= 1
      )
      if (nextDetail) {
        return {
          mode: nextDetail.transportMode || '',
          modeLabel: this.transportModeLabel(nextDetail.transportMode),
          distance: nextDetail.transportDistance || '',
          duration: nextDetail.transportDuration || '',
          cost: nextDetail.transportCost || '',
          summary: nextDetail.transportSummary || ''
        }
      }
      return null
    },
    transportModeLabel(mode) {
      const map = {
        driving: '打车/驾车',
        transit: '公交/地铁',
        walking: '步行',
        bicycling: '骑行'
      }
      return map[mode] || mode || '暂无'
    },
    toggleOtherTransport(index) {
      this.otherTransportExpanded = {
        ...this.otherTransportExpanded,
        [index]: !this.otherTransportExpanded[index]
      }
    },
    sortDetails(details) {
      return [...details].sort((a, b) => {
        const dayDiff = (a.dayNo || 1) - (b.dayNo || 1)
        if (dayDiff !== 0) return dayDiff
        const sortDiff = (a.sort || 0) - (b.sort || 0)
        if (sortDiff !== 0) return sortDiff
        return (a.id || 0) - (b.id || 0)
      })
    },
    markerPosition(index) {
      const row = Math.floor(index / 2)
      const left = index % 2 === 0 ? 18 : 72
      const top = Math.min(86, 16 + row * 18)
      return { left, top }
    },
    async initAmap() {
      this.amapReady = false
      this.amapFailed = false

      if (!this.stops.length) {
        return
      }
      if (!this.amapKeyConfigured) {
        this.amapStatusText = '未配置高德地图 Key，当前使用模拟路线图'
        return
      }

      try {
        this.amapStatusText = '高德地图加载中...'
        const AMap = await loadAmap()
        this.amap = AMap
        this.amapStatusText = '正在解析景点坐标...'
        await this.resolveStopCoordinates()

        const validStops = this.coordinateStops()
        if (validStops.length < 2) {
          this.amapFailed = true
          this.amapStatusText = '有效坐标不足，当前使用模拟路线图'
          return
        }

        this.createAmapInstance(AMap)
        this.renderAmapMarkers()
        this.renderAmapPolyline()
        this.fitAmapView()
        this.amapReady = true
        const missingCount = this.stops.length - validStops.length
        this.amapStatusText = missingCount > 0
          ? `高德地图已启用，${missingCount} 个景点缺少坐标，已在下方列表展示`
          : '高德地图已启用'
      } catch (error) {
        console.warn('高德地图加载失败，当前使用模拟路线图', error?.message || error)
        this.amapFailed = true
        this.amapReady = false
        this.amapStatusText = '高德地图加载失败，当前使用模拟路线图'
      }
    },
    createAmapInstance(AMap) {
      if (this.amapMap) {
        this.amapMap.destroy()
      }
      this.amapMap = new AMap.Map('amap-route-map', {
        zoom: 12,
        resizeEnable: true,
        viewMode: '2D'
      })
      this.amapMap.addControl(new AMap.Scale())
      this.amapMap.addControl(new AMap.ToolBar())
      this.currentZoom = this.amapMap.getZoom()
      this.amapMap.on('zoomend', () => {
        this.currentZoom = this.amapMap.getZoom()
        this.updateMarkerDisplayMode()
      })
    },
    async resolveStopCoordinates() {
      await Promise.all(this.stops.map(async (stop) => {
        if (stop.longitude !== null && stop.latitude !== null) {
          stop.lngLat = [stop.longitude, stop.latitude]
          return
        }
        stop.lngLat = await this.geocodeStop(stop)
      }))
    },
    geocodeStop(stop) {
      const AMap = this.amap
      if (!AMap) {
        return Promise.resolve(null)
      }
      if (!this.geocoder) {
        this.geocoder = new AMap.Geocoder()
      }
      const keyword = stop.address || `${this.cityName || ''}${stop.spotName}`
      if (!keyword) {
        return Promise.resolve(null)
      }
      return new Promise((resolve) => {
        this.geocoder.getLocation(keyword, (status, result) => {
          if (status === 'complete' && result?.geocodes?.length) {
            const location = result.geocodes[0].location
            resolve([location.lng, location.lat])
            return
          }
          resolve(null)
        })
      })
    },
    coordinateStops() {
      return this.stops.filter((stop) => Array.isArray(stop.lngLat) && stop.lngLat.length === 2)
    },
    renderAmapMarkers() {
      if (!this.amapMap || !this.amap) {
        return
      }
      if (this.amapMarkers.length) {
        this.amapMap.remove(this.amapMarkers)
      }
      this.amapMarkers = this.coordinateStops().map((stop) => {
        const marker = new this.amap.Marker({
          position: stop.lngLat,
          content: this.markerContent(stop),
          offset: new this.amap.Pixel(-20, -46)
        })
        marker._routeStop = stop
        marker.on('click', () => {
          this.selectStop(stop, { openInfo: true, scrollToCard: false })
        })
        this.amapMap.add(marker)
        return marker
      })
    },
    markerContent(stop) {
      const active = stop.key === this.selectedStopKey
      const role = this.markerRole(stop)
      const mode = this.markerDisplayMode()
      const label = mode === 'full' ? stop.spotName : this.shortName(stop.spotName)
      return `
        <div class="amap-route-marker marker-${role} marker-${mode}${active ? ' marker-active' : ''}" data-stop-key="${this.escapeHtml(stop.key)}">
          <div class="marker-pin"><span>${stop.order}</span></div>
          ${mode === 'simple' ? '' : `<div class="marker-label">${this.escapeHtml(label)}</div>`}
        </div>
      `
    },
    markerRole(stop) {
      const validStops = this.coordinateStops()
      if (validStops[0]?.key === stop.key) {
        return 'start'
      }
      if (validStops[validStops.length - 1]?.key === stop.key) {
        return 'end'
      }
      return 'middle'
    },
    markerDisplayMode() {
      if (this.currentZoom < 13) {
        return 'simple'
      }
      if (this.currentZoom < 15) {
        return 'short'
      }
      return 'full'
    },
    shortName(name) {
      const text = name || '景点'
      return text.length > 6 ? `${text.slice(0, 6)}...` : text
    },
    renderAmapPolyline() {
      if (!this.amapMap || !this.amap) {
        return
      }
      if (this.amapPolyline) {
        this.amapMap.remove(this.amapPolyline)
      }
      const path = this.coordinateStops().map((stop) => stop.lngLat)
      this.amapPolyline = new this.amap.Polyline({
        path,
        strokeColor: '#1f7a6b',
        strokeOpacity: 0.58,
        strokeWeight: 5,
        strokeStyle: 'dashed'
      })
      this.amapMap.add(this.amapPolyline)
    },
    fitAmapView() {
      if (!this.amapMap) {
        return
      }
      const overlays = [...this.amapMarkers]
      if (this.amapPolyline) {
        overlays.push(this.amapPolyline)
      }
      if (overlays.length) {
        this.amapMap.setFitView(overlays, false, [40, 40, 40, 40])
      }
    },
    updateAmapMarkers() {
      if (this.amapReady && this.amapMarkers.length) {
        this.amapMarkers.forEach((marker) => {
          if (marker._routeStop && typeof marker.setContent === 'function') {
            marker.setContent(this.markerContent(marker._routeStop))
          }
        })
      }
    },
    updateMarkerDisplayMode() {
      this.updateAmapMarkers()
    },
    defaultTimeRange(dayOrder) {
      const ranges = ['09:00-11:00', '11:30-13:30', '14:00-16:00', '16:30-18:00']
      return ranges[(dayOrder - 1) % ranges.length]
    },
    selectStop(stop, options = {}) {
      this.selectedStopKey = stop.key
      this.updateAmapMarkers()
      if (options.openInfo && this.amapReady && stop.lngLat) {
        this.openStopInfoWindow(stop)
      }
      if (options.scrollToCard === false) {
        return
      }
      setTimeout(() => {
        uni.pageScrollTo({
          selector: `#${stop.domId}`,
          duration: 260
        })
      }, 50)
    },
    openStopInfoWindow(stop) {
      if (!this.amap || !this.amapMap || !stop.lngLat) {
        return
      }
      if (!this.amapInfoWindow) {
        this.amapInfoWindow = new this.amap.InfoWindow({
          isCustom: true,
          autoMove: true,
          offset: new this.amap.Pixel(0, -42)
        })
      }
      this.amapInfoWindow.setContent(this.infoWindowContent(stop))
      this.amapInfoWindow.open(this.amapMap, stop.lngLat)
      this.amapMap.panTo(stop.lngLat)
      setTimeout(() => {
        this.bindInfoWindowEvents()
      }, 0)
    },
    infoWindowContent(stop) {
      const image = this.resolveImageUrl(stop.image || stop.checkinImage) || DEFAULT_CHECKIN_IMAGE
      const desc = this.truncateText(stop.spotDescription || stop.description || '暂无景点简介', 72)
      const checkin = stop.checkinTip || '建议选择景点入口、标志性建筑或视野开阔处拍照。'
      const amapTag = stop.amapSource ? '<div class="map-info-amap">来自高德地图地点</div>' : ''
      return `
        <div class="map-info-card">
          <img class="map-info-image" src="${this.escapeHtml(image)}" alt="${this.escapeHtml(stop.spotName)}" />
          <div class="map-info-body">
            <div class="map-info-title">${this.escapeHtml(stop.spotName)}</div>
            <div class="map-info-meta">第 ${stop.dayNo} 天 · 第 ${stop.dayOrder} 站</div>
            ${amapTag}
            <div class="map-info-address">地址：${this.escapeHtml(stop.address || '暂无地址')}</div>
            <div class="map-info-address">开放时间：${this.escapeHtml(stop.openTime || '暂无开放时间')}</div>
            <div class="map-info-address">门票：${this.escapeHtml(stop.ticketPrice || '暂无门票信息')}</div>
            <div class="map-info-desc">${this.escapeHtml(desc)}</div>
            <div class="map-info-checkin">打卡建议：${this.escapeHtml(checkin)}</div>
            ${stop.spotId ? `<button type="button" class="map-info-btn" data-map-spot-id="${stop.spotId}">查看景点详情</button>` : ''}
          </div>
        </div>
      `
    },
    bindInfoWindowEvents() {
      if (typeof document === 'undefined') {
        return
      }
      const button = document.querySelector('.map-info-btn[data-map-spot-id]')
      if (!button) {
        return
      }
      button.onclick = () => {
        const spotId = button.getAttribute('data-map-spot-id')
        if (spotId) {
          this.goSpot(spotId)
        }
      }
    },
    truncateText(text, maxLength) {
      const value = text || ''
      return value.length > maxLength ? `${value.slice(0, maxLength)}...` : value
    },
    escapeHtml(value) {
      return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;')
    },
    transportKey(from, to) {
      return `${from.key}-${to.key}`
    },
    selectedTransport(from, to) {
      return this.transportSelections[this.transportKey(from, to)] || this.transportOptions[0]
    },
    chooseTransport(from, to, option) {
      this.transportSelections = {
        ...this.transportSelections,
        [this.transportKey(from, to)]: option
      }
      this.planTransport(from, to, option)
    },
    transportResult(from, to) {
      const key = this.transportKey(from, to)
      const selected = this.selectedTransport(from, to)
      return this.transportResults[key] || this.defaultTransportResult(selected)
    },
    defaultTransportResult(option) {
      return {
        title: `${option.label}建议`,
        meta: `${option.time} · ${option.cost}`,
        summary: option.desc
      }
    },
    async planTransport(from, to, option) {
      const key = this.transportKey(from, to)
      this.planningSegmentKey = key
      this.transportResults = {
        ...this.transportResults,
        [key]: {
          title: '正在规划路线',
          meta: '请稍候',
          summary: '正在调用高德地图路线规划'
        }
      }
      this.amapStatusText = '正在规划路线'

      if (!this.amapReady || !from.lngLat || !to.lngLat) {
        this.transportResults = {
          ...this.transportResults,
          [key]: this.defaultTransportResult(option)
        }
        return
      }

      try {
        this.clearAmapRoute()
        const service = this.createRouteService(option)
        this.activeRouteService = service
        const result = await this.searchRoute(service, option, from.lngLat, to.lngLat)
        this.transportResults = {
          ...this.transportResults,
          [key]: this.parseRouteResult(option, result)
        }
        this.amapStatusText = '路线规划成功'
      } catch (error) {
        console.warn('高德路线规划失败，已使用默认交通建议', error?.message || error)
        this.transportResults = {
          ...this.transportResults,
          [key]: {
            ...this.defaultTransportResult(option),
            title: `${option.label}默认建议`,
            summary: `${option.desc}。路线规划失败，已使用默认交通建议。`
          }
        }
        this.amapStatusText = '路线规划失败，已使用默认交通建议'
      } finally {
        this.planningSegmentKey = ''
      }
    },
    clearAmapRoute() {
      if (this.activeRouteService && typeof this.activeRouteService.clear === 'function') {
        this.activeRouteService.clear()
      }
    },
    createRouteService(option) {
      const config = {
        map: this.amapMap,
        hideMarkers: true
      }
      if (option.type === 'driving') {
        return new this.amap.Driving(config)
      }
      if (option.type === 'transfer') {
        return new this.amap.Transfer({
          map: this.amapMap,
          city: this.cityName || '全国'
        })
      }
      if (option.type === 'walking') {
        return new this.amap.Walking(config)
      }
      return new this.amap.Riding(config)
    },
    searchRoute(service, option, start, end) {
      return new Promise((resolve, reject) => {
        service.search(start, end, (status, result) => {
          if (status === 'complete') {
            resolve(result)
            return
          }
          reject(new Error(result?.info || '路线规划失败'))
        })
      })
    },
    parseRouteResult(option, result) {
      const fallback = this.defaultTransportResult(option)
      const route = result?.routes?.[0] || result?.route?.paths?.[0]
      const plan = result?.plans?.[0]
      const source = route || plan || {}
      const distance = source.distance || result?.distance
      const duration = source.time || source.duration || result?.duration
      const cost = source.taxi_cost || source.taxiCost || source.cost || plan?.cost
      const steps = source.steps || source.rides || plan?.segments || []
      return {
        title: `${option.label}规划结果`,
        meta: `${this.formatDistance(distance) || fallback.meta.split(' · ')[0]} · ${this.formatDuration(duration) || fallback.meta.split(' · ')[1]}`,
        summary: this.routeSummary(steps) || (cost ? `预估费用：${cost} 元` : fallback.summary)
      }
    },
    routeSummary(steps) {
      if (!Array.isArray(steps) || !steps.length) {
        return ''
      }
      return steps
        .slice(0, 3)
        .map((step) => step.instruction || step.road || step.name || step.via_stop?.name || '')
        .filter(Boolean)
        .join('；')
    },
    formatDistance(distance) {
      const value = Number(distance)
      if (!Number.isFinite(value) || value <= 0) {
        return ''
      }
      if (value >= 1000) {
        return `${(value / 1000).toFixed(1)} 公里`
      }
      return `${Math.round(value)} 米`
    },
    formatDuration(duration) {
      const value = Number(duration)
      if (!Number.isFinite(value) || value <= 0) {
        return ''
      }
      if (value < 60) {
        return `${Math.max(1, Math.round(value))}秒`
      }
      const totalMinutes = Math.round(value / 60)
      if (totalMinutes < 60) {
        return `${totalMinutes}分钟`
      }
      const hours = Math.floor(totalMinutes / 60)
      const minutes = totalMinutes % 60
      return minutes > 0 ? `${hours}小时${minutes}分钟` : `${hours}小时`
    },
    formatCost(cost) {
      if (cost === undefined || cost === null || cost === '') {
        return ''
      }
      const num = Number(cost)
      if (Number.isFinite(num)) {
        return `${num} 元`
      }
      return String(cost)
    },
    async loadFavoriteStatus() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        this.favored = false
        return
      }

      this.favored = await checkFavorite({
        userId: this.currentUserId,
        targetId: this.id,
        targetType: 'route'
      })
    },
    async toggleFavorite() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        safeNavigateTo('/pages/user/login')
        return
      }

      try {
        if (this.favored) {
          await removeFavorite({
            userId: this.currentUserId,
            targetId: this.id,
            targetType: 'route'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: this.currentUserId,
          targetId: this.id,
          targetType: 'route'
        })
        this.recordRouteBehavior('FAVORITE', 3)
        this.favored = true
        uni.showToast({ title: '已收藏', icon: 'none' })
      } catch (error) {
        console.error(error)
      }
    },
    recordRouteBehavior(behaviorType, score) {
      const userId = getCurrentUserId()
      if (!userId || !this.route) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType,
        targetType: 'ROUTE',
        targetId: this.route.id || this.id,
        cityId: this.route.cityId || null,
        score
      }).catch(() => {})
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
      const source = this.stops || this.detail?.stops || this.detail?.routeDetails || this.routeDetails || []
      return source
        .map((item, index) => {
          const longitude = this.getLng(item)
          const latitude = this.getLat(item)
          return {
            id: index + 1,
            title: item.name || item.spotName || item.title || item.spotName || `第${index + 1}站`,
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
        this.$nextTick(() => { this.initAmap && this.initAmap() })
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
    },
  }
}
</script>

<style scoped>
.route-detail-page {
  padding-bottom: 48rpx;
}

.route-head-card {
  margin-top: 24rpx;
}

.detail-head {
  display: flex;
  gap: 20rpx;
  align-items: flex-start;
  justify-content: space-between;
}

.head-title-wrap {
  min-width: 0;
  flex: 1;
}

.summary {
  margin-top: 16rpx;
}

.favorite-btn {
  flex: 0 0 auto;
}

.route-map-card {
  padding: 20rpx;
}

.amap-card {
  padding: 20rpx;
}

.amap-container {
  width: 100%;
  height: 720rpx;
  margin-top: 16rpx;
  overflow: hidden;
  border-radius: 18rpx;
  background: #e7edf2;
}

:deep(.amap-route-marker) {
  position: relative;
  min-width: 40px;
  text-align: center;
  transform: translateY(-2px);
  cursor: pointer;
}

:deep(.amap-route-marker .marker-pin) {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  margin: 0 auto;
  border: 3px solid #ffffff;
  border-radius: 50% 50% 50% 0;
  color: #ffffff;
  background: #2f80ed;
  box-shadow: 0 8px 18px rgba(35, 58, 82, 0.22);
  transform: rotate(-45deg);
  transition: transform 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}

:deep(.amap-route-marker .marker-pin span) {
  display: block;
  font-size: 14px;
  font-weight: 800;
  line-height: 1;
  transform: rotate(45deg);
}

:deep(.amap-route-marker .marker-label) {
  max-width: 148px;
  margin-top: 8px;
  padding: 5px 9px;
  border: 1px solid rgba(225, 232, 240, 0.92);
  border-radius: 999px;
  color: #1f2a37;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 6px 14px rgba(32, 46, 68, 0.12);
  font-size: 12px;
  font-weight: 700;
  line-height: 1.25;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.amap-route-marker.marker-start .marker-pin) {
  background: #1f9d6a;
}

:deep(.amap-route-marker.marker-middle .marker-pin) {
  background: #2f80ed;
}

:deep(.amap-route-marker.marker-end .marker-pin) {
  background: #d94d3d;
}

:deep(.amap-route-marker.marker-active .marker-pin) {
  background: #f08a24;
  box-shadow: 0 10px 22px rgba(240, 138, 36, 0.34);
  transform: rotate(-45deg) scale(1.14);
}

:deep(.amap-route-marker.marker-active .marker-label) {
  color: #b95516;
  border-color: rgba(240, 138, 36, 0.32);
}

:deep(.amap-route-marker.marker-simple .marker-label) {
  display: none;
}

:deep(.amap-route-marker.marker-short .marker-label) {
  max-width: 104px;
}

:deep(.map-info-card) {
  width: 292px;
  overflow: hidden;
  border-radius: 14px;
  background: #ffffff;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.22);
}

:deep(.map-info-image) {
  display: block;
  width: 100%;
  height: 118px;
  object-fit: cover;
  background: #edf1f5;
}

:deep(.map-info-body) {
  padding: 12px 14px 14px;
}

:deep(.map-info-title) {
  color: #151922;
  font-size: 16px;
  font-weight: 800;
  line-height: 1.25;
}

:deep(.map-info-meta) {
  margin-top: 5px;
  color: #1f7a6b;
  font-size: 12px;
  font-weight: 700;
}

:deep(.map-info-amap) {
  margin-top: 6px;
  padding: 3px 8px;
  border-radius: 4px;
  background: #e8f4fd;
  color: #2f80ed;
  font-size: 11px;
  font-weight: 600;
  display: inline-block;
}

:deep(.map-info-address),
:deep(.map-info-desc),
:deep(.map-info-checkin) {
  margin-top: 7px;
  color: #596575;
  font-size: 12px;
  line-height: 1.45;
}

:deep(.map-info-desc) {
  color: #2f3b4a;
}

:deep(.map-info-checkin) {
  color: #b05a36;
}

:deep(.map-info-btn) {
  width: 100%;
  margin-top: 10px;
  padding: 9px 12px;
  border: 0;
  border-radius: 10px;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 13px;
  font-weight: 800;
}

.amap-status {
  padding: 14rpx 18rpx;
  border-radius: 14rpx;
  color: #7a5b1c;
  background: #fff5d8;
  font-size: 24rpx;
  line-height: 1.45;
}

.amap-status.success {
  color: #1f6f61;
  background: #e7f3ee;
}

.amap-status.warning {
  color: #9a5d34;
  background: #fff0e6;
}

.map-fallback-tip {
  margin-bottom: 16rpx;
  padding: 14rpx 18rpx;
  border-radius: 14rpx;
  color: #9a5d34;
  background: #fff0e6;
  font-size: 24rpx;
  line-height: 1.45;
}

.map-bg {
  position: relative;
  overflow: hidden;
  border-radius: 18rpx;
  background:
    linear-gradient(135deg, rgba(31, 122, 107, 0.08), rgba(87, 137, 214, 0.08)),
    repeating-linear-gradient(0deg, transparent, transparent 54rpx, rgba(31, 122, 107, 0.05) 56rpx),
    repeating-linear-gradient(90deg, transparent, transparent 54rpx, rgba(31, 122, 107, 0.05) 56rpx);
}

.route-line {
  position: absolute;
  height: 6rpx;
  border-radius: 999rpx;
  background: rgba(31, 122, 107, 0.42);
  transform-origin: left center;
  z-index: 1;
}

.route-marker {
  position: absolute;
  z-index: 2;
  width: 190rpx;
  transform: translate(-50%, -50%);
  text-align: center;
}

.marker-dot {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56rpx;
  height: 56rpx;
  margin: 0 auto 8rpx;
  border: 4rpx solid #ffffff;
  border-radius: 50%;
  color: #ffffff;
  background: #1f7a6b;
  box-shadow: 0 8rpx 20rpx rgba(31, 122, 107, 0.22);
  font-size: 26rpx;
  font-weight: 700;
}

.marker-label {
  display: inline-block;
  max-width: 190rpx;
  padding: 8rpx 12rpx;
  border-radius: 999rpx;
  color: #23312d;
  background: rgba(255, 255, 255, 0.92);
  font-size: 22rpx;
  line-height: 1.3;
}

.route-marker.active .marker-dot {
  background: #d96c42;
}

.route-marker.active .marker-label {
  color: #b7542c;
  font-weight: 700;
}

.map-hint {
  margin-top: 16rpx;
  color: #7d8794;
  font-size: 24rpx;
  line-height: 1.5;
}

.stops-section {
  margin-top: 6rpx;
}

.stop-card {
  border: 2rpx solid transparent;
}

.stop-card.active {
  border-color: #1f7a6b;
  box-shadow: 0 10rpx 28rpx rgba(31, 122, 107, 0.12);
}

.stop-header {
  display: flex;
  gap: 18rpx;
  align-items: flex-start;
  justify-content: space-between;
}

.day-label {
  margin-bottom: 8rpx;
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.order-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 58rpx;
  height: 58rpx;
  border-radius: 50%;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 26rpx;
  font-weight: 700;
}

.time-row {
  display: grid;
  gap: 12rpx;
  margin-top: 18rpx;
}

.time-pill {
  width: fit-content;
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 24rpx;
  font-weight: 700;
}

.spot-image,
.image-placeholder {
  width: 100%;
  height: 300rpx;
  margin-top: 18rpx;
  border-radius: 16rpx;
  overflow: hidden;
}

.image-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7d8794;
  background: #edf1f5;
  font-size: 26rpx;
}

.info-grid {
  display: grid;
  gap: 14rpx;
  margin-top: 18rpx;
}

.info-item {
  padding: 16rpx;
  border-radius: 14rpx;
  background: #f7f9fb;
}

.info-label {
  display: block;
  margin-bottom: 6rpx;
  color: #7d8794;
  font-size: 22rpx;
}

.info-text {
  color: #20242c;
  font-size: 26rpx;
  line-height: 1.45;
}

.spot-desc {
  margin-top: 16rpx;
}

.amap-source-tag {
  margin-top: 16rpx;
  padding: 8rpx 16rpx;
  border-radius: 8rpx;
  background: #e8f4fd;
  width: fit-content;
}

.amap-source-text {
  color: #2f80ed;
  font-size: 22rpx;
  font-weight: 600;
}

.checkin-card {
  display: flex;
  gap: 18rpx;
  margin-top: 20rpx;
  padding: 18rpx;
  border-radius: 16rpx;
  background: #f6f8fb;
}

.checkin-tip {
  color: #2f3b4a;
  font-size: 24rpx;
  line-height: 1.45;
}

.transport-inline {
  margin-top: 16rpx;
  padding: 14rpx 18rpx;
  border-radius: 12rpx;
  background: #f0f7f4;
}

.transport-inline-label {
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.transport-inline-text {
  color: #2f3b4a;
  font-size: 24rpx;
  line-height: 1.45;
}

.checkin-image {
  flex: 0 0 160rpx;
  width: 160rpx;
  height: 130rpx;
  border-radius: 14rpx;
}

.checkin-body {
  min-width: 0;
  flex: 1;
}

.checkin-title {
  margin-bottom: 8rpx;
  color: #151922;
  font-size: 27rpx;
  font-weight: 700;
}

.photo-tip {
  margin-top: 8rpx;
  color: #b05a36;
  font-size: 24rpx;
  line-height: 1.45;
}

.spot-detail-btn {
  width: 100%;
  margin-top: 20rpx;
}

.transport-card {
  border-left: 6rpx solid #dfe8e5;
}

.saved-transport {
  margin-top: 18rpx;
}

.saved-transport-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12rpx;
}

.saved-transport-item {
  padding: 14rpx 16rpx;
  border-radius: 12rpx;
  background: #e7f3ee;
}

.saved-label {
  display: block;
  margin-bottom: 4rpx;
  color: #1f7a6b;
  font-size: 22rpx;
  font-weight: 700;
}

.saved-value {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
  line-height: 1.4;
}

.saved-transport-summary {
  margin-top: 14rpx;
  padding: 14rpx 16rpx;
  border-radius: 12rpx;
  background: #f0f7f4;
}

.saved-summary-text {
  display: block;
  margin-top: 6rpx;
  color: #2f3b4a;
  font-size: 24rpx;
  line-height: 1.5;
}

.other-transport-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
  padding: 12rpx 18rpx;
  border-radius: 12rpx;
  color: #2f80ed;
  background: #e8f4fd;
  font-size: 24rpx;
  font-weight: 600;
}

.toggle-arrow {
  color: #2f80ed;
  font-size: 22rpx;
}

.transport-title {
  display: grid;
  gap: 8rpx;
  color: #151922;
  font-size: 27rpx;
  font-weight: 700;
}

.transport-sub {
  color: #7d8794;
  font-size: 23rpx;
  font-weight: 400;
}

.transport-options {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14rpx;
  margin-top: 18rpx;
}

.transport-option {
  padding: 16rpx;
  border: 2rpx solid #e2e8f0;
  border-radius: 16rpx;
  background: #ffffff;
}

.transport-option.active {
  border-color: #1f7a6b;
  background: #e7f3ee;
}

.transport-type {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.transport-meta {
  margin-top: 8rpx;
  color: #1f7a6b;
  font-size: 23rpx;
  font-weight: 700;
}

.transport-desc {
  margin-top: 8rpx;
  color: #596575;
  font-size: 22rpx;
  line-height: 1.45;
}

.transport-result {
  margin-top: 18rpx;
  padding: 16rpx;
  border-radius: 14rpx;
  background: #f7f9fb;
}

.transport-result-title {
  color: #151922;
  font-size: 25rpx;
  font-weight: 700;
}

.transport-result-line {
  margin-top: 8rpx;
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.transport-result-desc {
  margin-top: 8rpx;
  color: #596575;
  font-size: 23rpx;
  line-height: 1.45;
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
