<template>
  <view class="loading-state">
    <view class="loading-dot"></view>
    <text>{{ text }}</text>
  </view>
</template>

<script>
export default {
  name: 'LoadingState',
  props: {
    text: {
      type: String,
      default: '加载中...'
    }
  }
}
</script>

<style scoped>
.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
  min-height: 220rpx;
  color: #6f7a88;
  font-size: 26rpx;
}

.loading-dot {
  width: 22rpx;
  height: 22rpx;
  border: 4rpx solid #d5ddd9;
  border-top-color: #1f7a6b;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
