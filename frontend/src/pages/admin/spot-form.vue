<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑景点' : '新增景点'" desc="优先选择城市，也可以直接输入 cityId。" />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">所属城市 <text class="required">*</text></view>
        <view class="city-selector">
          <input v-model="citySearchKeyword" class="input" placeholder="搜索或输入城市名称" @input="onCitySearchInput" />
          <button class="outline-btn small-btn" @click="confirmAddCity">新增城市</button>
        </view>
        <view v-if="filteredCityOptions.length" class="city-options-list">
          <view v-for="city in filteredCityOptions" :key="city.id" class="city-option-item" :class="{ selected: Number(city.id) === Number(this.form.cityId) }" @click="selectCity(city)">
            <view class="city-option-name">{{ city.name }}</view>
            <view class="city-option-id">ID {{ city.id }}</view>
          </view>
        </view>
        <view v-if="!filteredCityOptions.length && citySearchKeyword" class="city-empty">未找到城市，可点击"新增城市"创建</view>
        <view v-if="selectedCityNameDisplay" class="city-selected-tag">已选择：{{ selectedCityNameDisplay }}</view>
      </view>
      <view class="field">
        <view class="label">景点名称 <text class="required">*</text></view>
        <input v-model="form.name" class="input" placeholder="请输入景点名称" />
      </view>
      <view class="poi-section">
        <view class="label">从高德地图选择地点</view>
        <AmapPoiPicker v-model="selectedPoi" mode="single" :city="selectedCityNameRaw" @selected="onPoiSelected" />
      </view>
      <view class="field">
        <view class="label">AI 智能补全</view>
        <view class="ai-hint">选择城市和景点名称后，可点击"AI补全"自动生成景点信息</view>
        <button class="outline-btn ai-btn" :loading="aiCompleting" @click="aiComplete">AI补全空字段</button>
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
        <view class="label">地址</view>
        <input v-model="form.address" class="input" placeholder="请输入地址" />
      </view>
      <view class="field-grid">
        <view class="field">
          <view class="label">纬度</view>
          <input v-model="form.latitude" class="input" type="digit" placeholder="可为空" />
        </view>
        <view class="field">
          <view class="label">经度</view>
          <input v-model="form.longitude" class="input" type="digit" placeholder="可为空" />
        </view>
      </view>
      <view class="field">
        <view class="label">开放时间</view>
        <input v-model="form.openTime" class="input" placeholder="例如 08:30-17:00" />
      </view>
      <view class="field">
        <view class="label">门票价格</view>
        <input v-model="form.ticketPrice" class="input" placeholder="例如 60元" />
      </view>
      <view class="field">
        <view class="label">景点介绍</view>
        <textarea v-model="form.description" class="textarea" placeholder="请输入景点介绍" />
      </view>
      <view class="field">
        <view class="label">游玩提示</view>
        <textarea v-model="form.tips" class="textarea" placeholder="请输入游玩提示" />
      </view>
      <view class="field-grid">
        <view class="field">
          <view class="label">排序</view>
          <input v-model="form.sort" class="input" type="number" placeholder="默认 0" />
        </view>
        <view class="field">
          <view class="label">状态</view>
          <picker :range="statusOptions" :value="statusIndex" @change="onStatusChange">
            <view class="picker-box">{{ statusOptions[statusIndex] }}</view>
          </picker>
        </view>
      </view>
      <button class="primary-btn block-btn" :loading="saving" @click="save">{{ saving ? '保存中...' : '保存' }}</button>
      <button class="outline-btn block-btn" @click="goList">取消</button>
    </view>
  </view>
</template>

