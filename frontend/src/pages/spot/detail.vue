<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="spot">
      <view class="hero-image">
        <image v-if="getSpotImage()" class="image-fill" :src="getSpotImage()" mode="aspectFill" @click="handlePreviewImage(getSpotImage())" />
        <view v-else class="image-fill placeholder">暂无景点封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ spot.name }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favoriteButtonText }}</button>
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
import { recordUserBehavior } from '../../api/userBehavior'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { getCurrentUserId } from '../../utils/auth'
import { resolveImageUrl } from '../../config'
import { safeNavigateTo } from '../../utils/navigation'
import { previewImage } from '../../utils/imagePreview'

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
      favored: false,
      currentUserId: null
    }
  },
  computed: {
    favoriteButtonText() {
      if (!this.currentUserId) {
        return '登录后收藏'
      }
      return this.favored ? '取消收藏' : '收藏'
    }
  },
  onLoad(options) {
    this.id = options.id
    this.loadDetail()
  },
  onShow() {
    this.currentUserId = getCurrentUserId()
    if (this.spot) {
      this.loadFavoriteStatus()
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
    getSpotImage() {
      const image = this.spot?.coverImage || this.spot?.cover_image || this.spot?.image || this.spot?.imageUrl || this.spot?.cover || ''
      return resolveImageUrl(image)
    },
    handlePreviewImage(url) {
      previewImage(url)
    },
    async loadDetail() {
      this.loading = true
      try {
        this.spot = await getSpotDetail(this.id)
        this.recordSpotBehavior('VIEW', 1)
        await this.loadFavoriteStatus()
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    async loadFavoriteStatus() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        this.favored = false
        return
      }

      this.favored = await checkFavorite({
        userId: this.currentUserId,
        targetId: this.id,
        targetType: 'spot'
      })
    },
    async toggleFavorite() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        safeNavigateTo('/pages/user/login')
        return
      }

      try {
        if (this.favored) {
          await removeFavorite({
            userId: this.currentUserId,
            targetId: this.id,
            targetType: 'spot'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: this.currentUserId,
          targetId: this.id,
          targetType: 'spot'
        })
        this.recordSpotBehavior('FAVORITE', 3)
        this.favored = true
        uni.showToast({ title: '已收藏', icon: 'none' })
      } catch (error) {
        console.error(error)
      }
    },
    recordSpotBehavior(behaviorType, score) {
      const userId = getCurrentUserId()
      if (!userId || !this.spot) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType,
        targetType: 'SPOT',
        targetId: this.spot.id || this.id,
        cityId: this.spot.cityId || null,
        score
      }).catch(() => {})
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
