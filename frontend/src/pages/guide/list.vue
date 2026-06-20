<template>
  <view class="page">
    <view class="title page-title">旅行攻略</view>
    <LoadingState v-if="loading && !guides.length" />
    <view v-else>
      <TravelCard
        v-for="guide in guides"
        :key="guide.id"
        :title="guide.title"
        :image="guide.coverImage"
        :desc="guide.summary"
        :tag="guide.tags || `浏览 ${guide.viewCount || 0}`"
        @click="goDetail(guide.id)"
      />
      <EmptyState v-if="!guides.length" text="暂无攻略" />
      <view v-if="loading && guides.length" class="load-more">加载中...</view>
      <view v-if="!hasMore && guides.length" class="load-more">已加载全部</view>
    </view>
  </view>
</template>

<script>
import { getGuides } from '../../api/guide'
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
      guides: []
    }
  },
  computed: {
    hasMore() {
      return this.guides.length < this.total
    }
  },
  onLoad(options) {
    this.cityId = options.cityId || ''
    this.loadGuides(true)
  },
  onReachBottom() {
    if (!this.loading && this.hasMore) {
      this.page += 1
      this.loadGuides()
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
    async loadGuides(reset = false) {
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const data = await getGuides({
          page: this.page,
          size: this.size,
          cityId: this.cityId || undefined,
          status: 1
        })
        const records = data.records || []
        this.total = data.total || records.length
        this.guides = reset ? records : this.guides.concat(records)
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    goDetail(id) {
      safeNavigateTo(`/pages/guide/detail?id=${id}`)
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
