<template>
  <view class="page">
    <view class="card profile-card">
      <view class="avatar">旅</view>
      <view>
        <view class="title">旅行者</view>
        <view class="muted">userId：1</view>
      </view>
    </view>

    <SectionTitle title="我的收藏" />
    <LoadingState v-if="loading" />
    <view v-else>
      <view v-for="item in favorites" :key="item.id" class="card favorite-card">
        <view class="sub-title">{{ typeText(item.targetType) }} #{{ item.targetId }}</view>
        <view class="muted">收藏时间：{{ item.createdTime || '暂无' }}</view>
      </view>
      <EmptyState v-if="!favorites.length" text="暂无收藏" />
    </view>
  </view>
</template>

<script>
import { getFavorites } from '../../api/favorite'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle
  },
  data() {
    return {
      loading: false,
      favorites: []
    }
  },
  onShow() {
    this.loadFavorites()
  },
  methods: {
    async loadFavorites() {
      this.loading = true
      try {
        const data = await getFavorites({
          userId: 1,
          page: 1,
          size: 20
        })
        this.favorites = data.records || []
      } catch (error) {
        console.error(error)
        this.favorites = []
      } finally {
        this.loading = false
      }
    },
    typeText(type) {
      const map = {
        spot: '景点',
        guide: '攻略',
        route: '路线'
      }
      return map[type] || type || '收藏'
    }
  }
}
</script>

<style scoped>
.profile-card {
  display: flex;
  align-items: center;
  gap: 22rpx;
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 36rpx;
  font-weight: 700;
}

.favorite-card {
  margin-bottom: 18rpx;
}
</style>
