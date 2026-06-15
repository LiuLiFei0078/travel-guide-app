<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="route">
      <view class="hero-image">
        <image v-if="route.coverImage" class="image-fill" :src="route.coverImage" mode="aspectFill" />
        <view v-else class="image-fill placeholder">暂无路线封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ route.title }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favored ? '取消收藏' : '收藏' }}</button>
        </view>
        <view class="muted summary">{{ route.summary || '暂无摘要' }}</view>
        <view class="meta-row">
          <text class="tag">{{ route.days || 1 }}天</text>
        </view>
      </view>

      <SectionTitle title="路线明细" />
      <view v-if="groupedDetails.length">
        <view v-for="group in groupedDetails" :key="group.dayNo" class="card day-card">
          <view class="sub-title">第 {{ group.dayNo }} 天</view>
          <view v-for="detail in group.items" :key="detail.id" class="route-node">
            <view class="node-title">{{ detail.title || '路线节点' }}</view>
            <view class="muted">{{ detail.description || '暂无说明' }}</view>
            <view v-if="detail.spotId" class="node-spot">景点 ID：{{ detail.spotId }}</view>
          </view>
        </view>
      </view>
      <EmptyState v-else text="暂无路线明细" />
    </view>
    <EmptyState v-else text="路线不存在" />
  </view>
</template>

<script>
import { getRouteDetail } from '../../api/route'
import { addFavorite, checkFavorite, removeFavorite } from '../../api/favorite'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'

const USER_ID = 1

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle
  },
  data() {
    return {
      id: '',
      loading: true,
      route: null,
      details: [],
      favored: false
    }
  },
  computed: {
    groupedDetails() {
      const groups = new Map()
      this.details.forEach((item) => {
        const dayNo = item.dayNo || 1
        if (!groups.has(dayNo)) {
          groups.set(dayNo, [])
        }
        groups.get(dayNo).push(item)
      })
      return Array.from(groups.keys())
        .sort((a, b) => a - b)
        .map((dayNo) => ({
          dayNo,
          items: groups.get(dayNo)
        }))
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
        const data = await getRouteDetail(this.id)
        this.route = data.route
        this.details = data.details || []
        this.favored = await checkFavorite({
          userId: USER_ID,
          targetId: this.id,
          targetType: 'route'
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
            targetType: 'route'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: USER_ID,
          targetId: this.id,
          targetType: 'route'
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

.summary {
  margin-top: 16rpx;
}

.favorite-btn {
  flex: 0 0 auto;
}

.route-node {
  margin-top: 22rpx;
  padding-top: 22rpx;
  border-top: 1rpx solid #eef1f4;
}

.node-title {
  margin-bottom: 8rpx;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.node-spot {
  margin-top: 8rpx;
  color: #1f7a6b;
  font-size: 24rpx;
}
</style>
