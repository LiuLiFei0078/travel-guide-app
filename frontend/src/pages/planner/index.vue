<template>
  <view class="page planner-page">
    <view class="intro-card">
      <text class="eyebrow">Trip Planner</text>
      <text class="title">智能规划</text>
      <text class="intro-text">根据城市、天数和旅行偏好，为你生成一份智能行程建议。当前支持规则版规划；如后端配置 DeepSeek API Key，将自动使用 AI 生成更自然的行程。</text>
    </view>

    <view class="card form-card">
      <view class="field">
        <text class="field-label">城市范围</text>
        <picker mode="selector" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange">
          <view class="picker-box">{{ selectedCityName || '请选择城市' }}</view>
        </picker>
        <text v-if="!cityOptions.length && !loadingCities" class="field-tip">暂无可选城市，请先在后台添加城市。</text>
      </view>

      <view v-if="selectedCity && selectedCity.isUnlimited" class="field">
        <text class="field-label">限定城市名（可选）</text>
        <input v-model="manualCityName" class="input" placeholder="例如：常德。留空则全国搜索" />
        <text class="field-helper">不填则全国搜索，填写后只在该城市附近搜索</text>
      </view>

      <view v-if="selectedCity && !selectedCity.isUnlimited" class="field">
        <text class="field-label">当前城市</text>
        <view class="picker-box">{{ selectedCityName }}</view>
      </view>

      <view class="field">
        <text class="field-label">想去的地点 <text class="required">*</text></text>
        <textarea v-model="placeKeywords" class="textarea" placeholder="例如：桃花源旅游区、柳叶湖旅游度假区、常德河街" />
        <text class="field-helper">支持空格、逗号、顿号、换行分隔多个地点</text>
      </view>

      <view class="field">
        <text class="field-label">旅行天数</text>
        <picker mode="selector" :range="dayOptions" :value="dayIndex" @change="onDayChange">
          <view class="picker-box">{{ days }} 天</view>
        </picker>
      </view>

      <view class="field">
        <text class="field-label">行程节奏</text>
        <picker mode="selector" :range="paceOptions" range-key="label" :value="paceIndex" @change="onPaceChange">
          <view class="picker-box">{{ selectedPaceLabel }}</view>
        </picker>
      </view>

      <view class="field">
        <text class="field-label">旅行偏好</text>
        <view class="preference-grid">
          <view
            v-for="preference in preferenceOptions"
            :key="preference.value"
            class="preference-chip"
            :class="{ active: selectedPreferences.includes(preference.value) }"
            @click="togglePreference(preference.value)"
          >
            {{ preference.label }}
          </view>
        </view>
      </view>

      <button class="primary-btn generate-btn" :disabled="generating" @click="generate">
        {{ generating ? '生成中...' : generateButtonLabel }}
      </button>
    </view>

    <view v-if="plan" class="result-wrap">
      <view class="card result-card">
        <text class="title result-title">{{ plan.title }}</text>
        <text class="muted result-summary">{{ plan.summary }}</text>
        <view class="meta-row">
          <text class="tag">{{ plan.days }} 天</text>
          <text class="tag">{{ paceLabel(plan.pace) }}</text>
          <text v-for="item in plan.preferences" :key="item" class="tag">{{ preferenceLabel(item) }}</text>
        </view>
      </view>

      <view v-for="day in plan.dailyPlans" :key="day.dayNo" class="card day-card">
        <view class="sub-title">{{ day.title }}</view>
        <view v-if="day.items && day.items.length" class="plan-items">
          <view v-for="item in day.items" :key="`${day.dayNo}-${item.timeRange}-${item.spotId}`" class="plan-item" @click="goSpot(item.spotId)">
            <view class="time-pill">{{ item.timeRange }}</view>
            <view class="item-body">
              <view class="item-title">{{ item.spotName || '待安排景点' }}</view>
              <view v-if="item.address" class="muted item-text">{{ item.address }}</view>
              <view v-if="item.description" class="muted item-text line-clamp">{{ item.description }}</view>
              <view v-if="item.tips" class="item-tips">{{ item.tips }}</view>
            </view>
          </view>
        </view>
        <EmptyState v-else text="这一天暂无景点安排" />
        <view class="suggestion-box">
          <text>{{ day.foodSuggestion }}</text>
          <text>{{ day.transportSuggestion }}</text>
          <text>{{ day.daySummary }}</text>
        </view>
      </view>

      <view class="card" v-if="plan.recommendGuides && plan.recommendGuides.length">
        <view class="sub-title section-heading">推荐攻略</view>
        <view v-for="guide in plan.recommendGuides" :key="guide.id" class="link-row" @click="goGuide(guide.id)">
          <text>{{ guide.title }}</text>
          <text class="link-meta">{{ guide.summary || guide.tags || '查看攻略' }}</text>
        </view>
      </view>

      <view class="card" v-if="plan.recommendRoutes && plan.recommendRoutes.length">
        <view class="sub-title section-heading">推荐路线</view>
        <view v-for="route in plan.recommendRoutes" :key="route.id" class="link-row" @click="goRoute(route.id)">
          <text>{{ route.title }}</text>
          <text class="link-meta">{{ route.days ? `${route.days}天` : '查看路线' }}</text>
        </view>
      </view>

      <view class="card" v-if="plan.tips && plan.tips.length">
        <view class="sub-title section-heading">出行提示</view>
        <view v-for="tip in plan.tips" :key="tip" class="tip-line">{{ tip }}</view>
      </view>
    </view>

    <view v-if="plan" class="save-actions">
        <button class="primary-btn save-btn" :disabled="saving" @click="saveToMyRoutes">
          {{ saving ? '保存中...' : '保存到我的路线攻略' }}
        </button>
        <button v-if="savedPlanId" class="outline-btn save-btn" @click="goMyPlans">查看我的路线</button>
      </view>

      <view class="local-actions">
        <button class="outline-btn action-btn" @click="loadLastPlan">查看上次规划</button>
        <button class="outline-btn action-btn danger" @click="confirmClearPlan">清空本地规划</button>
      </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { generateTripPlan, getTripPlannerOptions, generateOpenTripPlan } from '../../api/tripPlanner'
