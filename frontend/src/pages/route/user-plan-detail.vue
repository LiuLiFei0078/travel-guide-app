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

      <view v-if="mapStops.length" class="card map-card">
        <view class="sub-title">路线地图</view>
        <view v-if="mapError" class="simulated-map">
          <view class="sim-map-bg">
            <view
              v-for="(stop, idx) in mapStops"
              :key="idx"
              class="sim-marker"
              :style="simMarkerStyle(idx)"
              @click="selectMarker(idx)"
            >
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
        <view v-else id="amap-container" class="amap-container" />
      </view>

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

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      loading: false,
      detail: null,
      mapError: true,
      selectedMarker: 0
    }
  },
  computed: {
    mapStops() {
      if (!this.detail || !this.detail.stops) return []
      return this.detail.stops.filter(
        (s) => s.longitude && s.latitude && !isNaN(parseFloat(s.longitude)) && !isNaN(parseFloat(s.latitude))
      )
    }
  },
  onLoad(options) {
    const id = options.id
    if (id) {
      this.loadDetail(id)
    }
  },
  methods: {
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
        uni.navigateTo({ url: '/pages/user/login' })
        this.loading = false
        return
      }
      this.loading = true
      try {
        this.detail = await getUserRoutePlanDetail(id, userId)
        this.$nextTick(() => {
          this.initMap()
        })
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    async initMap() {
      if (!this.mapStops.length) return
      if (!hasAmapKey()) {
        this.mapError = true
        return
      }
      try {
        const AMap = await loadAmap()
        const container = document.getElementById('amap-container')
        if (!container) return
        const map = new AMap.Map(container, {
          zoom: 12,
          center: [parseFloat(this.mapStops[0].longitude), parseFloat(this.mapStops[0].latitude)]
        })
        const markers = []
        this.mapStops.forEach((stop, idx) => {
          const marker = new AMap.Marker({
            position: [parseFloat(stop.longitude), parseFloat(stop.latitude)],
            title: stop.name,
            label: {
              content: String(idx + 1),
              offset: new AMap.Pixel(0, -5)
            }
          })
          const infoContent = [
            '<strong>' + stop.name + '</strong>',
            '第' + stop.dayNo + '天 / 第' + stop.stopOrder + '站',
            stop.address || '',
            stop.description || '',
            stop.checkinTip || ''
          ].filter(Boolean).join('<br>')
          marker.setContent('<div class="amap-marker-content">' + infoContent + '</div>')
          marker.on('click', () => {
            this.selectedMarker = idx
          })
          map.add(marker)
          markers.push(marker)
        })
        if (markers.length > 1) {
          map.setFitView(markers)
        }
        this.mapError = false
      } catch (error) {
        console.error('高德地图加载失败，使用模拟地图：', error)
        this.mapError = true
      }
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
      uni.navigateTo({
        url: `/pages/spot/detail?id=${id}`
      })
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

.amap-container {
  height: 500rpx;
  margin-top: 20rpx;
  border-radius: 14rpx;
  overflow: hidden;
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
</style>