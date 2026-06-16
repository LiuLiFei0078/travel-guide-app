<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑路线' : '新增路线'" desc="路线保存后可在路线列表进入明细管理。" />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">所属城市 <text class="required">*</text></view>
        <picker v-if="cityOptions.length" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange">
          <view class="picker-box">{{ selectedCityName || '请选择城市' }}</view>
        </picker>
        <input v-model="form.cityId" class="input" type="number" placeholder="cityId" />
      </view>
      <view class="field">
        <view class="label">路线标题 <text class="required">*</text></view>
        <input v-model="form.title" class="input" placeholder="请输入路线标题" />
      </view>
      <view class="field">
        <view class="label">封面图 <text class="required">*</text></view>
        <input v-model="form.coverImage" class="input" placeholder="https://..." />
        <view class="image-actions">
          <button class="outline-btn small-btn" @click="fillRandomImage">使用随机图片</button>
        </view>
        <image v-if="form.coverImage" class="preview" :src="form.coverImage" mode="aspectFill" @error="onImageError" />
      </view>
      <view class="field">
        <view class="label">摘要</view>
        <textarea v-model="form.summary" class="textarea" placeholder="请输入路线摘要" />
      </view>
      <view class="field-grid">
        <view class="field">
          <view class="label">天数 <text class="required">*</text></view>
          <input v-model="form.days" class="input" type="number" placeholder="正整数" />
        </view>
        <view class="field">
          <view class="label">排序</view>
          <input v-model="form.sort" class="input" type="number" placeholder="默认 0" />
        </view>
      </view>
      <view class="field">
        <view class="label">状态</view>
        <picker :range="statusOptions" :value="statusIndex" @change="onStatusChange">
          <view class="picker-box">{{ statusOptions[statusIndex] }}</view>
        </picker>
      </view>
      <button class="primary-btn block-btn" :loading="saving" @click="save">{{ saving ? '保存中...' : '保存' }}</button>
      <button class="outline-btn block-btn" @click="goList">取消</button>
    </view>

    <view class="card ai-section">
      <view class="sub-title">AI 生成官方路线</view>
      <view class="muted ai-tip">选择多个高德 POI 地点，由 AI 自动规划天数、站点顺序、交通方式和打卡建议。</view>

      <view class="field">
        <view class="label">选择地点</view>
        <AmapPoiPicker v-model="aiSelectedPois" mode="multiple" :city="cleanCityName" />
      </view>

      <view v-if="selectedCityIsUnlimited" class="field">
        <view class="label">手动输入城市名</view>
        <input v-model="manualCityName" class="input" placeholder="如：常德、长沙（用于高德 POI 搜索范围）" />
        <text class="field-tip">不限城市时可选填，用于限定高德搜索范围。</text>
      </view>

      <view v-if="aiSelectedPois && aiSelectedPois.length" class="field-grid">
        <view class="field">
          <view class="label">偏好</view>
          <picker :range="preferenceOptions" :value="preferenceIndex" @change="onPreferenceChange">
            <view class="picker-box">{{ preferenceOptions[preferenceIndex] }}</view>
          </picker>
        </view>
        <view class="field">
          <view class="label">节奏</view>
          <picker :range="paceOptions" :value="paceIndex" @change="onPaceChange">
            <view class="picker-box">{{ paceLabels[paceIndex] }}</view>
          </picker>
        </view>
      </view>

      <view v-if="aiSelectedPois && aiSelectedPois.length" class="field">
        <view class="label">交通偏好</view>
        <view class="checkbox-group">
          <view
            v-for="tm in transportModeOptions"
            :key="tm.value"
            class="checkbox-item"
            :class="{ checked: aiTransportModes.includes(tm.value) }"
            @click="toggleTransportMode(tm.value)"
          >
            {{ tm.label }}
          </view>
        </view>
      </view>

      <view v-if="aiSelectedPois && aiSelectedPois.length" class="field">
        <view class="label">额外要求</view>
        <input v-model="aiExtraRequirement" class="input" placeholder="如：适合亲子出行、不要太赶" />
      </view>

      <button
        v-if="aiSelectedPois && aiSelectedPois.length"
        class="primary-btn block-btn"
        :loading="aiGenerating"
        @click="generateAiRoute"
      >
        {{ aiGenerating ? 'AI 规划中...' : 'AI 规划官方路线' }}
      </button>

      <view v-if="aiResult" class="ai-result-panel">
        <view class="sub-title">规划结果</view>
        <view class="tag-row">
          <text class="tag">{{ aiResult.cityName }}</text>
          <text class="tag">{{ aiResult.days }}天</text>
          <text class="tag">{{ aiResult.source === 'deepseek' ? 'AI生成' : '规则生成' }}</text>
        </view>
        <text v-if="aiResult.summary" class="muted result-summary">{{ aiResult.summary }}</text>

        <view v-for="day in aiResult.dailyPlans" :key="day.dayNo" class="result-day">
          <view class="result-day-title">{{ day.title }}</view>
          <view v-for="stop in day.stops" :key="stop.stopOrder" class="result-stop">
            <text class="stop-idx">{{ stop.stopOrder }}.</text>
            <text class="stop-name">{{ stop.name }}</text>
            <text v-if="stop.checkinTip" class="stop-tip">{{ stop.checkinTip }}</text>
          </view>
        </view>

        <view v-if="aiResult.transfers && aiResult.transfers.length" class="result-transfers">
          <view class="result-day-title">交通</view>
          <view v-for="t in aiResult.transfers" :key="t.fromStopOrder" class="result-transfer">
            <text>{{ t.fromName }} → {{ t.toName }} ({{ t.recommendedMode }})</text>
          </view>
        </view>

        <button class="primary-btn block-btn save-ai-btn" :loading="aiSaving" @click="saveAiToOfficial">
          {{ aiSaving ? '保存中...' : '保存为官方路线' }}
        </button>
      </view>
    </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { createRoute, getRouteDetail, updateRoute, saveOfficialRouteFromAi } from '../../api/route'
