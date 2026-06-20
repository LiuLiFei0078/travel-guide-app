<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="guide">
      <view class="hero-image">
        <image v-if="getGuideCoverImage()" class="image-fill" :src="getGuideCoverImage()" mode="aspectFill" />
        <view v-else class="image-fill placeholder">暂无攻略封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ guide.title }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favoriteButtonText }}</button>
        </view>
        <view class="muted summary">{{ guide.summary || '暂无摘要' }}</view>
        <view class="meta-row">
          <text v-if="guide.tags" class="tag">{{ guide.tags }}</text>
          <text class="tag">浏览 {{ guide.viewCount || 0 }}</text>
        </view>
      </view>
      <view class="card">
        <view class="sub-title">正文内容</view>
        <view class="muted content-text">{{ guide.content || '暂无正文' }}</view>
      </view>
    </view>
    <EmptyState v-else text="攻略不存在" />
  </view>
</template>

<script>
import { getGuideDetail } from '../../api/guide'
import { addFavorite, checkFavorite, removeFavorite } from '../../api/favorite'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { resolveImageUrl } from '../../config'
import { getCurrentUserId } from '../../utils/auth'

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      id: '',
      loading: true,
      guide: null,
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
    if (this.guide) {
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
    getGuideCoverImage() {
      const image = this.guide?.coverImage || this.guide?.cover_image || this.guide?.imageUrl || this.guide?.image || ''
      return resolveImageUrl(image)
    },
    async loadDetail() {
      this.loading = true
      try {
        this.guide = await getGuideDetail(this.id)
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
        targetType: 'guide'
      })
    },
    async toggleFavorite() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        uni.navigateTo({
          url: '/pages/user/login'
        })
        return
      }

      try {
        if (this.favored) {
          await removeFavorite({
            userId: this.currentUserId,
            targetId: this.id,
            targetType: 'guide'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: this.currentUserId,
          targetId: this.id,
          targetType: 'guide'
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

.summary,
.content-text {
  margin-top: 16rpx;
}

.favorite-btn {
  flex: 0 0 auto;
}
</style>
