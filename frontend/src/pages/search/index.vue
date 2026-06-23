<template>
  <view class="page">
    <view class="search-panel">
      <input
        v-model="keyword"
        class="search-input"
        confirm-type="search"
        placeholder="搜索北京、故宫、两日游..."
        @confirm="doSearch"
      />
      <button class="primary-btn search-btn" @click="doSearch">搜索</button>
    </view>

    <LoadingState v-if="loading" />
    <view v-else>
      <EmptyState v-if="searched && !hasResult" text="暂无搜索结果" />

      <view v-if="result.cities && result.cities.length">
        <SectionTitle title="城市" />
        <TravelCard
          v-for="city in result.cities"
          :key="`city-${city.id}`"
          :title="city.name"
          :image="city.coverImage"
          :desc="city.description"
          tag="城市"
          @click="goPage(`/pages/city/detail?id=${city.id}`)"
        />
      </view>

      <view v-if="result.spots && result.spots.length">
        <SectionTitle title="景点" />
        <TravelCard
          v-for="spot in result.spots"
          :key="`spot-${spot.id}`"
          :title="spot.name"
          :image="spot.coverImage"
          :desc="spot.description || spot.address"
          :tag="spot.ticketPrice || '景点'"
          @click="goPage(`/pages/spot/detail?id=${spot.id}`)"
        />
      </view>

      <view v-if="result.guides && result.guides.length">
        <SectionTitle title="攻略" />
        <TravelCard
          v-for="guide in result.guides"
          :key="`guide-${guide.id}`"
          :title="guide.title"
          :image="guide.coverImage"
          :desc="guide.summary"
          :tag="guide.tags"
          @click="goPage(`/pages/guide/detail?id=${guide.id}`)"
        />
      </view>

      <view v-if="result.routes && result.routes.length">
        <SectionTitle title="路线" />
        <TravelCard
          v-for="route in result.routes"
          :key="`route-${route.id}`"
          :title="route.title"
          :image="route.coverImage"
          :desc="route.summary"
          :tag="route.days ? `${route.days}天` : '路线'"
          @click="goPage(`/pages/route/detail?id=${route.id}`)"
        />
      </view>
    </view>
  </view>
</template>

<script>
import { searchTravel } from '../../api/search'
import { recordUserBehavior } from '../../api/userBehavior'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import TravelCard from '../../components/TravelCard.vue'
import { getCurrentUserId } from '../../utils/auth'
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
      keyword: '',
      loading: false,
      searched: false,
      result: {
        cities: [],
        spots: [],
        guides: [],
        routes: []
      }
    }
  },
  computed: {
    hasResult() {
      return ['cities', 'spots', 'guides', 'routes'].some((key) => (this.result[key] || []).length)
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
    async doSearch() {
      const keyword = this.keyword.trim()
      if (!keyword) {
        uni.showToast({
          title: '请输入搜索关键词',
          icon: 'none'
        })
        return
      }
      this.loading = true
      this.searched = true
      try {
        this.result = await searchTravel({
          keyword,
          type: 'all',
          limit: 10
        })
        this.recordSearchBehavior(keyword)
      } catch (error) {
        console.error(error)
        this.result = {
          cities: [],
          spots: [],
          guides: [],
          routes: []
        }
      } finally {
        this.loading = false
      }
    },
    recordSearchBehavior(keyword) {
      const userId = getCurrentUserId()
      if (!userId) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType: 'SEARCH',
        targetType: 'KEYWORD',
        keyword,
        score: 2
      }).catch(() => {})
    },
    goPage(url) {
      safeNavigateTo(url)
    }
  }
}
</script>

<style scoped>
.search-panel {
  display: flex;
  gap: 16rpx;
  margin-bottom: 20rpx;
}

.search-input {
  flex: 1;
  height: 76rpx;
  padding: 0 24rpx;
  border-radius: 999rpx;
  background: #ffffff;
  color: #20242c;
  font-size: 28rpx;
}

.search-btn {
  flex: 0 0 150rpx;
}
</style>