import { generateOpenTripPlan } from '../../api/tripPlanner'
import { fillDemoImage, normalizeNumber, showError } from '../../utils/admin'
import { getCurrentUser, isAdmin } from '../../utils/auth'
import AmapPoiPicker from '../../components/AmapPoiPicker.vue'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, LoadingState, AmapPoiPicker },
  data() {
    return {
      id: '',
      loading: false,
      saving: false,
      aiSelectedPois: [],
      aiGenerating: false,
      aiSaving: false,
      aiResult: null,
      aiExtraRequirement: '',
      aiTransportModes: ['driving', 'transit', 'walking'],
      manualCityName: '',
      cityOptions: [],
      cityIndex: 0,
      preferenceIndex: 0,
      preferenceOptions: ['请选择', '文化', '拍照', '美食', '亲子', '轻松', '经典'],
      paceIndex: 1,
      paceOptions: ['relaxed', 'normal', 'compact'],
      paceLabels: { relaxed: '轻松', normal: '适中', compact: '紧凑' },
      transportModeOptions: [
        { value: 'driving', label: '驾车' },
        { value: 'transit', label: '公交' },
        { value: 'walking', label: '步行' },
        { value: 'bicycling', label: '骑行' }
      ],
      form: {
        cityId: '',
        title: '',
        coverImage: '',
        summary: '',
        days: '',
        sort: '',
        status: 1
      },
      statusIndex: 0,
      statusOptions: ['启用', '禁用']
    }
  },
  computed: {
    isEdit() {
      return !!this.id
    },
    selectedCityName() {
      const city = this.cityOptions[this.cityIndex]
      if (!city) return ''
      if (city.isUnlimited) return city.name
      return `${city.name}（ID ${city.id}）`
    },
    cleanCityName() {
      const city = this.cityOptions[this.cityIndex]
      if (!city || city.isUnlimited) {
        return this.manualCityName ? this.manualCityName.trim() : ''
      }
      return city.name || ''
    },
    selectedCityIsUnlimited() {
      const city = this.cityOptions[this.cityIndex]
      return city && city.isUnlimited
    }
  },
  async onLoad(options) {
    this.id = options.id || ''
    await this.loadCities()
    if (this.id) {
      await this.loadDetail()
    } else if (this.cityOptions.length) {
      this.form.cityId = this.cityOptions[0].id
    }
  },
  methods: {
    async loadCities() {
      try {
        const data = await getCityList({ page: 1, size: 200, status: 1 })
        this.cityOptions = data.records || []
        this.cityOptions.unshift({ id: null, name: '不限城市 / 全国搜索', isUnlimited: true })
      } catch (error) {
        console.error(error)
        this.cityOptions = []
      }
    },
    syncCityIndex() {
      const index = this.cityOptions.findIndex(
        (item) => !item.isUnlimited && Number(item.id) === Number(this.form.cityId)
      )
      this.cityIndex = index >= 0 ? index : 0
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
      const city = this.cityOptions[this.cityIndex]
      if (city && !city.isUnlimited) {
        this.form.cityId = city.id
      } else {
        this.form.cityId = ''
      }
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
      this.form.status = this.statusIndex === 0 ? 1 : 0
    },
    onPreferenceChange(event) {
      this.preferenceIndex = Number(event.detail.value)
    },
    onPaceChange(event) {
      this.paceIndex = Number(event.detail.value)
    },
    toggleTransportMode(val) {
      const idx = this.aiTransportModes.indexOf(val)
      if (idx >= 0) {
        if (this.aiTransportModes.length > 1) {
          this.aiTransportModes.splice(idx, 1)
        }
      } else {
        this.aiTransportModes.push(val)
      }
    },
    fillRandomImage() {
      this.form.coverImage = fillDemoImage(Date.now(), 800, 500)
    },
    onImageError() {
      console.log('Image load error')
    },
    async loadDetail() {
      this.loading = true
      try {
        const data = await getRouteDetail(this.id)
        const route = data.route || data
        this.form = {
          cityId: route.cityId || '',
          title: route.title || '',
          coverImage: route.coverImage || '',
          summary: route.summary || '',
          days: route.days || '',
          sort: route.sort ?? '',
          status: route.status ?? 1
        }
        this.syncCityIndex()
        this.statusIndex = this.form.status === 1 ? 0 : 1
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    buildPayload() {
      return {
        cityId: normalizeNumber(this.form.cityId),
        title: this.form.title.trim(),
        coverImage: this.form.coverImage.trim(),
        summary: this.form.summary,
        days: normalizeNumber(this.form.days),
        sort: normalizeNumber(this.form.sort, 0),
        status: this.form.status
      }
    },
    validate() {
      const payload = this.buildPayload()
      if (!payload.cityId) {
        uni.showToast({ title: '城市不能为空', icon: 'none' })
        return false
      }
      if (!payload.title) {
        uni.showToast({ title: '标题不能为空', icon: 'none' })
        return false
      }
      if (!payload.coverImage) {
        uni.showToast({ title: '封面图不能为空', icon: 'none' })
        return false
      }
      if (!payload.days || payload.days <= 0) {
        uni.showToast({ title: '天数必须大于 0', icon: 'none' })
        return false
      }
      return true
    },
    async save() {
      if (!this.validate()) return
      if (this.saving) return
      
      const payload = this.buildPayload()
      this.saving = true
      try {
        if (this.isEdit) {
          await updateRoute(this.id, payload)
        } else {
          await createRoute(payload)
        }
        uni.showToast({ title: '已保存', icon: 'none' })
        setTimeout(() => {
          this.goList()
        }, 300)
      } catch (error) {
        console.error(error)
        showError(error, '保存失败')
      } finally {
        this.saving = false
      }
    },
    async generateAiRoute() {
      const user = getCurrentUser()
      if (!user || !isAdmin()) {
        uni.showToast({ title: '权限不足，仅管理员可用', icon: 'none' })
        return
      }
      if (!this.aiSelectedPois || !this.aiSelectedPois.length) {
        uni.showToast({ title: '请先选择地点', icon: 'none' })
        return
      }
      this.aiGenerating = true
      this.aiResult = null
      try {
        const preferences = this.preferenceIndex > 0 ? [this.preferenceOptions[this.preferenceIndex]] : []
        const result = await generateOpenTripPlan({
          userId: user.id,
          cityName: this.cleanCityName || '',
          days: normalizeNumber(this.form.days, 2),
          selectedPois: this.aiSelectedPois.map((poi) => ({
            amapPoiId: poi.amapPoiId || '',
            name: poi.name,
            address: poi.address || '',
            longitude: poi.longitude || '',
            latitude: poi.latitude || ''
          })),
          preferences: preferences,
          pace: this.paceOptions[this.paceIndex],
          preferredTransportModes: this.aiTransportModes,
          extraRequirement: this.aiExtraRequirement
        })
        this.aiResult = result
      } catch (error) {
        console.error(error)
        uni.showToast({ title: 'AI 规划失败，请重试', icon: 'none' })
      } finally {
        this.aiGenerating = false
      }
    },
    async saveAiToOfficial() {
      const user = getCurrentUser()
      if (!user || !isAdmin()) {
        uni.showToast({ title: '权限不足，仅管理员可用', icon: 'none' })
        return
      }
      if (!this.aiResult) return
      this.aiSaving = true
      try {
        const result = await saveOfficialRouteFromAi({
          adminUserId: user.id,
          title: this.aiResult.title,
          cityId: normalizeNumber(this.form.cityId),
          cityName: this.aiResult.cityName || this.cleanCityName,
          days: this.aiResult.days,
          summary: this.aiResult.summary || '',
          coverImage: this.form.coverImage || '',
          source: this.aiResult.source || 'ai',
          allStops: this.aiResult.allStops || [],
          transfers: this.aiResult.transfers || []
        })
        uni.showToast({ title: '已保存为官方路线', icon: 'none' })
        setTimeout(() => {
          this.goList()
        }, 500)
      } catch (error) {
        console.error(error)
        showError(error, '保存官方路线失败')
      } finally {
        this.aiSaving = false
      }
    },
    goList() {
      uni.redirectTo({ url: '/pages/admin/route-list' })
    }
  }
}
</script>

<style scoped>
.field {
  margin-bottom: 24rpx;
}

.field-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18rpx;
}

