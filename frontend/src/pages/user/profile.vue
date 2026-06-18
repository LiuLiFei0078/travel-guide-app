<template>
  <view class="page">
    <view v-if="!user" class="card empty-profile">
      <view class="avatar-placeholder">未</view>
      <view class="title">未登录</view>
      <view class="muted">登录后可以编辑个人资料。</view>
      <button class="primary-btn block-btn" @click="goLogin">去登录</button>
    </view>

    <view v-else class="card">
      <view class="profile-head">
        <view class="avatar-wrapper" @click="chooseAvatar">
          <image v-if="form.avatar" class="avatar-image" :src="resolveImageUrl(form.avatar)" mode="aspectFill" />
          <view v-else class="avatar-placeholder">{{ avatarText }}</view>
          <view class="avatar-upload-tip">点击上传</view>
        </view>
        <view>
          <view class="title">{{ form.nickname || user.username }}</view>
          <view class="muted">@{{ user.username }}</view>
        </view>
      </view>

      <view class="form-row">
        <view class="label">昵称</view>
        <input v-model="form.nickname" class="input" placeholder="请输入昵称" />
      </view>
      <view class="form-row">
        <view class="label">头像地址</view>
        <input v-model="form.avatar" class="input" placeholder="https://..." />
        <button class="outline-btn upload-btn" :loading="uploading" @click="chooseAvatar">{{ uploading ? '上传中...' : '上传图片' }}</button>
      </view>
      <view v-if="form.avatar" class="avatar-preview">
        <image class="preview-image" :src="resolveImageUrl(form.avatar)" mode="aspectFill" />
      </view>
      <view class="form-row">
        <view class="label">手机号</view>
        <input v-model="form.phone" class="input" placeholder="请输入手机号" />
      </view>

      <button class="primary-btn block-btn" :loading="saving" @click="saveProfile">保存资料</button>
      <button class="outline-btn block-btn" @click="logout">退出登录</button>
    </view>
  </view>
</template>

<script>
import { getUserDetail, updateUser } from '../../api/user'
import { clearCurrentUser, getCurrentUser, setCurrentUser } from '../../utils/auth'
import { resolveImageUrl } from '../../config'
import { uploadImage } from '../../utils/upload'

export default {
  data() {
    return {
      user: null,
      saving: false,
      uploading: false,
      form: {
        nickname: '',
        avatar: '',
        phone: ''
      }
    }
  },
  computed: {
    avatarText() {
      return (this.form.nickname || this.user?.username || '旅').slice(0, 1)
    }
  },
  onShow() {
    this.loadUser()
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
    resolveImageUrl,
    async loadUser() {
      const cachedUser = getCurrentUser()
      if (!cachedUser) {
        this.user = null
        return
      }

      try {
        const user = await getUserDetail(cachedUser.id)
        setCurrentUser(user)
        this.user = user
        this.form = {
          nickname: user.nickname || '',
          avatar: user.avatar || '',
          phone: user.phone || ''
        }
      } catch (error) {
        console.error(error)
        this.user = cachedUser
      }
    },
    chooseAvatar() {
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
              this.form.avatar = data.url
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
        },
        fail: () => {}
      })
    },
    async saveProfile() {
      if (!this.user) {
        return
      }

      this.saving = true
      try {
        const user = await updateUser(this.user.id, {
          nickname: this.form.nickname,
          avatar: this.form.avatar,
          phone: this.form.phone
        })
        setCurrentUser(user)
        this.user = user
        uni.showToast({ title: '已保存', icon: 'none' })
      } catch (error) {
        console.error(error)
      } finally {
        this.saving = false
      }
    },
    logout() {
      clearCurrentUser()
      this.user = null
      uni.showToast({ title: '已退出登录', icon: 'none' })
      uni.switchTab({
        url: '/pages/mine/index'
      })
    },
    goLogin() {
      uni.navigateTo({
        url: '/pages/user/login'
      })
    }
  }
}
</script>

<style scoped>
.empty-profile {
  text-align: center;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 22rpx;
}

.avatar-wrapper {
  position: relative;
  cursor: pointer;
}

.avatar-placeholder,
.avatar-image {
  width: 108rpx;
  height: 108rpx;
  border-radius: 50%;
}

.avatar-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 38rpx;
  font-weight: 700;
}

.avatar-upload-tip {
  position: absolute;
  bottom: -20rpx;
  left: 0;
  right: 0;
  text-align: center;
  font-size: 20rpx;
  color: #7d8794;
}

.form-row {
  margin-top: 28rpx;
}

.label {
  margin-bottom: 12rpx;
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.input {
  width: 100%;
  height: 82rpx;
  padding: 0 24rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 14rpx;
  background: #f8fafc;
  font-size: 28rpx;
}

.upload-btn {
  margin-top: 12rpx;
  min-height: 64rpx;
  font-size: 26rpx;
}

.avatar-preview {
  margin-top: 16rpx;
}

.preview-image {
  width: 160rpx;
  height: 160rpx;
  border-radius: 12rpx;
  background: #f3f4f6;
}

.block-btn {
  width: 100%;
  margin-top: 28rpx;
}
</style>
