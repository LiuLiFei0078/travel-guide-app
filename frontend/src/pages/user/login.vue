<template>
  <view class="page">
    <view class="card auth-card">
      <view class="title">登录</view>
      <view class="muted intro">登录后可以收藏景点、攻略和路线。</view>

      <view class="form-row">
        <view class="label">用户名</view>
        <input v-model="form.username" class="input" placeholder="请输入用户名" />
      </view>
      <view class="form-row">
        <view class="label">密码</view>
        <input v-model="form.password" class="input" password placeholder="请输入密码" />
      </view>

      <button class="primary-btn block-btn" :loading="submitting" @click="submit">登录</button>
      <button class="outline-btn block-btn" @click="goRegister">注册新账号</button>
      <view class="forgot-link">
        <text class="link-text" @click="goForgotPassword">忘记密码？</text>
      </view>
    </view>
  </view>
</template>

<script>
import { login } from '../../api/user'
import { setCurrentUser } from '../../utils/auth'

export default {
  data() {
    return {
      submitting: false,
      form: {
        username: '',
        password: ''
      }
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
    async submit() {
      if (!this.form.username.trim()) {
        uni.showToast({ title: '请输入用户名', icon: 'none' })
        return
      }
      if (!this.form.password) {
        uni.showToast({ title: '请输入密码', icon: 'none' })
        return
      }

      this.submitting = true
      try {
        const user = await login({
          username: this.form.username.trim(),
          password: this.form.password
        })
        setCurrentUser(user)
        uni.showToast({ title: '登录成功', icon: 'none' })
        this.backOrHome()
      } catch (error) {
        console.error(error)
      } finally {
        this.submitting = false
      }
    },
    goRegister() {
      uni.navigateTo({
        url: '/pages/user/register'
      })
    },
    goForgotPassword() {
      uni.navigateTo({
        url: '/pages/user/forgot-password'
      })
    },
    backOrHome() {
      const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
      if (pages.length > 1) {
        uni.navigateBack()
        return
      }
      uni.switchTab({
        url: '/pages/home/index'
      })
    }
  }
}
</script>

<style scoped>
.auth-card {
  margin-top: 80rpx;
}

.intro {
  margin-top: 12rpx;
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

.block-btn {
  width: 100%;
  margin-top: 28rpx;
}

.forgot-link {
  margin-top: 24rpx;
  text-align: center;
}

.link-text {
  color: #1f7a6b;
  font-size: 26rpx;
}
</style>
