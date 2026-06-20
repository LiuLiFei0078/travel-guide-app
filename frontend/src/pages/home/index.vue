<template>
  <view class="page home-page">
    <view class="home-head">
      <text class="eyebrow">Travel Guide</text>
      <text class="title">发现旅行灵感</text>
      <view class="search-box" @click="goSearch">搜索城市、景点、攻略或路线</view>
    </view>

    <LoadingState v-if="loading" />
    <view v-else>
      <view v-if="error" class="card error-card">
        <text>{{ error }}</text>
        <button class="primary-btn retry-btn" @click="loadHome">重新加载</button>
      </view>

      <swiper v-if="banners.length" class="banner-swiper" circular autoplay indicator-dots>
        <swiper-item v-for="banner in banners" :key="banner.id">
          <view class="banner-item">
            <image v-if="getBannerImage(banner)" class="banner-image" :src="getBannerImage(banner)" mode="aspectFill" />
            <view v-else class="banner-placeholder">旅行推荐</view>
            <view class="banner-title">{{ banner.title || '旅行推荐' }}</view>
          </view>
        </swiper-item>
      </swiper>
      <view v-else class="banner-placeholder large">暂无轮播图</view>

      <view class="planner-entry card" @click="goPage('/pages/planner/index')">
        <view>
          <view class="planner-title">智能行程规划</view>
          <view class="planner-desc">选择城市和天数，快速生成旅行路线</view>
        </view>
        <view class="planner-action">开始</view>
      </view>

      <view class="planner-entry card" @click="goPage('/pages/note/list')">
        <view>
          <view class="planner-title">用户游记</view>
          <view class="planner-desc">查看旅行者分享的真实攻略与游记</view>
        </view>
        <view class="planner-action">查看</view>
      </view>

      <SectionTitle title="热门城市" more-text="更多" @more="goPage('/pages/city/list')" />
      <view v-if="hotCities.length" class="city-grid">
        <view v-for="city in hotCities" :key="city.id" class="city-card" @click="goPage(`/pages/city/detail?id=${city.id}`)">
          <image v-if="getCityImage(city)" class="city-image" :src="getCityImage(city)" mode="aspectFill" />
          <view v-else class="city-placeholder">{{ city.name }}</view>
          <text class="city-name">{{ city.name }}</text>
        </view>
      </view>
      <EmptyState v-else text="暂无热门城市" />

      <SectionTitle title="推荐景点" more-text="更多" @more="goPage('/pages/spot/list')" />
      <TravelCard
        v-for="spot in recommendSpots"
        :key="spot.id"
        :title="spot.name"
        :image="spot.coverImage"
        :desc="spot.description || spot.address"
        :tag="spot.ticketPrice || '景点'"
        @click="goPage(`/pages/spot/detail?id=${spot.id}`)"
      />
      <EmptyState v-if="!recommendSpots.length" text="暂无推荐景点" />

      <SectionTitle title="推荐攻略" more-text="更多" @more="goPage('/pages/guide/list')" />
      <TravelCard
        v-for="guide in recommendGuides"
        :key="guide.id"
        :title="guide.title"
        :image="guide.coverImage"
        :desc="guide.summary"
        :tag="guide.tags"
        @click="goPage(`/pages/guide/detail?id=${guide.id}`)"
      />
      <EmptyState v-if="!recommendGuides.length" text="暂无推荐攻略" />

      <SectionTitle title="推荐路线" more-text="更多" @more="goPage('/pages/route/list')" />
      <TravelCard
        v-for="route in recommendRoutes"
        :key="route.id"
        :title="route.title"
        :image="route.coverImage"
        :desc="route.summary"
        :tag="route.days ? `${route.days}天` : '路线'"
        @click="goPage(`/pages/route/detail?id=${route.id}`)"
      />
      <EmptyState v-if="!recommendRoutes.length" text="暂无推荐路线" />
    </view>
  </view>
</template>

<script>
import { getHome } from '../../api/home'
import { resolveImageUrl } from '../../config'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import TravelCard from '../../components/TravelCard.vue'
import { safeNavigateTo } from '../../utils/navigation'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle,
    TravelCard
  },
  data() {
    return {
      loading: true,
      error: '',
      home: {}
    }
  },
  computed: {
    banners() {
      return this.home.banners || []
    },
    hotCities() {
      return this.home.hotCities || []
    },
    recommendSpots() {
      return this.home.recommendSpots || []
    },
    recommendGuides() {
      return this.home.recommendGuides || []
    },
    recommendRoutes() {
      return this.home.recommendRoutes || []
    }
  },
  onLoad() {
    this.loadHome()
  },
  onPullDownRefresh() {
    this.loadHome().finally(() => uni.stopPullDownRefresh())
  },
  methods: {
    getBannerImage(banner) {
      return resolveImageUrl(banner.imageUrl || banner.image_url || banner.image || '')
    },
    getCityImage(city) {
      return resolveImageUrl(city.coverImage || city.cover_image || city.image || '')
    },
    async loadHome() {
      this.loading = true
      this.error = ''
      try {
        this.home = await getHome()
      } catch (error) {
        console.error(error)
        this.error = '首页数据加载失败'
      } finally {
        this.loading = false
      }
    },
    goSearch() {
      uni.switchTab({
        url: '/pages/search/index'
      })
    },
    goPage(url) {
      safeNavigateTo(url)
    }
  }
}
</script>

<style scoped>
.home-head {
  padding: 18rpx 4rpx 8rpx;
}

.eyebrow {
  display: block;
  margin-bottom: 8rpx;
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.search-box {
  margin-top: 24rpx;
  padding: 22rpx 26rpx;
  border-radius: 999rpx;
  color: #8a94a3;
  background: #ffffff;
  font-size: 27rpx;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.banner-swiper {
  height: 320rpx;
  margin-top: 26rpx;
  border-radius: 18rpx;
  overflow: hidden;
}

.banner-item {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  border-radius: 18rpx;
  background: #dfe5ec;
}

.banner-image,
.banner-placeholder {
  width: 100%;
  height: 100%;
}

.banner-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #738091;
  background: #dfe5ec;
}

.banner-placeholder.large {
  height: 280rpx;
  margin-top: 26rpx;
  border-radius: 18rpx;
}

.banner-title {
  position: absolute;
  left: 24rpx;
  bottom: 24rpx;
  right: 24rpx;
  color: #ffffff;
  font-size: 34rpx;
  font-weight: 700;
  text-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.35);
}

.planner-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  margin-top: 24rpx;
}

.planner-title {
  color: #151922;
  font-size: 30rpx;
  font-weight: 700;
}

.planner-desc {
  margin-top: 8rpx;
  color: #7d8794;
  font-size: 25rpx;
  line-height: 1.5;
}

.planner-action {
  flex: 0 0 auto;
  padding: 12rpx 22rpx;
  border-radius: 999rpx;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.city-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18rpx;
}

.city-card {
  overflow: hidden;
  border-radius: 16rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.city-image,
.city-placeholder {
  width: 100%;
  height: 150rpx;
}

.city-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #738091;
  background: #dfe5ec;
}

.city-name {
  display: block;
  padding: 18rpx;
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.error-card {
  color: #a43f3f;
}

.retry-btn {
  margin-top: 18rpx;
}
</style>