<script>
import { getCityList, createCity } from '../../api/city'
import { createSpot, getSpotDetail, updateSpot, completeSpotInfo } from '../../api/spot'
import { fillDemoImage, normalizeNumber, normalizeNullableNumber, showError } from '../../utils/admin'
import { uploadImage } from '../../utils/upload'
import { resolveImageUrl } from '../../config'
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
      uploading: false,
      aiCompleting: false,
      selectedPoi: null,
      cityOptions: [],
      citySearchKeyword: '',
      form: {
        cityId: '',
        name: '',
        coverImage: '',
        address: '',
        latitude: '',
        longitude: '',
        amapPoiId: '',
        formattedAddress: '',
        openTime: '',
        ticketPrice: '',
        description: '',
        tips: '',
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
    filteredCityOptions() {
      if (!this.citySearchKeyword) {
        return this.cityOptions.slice(0, 10)
      }
      const keyword = this.citySearchKeyword.toLowerCase()
      return this.cityOptions.filter((city) => city.name.toLowerCase().includes(keyword)).slice(0, 10)
    },
    selectedCityNameDisplay() {
      const city = this.cityOptions.find((c) => Number(c.id) === Number(this.form.cityId))
      return city ? city.name : ''
    },
    selectedCityNameRaw() {
      const city = this.cityOptions.find((c) => Number(c.id) === Number(this.form.cityId))
      return city ? city.name : ''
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
    resolveImageUrl,
    async loadCities() {
      try {
        const data = await getCityList({ page: 1, size: 200, status: 1 })
        this.cityOptions = data.records || []
      } catch (error) {
        console.error(error)
        this.cityOptions = []
      }
    },
    onCitySearchInput() {},
    selectCity(city) {
      this.form.cityId = city.id
      this.citySearchKeyword = city.name
    },
    async confirmAddCity() {
      const keyword = this.citySearchKeyword.trim()
      if (!keyword) {
        uni.showToast({ title: '请输入城市名称', icon: 'none' })
        return
      }
      uni.showModal({
        title: '新增城市',
        content: `是否新增城市：${keyword}`,
        success: async (res) => {
          if (res.confirm) {
            try {
              const result = await createCity({ name: keyword })
              if (result && result.id) {
                await this.loadCities()
                this.form.cityId = result.id
                this.citySearchKeyword = result.name
                uni.showToast({ title: '城市已新增并选中', icon: 'success' })
              } else {
                uni.showToast({ title: '新增失败', icon: 'none' })
              }
            } catch (error) {
              console.error(error)
              uni.showToast({ title: '新增失败', icon: 'none' })
            }
          }
        }
      })
    },
    onPoiSelected(poi) {
      if (!poi) return
      this.form.name = poi.name || ''
      this.form.address = poi.address || ''
      this.form.latitude = poi.latitude || ''
      this.form.longitude = poi.longitude || ''
      this.form.formattedAddress = poi.address || ''
      this.form.amapPoiId = poi.amapPoiId || ''
      if (poi.city && this.cityOptions.length) {
        const matchedCity = this.cityOptions.find((c) => c.name && c.name.includes(poi.city))
        if (matchedCity) {
          this.form.cityId = matchedCity.id
        } else {
          uni.showToast({ title: '未匹配到对应城市，请手动选择', icon: 'none' })
        }
      }
    },
    async aiComplete() {
      if (this.aiCompleting) return
      if (!this.form.cityId) {
        uni.showToast({ title: '请先选择所属城市', icon: 'none' })
        return
      }
      if (!this.form.name.trim()) {
        uni.showToast({ title: '请输入景点名称', icon: 'none' })
        return
      }
      this.aiCompleting = true
      uni.showLoading({ title: 'AI 补全中...' })
      try {
        const result = await completeSpotInfo({
          cityId: normalizeNumber(this.form.cityId),
          name: this.form.name.trim(),
          address: this.form.address,
          latitude: normalizeNullableNumber(this.form.latitude),
          longitude: normalizeNullableNumber(this.form.longitude),
          amapPoiId: this.form.amapPoiId || null,
          formattedAddress: this.form.formattedAddress || null,
          openTime: this.form.openTime,
          ticketPrice: this.form.ticketPrice,
          description: this.form.description,
          tips: this.form.tips
        })
        uni.hideLoading()
        if (result) {
          // 只更新返回的字段，不覆盖 coverImage
          if (result.address && !this.form.address) this.form.address = result.address
          if (result.latitude && !this.form.latitude) this.form.latitude = result.latitude
          if (result.longitude && !this.form.longitude) this.form.longitude = result.longitude
          if (result.amapPoiId && !this.form.amapPoiId) this.form.amapPoiId = result.amapPoiId
          if (result.formattedAddress && !this.form.formattedAddress) this.form.formattedAddress = result.formattedAddress
          if (result.openTime && !this.form.openTime) this.form.openTime = result.openTime
          if (result.ticketPrice && !this.form.ticketPrice) this.form.ticketPrice = result.ticketPrice
          if (result.description && !this.form.description) this.form.description = result.description
          if (result.tips && !this.form.tips) this.form.tips = result.tips
          uni.showToast({ title: 'AI 补全完成', icon: 'success' })
        } else {
          uni.showToast({ title: 'AI 补全失败', icon: 'none' })
        }
      } catch (error) {
        uni.hideLoading()
        console.error(error)
        uni.showToast({ title: 'AI 补全失败', icon: 'none' })
      } finally {
        this.aiCompleting = false
      }
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
      this.form.status = this.statusIndex === 0 ? 1 : 0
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
        const data = await getSpotDetail(this.id)
        this.form = {
          cityId: data.cityId || '',
          name: data.name || '',
          coverImage: data.coverImage || '',
          address: data.address || '',
          latitude: data.latitude ?? '',
          longitude: data.longitude ?? '',
          amapPoiId: data.amapPoiId || '',
          formattedAddress: data.formattedAddress || '',
          openTime: data.openTime || '',
          ticketPrice: data.ticketPrice || '',
          description: data.description || '',
          tips: data.tips || '',
          sort: data.sort ?? '',
          status: data.status ?? 1
        }
        const city = this.cityOptions.find((c) => Number(c.id) === Number(this.form.cityId))
        if (city) {
          this.citySearchKeyword = city.name
        }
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
        name: this.form.name.trim(),
        coverImage: this.form.coverImage.trim(),
        address: this.form.address,
        latitude: normalizeNullableNumber(this.form.latitude),
        longitude: normalizeNullableNumber(this.form.longitude),
        amapPoiId: this.form.amapPoiId || null,
        formattedAddress: this.form.formattedAddress || null,
        openTime: this.form.openTime,
        ticketPrice: this.form.ticketPrice,
        description: this.form.description,
        tips: this.form.tips,
        sort: normalizeNumber(this.form.sort, 0),
        status: this.form.status
      }
    },
    validate() {
      const payload = this.buildPayload()
      if (!payload.cityId) {
        uni.showToast({ title: '请先选择或新增所属城市', icon: 'none' })
        return false
      }
      if (!payload.name) {
        uni.showToast({ title: '景点名称不能为空', icon: 'none' })
        return false
      }
      if (!payload.coverImage) {
        uni.showToast({ title: '封面图不能为空', icon: 'none' })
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
          await updateSpot(this.id, payload)
        } else {
          await createSpot(payload)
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
    goList() {
      uni.redirectTo({ url: '/pages/admin/spot-list' })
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
  height: 180rpx;
  padding-top: 18rpx;
}

.poi-section {
  margin-bottom: 24rpx;
  padding: 20rpx;
  border: 1rpx dashed #c8d6e5;
  border-radius: 14rpx;
  background: #fafbfc;
}

.ai-hint {
  margin-bottom: 14rpx;
  font-size: 24rpx;
  color: #7d8794;
}

.ai-btn {
  margin: 0;
  min-height: 70rpx;
  font-size: 28rpx;
  background: #f0f5ff;
  border-color: #4f8cf5;
  color: #4f8cf5;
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

.city-selector {
  display: flex;
  gap: 12rpx;
}

.city-selector .input {
  flex: 1;
}

.city-options-list {
  margin-top: 12rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #ffffff;
  overflow: hidden;
}

.city-option-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16rpx 22rpx;
  border-bottom: 1rpx solid #f0f2f5;
}

.city-option-item:last-child {
  border-bottom: none;
}

.city-option-item.selected {
  background: #e7f3ee;
}

.city-option-name {
  color: #151922;
  font-size: 26rpx;
}

.city-option-id {
  color: #8a94a3;
  font-size: 22rpx;
}

.city-empty {
  margin-top: 12rpx;
  padding: 16rpx;
  border-radius: 12rpx;
  color: #7d8794;
  background: #f6f7fb;
  font-size: 24rpx;
  text-align: center;
}

.city-selected-tag {
  margin-top: 12rpx;
  padding: 10rpx 18rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 24rpx;
  display: inline-block;
}
</style>