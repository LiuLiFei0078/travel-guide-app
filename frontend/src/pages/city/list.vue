<template>
  <view class="page">
    <view class="title page-title">热门城市</view>
    <LoadingState v-if="loading && !cities.length" />
    <view v-else>
      <TravelCard
        v-for="city in cities"
        :key="city.id"
        :title="city.name"
        :image="city.coverImage"
        :desc="city.description"
        tag="城市"
        @click="goDetail(city.id)"
      />
      <EmptyState v-if="!cities.length" text="暂无城市" />
      <view v-if="loading && cities.length" class="load-more">加载中...</view>
      <view v-if="!hasMore && cities.length" class="load-more">已加载全部</view>
    </view>
  </view>
</template>

<script>
import { getCities } from '../../api/city'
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
      page: 1,
      size: 10,
      total: 0,
      loading: false,
      cities: []
    }
  },
  computed: {
    hasMore() {
      return this.cities.length < this.total
    }
  },
  onLoad() {
    this.loadCities(true)
  },
  onReachBottom() {
    if (!this.loading && this.hasMore) {
      this.page += 1
      this.loadCities()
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
    async loadCities(reset = false) {
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const data = await getCities({
          page: this.page,
          size: this.size,
          status: 1
        })
        const records = data.records || []
        this.total = data.total || records.length
        this.cities = reset ? records : this.cities.concat(records)
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    goDetail(id) {
      safeNavigateTo(`/pages/city/detail?id=${id}`)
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
