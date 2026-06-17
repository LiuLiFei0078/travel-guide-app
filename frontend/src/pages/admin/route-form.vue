<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑路线' : '新增路线'" desc="路线保存后可在路线列表进入明细管理。" />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">所属城市 <text class="required">*</text></view>
        <view class="picker-row">
          <picker v-if="cityOptions.length" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange" class="picker-flex">
            <view class="picker-box">{{ selectedCityName || '请选择城市' }}</view>
          </picker>
          <button class="outline-btn small-btn" @click="openCreateCityModal">新增城市</button>
        </view>
      </view>
      <view class="field">
        <view class="label">路线标题 <text class="required">*</text></view>
        <input v-model="form.title" class="input" placeholder="请输入路线标题" />
      </view>
      <view class="field">
        <view class="label">封面图 <text class="required">*</text></view>
        <input v-model="form.coverImage" class="input" placeholder="https://..." />
        <view class="image-actions">
          <button class="outline-btn small-btn" :loading="uploading" @click="uploadCoverImage">{{ uploading ? '上传中...' : '上传图片' }}</button>
          <button class="outline-btn small-btn" @click="fillRandomImage">使用随机图片</button>
        </view>
        <image v-if="form.coverImage" class="preview" :src="resolveImageUrl(form.coverImage)" mode="aspectFill" @error="onImageError" />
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
      <view class="muted ai-tip">输入想去的地点，搜索高德 POI 并选择，由 AI 自动规划天数、站点顺序和交通方式。</view>
      <text class="field-helper search-tip">建议一次搜索 3-8 个地点；地点较多时请分批搜索，避免高德接口限流。</text>
      <text v-if="!cleanCityName" class="field-helper search-tip city-warn">当前为全国搜索，结果可能较多，建议填写城市名缩小范围。</text>

      <view class="field">
        <view class="label">高德搜索城市</view>
        <view class="search-city-row">
          <input
            v-model="aiSearchCityName"
            class="input search-city-input"
            placeholder="例如：常德。留空则全国搜索"
            @input="onAiSearchCityInput"
            @focus="onAiSearchCityFocus"
            @blur="onAiSearchCityBlur"
          />
          <button class="outline-btn small-btn" @click="useBelongingCity">使用所属城市</button>
        </view>
        <text class="field-helper">只影响高德搜索范围，不影响路线所属城市。输入城市名可自动补全。</text>
        <view v-if="tipSuggestions.length && showTipList" class="tip-list">
          <view
            v-for="(tip, idx) in tipSuggestions"
            :key="idx"
            class="tip-item"
            @mousedown.prevent="selectTipSuggestion(tip)"
          >
            <view class="tip-name">{{ tip.name }}</view>
            <view class="tip-district">{{ tip.district || tip.address }}</view>
          </view>
        </view>
      </view>

      <view class="field">
        <view class="label">想去的地点 <text class="required">*</text></view>
        <textarea v-model="placeKeywordsText" class="textarea" placeholder="例如：桃花源旅游区、柳叶湖旅游度假区、常德河街" />
        <text class="field-helper">支持空格、逗号、顿号、换行分隔多个地点</text>
      </view>

      <button class="primary-btn block-btn" :disabled="batchSearching" @click="batchSearchPlaces">
        {{ batchSearching ? '搜索中...' : '搜索地点' }}
      </button>

      <view v-if="batchErrorMsg" class="error-tip">{{ batchErrorMsg }}</view>

      <view v-if="batchSearching && searchProgressText" class="progress-tip">{{ searchProgressText }}</view>

      <view v-if="batchCandidates.length" class="batch-results">
        <view class="sub-title">搜索结果（{{ batchCandidates.length }}）</view>
        <view
          v-for="poi in batchCandidates"
          :key="poi.amapPoiId"
          class="poi-item"
          :class="{ selected: isBatchPoiSelected(poi) }"
          @click="toggleBatchPoi(poi)"
        >
          <view class="poi-name">{{ poi.name }}</view>
          <view class="poi-address">{{ poi.address }}</view>
          <view v-if="poi.longitude && poi.latitude" class="poi-coord">经纬度: {{ poi.longitude }}, {{ poi.latitude }}</view>
        </view>
      </view>

      <EmptyState v-if="batchSearched && !batchCandidates.length && !batchSearching" text="未找到相关地点" />

      <view v-if="aiSelectedPois && aiSelectedPois.length" class="selected-panel">
        <view class="selected-header">
          <text class="selected-title">已选地点（{{ aiSelectedPois.length }}）</text>
          <button class="outline-btn small-btn" @click="clearAllSelected">清空</button>
        </view>
        <view v-for="(poi, idx) in aiSelectedPois" :key="idx" class="selected-item">
          <view class="selected-info">
            <view class="selected-name">{{ poi.name }}</view>
            <view class="selected-addr">{{ poi.address }}</view>
          </view>
          <button class="outline-btn remove-btn" @click="removeSelectedPoi(idx)">移除</button>
        </view>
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
        :disabled="aiGenerating"
        @click="generateAiRoute"
      >
        {{ aiGenerating ? '生成中...' : '生成官方路线' }}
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

        <button class="primary-btn block-btn save-ai-btn" :disabled="aiSaving" @click="saveAiToOfficial">
          {{ aiSaving ? '保存中...' : '保存为官方路线' }}
        </button>
      </view>
    </view>

    <view v-if="showCreateCityModal" class="modal-overlay" @click="closeCreateCityModal">
      <view class="modal-card" @click.stop>
        <view class="modal-header">
          <text class="modal-title">新增城市</text>
          <button class="outline-btn small-btn" @click="closeCreateCityModal">关闭</button>
        </view>
        <view class="field">
          <view class="label">城市名称 <text class="required">*</text></view>
          <input
            v-model="createCityForm.name"
            class="input"
            placeholder="例如：常德"
            @input="onCreateCityNameInput"
            @focus="onCreateCityNameFocus"
            @blur="onCreateCityNameBlur"
          />
          <view v-if="createCityTipSuggestions.length && createCityShowTips" class="tip-list">
            <view
              v-for="(tip, idx) in createCityTipSuggestions"
              :key="idx"
              class="tip-item"
              @mousedown.prevent="selectCreateCityTip(tip)"
            >
              <view class="tip-name">{{ tip.name }}</view>
              <view class="tip-district">{{ tip.district || tip.address }}</view>
            </view>
          </view>
        </view>
        <view class="field">
          <view class="label">省份/地区</view>
          <input v-model="createCityForm.province" class="input" placeholder="例如：湖南（可选）" />
        </view>
        <button class="primary-btn block-btn" :disabled="createCitySaving" @click="quickCreateCity">
          {{ createCitySaving ? '创建中...' : '创建城市' }}
        </button>
      </view>
    </view>
  </view>
