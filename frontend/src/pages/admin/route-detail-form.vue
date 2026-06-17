<template>
  <view class="page">
    <AdminPageHeader
      :title="isEdit ? '编辑路线明细' : '新增路线明细'"
      :desc="`routeId = ${routeId || '-'}`"
    />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">第几天 <text class="required">*</text></view>
        <input v-model="form.dayNo" class="input" type="number" placeholder="正整数" />
      </view>
      <view class="field">
        <view class="label">关联景点</view>
        <picker v-if="spotOptions.length" :range="spotOptions" range-key="name" :value="spotIndex" @change="onSpotChange">
          <view class="picker-box">{{ selectedSpotName || '请选择景点' }}</view>
        </picker>
        <input v-model="form.spotId" class="input" type="number" placeholder="spotId，可为空" />
      </view>
      <view class="field">
        <view class="label">节点标题 <text class="required">*</text></view>
        <input v-model="form.title" class="input" placeholder="请输入节点标题" />
      </view>
      <view class="poi-section">
        <view class="label">从高德地图选择路线站点</view>
        <AmapPoiPicker v-model="selectedPoi" mode="single" @selected="onPoiSelected" />
      </view>
      <view class="field">
        <view class="label">地址</view>
        <input v-model="form.address" class="input" placeholder="请输入地址" />
      </view>
      <view class="field-grid">
        <view class="field">
          <view class="label">纬度</view>
          <input v-model="form.longitude" class="input" placeholder="经度" />
        </view>
        <view class="field">
          <view class="label">经度</view>
          <input v-model="form.latitude" class="input" placeholder="纬度" />
        </view>
      </view>
      <view class="field">
        <view class="label">节点说明</view>
        <textarea v-model="form.description" class="textarea" placeholder="请输入节点说明" />
      </view>
      <view class="field">
        <view class="label">打卡建议</view>
        <input v-model="form.checkinTip" class="input" placeholder="例如：建议上午前往，避开人流" />
      </view>
      <view class="field">
        <view class="label">站点图片</view>
        <input v-model="form.imageUrl" class="input" placeholder="https://... 或留空" />
        <view class="image-actions">
          <button class="outline-btn small-btn" :loading="uploading" @click="uploadDetailImage">{{ uploading ? '上传中...' : '上传图片' }}</button>
        </view>
        <image v-if="form.imageUrl" class="preview" :src="resolveImageUrl(form.imageUrl)" mode="aspectFill" @error="onImageError" />
      </view>
      <view class="section-title">交通信息</view>
      <view class="field-grid">
        <view class="field">
          <view class="label">交通方式</view>
          <picker :range="transportModeOptions" :value="transportModeIndex" @change="onTransportModeChange">
            <view class="picker-box">{{ transportModeOptions[transportModeIndex] }}</view>
          </picker>
        </view>
        <view class="field">
          <view class="label">距离</view>
          <input v-model="form.transportDistance" class="input" placeholder="如 5公里" />
        </view>
      </view>
      <view class="field-grid">
        <view class="field">
          <view class="label">耗时</view>
          <input v-model="form.transportDuration" class="input" placeholder="如 30分钟" />
        </view>
        <view class="field">
          <view class="label">费用</view>
          <input v-model="form.transportCost" class="input" placeholder="如 15元" />
        </view>
      </view>
      <view class="field">
        <view class="label">交通说明</view>
        <input v-model="form.transportSummary" class="input" placeholder="从上一站到本站的交通建议" />
      </view>
      <view class="field">
        <view class="label">排序</view>
        <input v-model="form.sort" class="input" type="number" placeholder="默认 0" />
      </view>
      <button class="primary-btn block-btn" :loading="saving" @click="save">{{ saving ? '保存中...' : '保存' }}</button>
      <button class="outline-btn block-btn" @click="goList">取消</button>
    </view>
  </view>
</template>

