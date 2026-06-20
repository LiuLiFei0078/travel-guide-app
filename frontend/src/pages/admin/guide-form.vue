<template>
  <view class="page">
    <AdminPageHeader :title="isEdit ? '编辑攻略' : '新增攻略'" desc="编辑详情会调用详情接口，当前 MVP 允许 viewCount 增加。" />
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
        <view class="label">标题 <text class="required">*</text></view>
        <input v-model="form.title" class="input" placeholder="请输入标题" />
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
      <view class="ai-actions">
        <button class="outline-btn block-btn" :loading="generatingGuide" :disabled="generatingGuide" @click="generateGuideByAi">
          {{ generatingGuide ? 'AI生成中...' : 'AI生成攻略' }}
        </button>
      </view>
      <view class="field">
        <view class="label">摘要</view>
        <textarea v-model="form.summary" class="textarea small-textarea" placeholder="请输入摘要" />
      </view>
      <view class="field">
        <view class="label">正文 <text class="required">*</text></view>
        <textarea v-model="form.content" class="textarea" placeholder="请输入正文内容" />
      </view>
      <view class="field">
        <view class="label">标签</view>
        <input v-model="form.tags" class="input" placeholder="北京,两日游,故宫" />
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
import { createGuide, generateGuideArticle, getGuideDetail, updateGuide } from '../../api/guide'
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
      generatingGuide: false,
      cityOptions: [],
      cityIndex: 0,
      form: {
        cityId: '',
        title: '',
        coverImage: '',
        summary: '',
        content: '',
        tags: '',
        sort: '',
        status: 1
      },
      statusIndex: 0,
      statusOptions: ['发布', '下架']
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
    async generateGuideByAi() {
      const cityId = normalizeNumber(this.form.cityId)
      const title = this.form.title.trim()
      if (!cityId) {
        uni.showToast({ title: '请先选择城市', icon: 'none' })
        return
      }
      if (!title) {
        uni.showToast({ title: '请先填写攻略标题', icon: 'none' })
        return
      }
      if (this.generatingGuide) return

      const city = this.cityOptions.find((item) => Number(item.id) === Number(cityId)) || this.cityOptions[this.cityIndex]
      this.generatingGuide = true
      try {
        const data = await generateGuideArticle({
          cityId,
          cityName: city ? city.name : '',
          title,
          summary: this.form.summary,
          content: this.form.content,
          tags: this.form.tags
        })
        if (data) {
          if (data.summary !== undefined && data.summary !== null) this.form.summary = data.summary
          if (data.content !== undefined && data.content !== null) this.form.content = data.content
          if (data.tags !== undefined && data.tags !== null) this.form.tags = data.tags
          uni.showToast({ title: 'AI生成成功', icon: 'success' })
        } else {
          uni.showToast({ title: 'AI未返回攻略', icon: 'none' })
        }
      } catch (error) {
        console.error(error)
        showError(error, 'AI生成失败')
      } finally {
        this.generatingGuide = false
      }
    },
    async loadDetail() {
      this.loading = true
      try {
        const data = await getGuideDetail(this.id)
        this.form = {
          cityId: data.cityId || '',
          title: data.title || '',
          coverImage: data.coverImage || '',
          summary: data.summary || '',
          content: data.content || '',
          tags: data.tags || '',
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
        title: this.form.title.trim(),
        coverImage: this.form.coverImage.trim(),
        summary: this.form.summary,
        content: this.form.content,
        tags: this.form.tags,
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
      if (!payload.content) {
        uni.showToast({ title: '正文不能为空', icon: 'none' })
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
          await updateGuide(this.id, payload)
        } else {
          await createGuide(payload)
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
      uni.redirectTo({ url: '/pages/admin/guide-list' })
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
  height: 260rpx;
  padding-top: 18rpx;
}

.small-textarea {
  height: 150rpx;
}

.image-actions {
  display: flex;
  gap: 12rpx;
  margin-top: 12rpx;
}

.ai-actions {
  margin-bottom: 24rpx;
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
