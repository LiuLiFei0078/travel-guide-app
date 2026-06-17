<template>
  <view class="page">
    <AdminPageHeader title="路线管理" desc="维护推荐路线，并进入路线明细管理。" :showRefresh="true" @refresh="loadList" />
    
    <view class="card filter-card">
      <view class="search-row">
        <input v-model="searchForm.keyword" class="search-input" placeholder="搜索路线标题" />
        <button class="primary-btn search-btn" @click="handleSearch">搜索</button>
        <button class="outline-btn reset-btn" @click="handleReset">重置</button>
      </view>
      <view class="filter-row">
        <picker :range="cityOptions" :value="cityIndex" range-key="label" @change="onCityChange">
          <view class="picker-box">{{ cityOptions[cityIndex]?.label || '全部城市' }}</view>
        </picker>
        <picker :range="statusOptions" :value="statusIndex" @change="onStatusChange">
          <view class="picker-box">{{ statusOptions[statusIndex] }}</view>
        </picker>
        <picker :range="daysOptions" :value="daysIndex" @change="onDaysChange">
          <view class="picker-box">{{ daysOptions[daysIndex] }}</view>
        </picker>
      </view>
    </view>

    <button class="primary-btn add-btn" @click="goForm()">新增路线</button>

    <LoadingState v-if="loading" />
    <view v-else>
      <view v-if="error" class="card error-card">
        <view class="muted">{{ error }}</view>
        <button class="outline-btn retry-btn" @click="loadList">重新加载</button>
      </view>
      <view v-for="item in filteredList" :key="item.id" class="card admin-card">
        <image v-if="item.coverImage" class="thumb" :src="resolveImageUrl(item.coverImage)" mode="aspectFill" />
        <view class="admin-body">
          <view class="sub-title"><text class="id-tag">#{{ item.id }}</text> {{ item.title || '未命名路线' }}</view>
          <view class="muted line-clamp">{{ item.summary || '暂无摘要' }}</view>
          <view class="info-row">
            <text class="muted">城市：{{ getCityName(item.cityId) }}</text>
            <text class="muted">{{ item.days || 1 }}天</text>
            <text class="muted">排序：{{ item.sort || 0 }}</text>
            <view :class="['status-tag', item.status === 1 ? 'status-active' : 'status-inactive']">{{ statusText(item.status) }}</view>
          </view>
          <view class="action-row">
            <button class="outline-btn small-btn" @click="goForm(item.id)">编辑</button>
            <button class="outline-btn small-btn" @click="goDetails(item.id)">明细</button>
            <button class="danger-btn small-btn" @click="confirmDelete(item)">删除</button>
          </view>
        </view>
      </view>
      <EmptyState v-if="!filteredList.length && !error" text="暂无路线" />
    </view>

    <view v-if="!loading && !error && filteredList.length" class="footer-info">
      共 {{ filteredList.length }} 条数据
    </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { deleteRoute, getRouteList } from '../../api/route'
import { confirmDelete, showError } from '../../utils/admin'
import { resolveImageUrl } from '../../config'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'

export default {
  components: { AdminPageHeader, EmptyState, LoadingState },
  data() {
    return {
      loading: false,
      error: '',
      list: [],
      cityOptions: [{ id: null, label: '全部城市' }],
      cityIndex: 0,
      searchForm: {
        keyword: ''
      },
      statusIndex: 0,
      statusOptions: ['全部', '启用', '禁用'],
      daysIndex: 0,
      daysOptions: ['全部', '1天', '2天', '3天', '4天及以上']
    }
  },
  computed: {
    filteredList() {
      let result = this.list
      if (this.searchForm.keyword) {
        const keyword = this.searchForm.keyword.toLowerCase()
        result = result.filter(item => (item.title || '').toLowerCase().includes(keyword))
      }
      const selectedCity = this.cityOptions[this.cityIndex]
      if (selectedCity && selectedCity.id !== null) {
        result = result.filter(item => Number(item.cityId) === selectedCity.id)
      }
      if (this.statusIndex > 0) {
        const status = this.statusIndex === 1 ? 1 : 0
        result = result.filter(item => Number(item.status) === status)
      }
      if (this.daysIndex > 0) {
        const days = this.daysIndex
        if (days === 1) {
          result = result.filter(item => Number(item.days) === 1)
        } else if (days === 2) {
          result = result.filter(item => Number(item.days) === 2)
        } else if (days === 3) {
          result = result.filter(item => Number(item.days) === 3)
        } else if (days === 4) {
          result = result.filter(item => Number(item.days) >= 4)
        }
      }
      return result
    }
  },
  async onShow() {
    await this.loadCities()
    this.loadList()
  },
  methods: {
    resolveImageUrl,
    async loadCities() {
      try {
        const data = await getCityList({ page: 1, size: 100, status: 1 })
        const cities = data.records || []
        this.cityOptions = [{ id: null, label: '全部城市' }, ...cities.map(c => ({ id: c.id, label: c.name }))]
      } catch (error) {
        console.error(error)
      }
    },
    getCityName(cityId) {
      const city = this.cityOptions.find(c => c.id === Number(cityId))
      return city ? city.label : cityId || '-'
    },
    async loadList() {
      this.loading = true
      this.error = ''
      try {
        const data = await getRouteList({ page: 1, size: 100 })
        this.list = data.records || []
      } catch (error) {
        console.error(error)
        this.error = '路线加载失败'
        showError(error, '路线加载失败')
      } finally {
        this.loading = false
      }
    },
    goForm(id) {
      uni.navigateTo({
        url: id ? `/pages/admin/route-form?id=${id}` : '/pages/admin/route-form'
      })
    },
    goDetails(routeId) {
      uni.navigateTo({
        url: `/pages/admin/route-detail-list?routeId=${routeId}`
      })
    },
    statusText(status) {
      return Number(status) === 1 ? '启用' : '禁用'
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
    },
    onDaysChange(event) {
      this.daysIndex = Number(event.detail.value)
    },
    handleSearch() {
      this.loadList()
    },
    handleReset() {
      this.searchForm.keyword = ''
      this.cityIndex = 0
      this.statusIndex = 0
      this.daysIndex = 0
      this.loadList()
    },
    async confirmDelete(item) {
      const confirmed = await confirmDelete('确认删除', `删除路线会同步影响该路线明细，请确认删除「${item.title || '未命名'}」？`)
      if (!confirmed) return
      try {
        await deleteRoute(item.id)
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
  gap: 12rpx;
}

.picker-box {
  flex: 1;
  height: 72rpx;
  line-height: 72rpx;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 24rpx;
}

.add-btn {
  margin-bottom: 20rpx;
}

.admin-card {
  display: flex;
  gap: 18rpx;
  margin-bottom: 16rpx;
}

.thumb {
  width: 180rpx;
  height: 112rpx;
  border-radius: 12rpx;
  background: #e6ebf1;
  flex-shrink: 0;
}

.admin-body {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.id-tag {
  color: #7d8794;
  font-size: 22rpx;
  font-weight: normal;
  margin-right: 8rpx;
}

.info-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-top: 8rpx;
  flex-wrap: wrap;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 80rpx;
  height: 40rpx;
  padding: 0 12rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 500;
}

.status-active {
  color: #1f7a6b;
  background: rgba(31, 122, 107, 0.1);
}

.status-inactive {
  color: #94a3b8;
  background: rgba(148, 163, 184, 0.1);
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: auto;
  padding-top: 12rpx;
}

.small-btn {
  min-height: 60rpx;
  margin: 0;
  padding: 0 18rpx;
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