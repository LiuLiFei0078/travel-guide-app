<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑 Banner' : '新增 Banner'" desc="保存后会返回 Banner 列表。" />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">标题 <text class="required">*</text></view>
        <input v-model="form.title" class="input" placeholder="请输入标题" />
      </view>
      <view class="field">
        <view class="label">图片地址 <text class="required">*</text></view>
        <input v-model="form.imageUrl" class="input" placeholder="https://..." />
        <view class="image-actions">
          <button class="outline-btn small-btn" :loading="uploading" @click="uploadBannerImage">{{ uploading ? '上传中...' : '上传图片' }}</button>
          <button class="outline-btn small-btn" @click="fillRandomImage">使用随机图片</button>
        </view>
        <image v-if="form.imageUrl" class="preview" :src="resolveImageUrl(form.imageUrl)" mode="aspectFill" @error="onImageError" />
      </view>
      <view class="field">
        <view class="label">跳转类型</view>
        <picker :range="linkTypeOptions" :value="linkTypeIndex" @change="onLinkTypeChange">
          <view class="picker-box">{{ linkTypeOptions[linkTypeIndex] }}</view>
        </picker>
      </view>
      <view class="field">
        <view class="label">跳转 ID</view>
        <input v-model="form.linkId" class="input" type="number" placeholder="可为空" />
      </view>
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
      <button class="primary-btn block-btn" :loading="saving" @click="save">{{ saving ? '保存中...' : '保存' }}</button>
      <button class="outline-btn block-btn" @click="goList">取消</button>
    </view>
  </view>
</template>

<script>
import { createBanner, getBannerDetail, updateBanner } from '../../api/banner'
import { fillDemoImage, normalizeNumber, normalizeNullableNumber, showError } from '../../utils/admin'
import { uploadImage } from '../../utils/upload'
import { resolveImageUrl } from '../../config'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, LoadingState },
  data() {
    return {
      id: '',
      loading: false,
      saving: false,
      uploading: false,
      form: {
        title: '',
        imageUrl: '',
        linkType: '',
        linkId: '',
        sort: '',
        status: 1
      },
      linkTypeIndex: 0,
      linkTypeOptions: ['city', 'spot', 'guide', 'route'],
      statusIndex: 0,
      statusOptions: ['启用', '禁用']
    }
  },
  computed: {
    isEdit() {
      return !!this.id
    }
  },
  onLoad(options) {
    this.id = options.id || ''
    if (this.id) {
      this.loadDetail()
    }
  },
  methods: {
    resolveImageUrl,
    async loadDetail() {
      this.loading = true
      try {
        const data = await getBannerDetail(this.id)
        this.form = {
          title: data.title || '',
          imageUrl: data.imageUrl || '',
          linkType: data.linkType || 'city',
          linkId: data.linkId || '',
          sort: data.sort ?? '',
          status: data.status ?? 1
        }
        this.linkTypeIndex = this.linkTypeOptions.indexOf(this.form.linkType)
        this.statusIndex = this.form.status === 1 ? 0 : 1
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    fillRandomImage() {
      this.form.imageUrl = fillDemoImage(Date.now(), 800, 400)
    },
    uploadBannerImage() {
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
    onLinkTypeChange(event) {
      this.linkTypeIndex = Number(event.detail.value)
      this.form.linkType = this.linkTypeOptions[this.linkTypeIndex]
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
      this.form.status = this.statusIndex === 0 ? 1 : 0
    },
    onImageError() {
      console.log('Image load error')
    },
    buildPayload() {
      return {
        title: this.form.title.trim(),
        imageUrl: this.form.imageUrl.trim(),
        linkType: this.form.linkType || 'city',
        linkId: normalizeNullableNumber(this.form.linkId),
        sort: normalizeNumber(this.form.sort, 0),
        status: this.form.status
      }
    },
    validate() {
      const payload = this.buildPayload()
      if (!payload.title) {
        uni.showToast({ title: '标题不能为空', icon: 'none' })
        return false
      }
      if (!payload.imageUrl) {
        uni.showToast({ title: '图片地址不能为空', icon: 'none' })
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
          await updateBanner(this.id, payload)
        } else {
          await createBanner(payload)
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
      uni.redirectTo({ url: '/pages/admin/banner-list' })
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
.picker-box {
  width: 100%;
  height: 78rpx;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 26rpx;
  line-height: 78rpx;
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