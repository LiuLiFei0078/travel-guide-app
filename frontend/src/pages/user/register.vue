<template>
  <view class="page">
    <view class="card auth-card">
      <view class="title">注册</view>
      <view class="muted intro">创建账号后即可保存你的收藏。</view>

      <view class="form-row">
        <view class="label">用户名</view>
        <input v-model="form.username" class="input" placeholder="请输入用户名" />
      </view>
      <view class="form-row">
        <view class="label">密码</view>
        <input v-model="form.password" class="input" password placeholder="请输入密码" />
      </view>
      <view class="form-row">
        <view class="label">昵称</view>
        <input v-model="form.nickname" class="input" placeholder="默认等于用户名" />
      </view>

      <button class="primary-btn block-btn" :loading="submitting" @click="submit">注册</button>
      <button class="outline-btn block-btn" @click="goLogin">已有账号，去登录</button>
    </view>
  </view>
</template>

<script>
import { register } from '../../api/user'
import { setCurrentUser } from '../../utils/auth'

export default {
  data() {
    return {
      submitting: false,
      form: {
        username: '',
        password: '',
        nickname: ''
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
        const user = await register({
          username: this.form.username.trim(),
          password: this.form.password,
          nickname: this.form.nickname.trim()
        })
        setCurrentUser(user)
        uni.showToast({ title: '注册成功', icon: 'none' })
        uni.switchTab({
          url: '/pages/home/index'
        })
      } catch (error) {
        console.error(error)
      } finally {
        this.submitting = false
      }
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
.auth-card {
  margin-top: 60rpx;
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
</style>
