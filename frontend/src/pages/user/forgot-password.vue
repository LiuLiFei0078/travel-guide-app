<template>
  <view class="page">
    <view class="card auth-card">
      <view class="title">找回密码</view>
      <view class="muted intro">请输入绑定的手机号，系统会将密码重置为 123456</view>

      <view class="form-row">
        <view class="label">手机号</view>
        <input v-model="form.phone" class="input" type="number" maxlength="11" placeholder="请输入手机号" />
      </view>

      <button class="primary-btn block-btn" :loading="submitting" @click="submit">重置密码</button>
      <button class="outline-btn block-btn" @click="goLogin">返回登录</button>
    </view>
  </view>
</template>

<script>
import { resetPasswordByPhone } from '../../api/user'

export default {
  data() {
    return {
      submitting: false,
      form: {
        phone: ''
      }
    }
  },
  methods: {
    async submit() {
      if (!this.form.phone.trim()) {
        uni.showToast({ title: '请输入手机号', icon: 'none' })
        return
      }
      if (!/^1[3-9]\d{9}$/.test(this.form.phone.trim())) {
        uni.showToast({ title: '手机号格式不正确', icon: 'none' })
        return
      }

      this.submitting = true
      try {
        const phone = this.form.phone.trim()
        console.log('[忘记密码] 调用 resetPasswordByPhone, phone:', phone)
        await resetPasswordByPhone({ phone })
        uni.showToast({ title: '密码已重置为 123456', icon: 'success' })
        setTimeout(() => {
          uni.navigateTo({ url: '/pages/user/login' })
        }, 1500)
      } catch (error) {
        console.error(error)
      } finally {
        this.submitting = false
      }
    },
    goLogin() {
      uni.navigateTo({ url: '/pages/user/login' })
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
</style>