<script>
import { getSpotList } from '../../api/spot'
import { createRouteDetail, getRouteDetails, updateRouteDetail } from '../../api/route'
import { normalizeNumber, normalizeNullableNumber, showError } from '../../utils/admin'
import { uploadImage } from '../../utils/upload'
import { resolveImageUrl } from '../../config'
import AmapPoiPicker from '../../components/AmapPoiPicker.vue'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, LoadingState, AmapPoiPicker },
  data() {
    return {
      routeId: '',
      detailId: '',
      loading: false,
      saving: false,
      uploading: false,
      selectedPoi: null,
      spotOptions: [],
      spotIndex: 0,
      form: {
        dayNo: '',
        spotId: '',
        title: '',
        address: '',
        longitude: '',
        latitude: '',
        description: '',
        checkinTip: '',
        sort: '',
        transportMode: '',
        transportDistance: '',
        transportDuration: '',
        transportCost: '',
        transportSummary: '',
        imageUrl: ''
      },
      transportModeIndex: 0,
      transportModeOptions: ['请选择', 'walking', 'driving', 'bicycling', 'transit']
    }
  },
  computed: {
    isEdit() {
      return !!this.detailId
    },
    selectedSpotName() {
      const spot = this.spotOptions[this.spotIndex]
      return spot ? `${spot.name}（ID ${spot.id}）` : ''
    }
  },
  async onLoad(options) {
    this.routeId = options.routeId || ''
    this.detailId = options.detailId || ''
    if (!this.routeId) {
      uni.showToast({ title: '缺少 routeId', icon: 'none' })
      setTimeout(() => {
        uni.redirectTo({ url: '/pages/admin/route-list' })
      }, 600)
      return
    }

    await this.loadSpots()
    if (this.detailId) {
      await this.loadDetail()
    }
  },
  methods: {
    resolveImageUrl,
    uploadDetailImage() {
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
              this.form.imageUrl = data.url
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
      // 图片加载失败，保留占位
    },
    async loadSpots() {
      try {
        const data = await getSpotList({ page: 1, size: 300, status: 1 })
        this.spotOptions = data.records || []
      } catch (error) {
        console.error(error)
        this.spotOptions = []
      }
    },
    syncSpotIndex() {
      const index = this.spotOptions.findIndex((item) => Number(item.id) === Number(this.form.spotId))
      this.spotIndex = index >= 0 ? index : 0
    },
    onPoiSelected(poi) {
      if (!poi) return
      this.form.title = poi.name || ''
      this.form.address = poi.address || ''
      this.form.longitude = poi.longitude || ''
      this.form.latitude = poi.latitude || ''
      this.form.amapPoiId = poi.amapPoiId || ''
      if (!this.form.checkinTip) {
        this.form.checkinTip = '推荐游玩，注意开放时间'
      }
    },
    onTransportModeChange(event) {
      this.transportModeIndex = Number(event.detail.value)
      this.form.transportMode = this.transportModeIndex === 0 ? '' : this.transportModeOptions[this.transportModeIndex]
    },
    onSpotChange(event) {
      this.spotIndex = Number(event.detail.value)
      const spot = this.spotOptions[this.spotIndex]
      if (spot) {
        this.form.spotId = spot.id
      }
    },
    async loadDetail() {
      this.loading = true
      try {
        const details = await getRouteDetails(this.routeId)
        const detail = (details || []).find((item) => Number(item.id) === Number(this.detailId))
        if (!detail) {
          uni.showToast({ title: '路线明细不存在', icon: 'none' })
          setTimeout(() => {
            this.goList()
          }, 600)
          return
        }
        this.form = {
          dayNo: detail.dayNo || '',
          spotId: detail.spotId || '',
          title: detail.title || '',
          address: detail.address || '',
          longitude: detail.longitude || '',
          latitude: detail.latitude || '',
          description: detail.description || '',
          checkinTip: detail.checkinTip || '',
          imageUrl: detail.imageUrl || '',
          sort: detail.sort ?? '',
          transportMode: detail.transportMode || '',
          transportDistance: detail.transportDistance || '',
          transportDuration: detail.transportDuration || '',
          transportCost: detail.transportCost || '',
          transportSummary: detail.transportSummary || ''
        }
        this.syncSpotIndex()
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    buildPayload() {
      return {
        dayNo: normalizeNumber(this.form.dayNo),
        spotId: normalizeNullableNumber(this.form.spotId),
        title: this.form.title.trim(),
        address: this.form.address,
        longitude: this.form.longitude || null,
        latitude: this.form.latitude || null,
        amapPoiId: this.form.amapPoiId || null,
        description: this.form.description,
        checkinTip: this.form.checkinTip,
        sort: normalizeNumber(this.form.sort, 0),
        transportMode: this.form.transportMode || null,
        transportDistance: this.form.transportDistance || null,
        transportDuration: this.form.transportDuration || null,
        transportCost: this.form.transportCost || null,
        transportSummary: this.form.transportSummary || null,
        imageUrl: this.form.imageUrl || null
      }
    },
    validate() {
      const payload = this.buildPayload()
      if (!this.routeId) {
        uni.showToast({ title: 'routeId 不能为空', icon: 'none' })
        return false
      }
      if (!payload.dayNo || payload.dayNo <= 0) {
        uni.showToast({ title: '第几天必须大于 0', icon: 'none' })
        return false
      }
      if (!payload.title) {
        uni.showToast({ title: '节点标题不能为空', icon: 'none' })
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
          await updateRouteDetail(this.detailId, payload)
        } else {
          await createRouteDetail(this.routeId, payload)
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
      uni.redirectTo({
        url: `/pages/admin/route-detail-list?routeId=${this.routeId}`
      })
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

.section-title {
  margin-bottom: 18rpx;
  padding-bottom: 12rpx;
  border-bottom: 1rpx solid #eef1f5;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.block-btn {
  width: 100%;
  margin-top: 20rpx;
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
  height: 320rpx;
  margin-top: 16rpx;
  border-radius: 14rpx;
  background: #e6ebf1;
}
</style>