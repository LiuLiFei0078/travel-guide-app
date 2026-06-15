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
      <view class="field">
        <view class="label">节点说明</view>
        <textarea v-model="form.description" class="textarea" placeholder="请输入节点说明" />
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
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, LoadingState },
  data() {
    return {
      routeId: '',
      detailId: '',
      loading: false,
      saving: false,
      spotOptions: [],
      spotIndex: 0,
      form: {
        dayNo: '',
        spotId: '',
        title: '',
        description: '',
        sort: ''
      }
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
          description: detail.description || '',
          sort: detail.sort ?? ''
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
        description: this.form.description,
        sort: normalizeNumber(this.form.sort, 0)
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

.block-btn {
  width: 100%;
  margin-top: 20rpx;
}
</style>