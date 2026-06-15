<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="spot">
      <view class="hero-image">
        <image v-if="spot.coverImage" class="image-fill" :src="spot.coverImage" mode="aspectFill" />
        <view v-else class="image-fill placeholder">暂无景点封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ spot.name }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favored ? '取消收藏' : '收藏' }}</button>
        </view>
        <view class="meta-row">
          <text v-if="spot.ticketPrice" class="tag">{{ spot.ticketPrice }}</text>
          <text v-if="spot.openTime" class="tag">{{ spot.openTime }}</text>
        </view>
        <view class="info muted">地址：{{ spot.address || '暂无' }}</view>
        <view class="info muted">经纬度：{{ spot.latitude || '-' }}，{{ spot.longitude || '-' }}</view>
      </view>
      <view class="card">
        <view class="sub-title">景点介绍</view>
        <view class="muted content-text">{{ spot.description || '暂无介绍' }}</view>
      </view>
      <view class="card">
        <view class="sub-title">游玩提示</view>
        <view class="muted content-text">{{ spot.tips || '暂无提示' }}</view>
      </view>
    </view>
    <EmptyState v-else text="景点不存在" />
  </view>
</template>

<script>
import { getSpotDetail } from '../../api/spot'
import { addFavorite, checkFavorite, removeFavorite } from '../../api/favorite'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'

const USER_ID = 1

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      id: '',
      loading: true,
      spot: null,
      favored: false
    }
  },
  onLoad(options) {
    this.id = options.id
    this.loadDetail()
  },
  methods: {
    async loadDetail() {
      this.loading = true
      try {
        this.spot = await getSpotDetail(this.id)
        this.favored = await checkFavorite({
          userId: USER_ID,
          targetId: this.id,
          targetType: 'spot'
        })
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    async toggleFavorite() {
      try {
        if (this.favored) {
          await removeFavorite({
            userId: USER_ID,
            targetId: this.id,
            targetType: 'spot'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: USER_ID,
          targetId: this.id,
          targetType: 'spot'
        })
        this.favored = true
        uni.showToast({ title: '已收藏', icon: 'none' })
      } catch (error) {
        console.error(error)
      }
    }
  }
}
</script>

<style scoped>
.detail-head {
  display: flex;
  gap: 20rpx;
  align-items: flex-start;
  justify-content: space-between;
}

.head-title {
  flex: 1;
}

.favorite-btn {
  flex: 0 0 auto;
}

.info {
  margin-top: 14rpx;
}

.content-text {
  margin-top: 16rpx;
}
</style>
