<template>
  <view class="page">
    <view class="head-card card">
      <view>
        <view class="title">用户游记</view>
        <view class="muted">查看旅行者分享的真实攻略与游记</view>
      </view>
      <button class="primary-btn publish-btn" @click="goPublish">发布游记</button>
    </view>

    <view class="card filter-card">
      <input class="input" v-model="keyword" placeholder="搜索标题或摘要" confirm-type="search" @confirm="search" />
      <picker mode="selector" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange">
        <view class="picker-box">{{ selectedCityName }}</view>
      </picker>
      <view class="filter-actions">
        <button class="primary-btn small-btn" @click="search">搜索</button>
        <button class="outline-btn small-btn" @click="resetSearch">重置</button>
      </view>
    </view>

    <LoadingState v-if="loading && !notes.length" />
    <view v-else>
      <view v-for="note in notes" :key="note.id" class="card note-card" @click="goDetail(note.id)">
        <image v-if="note.coverImage" class="note-cover" :src="note.coverImage" mode="aspectFill" />
        <view v-else class="note-cover placeholder">暂无图片</view>
        <view class="note-body">
          <view class="note-title">{{ note.title }}</view>
          <view class="muted line-clamp">{{ note.summary || note.content }}</view>
          <view class="meta-row">
            <text class="tag">{{ note.cityName || '未知城市' }}</text>
            <text class="tag">{{ note.nickname || note.username || '旅行者' }}</text>
            <text class="tag">{{ note.viewCount || 0 }} 次浏览</text>
          </view>
          <view v-if="note.tags" class="note-tags">{{ note.tags }}</view>
        </view>
      </view>
      <EmptyState v-if="!notes.length" text="暂无公开游记" />
      <view v-if="loading && notes.length" class="load-more">加载中...</view>
      <view v-if="!hasMore && notes.length" class="load-more">已加载全部</view>
    </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { getPublicUserNoteList } from '../../api/userNote'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { isLogin } from '../../utils/auth'

export default {
  components: { EmptyState, LoadingState },
  data() {
    return {
      keyword: '',
      cityId: '',
      cityIndex: 0,
      cityOptions: [{ id: '', name: '全部城市' }],
      page: 1,
      size: 10,
      total: 0,
      loading: false,
      notes: []
    }
  },
  computed: {
    selectedCityName() {
      return this.cityOptions[this.cityIndex]?.name || '全部城市'
    },
    hasMore() {
      return this.notes.length < this.total
    }
  },
  onLoad() {
    this.loadCities()
    this.loadNotes(true)
  },
  onReachBottom() {
    if (!this.loading && this.hasMore) {
      this.page += 1
      this.loadNotes()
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
    async loadCities() {
      try {
        const data = await getCityList({ page: 1, size: 100, status: 1 })
        this.cityOptions = [{ id: '', name: '全部城市' }].concat(data.records || [])
      } catch (error) {
        console.error(error)
      }
    },
    async loadNotes(reset = false) {
      if (reset) {
        this.page = 1
      }
      this.loading = true
      try {
        const data = await getPublicUserNoteList({
          page: this.page,
          size: this.size,
          keyword: this.keyword || undefined,
          cityId: this.cityId || undefined
        })
        const records = data.records || []
        this.total = data.total || records.length
        this.notes = reset ? records : this.notes.concat(records)
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
      this.cityId = this.cityOptions[this.cityIndex]?.id || ''
      this.search()
    },
    search() {
      this.loadNotes(true)
    },
    resetSearch() {
      this.keyword = ''
      this.cityId = ''
      this.cityIndex = 0
      this.loadNotes(true)
    },
    goPublish() {
      if (!isLogin()) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        uni.navigateTo({ url: '/pages/user/login' })
        return
      }
      uni.navigateTo({ url: '/pages/note/form' })
    },
    goDetail(id) {
      uni.navigateTo({ url: `/pages/note/detail?id=${id}` })
    }
  }
}
</script>

<style scoped>
.head-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
}

.publish-btn {
  flex: 0 0 auto;
  margin: 0;
}

.filter-card {
  display: grid;
  gap: 16rpx;
}

.input,
.picker-box {
  min-height: 76rpx;
  padding: 0 22rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
  font-size: 27rpx;
}

.picker-box {
  line-height: 76rpx;
}

.filter-actions {
  display: flex;
  gap: 16rpx;
}

.small-btn {
  flex: 1;
  margin: 0;
}

.note-card {
  padding: 18rpx;
}

.note-cover {
  width: 100%;
  height: 260rpx;
  border-radius: 14rpx;
  background: #e6ebf1;
}

.note-body {
  padding-top: 18rpx;
}

.note-title {
  color: #151922;
  font-size: 31rpx;
  font-weight: 700;
  line-height: 1.4;
}

.note-tags {
  margin-top: 12rpx;
  color: #1f7a6b;
  font-size: 24rpx;
}

.load-more {
  padding: 24rpx 0;
  text-align: center;
  color: #8a94a3;
  font-size: 24rpx;
}
</style>
