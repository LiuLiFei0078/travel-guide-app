<template>
  <view class="empty-state">
    <view class="empty-icon">—</view>
    <text class="empty-text">{{ text }}</text>
  </view>
</template>

<script>
export default {
  name: 'EmptyState',
  props: {
    text: {
      type: String,
      default: '暂无数据'
    }
  }
}
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 220rpx;
  color: #8a94a3;
}

.empty-icon {
  width: 72rpx;
  height: 72rpx;
  margin-bottom: 12rpx;
  border-radius: 50%;
  text-align: center;
  line-height: 66rpx;
  background: #e7ebf0;
  color: #9aa3af;
  font-size: 42rpx;
}

.empty-text {
  font-size: 26rpx;
}
</style>
