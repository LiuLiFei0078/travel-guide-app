<template>
  <view class="page">
    <AdminPageHeader 
      :title="routeTitle || '路线明细'" 
      :desc="routeId ? `路线明细管理：routeId = ${routeId}` : '缺少 routeId'" 
      :showRefresh="true" 
      @refresh="loadList" 
    />
    
    <view class="action-bar">
      <button class="primary-btn action-btn" @click="goForm()">新增明细</button>
      <button class="outline-btn action-btn" @click="goRouteList">返回路线列表</button>
    </view>

    <LoadingState v-if="loading" />
    <view v-else>
      <view v-if="error" class="card error-card">
        <view class="muted">{{ error }}</view>
        <button class="outline-btn retry-btn" @click="loadList">重新加载</button>
      </view>
      
      <view class="card filter-card">
        <view class="search-row">
          <input v-model="searchForm.keyword" class="search-input" placeholder="搜索节点标题" />
          <button class="primary-btn search-btn" @click="handleSearch">搜索</button>
          <button class="outline-btn reset-btn" @click="handleReset">重置</button>
        </view>
        <view class="filter-row">
          <picker :range="dayNoOptions" :value="dayNoIndex" @change="onDayNoChange">
            <view class="picker-box">{{ dayNoOptions[dayNoIndex] }}</view>
          </picker>
        </view>
      </view>

      <view v-if="groupedList.length">
        <view v-for="group in groupedList" :key="group.dayNo" class="group-section">
          <view class="group-header">
            <view class="day-badge">第 {{ group.dayNo }} 天</view>
            <view class="day-count">{{ group.items.length }} 个节点</view>
          </view>
          <view v-for="item in group.items" :key="item.id" class="card detail-card">
            <view class="detail-header">
              <view class="sub-title"><text class="id-tag">#{{ item.id }}</text> {{ item.title || '路线节点' }}</view>
              <view class="sort-badge">排序：{{ item.sort || 0 }}</view>
            </view>
            <image v-if="item.imageUrl" class="detail-thumb" :src="resolveImageUrl(item.imageUrl)" mode="aspectFill" />
            <view class="muted">景点：{{ getSpotName(item.spotId) }}</view>
            <view class="muted">{{ item.description || '暂无说明' }}</view>
            <view class="action-row">
              <button class="outline-btn small-btn" @click="goForm(item.id)">编辑</button>
              <button class="danger-btn small-btn" @click="confirmDelete(item)">删除</button>
            </view>
          </view>
        </view>
      </view>
      
      <EmptyState v-if="!groupedList.length && !error" text="暂无路线明细，点击新增明细开始配置" />
    </view>

    <view v-if="!loading && !error && originalList.length" class="footer-info">
      共 {{ originalList.length }} 条路线明细
    </view>
  </view>
</template>

