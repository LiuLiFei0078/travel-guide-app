<template>
  <view class="page">
    <view class="title page-title">景点推荐</view>
    <LoadingState v-if="loading && !spots.length" />
    <view v-else>
      <TravelCard
        v-for="spot in spots"
        :key="spot.id"
        :title="spot.name"
        :image="spot.coverImage"
        :desc="spot.description || spot.address"
        :tag="spot.ticketPrice || spot.openTime || '景点'"
        @click="goDetail(spot.id)"
      />
      <EmptyState v-if="!spots.length" text="暂无景点" />
      <view v-if="loading && spots.length" class="load-more">加载中...</view>
      <view v-if="!hasMore && spots.length" class="load-more">已加载全部</view>
    </view>
  </view>
</template>

<script>
import { getSpots } from '../../api/spot'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import TravelCard from '../../components/TravelCard.vue'
import { safeNavigateTo } from '../../utils/navigation'

export default {
  components: {
    EmptyState,
    LoadingState,
    TravelCard
  },
  data() {
    return {
      cityId: '',
      keyword: '',
      page: 1,
      size: 10,
      total: 0,
      loading: false,
      spots: []
    }
  },
  computed: {
    hasMore() {
      return this.spots.length < this.total
    }
  },
  onLoad(options) {
    this.cityId = options.cityId || ''
    this.keyword = options.keyword || ''
    this.loadSpots(true)
  },
  onReachBottom() {
    if (!this.loading && this.hasMore) {
      this.page += 1
      this.loadSpots()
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
    async loadSpots(reset = false) {
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const data = await getSpots({
          page: this.page,
          size: this.size,
          cityId: this.cityId || undefined,
          keyword: this.keyword || undefined,
          status: 1
        })
        const records = data.records || []
        this.total = data.total || records.length
        this.spots = reset ? records : this.spots.concat(records)
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    goDetail(id) {
      safeNavigateTo(`/pages/spot/detail?id=${id}`)
    }
  }
}
</script>

<style scoped>
.page-title {
  margin-bottom: 24rpx;
}

.load-more {
  padding: 24rpx 0;
  text-align: center;
  color: #8a94a3;
  font-size: 24rpx;
}
</style>