import { recordUserBehavior } from '../../api/userBehavior'
import { saveUserRoutePlanFromAi } from '../../api/userRoutePlan'
import EmptyState from '../../components/EmptyState.vue'
import { getCurrentUserId } from '../../utils/auth'
import { safeNavigateTo } from '../../utils/navigation'
import { clearLastTripPlan, getLastTripPlan, saveLastTripPlan } from '../../utils/tripPlanStorage'

const DEFAULT_PREFERENCES = [
  { value: 'classic', label: '经典必玩' },
  { value: 'culture', label: '历史文化' },
  { value: 'food', label: '美食休闲' },
  { value: 'family', label: '亲子友好' },
  { value: 'photo', label: '拍照打卡' },
  { value: 'nature', label: '自然风光' },
  { value: 'budget', label: '经济实惠' }
]

const DEFAULT_PACES = [
  { value: 'relaxed', label: '轻松' },
  { value: 'normal', label: '适中' },
  { value: 'compact', label: '紧凑' }
]

export default {
  components: {
    EmptyState
  },
  data() {
    return {
      cityOptions: [],
      cityIndex: -1,
      dayOptions: [1, 2, 3, 4, 5, 6, 7],
      dayIndex: 1,
      paceOptions: DEFAULT_PACES,
      paceIndex: 1,
      preferenceOptions: DEFAULT_PREFERENCES,
      selectedPreferences: ['classic'],
      loadingCities: false,
      generating: false,
      saving: false,
      savedPlanId: null,
      plan: null,
      placeKeywords: '',
      manualCityName: ''
    }
  },
  computed: {
    selectedCity() {
      if (this.cityIndex === 0) {
        return { name: '不限城市', id: null, isUnlimited: true }
      }
      return this.cityOptions[this.cityIndex] || null
    },
    selectedCityName() {
      return this.selectedCity ? this.selectedCity.name : ''
    },
    useOpenAiPlan() {
      return !!this.placeKeywords.trim()
    },
    generateButtonLabel() {
      return this.useOpenAiPlan ? '生成 AI 路线' : '生成智能行程'
    },
    days() {
      return this.dayOptions[this.dayIndex] || 2
    },
    selectedPace() {
      return this.paceOptions[this.paceIndex] || DEFAULT_PACES[1]
    },
    selectedPaceLabel() {
      return this.selectedPace.label || '适中'
    }
  },
  onLoad() {
    this.loadOptions()
    this.loadCities()
  },
  onPullDownRefresh() {
    const task =
      this.refreshPage ||
      this.loadData ||
      this.loadList ||
      this.loadDetail ||
      this.fetchData ||
      this.getData
    Promise.resolve(task ? task.call(this) : undefined)
      .then(() => {
        if (!task) {
          uni.showToast({ title: '已刷新', icon: 'success' })
        }
      })
      .catch((error) => {
        console.error('下拉刷新失败', error)
        uni.showToast({ title: '刷新失败', icon: 'none' })
      })
      .finally(() => {
        uni.stopPullDownRefresh()
      })
  },
  methods: {
    async loadOptions() {
      try {
        const data = await getTripPlannerOptions()
        this.preferenceOptions = data.preferences && data.preferences.length ? data.preferences : DEFAULT_PREFERENCES
        this.paceOptions = data.paces && data.paces.length ? data.paces : DEFAULT_PACES
        this.paceIndex = Math.max(this.paceOptions.findIndex((item) => item.value === 'normal'), 0)
      } catch (error) {
        console.error(error)
      }
    },
    async loadCities() {
      this.loadingCities = true
      try {
        const data = await getCityList({
          page: 1,
          size: 100,
          status: 1
        })
        this.cityOptions = data.records || []
        this.cityOptions.unshift({ id: null, name: '不限城市 / 全国搜索' })
        this.cityIndex = 0
      } catch (error) {
        console.error(error)
        this.cityOptions = []
        this.cityIndex = -1
      } finally {
        this.loadingCities = false
      }
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
    },
    onDayChange(event) {
      this.dayIndex = Number(event.detail.value)
    },
    onPaceChange(event) {
      this.paceIndex = Number(event.detail.value)
    },
    togglePreference(value) {
      if (this.selectedPreferences.includes(value)) {
        this.selectedPreferences = this.selectedPreferences.filter((item) => item !== value)
        return
      }
      this.selectedPreferences = this.selectedPreferences.concat(value)
    },
    validateForm() {
      if (!this.selectedCity) {
        uni.showToast({ title: '请选择城市范围', icon: 'none' })
        return false
      }
      if (this.useOpenAiPlan && !this.placeKeywords.trim()) {
        uni.showToast({ title: '请输入想去的地点', icon: 'none' })
        return false
      }
      if (!this.days || this.days < 1 || this.days > 7) {
        uni.showToast({ title: '请选择游玩天数', icon: 'none' })
        return false
      }
      return true
    },
    async generate() {
      if (this.generating || !this.validateForm()) {
        return
      }

      this.generating = true
      try {
        let plan
        if (this.useOpenAiPlan) {
          const cityName = this.selectedCity.isUnlimited
            ? (this.manualCityName ? this.manualCityName.trim() : '')
            : this.selectedCityName
          plan = await generateOpenTripPlan({
            userId: getCurrentUserId(),
            cityName,
            days: this.days,
            placeKeywords: [this.placeKeywords.trim()],
            preferences: this.selectedPreferences.length ? this.selectedPreferences : ['classic'],
            pace: this.selectedPace.value || 'normal',
            preferredTransportModes: ['driving', 'transit', 'walking']
          })
        } else {
          const cityName = this.selectedCity.isUnlimited
            ? this.manualCityName.trim()
            : this.selectedCityName
          plan = await generateTripPlan({
            cityId: this.selectedCity.isUnlimited ? null : this.selectedCity.id,
            cityName,
            days: this.days,
            pace: this.selectedPace.value || 'normal',
            preferences: this.selectedPreferences.length ? this.selectedPreferences : ['classic']
          })
        }
        this.plan = plan
        saveLastTripPlan(plan)
        uni.showToast({ title: '行程已生成', icon: 'none' })
      } catch (error) {
        console.error(error)
      } finally {
        this.generating = false
      }
    },
    loadLastPlan() {
      const plan = getLastTripPlan()
      if (!plan) {
        uni.showToast({ title: '暂无本地规划', icon: 'none' })
        return
      }
      this.plan = plan
      uni.showToast({ title: '已加载上次规划', icon: 'none' })
    },
    confirmClearPlan() {
      uni.showModal({
        title: '清空规划',
        content: '确定清空本地保存的行程规划吗？',
        success: (res) => {
          if (res.confirm) {
            clearLastTripPlan()
            this.plan = null
            uni.showToast({ title: '已清空本地规划', icon: 'none' })
          }
        }
      })
    },
    preferenceLabel(value) {
      const option = this.preferenceOptions.find((item) => item.value === value)
      return option ? option.label : value
    },
    paceLabel(value) {
      const option = this.paceOptions.find((item) => item.value === value)
      return option ? option.label : value || '适中'
    },
    goSpot(id) {
      if (!id) {
        return
      }
      safeNavigateTo(`/pages/spot/detail?id=${id}`)
    },
    goGuide(id) {
      safeNavigateTo(`/pages/guide/detail?id=${id}`)
    },
    goRoute(id) {
      safeNavigateTo(`/pages/route/detail?id=${id}`)
    },
    async saveToMyRoutes() {
      const userId = getCurrentUserId()
      if (!userId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        safeNavigateTo('/pages/user/login')
        return
      }
      if (!this.plan) {
        uni.showToast({ title: '请先生成行程', icon: 'none' })
        return
      }
      this.saving = true
      try {
        const isOpenPlan = this.isOpenAiPlan()
        const payload = {
          userId,
          title: this.plan.title,
          cityName: this.plan.cityName || this.selectedCityName,
          days: this.plan.days,
          summary: this.plan.summary || '',
          source: this.plan.source || 'ai'
        }
        if (isOpenPlan) {
          payload.allStops = this.buildStopsFromOpenPlan()
          payload.transfers = this.buildTransfersFromOpenPlan()
          payload.preferences = Array.isArray(this.plan.preferences)
            ? this.plan.preferences.join(',')
            : ''
          payload.pace = this.plan.pace || ''
        } else {
          payload.allStops = this.buildStopsFromRulePlan()
          payload.transfers = []
          payload.preferences = ''
          payload.pace = ''
        }
        const result = await saveUserRoutePlanFromAi(payload)
        this.savedPlanId = result.planId || result.id
        this.recordSaveRouteBehavior(userId, this.savedPlanId)
        uni.showToast({ title: '已保存到我的路线攻略', icon: 'none' })
      } catch (error) {
        console.error(error)
      } finally {
        this.saving = false
      }
    },
    recordSaveRouteBehavior(userId, planId) {
      if (!userId) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType: 'SAVE_ROUTE',
        targetType: 'ROUTE',
        targetId: planId || null,
        cityId: this.selectedCity && !this.selectedCity.isUnlimited ? this.selectedCity.id : null,
        score: 5
      }).catch(() => {})
    },
    isOpenAiPlan() {
      if (!this.plan) return false
      if (this.plan.allStops && this.plan.allStops.length) return true
      if (this.plan.dailyPlans && this.plan.dailyPlans.length) {
        const firstDay = this.plan.dailyPlans[0]
        if (firstDay.stops && firstDay.stops.length) return true
      }
      return false
    },
    buildStopsFromOpenPlan() {
      const stops = []
      if (!this.plan || !this.plan.allStops) return stops
      for (const stop of this.plan.allStops) {
        stops.push({
          dayNo: stop.dayNo,
          stopOrder: stop.stopOrder,
          amapPoiId: stop.amapPoiId || null,
          spotId: stop.spotId || null,
          name: stop.name || '未知站点',
          address: stop.address || '',
          longitude: stop.longitude || '',
          latitude: stop.latitude || '',
          imageUrl: stop.imageUrl || '',
          description: stop.description || '',
          startTime: stop.startTime || '',
          endTime: stop.endTime || '',
          stayMinutes: stop.stayMinutes || null,
          checkinTip: stop.checkinTip || ''
        })
      }
      return stops
    },
    buildTransfersFromOpenPlan() {
      if (!this.plan || !this.plan.transfers) return []
      return this.plan.transfers.map((t) => ({
        fromStopOrder: t.fromStopOrder,
        toStopOrder: t.toStopOrder,
        fromName: t.fromName || '',
        toName: t.toName || '',
        recommendedMode: t.recommendedMode || '',
        alternativeModes: t.alternativeModes || [],
        distance: t.distance || '',
        duration: t.duration || '',
        cost: t.cost || '',
        summary: t.summary || '',
        steps: t.steps || []
      }))
    },
    buildStopsFromRulePlan() {
      const stops = []
      if (!this.plan || !this.plan.dailyPlans) return stops
      let globalOrder = 0
      for (const day of this.plan.dailyPlans) {
        if (!day.items) continue
        for (const item of day.items) {
          globalOrder++
          stops.push({
            dayNo: day.dayNo,
            stopOrder: globalOrder,
            spotId: item.spotId || null,
            name: item.spotName || '未知景点',
            address: item.address || '',
            longitude: item.longitude || '',
            latitude: item.latitude || '',
            amapPoiId: item.amapPoiId || '',
            imageUrl: item.coverImage || '',
            description: item.description || '',
            startTime: item.timeRange ? item.timeRange.split('-')[0] : '',
            endTime: item.timeRange ? item.timeRange.split('-')[1] : '',
            checkinTip: item.tips || ''
          })
        }
      }
      return stops
    },
    goMyPlans() {
      safeNavigateTo('/pages/route/my-plans')
    }
  }
}
</script>

