<template>
  <view class="page">
    <view class="card auth-card">
      <view class="title">管理员登录</view>
      <view class="muted intro">仅管理员账号可进入后台管理端。</view>

      <view class="form-row">
        <view class="label">用户名</view>
        <input v-model="form.username" class="input" placeholder="请输入管理员用户名" />
      </view>
      <view class="form-row">
        <view class="label">密码</view>
        <input v-model="form.password" class="input" password placeholder="请输入密码" />
      </view>

      <button class="primary-btn block-btn" :loading="submitting" @click="submit">管理员登录</button>
      <button class="outline-btn block-btn" @click="goUserLogin">返回普通登录</button>
      <button class="outline-btn block-btn" @click="goHome">返回首页</button>
    </view>
  </view>
</template>

<script>
import { login } from '../../api/user'
import { clearCurrentUser, setCurrentUser } from '../../utils/auth'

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
        if (user.role !== 'admin') {
          clearCurrentUser()
          uni.showToast({ title: '无管理员权限', icon: 'none' })
          return
        }

        setCurrentUser(user)
        uni.showToast({ title: '管理员登录成功', icon: 'none' })
        uni.redirectTo({
          url: '/pages/admin/index'
        })
      } catch (error) {
        console.error(error)
      } finally {
        this.submitting = false
      }
    },
    goUserLogin() {
      uni.navigateTo({
        url: '/pages/user/login'
      })
    },
    goHome() {
      uni.switchTab({
        url: '/pages/home/index'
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
</style>
