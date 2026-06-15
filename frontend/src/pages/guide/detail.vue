<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="guide">
      <view class="hero-image">
        <image v-if="guide.coverImage" class="image-fill" :src="guide.coverImage" mode="aspectFill" />
        <view v-else class="image-fill placeholder">暂无攻略封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ guide.title }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favored ? '取消收藏' : '收藏' }}</button>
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
      guide: null,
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
        this.guide = await getGuideDetail(this.id)
        this.favored = await checkFavorite({
          userId: USER_ID,
          targetId: this.id,
          targetType: 'guide'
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
            targetType: 'guide'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: USER_ID,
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
