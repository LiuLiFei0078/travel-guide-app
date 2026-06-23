<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="city">
      <view class="hero-image">
        <image v-if="getCityCover()" class="image-fill" :src="getCityCover()" mode="aspectFill" @click="handlePreviewImage(getCityCover())" />
        <view v-else class="image-fill placeholder">暂无城市封面</view>
      </view>
      <view class="card detail-card">
        <view class="title">{{ city.name }}</view>
        <view class="muted detail-desc">{{ city.description || '暂无简介' }}</view>
      </view>

      <SectionTitle title="推荐景点" more-text="更多" @more="goPage(`/pages/spot/list?cityId=${city.id}`)" />
      <TravelCard
        v-for="spot in spots"
        :key="spot.id"
        :title="spot.name"
        :image="spot.coverImage"
        :desc="spot.description || spot.address"
        :tag="spot.ticketPrice || '景点'"
        @click="goPage(`/pages/spot/detail?id=${spot.id}`)"
      />
      <EmptyState v-if="!spots.length" text="暂无景点" />

      <SectionTitle title="城市攻略" more-text="更多" @more="goPage(`/pages/guide/list?cityId=${city.id}`)" />
      <TravelCard
        v-for="guide in guides"
        :key="guide.id"
        :title="guide.title"
        :image="guide.coverImage"
        :desc="guide.summary"
        :tag="guide.tags"
        @click="goPage(`/pages/guide/detail?id=${guide.id}`)"
      />
      <EmptyState v-if="!guides.length" text="暂无攻略" />

      <SectionTitle title="城市路线" more-text="更多" @more="goPage(`/pages/route/list?cityId=${city.id}`)" />
      <TravelCard
        v-for="route in routes"
        :key="route.id"
        :title="route.title"
        :image="route.coverImage"
        :desc="route.summary"
        :tag="route.days ? `${route.days}天` : '路线'"
        @click="goPage(`/pages/route/detail?id=${route.id}`)"
      />
      <EmptyState v-if="!routes.length" text="暂无路线" />
    </view>
    <EmptyState v-else text="城市不存在" />
  </view>
</template>

<script>
import { getCityDetail } from '../../api/city'
import { getSpots } from '../../api/spot'
import { getGuides } from '../../api/guide'
import { getRoutes } from '../../api/route'
import { recordUserBehavior } from '../../api/userBehavior'
import { resolveImageUrl } from '../../config'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import TravelCard from '../../components/TravelCard.vue'
import { getCurrentUserId } from '../../utils/auth'
import { safeNavigateTo } from '../../utils/navigation'
import { previewImage } from '../../utils/imagePreview'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle,
    TravelCard
  },
  data() {
    return {
      id: '',
      loading: true,
      city: null,
      spots: [],
      guides: [],
      routes: []
    }
  },
  onLoad(options) {
    this.id = options.id
    this.loadDetail()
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
    getCityCover() {
      if (!this.city) return ''
      const image = this.city.coverImage || this.city.cover_image || this.city.image || this.city.imageUrl || ''
      return resolveImageUrl(image)
    },
    handlePreviewImage(url) {
      previewImage(url)
    },
    async loadDetail() {
      this.loading = true
      try {
        const [city, spots, guides, routes] = await Promise.all([
          getCityDetail(this.id),
          getSpots({ cityId: this.id, page: 1, size: 5, status: 1 }),
          getGuides({ cityId: this.id, page: 1, size: 5, status: 1 }),
          getRoutes({ cityId: this.id, page: 1, size: 5, status: 1 })
        ])
        this.city = city
        this.spots = spots.records || []
        this.guides = guides.records || []
        this.routes = routes.records || []
        this.recordCityView()
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    recordCityView() {
      const userId = getCurrentUserId()
      if (!userId || !this.city) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType: 'VIEW',
        targetType: 'CITY',
        targetId: this.city.id || this.id,
        cityId: this.city.id || this.id,
        score: 1
      }).catch(() => {})
    },
    goPage(url) {
      safeNavigateTo(url)
    }
  }
}
</script>

<style scoped>
.detail-card {
  margin-top: 24rpx;
}

.detail-desc {
  margin-top: 16rpx;
}
</style>
