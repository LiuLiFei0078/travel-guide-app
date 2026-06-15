<template>
  <view class="section-title">
    <text class="section-name">{{ title }}</text>
    <text v-if="moreText" class="section-more" @click="$emit('more')">{{ moreText }}</text>
  </view>
</template>

<script>
export default {
  name: 'SectionTitle',
  props: {
    title: {
      type: String,
      required: true
    },
    moreText: {
      type: String,
      default: ''
    }
  },
  emits: ['more']
}
</script>

<style scoped>
.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 32rpx 0 18rpx;
}

.section-name {
  color: #151922;
  font-size: 34rpx;
  font-weight: 700;
}

.section-more {
  color: #1f7a6b;
  font-size: 26rpx;
}
</style>
