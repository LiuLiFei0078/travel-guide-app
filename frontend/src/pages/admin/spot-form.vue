<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑景点' : '新增景点'" desc="优先选择城市，也可以直接输入 cityId。" />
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
        <view class="label">景点名称 <text class="required">*</text></view>
        <input v-model="form.name" class="input" placeholder="请输入景点名称" />
      </view>
      <view class="poi-section">
        <view class="label">从高德地图选择地点</view>
        <AmapPoiPicker v-model="selectedPoi" mode="single" :city="selectedCityName" @selected="onPoiSelected" />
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
import { getCityList } from '../../api/city'
import { createSpot, getSpotDetail, updateSpot } from '../../api/spot'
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
      selectedPoi: null,
      cityOptions: [],
      cityIndex: 0,
      form: {
        cityId: '',
        name: '',
        coverImage: '',
        address: '',
        latitude: '',
        longitude: '',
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
    selectedCityName() {
      const city = this.cityOptions[this.cityIndex]
      return city ? `${city.name}（ID ${city.id}）` : ''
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
    syncCityIndex() {
      const index = this.cityOptions.findIndex((item) => Number(item.id) === Number(this.form.cityId))
      this.cityIndex = index >= 0 ? index : 0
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
          this.syncCityIndex()
        } else {
          uni.showToast({ title: '未匹配到对应城市，请手动选择', icon: 'none' })
        }
      }
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
      const city = this.cityOptions[this.cityIndex]
      if (city) {
        this.form.cityId = city.id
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
          openTime: data.openTime || '',
          ticketPrice: data.ticketPrice || '',
          description: data.description || '',
          tips: data.tips || '',
          sort: data.sort ?? '',
          status: data.status ?? 1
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
        uni.showToast({ title: '城市不能为空', icon: 'none' })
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
</style>