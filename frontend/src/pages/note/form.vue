<template>
  <view class="page">
    <view class="card">
      <view class="title">{{ isEdit ? '编辑游记' : '发布游记' }}</view>
      <view class="muted">发布后默认为待审核，审核通过后会展示在公开列表。</view>
    </view>

    <view class="card form-card">
      <view class="field">
        <text class="field-label">城市</text>
        <picker mode="selector" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange">
          <view class="picker-box">{{ selectedCityName || '请选择城市' }}</view>
        </picker>
      </view>

      <view class="field">
        <text class="field-label">标题</text>
        <input class="input" v-model="form.title" placeholder="请输入游记标题" />
      </view>

      <view class="field">
        <text class="field-label">封面图 URL</text>
        <input class="input" v-model="form.coverImage" placeholder="请输入图片 URL" />
        <button class="outline-btn random-btn" @click="randomImage">随机图片</button>
        <image v-if="form.coverImage" class="preview-image" :src="form.coverImage" mode="aspectFill" />
      </view>

      <view class="field">
        <text class="field-label">摘要</text>
        <textarea class="textarea summary-area" v-model="form.summary" placeholder="请输入摘要" />
      </view>

      <view class="field">
        <text class="field-label">正文</text>
        <textarea class="textarea content-area" v-model="form.content" placeholder="记录你的旅行故事" />
      </view>

      <view class="field">
        <text class="field-label">标签</text>
        <input class="input" v-model="form.tags" placeholder="多个标签用英文逗号分隔" />
      </view>

      <button class="primary-btn save-btn" :disabled="saving" @click="save">{{ saving ? '保存中...' : '保存' }}</button>
    </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { createUserNote, getMyUserNoteList, updateUserNote } from '../../api/userNote'
import { getCurrentUser } from '../../utils/auth'

export default {
  data() {
    return {
      id: '',
      currentUser: null,
      cityOptions: [{ id: '', name: '不选择城市' }],
      cityIndex: 0,
      saving: false,
      form: {
        cityId: '',
        title: '',
        coverImage: '',
        summary: '',
        content: '',
        tags: ''
      }
    }
  },
  computed: {
    isEdit() {
      return !!this.id
    },
    selectedCityName() {
      return this.cityOptions[this.cityIndex]?.name || '不选择城市'
    }
  },
  async onLoad(options) {
    this.id = options.id || ''
    this.currentUser = getCurrentUser()
    if (!this.currentUser) {
      uni.showToast({ title: '请先登录', icon: 'none' })
      uni.navigateTo({ url: '/pages/user/login' })
      return
    }
    await this.loadCities()
    if (this.isEdit) {
      await this.loadNoteForEdit()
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
  },
  methods: {
    async loadCities() {
      try {
        const data = await getCityList({ page: 1, size: 100, status: 1 })
        this.cityOptions = [{ id: '', name: '不选择城市' }].concat(data.records || [])
      } catch (error) {
        console.error(error)
      }
    },
    async loadNoteForEdit() {
      try {
        const data = await getMyUserNoteList({
          userId: this.currentUser.id,
          page: 1,
          size: 200
        })
        const note = (data.records || []).find((item) => Number(item.id) === Number(this.id))
        if (!note) {
          uni.showToast({ title: '未找到可编辑游记', icon: 'none' })
          return
        }
        this.form = {
          cityId: note.cityId || '',
          title: note.title || '',
          coverImage: note.coverImage || '',
          summary: note.summary || '',
          content: note.content || '',
          tags: note.tags || ''
        }
        const index = this.cityOptions.findIndex((city) => Number(city.id) === Number(note.cityId))
        this.cityIndex = index >= 0 ? index : 0
      } catch (error) {
        console.error(error)
      }
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
      this.form.cityId = this.cityOptions[this.cityIndex]?.id || ''
    },
    randomImage() {
      const random = Date.now() % 1000
      this.form.coverImage = `https://picsum.photos/800/500?random=${random}`
    },
    validate() {
      if (!this.form.title.trim()) {
        uni.showToast({ title: '标题不能为空', icon: 'none' })
        return false
      }
      if (!this.form.content.trim()) {
        uni.showToast({ title: '正文不能为空', icon: 'none' })
        return false
      }
      return true
    },
    async save() {
      if (this.saving || !this.validate()) {
        return
      }
      this.saving = true
      const payload = {
        userId: this.currentUser.id,
        cityId: this.form.cityId || null,
        title: this.form.title,
        coverImage: this.form.coverImage,
        summary: this.form.summary,
        content: this.form.content,
        tags: this.form.tags
      }
      try {
        if (this.isEdit) {
          await updateUserNote(this.id, payload)
        } else {
          await createUserNote(payload)
        }
        uni.showToast({ title: '保存成功，等待审核', icon: 'none' })
        setTimeout(() => {
          uni.redirectTo({ url: '/pages/note/my' })
        }, 500)
      } catch (error) {
        console.error(error)
      } finally {
        this.saving = false
      }
    }
  }
}
</script>

<style scoped>
.field {
  margin-bottom: 24rpx;
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.input,
.picker-box,
.textarea {
  width: 100%;
  padding: 0 22rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
  font-size: 27rpx;
}

.input,
.picker-box {
  min-height: 76rpx;
  line-height: 76rpx;
}

.textarea {
  min-height: 150rpx;
  padding-top: 18rpx;
  line-height: 1.6;
}

.content-area {
  min-height: 320rpx;
}

.random-btn {
  width: 100%;
  margin: 16rpx 0 0;
}

.preview-image {
  width: 100%;
  height: 260rpx;
  margin-top: 16rpx;
  border-radius: 14rpx;
}

.save-btn {
  width: 100%;
  margin: 0;
}
</style>
