<template>
  <view class="travel-card" @click="$emit('click')">
    <view class="cover">
      <image v-if="image && !broken" class="cover-image" :src="resolvedImage" mode="aspectFill" @error="broken = true" />
      <view v-else class="cover-placeholder">暂无图片</view>
    </view>
    <view class="card-body">
      <view class="card-title line-clamp">{{ title || '未命名' }}</view>
      <view v-if="desc" class="card-desc line-clamp">{{ desc }}</view>
      <view v-if="tag" class="card-tag">{{ tag }}</view>
    </view>
  </view>
</template>

<script>
import { resolveImageUrl } from '../config'

export default {
  name: 'TravelCard',
  props: {
    title: {
      type: String,
      default: ''
    },
    image: {
      type: String,
      default: ''
    },
    desc: {
      type: String,
      default: ''
    },
    tag: {
      type: String,
      default: ''
    }
  },
  emits: ['click'],
  data() {
    return {
      broken: false
    }
  },
  computed: {
    resolvedImage() {
      return resolveImageUrl(this.image)
    }
  },
  watch: {
    image() {
      this.broken = false
    }
  }
}
</script>

<style scoped>
.travel-card {
  display: flex;
  gap: 20rpx;
  margin-bottom: 20rpx;
  padding: 18rpx;
  border-radius: 16rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.cover {
  flex: 0 0 190rpx;
  width: 190rpx;
  height: 142rpx;
  overflow: hidden;
  border-radius: 12rpx;
  background: #e6ebf1;
}

.cover-image,
.cover-placeholder {
  width: 100%;
  height: 100%;
}

.cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #8a94a3;
  font-size: 24rpx;
}

.card-body {
  min-width: 0;
  flex: 1;
}

.card-title {
  color: #151922;
  font-size: 30rpx;
  font-weight: 700;
  line-height: 1.35;
}

.card-desc {
  margin-top: 10rpx;
  color: #6f7a88;
  font-size: 25rpx;
  line-height: 1.5;
}

.card-tag {
  display: inline-block;
  margin-top: 12rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  color: #456156;
  background: #e7f3ee;
  font-size: 23rpx;
}
</style>