<script>
import { getSpotList } from '../../api/spot'
import { getRouteDetail } from '../../api/route'
import { deleteRouteDetail, getRouteDetails } from '../../api/route'
import { confirmDelete, showError } from '../../utils/admin'
import { resolveImageUrl } from '../../config'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, EmptyState, LoadingState },
  data() {
    return {
      routeId: '',
      routeTitle: '',
      loading: false,
      error: '',
      originalList: [],
      spotOptions: [{ id: null, label: '未关联' }],
      searchForm: {
        keyword: ''
      },
      dayNoIndex: 0,
      dayNoOptions: ['全部', '第1天', '第2天', '第3天', '第4天及以上']
    }
  },
  computed: {
    filteredList() {
      let result = [...this.originalList]
      if (this.searchForm.keyword) {
        const keyword = this.searchForm.keyword.toLowerCase()
        result = result.filter(item => (item.title || '').toLowerCase().includes(keyword))
      }
      if (this.dayNoIndex > 0) {
        const dayNo = this.dayNoIndex
        if (dayNo === 1) {
          result = result.filter(item => Number(item.dayNo) === 1)
        } else if (dayNo === 2) {
          result = result.filter(item => Number(item.dayNo) === 2)
        } else if (dayNo === 3) {
          result = result.filter(item => Number(item.dayNo) === 3)
        } else if (dayNo === 4) {
          result = result.filter(item => Number(item.dayNo) >= 4)
        }
      }
      return result.sort((a, b) => (a.dayNo || 1) - (b.dayNo || 1) || (a.sort || 0) - (b.sort || 0))
    },
    groupedList() {
      const groups = {}
      this.filteredList.forEach(item => {
        const dayNo = item.dayNo || 1
        if (!groups[dayNo]) {
          groups[dayNo] = { dayNo, items: [] }
        }
        groups[dayNo].items.push(item)
      })
      return Object.values(groups).sort((a, b) => a.dayNo - b.dayNo)
    }
  },
  async onLoad(options) {
    this.routeId = options.routeId || ''
    if (!this.routeId) {
      uni.showToast({ title: '缺少 routeId', icon: 'none' })
      setTimeout(() => {
        this.goRouteList()
      }, 600)
      return
    }
    await this.loadSpots()
    await this.loadRouteInfo()
    await this.loadList()
  },
  methods: {
    resolveImageUrl,
    async loadSpots() {
      try {
        const data = await getSpotList({ page: 1, size: 200, status: 1 })
        const spots = data.records || []
        this.spotOptions = [{ id: null, label: '未关联' }, ...spots.map(s => ({ id: s.id, label: s.name }))]
      } catch (error) {
        console.error(error)
      }
    },
    async loadRouteInfo() {
      try {
        const data = await getRouteDetail(this.routeId)
        const route = data.route || data
        if (route && route.title) {
          this.routeTitle = route.title
        }
      } catch (error) {
        console.error(error)
      }
    },
    getSpotName(spotId) {
      const spot = this.spotOptions.find(s => s.id === Number(spotId))
      return spot ? spot.label : spotId || '-'
    },
    async loadList() {
      if (!this.routeId) {
        return
      }
      this.loading = true
      this.error = ''
      try {
        this.originalList = await getRouteDetails(this.routeId)
      } catch (error) {
        console.error(error)
        this.error = '路线明细加载失败'
        showError(error, '路线明细加载失败')
      } finally {
        this.loading = false
      }
    },
    goForm(detailId) {
      const query = detailId
        ? `routeId=${this.routeId}&detailId=${detailId}`
        : `routeId=${this.routeId}`
      uni.navigateTo({
        url: `/pages/admin/route-detail-form?${query}`
      })
    },
    goRouteList() {
      uni.redirectTo({ url: '/pages/admin/route-list' })
    },
    onDayNoChange(event) {
      this.dayNoIndex = Number(event.detail.value)
    },
    handleSearch() {},
    handleReset() {
      this.searchForm.keyword = ''
      this.dayNoIndex = 0
    },
    async confirmDelete(item) {
      const confirmed = await confirmDelete('确认删除', `确定删除路线明细「${item.title || '未命名'}」？`)
      if (!confirmed) return
      try {
        await deleteRouteDetail(item.id)
        uni.showToast({ title: '已删除', icon: 'none' })
        this.loadList()
      } catch (error) {
        console.error(error)
        showError(error, '删除失败')
      }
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
  }
}
</script>

<style scoped>
.action-bar {
  display: flex;
  gap: 16rpx;
  margin-bottom: 20rpx;
}

.action-btn {
  flex: 1;
  margin: 0;
}

.filter-card {
  margin-bottom: 20rpx;
  padding: 20rpx;
}

.search-row {
  display: flex;
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.search-input {
  flex: 1;
  height: 72rpx;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 26rpx;
}

.search-btn,
.reset-btn {
  flex: 0 0 auto;
  min-height: 72rpx;
  padding: 0 24rpx;
  font-size: 26rpx;
}

.filter-row {
  display: flex;
  gap: 16rpx;
}

.picker-box {
  flex: 0 0 200rpx;
  height: 72rpx;
  line-height: 72rpx;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 26rpx;
}

.group-section {
  margin-bottom: 24rpx;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
  padding: 8rpx 16rpx;
  background: #f8fafc;
  border-radius: 8rpx;
}

.day-badge {
  color: #1f7a6b;
  font-size: 28rpx;
  font-weight: 600;
}

.day-count {
  color: #7d8794;
  font-size: 24rpx;
}

.detail-card {
  margin-bottom: 12rpx;
  padding: 20rpx;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.id-tag {
  color: #7d8794;
  font-size: 22rpx;
  font-weight: normal;
  margin-right: 8rpx;
}

.sort-badge {
  color: #7d8794;
  font-size: 24rpx;
}

.detail-thumb {
  width: 100%;
  height: 240rpx;
  margin-bottom: 12rpx;
  border-radius: 12rpx;
  background: #e6ebf1;
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f2f5;
}

.small-btn {
  min-height: 60rpx;
  margin: 0;
  padding: 0 20rpx;
  font-size: 24rpx;
}

.danger-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 2rpx solid #d64545;
  border-radius: 999rpx;
  color: #d64545;
  background: #ffffff;
}

.error-card {
  text-align: center;
  padding: 32rpx;
}

.footer-info {
  text-align: center;
  padding: 24rpx;
  color: #7d8794;
  font-size: 24rpx;
}
</style>