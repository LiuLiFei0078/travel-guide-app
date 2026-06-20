<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑城市' : '新增城市'" desc="城市将用于首页、搜索和景点筛选。" />
    <LoadingState v-if="loading" />
    <view v-else class="card">
      <view class="field">
        <view class="label">城市名称 <text class="required">*</text></view>
        <input v-model="form.name" class="input" placeholder="请输入城市名称" />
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
        <view class="field-head">
          <view class="label">城市简介</view>
          <button class="outline-btn small-btn" :loading="generatingDescription" :disabled="generatingDescription" @click="generateDescriptionByAi">
            {{ generatingDescription ? 'AI生成中...' : 'AI生成介绍' }}
          </button>
        </view>
        <textarea v-model="form.description" class="textarea" placeholder="请输入城市简介" />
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
import { completeCityInfo, createCity, getCityDetail, updateCity } from '../../api/city'
import { fillDemoImage, normalizeNumber, showError } from '../../utils/admin'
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
      generatingDescription: false,
      form: {
        name: '',
        coverImage: '',
        description: '',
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
        const data = await getCityDetail(this.id)
        this.form = {
          name: data.name || '',
          coverImage: data.coverImage || '',
          description: data.description || '',
          sort: data.sort ?? '',
          status: data.status ?? 1
        }
        this.statusIndex = this.form.status === 1 ? 0 : 1
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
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
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
      this.form.status = this.statusIndex === 0 ? 1 : 0
    },
    onImageError() {
      console.log('Image load error')
    },
    async generateDescriptionByAi() {
      const name = this.form.name.trim()
      if (!name) {
        uni.showToast({ title: '请先填写城市名称', icon: 'none' })
        return
      }
      if (this.generatingDescription) return

      this.generatingDescription = true
      try {
        const data = await completeCityInfo({
          name,
          description: this.form.description
        })
        if (data && data.description) {
          this.form.description = data.description
          uni.showToast({ title: 'AI生成成功', icon: 'success' })
        } else {
          uni.showToast({ title: 'AI未返回介绍', icon: 'none' })
        }
      } catch (error) {
        console.error(error)
        showError(error, 'AI生成失败')
      } finally {
        this.generatingDescription = false
      }
    },
    buildPayload() {
      return {
        name: this.form.name.trim(),
        coverImage: this.form.coverImage.trim(),
        description: this.form.description,
        sort: normalizeNumber(this.form.sort, 0),
        status: this.form.status
      }
    },
    validate() {
      const payload = this.buildPayload()
      if (!payload.name) {
        uni.showToast({ title: '城市名称不能为空', icon: 'none' })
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
          await updateCity(this.id, payload)
        } else {
          await createCity(payload)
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
      uni.redirectTo({ url: '/pages/admin/city-list' })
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

.image-actions {
  display: flex;
  gap: 12rpx;
  margin-top: 12rpx;
}

.field-head {
  display: flex;
  gap: 16rpx;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.field-head .label {
  margin-bottom: 0;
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
