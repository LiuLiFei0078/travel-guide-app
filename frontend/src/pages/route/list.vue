<template>
  <view class="page">
    <view class="title page-title">推荐路线</view>
    <LoadingState v-if="loading && !routes.length" />
    <view v-else>
      <TravelCard
        v-for="route in routes"
        :key="route.id"
        :title="route.title"
        :image="route.coverImage"
        :desc="route.summary"
        :tag="route.days ? `${route.days}天` : '路线'"
        @click="goDetail(route.id)"
      />
      <EmptyState v-if="!routes.length" text="暂无路线" />
      <view v-if="loading && routes.length" class="load-more">加载中...</view>
      <view v-if="!hasMore && routes.length" class="load-more">已加载全部</view>
    </view>
  </view>
</template>

<script>
import { getRoutes } from '../../api/route'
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
      page: 1,
      size: 10,
      total: 0,
      loading: false,
      routes: []
    }
  },
  computed: {
    hasMore() {
      return this.routes.length < this.total
    }
  },
  onLoad(options) {
    this.cityId = options.cityId || ''
    this.loadRoutes(true)
  },
  onReachBottom() {
    if (!this.loading && this.hasMore) {
      this.page += 1
      this.loadRoutes()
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
    async loadRoutes(reset = false) {
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const data = await getRoutes({
          page: this.page,
          size: this.size,
          cityId: this.cityId || undefined,
          status: 1
        })
        const records = data.records || []
        this.total = data.total || records.length
        this.routes = reset ? records : this.routes.concat(records)
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    goDetail(id) {
      safeNavigateTo(`/pages/route/detail?id=${id}`)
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