</template>

<script>
import { getCityList, createCity } from '../../api/city'
import { createRoute, getRouteDetail, updateRoute, saveOfficialRouteFromAi } from '../../api/route'
import { generateOpenTripPlan } from '../../api/tripPlanner'
import { searchAmapPois, searchAmapTips } from '../../api/amap'
import { fillDemoImage, normalizeNumber, showError } from '../../utils/admin'
import { uploadImage } from '../../utils/upload'
import { resolveImageUrl } from '../../config'
import { getCurrentUser, isAdmin } from '../../utils/auth'
import AmapPoiPicker from '../../components/AmapPoiPicker.vue'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import LoadingState from '../../components/LoadingState.vue'
import EmptyState from '../../components/EmptyState.vue'

export default {
  components: { AdminPageHeader, LoadingState, AmapPoiPicker, EmptyState },
  data() {
    return {
      id: '',
      loading: false,
      saving: false,
      uploading: false,
      aiSelectedPois: [],
      aiGenerating: false,
      aiSaving: false,
      aiResult: null,
      aiExtraRequirement: '',
      aiTransportModes: ['driving', 'transit', 'walking'],
      manualCityName: '',
      aiSearchCityName: '',
      tipSuggestions: [],
      tipTimer: null,
      showTipList: false,
      showCreateCityModal: false,
      createCityForm: { name: '', province: '' },
      createCityTipSuggestions: [],
      createCityTipTimer: null,
      createCityShowTips: false,
      createCitySaving: false,
      placeKeywordsText: '',
      batchSearching: false,
      batchCandidates: [],
      batchSearched: false,
      batchErrorMsg: '',
      searchProgressText: '',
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
    selectedCity() {
      return this.cityOptions[this.cityIndex] || null
    },
    isValidSelectedCity() {
      const selected = this.cityOptions && this.cityOptions[this.cityIndex]
      if (!selected || selected.isUnlimited) return false

      const rawId =
        selected.id != null
          ? selected.id
          : selected.cityId != null
            ? selected.cityId
            : null

      const id = Number(rawId != null ? rawId : this.form.cityId)
      return Number.isFinite(id) && id > 0
    },
    cleanCityName() {
      return this.aiSearchCityName ? this.aiSearchCityName.trim() : ''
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
    } else {
      const firstRealIndex = this.cityOptions.findIndex(
        (item) => !item.isUnlimited && Number(item.id != null ? item.id : item.cityId) > 0
      )
      if (firstRealIndex >= 0) {
        this.cityIndex = firstRealIndex
        this.syncSelectedCityToForm()
      }
    }
  },
  methods: {
    resolveImageUrl,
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
      const matchIndex = this.cityOptions.findIndex((item) => {
        const id = Number(item.id != null ? item.id : item.cityId)
        return !item.isUnlimited && id === Number(this.form.cityId)
      })
      this.cityIndex = matchIndex >= 0 ? matchIndex : 0
      this.syncSelectedCityToForm()
    },
    getSelectedCityId() {
      const selected = this.cityOptions && this.cityOptions[this.cityIndex]

      if (selected && selected.isUnlimited) {
        return null
      }

      const rawId =
        selected && selected.id != null
          ? selected.id
          : selected && selected.cityId != null
            ? selected.cityId
            : this.form.cityId

      const id = Number(rawId)
      return Number.isFinite(id) && id > 0 ? id : null
    },
    syncSelectedCityToForm() {
      const cityId = this.getSelectedCityId()
      this.form.cityId = cityId || ''
      return cityId
    },
    onCityChange(event) {
      const index = Number(event.detail.value)
      this.cityIndex = Number.isFinite(index) ? index : 0
      const cityId = this.syncSelectedCityToForm()

      const selected = this.cityOptions[this.cityIndex]
      if (selected && !selected.isUnlimited && selected.name && !this.aiSearchCityName) {
        this.aiSearchCityName = selected.name
      }

      console.log('[Admin路线] 选择所属城市', {
        cityIndex: this.cityIndex,
        selectedCity: selected,
        formCityId: this.form.cityId,
        cityId
      })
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
    onAiSearchCityInput() {
      if (this.tipTimer) {
        clearTimeout(this.tipTimer)
      }
      const val = this.aiSearchCityName.trim()
      if (!val) {
        this.tipSuggestions = []
        this.showTipList = false
        return
      }
      this.tipTimer = setTimeout(async () => {
        try {
          const tips = await searchAmapTips({ keyword: val })
          this.tipSuggestions = (tips && tips.length) ? tips.slice(0, 6) : []
          this.showTipList = this.tipSuggestions.length > 0
        } catch (e) {
          console.warn('高德输入提示失败', e)
          this.tipSuggestions = []
          this.showTipList = false
        }
      }, 300)
    },
    onAiSearchCityFocus() {
      if (this.tipSuggestions.length) {
        this.showTipList = true
      }
    },
    onAiSearchCityBlur() {
      setTimeout(() => {
        this.showTipList = false
      }, 200)
    },
    selectTipSuggestion(tip) {
      this.aiSearchCityName = tip.name || ''
      this.tipSuggestions = []
      this.showTipList = false
    },
    useBelongingCity() {
      const city = this.cityOptions[this.cityIndex]
      if (!city || city.isUnlimited) {
        uni.showToast({ title: '请先在上方选择所属城市', icon: 'none' })
        return
      }
      const name = city.name || ''
      if (name === '测试') {
        uni.showToast({ title: '测试城市不能作为高德搜索城市，请手动输入真实城市名', icon: 'none' })
        return
      }
      this.aiSearchCityName = name
      this.tipSuggestions = []
      this.showTipList = false
    },
    openCreateCityModal() {
      this.createCityForm = { name: '', province: '' }
      this.createCityTipSuggestions = []
      this.createCityShowTips = false
      this.showCreateCityModal = true
    },
    closeCreateCityModal() {
      this.showCreateCityModal = false
    },
    onCreateCityNameInput() {
      if (this.createCityTipTimer) {
        clearTimeout(this.createCityTipTimer)
      }
      const val = (this.createCityForm.name || '').trim()
      if (!val) {
        this.createCityTipSuggestions = []
        this.createCityShowTips = false
        return
      }
      this.createCityTipTimer = setTimeout(async () => {
        try {
          const tips = await searchAmapTips({ keyword: val })
          this.createCityTipSuggestions = (tips && tips.length) ? tips.slice(0, 6) : []
          this.createCityShowTips = this.createCityTipSuggestions.length > 0
        } catch (e) {
          console.warn('高德输入提示失败', e)
          this.createCityTipSuggestions = []
          this.createCityShowTips = false
        }
      }, 300)
    },
    onCreateCityNameFocus() {
      if (this.createCityTipSuggestions.length) {
        this.createCityShowTips = true
      }
    },
    onCreateCityNameBlur() {
      setTimeout(() => {
        this.createCityShowTips = false
      }, 200)
    },
    selectCreateCityTip(tip) {
      this.createCityForm.name = tip.name || ''
      if (tip.district) {
        this.createCityForm.province = tip.district
      }
      this.createCityTipSuggestions = []
      this.createCityShowTips = false
    },
    async quickCreateCity() {
      const name = (this.createCityForm.name || '').trim()
      if (!name) {
        uni.showToast({ title: '请输入城市名称', icon: 'none' })
        return
      }
      const existing = this.cityOptions.find(
        (c) => !c.isUnlimited && c.name === name
      )
      if (existing) {
        this.cityIndex = this.cityOptions.indexOf(existing)
        this.syncSelectedCityToForm()
        this.aiSearchCityName = name
        this.showCreateCityModal = false
        uni.showToast({ title: '城市已存在，已自动选择', icon: 'none' })
        return
      }
      this.createCitySaving = true
      try {
        const description = this.createCityForm.province
          ? `${this.createCityForm.province}，由管理员在新增路线时快速创建`
          : '由管理员在新增路线时快速创建'
        const created = await createCity({
          name,
          description,
          coverImage: fillDemoImage(Date.now(), 800, 500),
          sort: 10,
          status: 1
        })
        const newCity = created.city || created
        const newCityId = newCity.id || newCity.cityId
        await this.loadCities()
        const idx = this.cityOptions.findIndex(
          (c) => !c.isUnlimited && Number(c.id != null ? c.id : c.cityId) === Number(newCityId)
        )
        if (idx >= 0) {
          this.cityIndex = idx
          this.syncSelectedCityToForm()
        }
        this.aiSearchCityName = name
        this.showCreateCityModal = false
        uni.showToast({ title: '城市创建成功', icon: 'none' })
      } catch (error) {
        console.error('创建城市失败', error)
        const msg = (error && error.message) || '创建失败'
        uni.showToast({ title: msg, icon: 'none' })
      } finally {
        this.createCitySaving = false
      }
    },
    splitPlaceKeywords() {
      const text = this.placeKeywordsText || ''
      return text
        .split(/[,，、\n\s;；/|]+/)
        .map((s) => s.trim())
        .filter(Boolean)
    },
    sleep(ms) {
      return new Promise((resolve) => setTimeout(resolve, ms))
    },
    async batchSearchPlaces() {
      const keywords = this.splitPlaceKeywords()
      if (!keywords.length) {
        this.batchErrorMsg = '请输入想去的地点'
        return
      }
      if (keywords.length > 10) {
        this.batchErrorMsg = '一次最多搜索10个地点，请减少地点数量'
        return
      }
      this.batchSearching = true
      this.batchSearched = true
      this.batchCandidates = []
      this.batchErrorMsg = ''
      this.searchProgressText = ''
      const city = this.cleanCityName || ''
      const allResults = []
      let successCount = 0
      let failCount = 0
      try {
        for (let i = 0; i < keywords.length; i++) {
          const kw = keywords[i]
          this.searchProgressText = `正在搜索 ${i + 1}/${keywords.length}：${kw}`
          try {
            const result = await searchAmapPois({ keyword: kw, city })
            if (result && result.length) {
              const top = result.slice(0, 5)
              allResults.push(...top)
            }
            successCount++
          } catch (e) {
            failCount++
            const msg = (e && e.message) || ''
            if (msg.includes('CUQPS_HAS_EXCEEDED_THE_LIMIT')) {
              this.batchErrorMsg = '搜索过快已被高德限流，请稍后重试，或减少地点数量'
              break
            }
            console.error(`搜索 "${kw}" 失败`, e)
          }
          if (i < keywords.length - 1) {
            await this.sleep(600)
          }
        }
        const seen = new Set()
        this.batchCandidates = allResults.filter((poi) => {
          const key = poi.amapPoiId || `${poi.name}_${poi.longitude}_${poi.latitude}`
          if (seen.has(key)) return false
          seen.add(key)
          return true
        })
        if (!this.batchCandidates.length && !this.batchErrorMsg) {
          this.batchErrorMsg = '未找到相关地点'
        }
        const summary = `搜索完成，成功 ${successCount} 个，失败 ${failCount} 个`
        if (failCount > 0) {
          this.batchErrorMsg = this.batchErrorMsg || summary
        }
        uni.showToast({ title: summary, icon: 'none' })
      } catch (error) {
        console.error('批量搜索失败', error)
        this.batchErrorMsg = '高德 Web 服务未配置或搜索失败'
      } finally {
        this.batchSearching = false
        this.searchProgressText = ''
      }
    },
    isBatchPoiSelected(poi) {
      const key = poi.amapPoiId || `${poi.name}_${poi.longitude}_${poi.latitude}`
      return this.aiSelectedPois.some((s) => {
        const sk = s.amapPoiId || `${s.name}_${s.longitude}_${s.latitude}`
        return sk === key
      })
    },
    toggleBatchPoi(poi) {
      const key = poi.amapPoiId || `${poi.name}_${poi.longitude}_${poi.latitude}`
      const idx = this.aiSelectedPois.findIndex((s) => {
        const sk = s.amapPoiId || `${s.name}_${s.longitude}_${s.latitude}`
        return sk === key
      })
      if (idx >= 0) {
        this.aiSelectedPois.splice(idx, 1)
      } else {
        this.aiSelectedPois.push({ ...poi })
      }
    },
    removeSelectedPoi(idx) {
      this.aiSelectedPois.splice(idx, 1)
    },
    clearAllSelected() {
      this.aiSelectedPois = []
    },
    fillRandomImage() {
      this.form.coverImage = fillDemoImage(Date.now(), 800, 500)
    },
    uploadCoverImage() {
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        sourceType: ['album', 'camera'],
        success: (res) => {
          const filePath = res.tempFilePaths[0]
          this.uploading = true
          uni.showLoading({ title: '上传中...' })
          uploadImage(filePath)
            .then((data) => {
              uni.hideLoading()
              this.form.coverImage = data.url
              uni.showToast({ title: '上传成功', icon: 'success' })
            })
            .catch((err) => {
              uni.hideLoading()
              console.error('上传失败', err)
              uni.showToast({ title: '上传失败', icon: 'none' })
            })
            .finally(() => {
              this.uploading = false
            })
        }
      })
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
      const cityId = this.syncSelectedCityToForm()
      return {
        cityId: cityId || 0,
        title: this.form.title.trim(),
        coverImage: this.form.coverImage.trim(),
        summary: this.form.summary,
        days: normalizeNumber(this.form.days),
        sort: normalizeNumber(this.form.sort, 0),
        status: this.form.status
      }
    },
    validate() {
      const cityId = this.syncSelectedCityToForm()
      if (!cityId) {
        uni.showToast({ title: '请选择所属城市', icon: 'none' })
        return false
      }
      const payload = this.buildPayload()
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
        uni.showToast({ title: '请使用管理员账号登录', icon: 'none' })
        return
      }
      if (!this.aiSelectedPois || !this.aiSelectedPois.length) {
        uni.showToast({ title: '请先搜索并选择地点', icon: 'none' })
        return
      }
      const days = normalizeNumber(this.form.days, 0)
      if (!days || days < 1) {
        uni.showToast({ title: '请选择游玩天数', icon: 'none' })
        return
      }
      const cityId = this.syncSelectedCityToForm()
      if (!cityId) {
        uni.showToast({ title: '请选择所属城市', icon: 'none' })
        return
      }
      if (this.aiGenerating) {
        return
      }

      console.log('[Admin路线城市诊断]', {
        cityIndex: this.cityIndex,
        selectedCity: this.selectedCity,
        formCityId: this.form.cityId,
        cityOptionsLength: this.cityOptions ? this.cityOptions.length : 0,
        firstCityOptions: (this.cityOptions || []).slice(0, 5),
        validCityId: this.getSelectedCityId(),
        aiSearchCityName: this.aiSearchCityName
      })

      this.aiGenerating = true
      this.aiResult = null
      try {
        const cityName = this.cleanCityName || ''
        const preferences = this.preferenceIndex > 0 ? [this.preferenceOptions[this.preferenceIndex]] : []
        const selectedPois = this.aiSelectedPois.map((poi) => ({
          amapPoiId: poi.amapPoiId || '',
          name: poi.name,
          address: poi.address || '',
          longitude: poi.longitude || '',
          latitude: poi.latitude || ''
        }))
        const pace = this.paceOptions[this.paceIndex]
        const transportModes = this.aiTransportModes

        console.log('[Admin AI路线] 请求参数摘要', {
          cityName,
          days,
          selectedPoisCount: selectedPois.length,
          preferences,
          pace,
          transportModes
        })

        const result = await generateOpenTripPlan({
          userId: user.id,
          cityName,
          days,
          selectedPois,
          preferences,
          pace,
          preferredTransportModes: transportModes,
          extraRequirement: this.aiExtraRequirement
        })
        this.aiResult = result
      } catch (error) {
        console.warn('[Admin AI路线] 生成失败', error)
        this.showAiError(error)
      } finally {
        this.aiGenerating = false
      }
    },
    extractErrorMessage(error) {
      if (typeof error === 'string') return error
      if (error && error.message) return error.message
      if (error && error.response && error.response.data && error.response.data.message) {
        return error.response.data.message
      }
      if (error && error.response && error.response.message) {
        return error.response.message
      }
      return ''
    },
    showAiError(error) {
      const msg = this.extractErrorMessage(error)
      const lowerMsg = msg.toLowerCase()

      if (lowerMsg.includes('cuqps_has_exceeded_the_limit') || lowerMsg.includes('请求过快') || lowerMsg.includes('限流')) {
        uni.showToast({ title: '高德搜索过快被限流，请减少地点数量或稍后重试', icon: 'none' })
        return
      }
      if (lowerMsg.includes('userkey_plat_nomatch') || lowerMsg.includes('key 类型不匹配')) {
        uni.showToast({ title: '高德 Web 服务 Key 类型不匹配，请使用 Web服务 Key', icon: 'none' })
        return
      }
      if (lowerMsg.includes('deepseek') || lowerMsg.includes('api key') || lowerMsg.includes('unauthorized') || lowerMsg.includes('ai')) {
        uni.showToast({ title: 'AI 服务调用失败，请检查 DeepSeek Key、模型名和额度', icon: 'none' })
        return
      }
      if (msg) {
        uni.showToast({ title: msg, icon: 'none' })
        return
      }
      uni.showToast({ title: 'AI 规划失败，请稍后重试', icon: 'none' })
    },
    async saveAiToOfficial() {
      const user = getCurrentUser()
      if (!user || !isAdmin()) {
        uni.showToast({ title: '权限不足，仅管理员可用', icon: 'none' })
        return
      }
      if (!this.aiResult) return
      const cityId = this.syncSelectedCityToForm()
      if (!cityId) {
        uni.showToast({ title: '请选择所属城市', icon: 'none' })
        return
      }
      this.aiSaving = true
      try {
        const result = await saveOfficialRouteFromAi({
          adminUserId: user.id,
          title: this.aiResult.title,
          cityId,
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

.picker-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.picker-flex {
  flex: 1;
  min-width: 0;
}

.picker-row .small-btn {
  flex: 0 0 auto;
  white-space: nowrap;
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

.field-helper {
  display: block;
  margin-top: 8rpx;
  color: #9aa4b0;
  font-size: 22rpx;
}

.field-tip {
  display: block;
  margin-top: 8rpx;
  color: #b05a36;
  font-size: 22rpx;
}

.error-tip {
  margin-top: 16rpx;
  padding: 16rpx;
  border-radius: 12rpx;
  color: #b75443;
  background: #fef2f0;
  font-size: 24rpx;
}

.progress-tip {
  display: block;
  margin-top: 16rpx;
  padding: 16rpx;
  border-radius: 12rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 24rpx;
}

.search-tip {
  margin-top: 4rpx;
}

.city-warn {
  color: #b05a36;
}

.search-city-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.search-city-input {
  flex: 1;
  min-width: 0;
}

.search-city-row .small-btn {
  flex: 0 0 auto;
  white-space: nowrap;
}

.tip-list {
  position: relative;
  margin-top: 8rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #ffffff;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);
  overflow: hidden;
  max-height: 360rpx;
}

.tip-item {
  padding: 18rpx 22rpx;
  border-bottom: 1rpx solid #f0f2f5;
}

.tip-item:last-child {
  border-bottom: none;
}

.tip-item:active {
  background: #f0f7f4;
}

.tip-name {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.tip-district {
  margin-top: 4rpx;
  color: #7d8794;
  font-size: 22rpx;
}

.batch-results {
  margin-top: 20rpx;
}

.poi-item {
  padding: 20rpx;
  margin-bottom: 12rpx;
  border: 1rpx solid #eef1f5;
  border-radius: 14rpx;
  background: #ffffff;
}

.poi-item.selected {
  border-color: #1f7a6b;
  background: #e7f3ee;
}

.poi-name {
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.poi-address {
  margin-top: 6rpx;
  color: #596575;
  font-size: 24rpx;
}

.poi-coord {
  margin-top: 6rpx;
  color: #7d8794;
  font-size: 20rpx;
}

.selected-panel {
  margin-top: 24rpx;
  padding: 20rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
}

.selected-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.selected-title {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.selected-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 0;
  border-bottom: 1rpx solid #eef1f5;
}

.selected-item:last-child {
  border-bottom: none;
}

.selected-info {
  min-width: 0;
  flex: 1;
}

.selected-name {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.selected-addr {
  margin-top: 4rpx;
  color: #596575;
  font-size: 22rpx;
}

.remove-btn {
  flex: 0 0 auto;
  margin: 0;
  padding: 0 16rpx;
  font-size: 20rpx;
  border-color: #c26a5a;
  color: #b75443;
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

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.45);
  padding: 32rpx;
}

.modal-card {
  width: 100%;
  max-width: 580rpx;
  padding: 32rpx;
  border-radius: 16rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.12);
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.modal-title {
  color: #151922;
  font-size: 30rpx;
  font-weight: 700;
}
</style>