<style scoped>
.planner-page {
  padding-bottom: 44rpx;
}

.intro-card {
  margin-bottom: 24rpx;
  padding: 30rpx;
  border-radius: 18rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.eyebrow {
  display: block;
  margin-bottom: 8rpx;
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.intro-text,
.result-summary {
  display: block;
  margin-top: 14rpx;
}

.field {
  margin-bottom: 28rpx;
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.field-tip {
  display: block;
  margin-top: 10rpx;
  color: #b05a36;
  font-size: 24rpx;
}

.field-helper {
  display: block;
  margin-top: 8rpx;
  color: #9aa4b0;
  font-size: 22rpx;
}

.required {
  color: #e05555;
  font-size: 28rpx;
}

.input {
  min-height: 76rpx;
  padding: 20rpx 22rpx;
  border-radius: 14rpx;
  color: #20242c;
  background: #f6f7fb;
  font-size: 27rpx;
  width: 100%;
  box-sizing: border-box;
}

.textarea {
  min-height: 140rpx;
  padding: 20rpx 22rpx;
  border-radius: 14rpx;
  color: #20242c;
  background: #f6f7fb;
  font-size: 27rpx;
  width: 100%;
  box-sizing: border-box;
}

.picker-box {
  min-height: 76rpx;
  padding: 20rpx 22rpx;
  border-radius: 14rpx;
  color: #20242c;
  background: #f6f7fb;
  font-size: 27rpx;
}

.preference-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.preference-chip {
  padding: 14rpx 20rpx;
  border: 2rpx solid #e1e7ee;
  border-radius: 999rpx;
  color: #596575;
  background: #ffffff;
  font-size: 25rpx;
}

.preference-chip.active {
  border-color: #1f7a6b;
  color: #1f7a6b;
  background: #e7f3ee;
  font-weight: 700;
}

.generate-btn {
  width: 100%;
  margin: 6rpx 0 0;
}

.result-title {
  display: block;
}

.day-card {
  padding-bottom: 28rpx;
}

.plan-items {
  margin-top: 20rpx;
}

.plan-item {
  display: flex;
  gap: 18rpx;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef1f5;
}

.plan-item:last-child {
  border-bottom: none;
}

.time-pill {
  flex: 0 0 144rpx;
  height: 54rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 22rpx;
  line-height: 54rpx;
  text-align: center;
}

.item-body {
  min-width: 0;
  flex: 1;
}

.item-title {
  color: #151922;
  font-size: 29rpx;
  font-weight: 700;
  line-height: 1.4;
}

.item-text {
  display: block;
  margin-top: 8rpx;
}

.item-tips {
  margin-top: 10rpx;
  padding: 14rpx;
  border-radius: 12rpx;
  color: #5c6c45;
  background: #f3f6e8;
  font-size: 24rpx;
  line-height: 1.5;
}

.suggestion-box {
  display: grid;
  gap: 10rpx;
  margin-top: 20rpx;
  padding: 18rpx;
  border-radius: 14rpx;
  color: #596575;
  background: #f6f7fb;
  font-size: 24rpx;
  line-height: 1.5;
}

.section-heading {
  margin-bottom: 16rpx;
}

.link-row {
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef1f5;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.link-row:last-child {
  border-bottom: none;
}

.link-meta {
  display: block;
  margin-top: 8rpx;
  color: #7d8794;
  font-size: 24rpx;
  font-weight: 400;
}

.tip-line {
  padding: 10rpx 0;
  color: #596575;
  font-size: 25rpx;
  line-height: 1.5;
}

.local-actions {
  display: flex;
  gap: 16rpx;
  margin-top: 4rpx;
}

.action-btn {
  flex: 1;
  margin: 0;
}

.action-btn.danger {
  border-color: #c26a5a;
  color: #b75443;
}

.save-actions {
  display: flex;
  gap: 16rpx;
  margin-bottom: 16rpx;
}

.save-btn {
  flex: 1;
  margin: 0;
}
</style>