.label {
  margin-bottom: 12rpx;
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.required {
  color: #d64545;
}

.input,
.textarea,
.picker-box {
  width: 100%;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 26rpx;
}

.input,
.picker-box {
  height: 78rpx;
  line-height: 78rpx;
}

.textarea {
  height: 160rpx;
  padding-top: 18rpx;
}

.image-actions {
  display: flex;
  gap: 12rpx;
  margin-top: 12rpx;
}

.small-btn {
  min-height: 60rpx;
  margin: 0;
  padding: 0 20rpx;
  font-size: 24rpx;
}

.preview {
  width: 100%;
  height: 220rpx;
  margin-top: 16rpx;
  border-radius: 12rpx;
  background: #e6ebf1;
}

.block-btn {
  width: 100%;
  margin-top: 20rpx;
}

.ai-section {
  margin-top: 30rpx;
}

.ai-tip {
  display: block;
  margin-top: 10rpx;
  line-height: 1.4;
}

.checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.checkbox-item {
  padding: 10rpx 24rpx;
  border: 1rpx solid #dce1e8;
  border-radius: 999rpx;
  color: #596575;
  font-size: 24rpx;
}

.checkbox-item.checked {
  border-color: #1f7a6b;
  color: #1f7a6b;
  background: #e7f3ee;
}

.ai-result-panel {
  margin-top: 24rpx;
  padding: 24rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
}

.tag-row {
  display: flex;
  gap: 10rpx;
  margin-top: 12rpx;
}

.tag {
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 22rpx;
}

.result-summary {
  display: block;
  margin-top: 14rpx;
  line-height: 1.4;
}

.result-day {
  margin-top: 18rpx;
}

.result-day-title {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
  margin-bottom: 10rpx;
}

.result-stop {
  padding: 8rpx 0;
  padding-left: 10rpx;
  font-size: 24rpx;
}

.stop-idx {
  color: #1f7a6b;
  font-weight: 700;
  margin-right: 8rpx;
}

.stop-name {
  color: #151922;
}

.stop-tip {
  display: block;
  margin-left: 30rpx;
  color: #7d8794;
  font-size: 22rpx;
}

.result-transfers {
  margin-top: 16rpx;
}

.result-transfer {
  padding: 6rpx 10rpx;
  color: #596575;
  font-size: 23rpx;
}

.save-ai-btn {
  margin-top: 24rpx;
}
</style>