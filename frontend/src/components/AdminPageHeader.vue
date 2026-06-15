<template>
  <view class="admin-header">
    <view class="header-content">
      <view class="admin-title">{{ title }}</view>
      <view v-if="desc" class="admin-desc">{{ desc }}</view>
    </view>
    <view class="header-actions">
      <button v-if="showRefresh" class="outline-btn action-btn refresh-btn" @click="handleRefresh">刷新</button>
      <button v-if="showBack" class="outline-btn action-btn" @click="handleBack">{{ backText }}</button>
    </view>
  </view>
</template>

<script>
export default {
  name: 'AdminPageHeader',
  props: {
    title: {
      type: String,
      required: true
    },
    desc: {
      type: String,
      default: ''
    },
    showBack: {
      type: Boolean,
      default: true
    },
    backText: {
      type: String,
      default: '返回'
    },
    showRefresh: {
      type: Boolean,
      default: false
    }
  },
  methods: {
    handleBack() {
      this.$emit('back')
      const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
      if (pages.length > 1) {
        uni.navigateBack()
        return
      }
      uni.switchTab({
        url: '/pages/mine/index'
      })
    },
    handleRefresh() {
      this.$emit('refresh')
    }
  }
}
</script>

<style scoped>
.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-bottom: 24rpx;
  padding: 28rpx;
  border-radius: 16rpx;
  background: #ffffff;
  box-shadow: 0 4rpx 16rpx rgba(35, 45, 65, 0.05);
}

.header-content {
  flex: 1;
  min-width: 0;
}

.admin-title {
  color: #151922;
  font-size: 36rpx;
  font-weight: 700;
}

.admin-desc {
  margin-top: 8rpx;
  color: #7d8794;
  font-size: 24rpx;
  line-height: 1.5;
}

.header-actions {
  display: flex;
  gap: 12rpx;
}

.action-btn {
  flex: 0 0 auto;
  min-height: 64rpx;
  padding: 0 24rpx;
  font-size: 26rpx;
}

.refresh-btn {
  border-color: #1f7a6b;
  color: #1f7a6b;
}
</style>