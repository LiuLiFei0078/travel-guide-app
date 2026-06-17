<template>
  <view class="page">
    <AdminPageHeader title="Banner 管理" desc="维护首页轮播图。列表固定读取前 100 条。" :showRefresh="true" @refresh="loadList" />
    
    <view class="card filter-card">
      <view class="search-row">
        <input v-model="searchForm.keyword" class="search-input" placeholder="搜索标题" />
        <button class="primary-btn search-btn" @click="handleSearch">搜索</button>
        <button class="outline-btn reset-btn" @click="handleReset">重置</button>
      </view>
      <view class="filter-row">
        <picker :range="statusOptions" :value="statusIndex" @change="onStatusChange">
          <view class="picker-box">{{ statusOptions[statusIndex] }}</view>
        </picker>
        <picker :range="linkTypeOptions" :value="linkTypeIndex" @change="onLinkTypeChange">
          <view class="picker-box">{{ linkTypeOptions[linkTypeIndex] }}</view>
        </picker>
      </view>
    </view>

    <button class="primary-btn add-btn" @click="goForm()">新增 Banner</button>

    <LoadingState v-if="loading" />
    <view v-else>
      <view v-if="error" class="card error-card">
        <view class="muted">{{ error }}</view>
        <button class="outline-btn retry-btn" @click="loadList">重新加载</button>
      </view>
      <view v-for="item in filteredList" :key="item.id" class="card admin-card">
        <image v-if="item.imageUrl" class="thumb" :src="resolveImageUrl(item.imageUrl)" mode="aspectFill" />
        <view class="admin-body">
          <view class="sub-title"><text class="id-tag">#{{ item.id }}</text> {{ item.title || '未命名 Banner' }}</view>
          <view class="muted line-clamp">linkType：{{ item.linkType || '-' }} / linkId：{{ item.linkId || '-' }}</view>
          <view class="info-row">
            <text class="muted">排序：{{ item.sort || 0 }}</text>
            <view :class="['status-tag', item.status === 1 ? 'status-active' : 'status-inactive']">{{ statusText(item.status) }}</view>
          </view>
          <view class="action-row">
            <button class="outline-btn small-btn" @click="goForm(item.id)">编辑</button>
            <button class="danger-btn small-btn" @click="confirmDelete(item)">删除</button>
          </view>
        </view>
      </view>
      <EmptyState v-if="!filteredList.length && !error" text="暂无 Banner" />
    </view>

    <view v-if="!loading && !error && filteredList.length" class="footer-info">
      共 {{ filteredList.length }} 条数据
    </view>
  </view>
</template>

<script>
import { deleteBanner, getBannerList } from '../../api/banner'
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
      searchForm: {
        keyword: ''
      },
      statusIndex: 0,
      linkTypeIndex: 0,
      statusOptions: ['全部', '启用', '禁用'],
      linkTypeOptions: ['全部', 'city', 'spot', 'guide', 'route']
    }
  },
  computed: {
    filteredList() {
      let result = this.list
      if (this.searchForm.keyword) {
        const keyword = this.searchForm.keyword.toLowerCase()
        result = result.filter(item => (item.title || '').toLowerCase().includes(keyword))
      }
      if (this.statusIndex > 0) {
        const status = this.statusIndex === 1 ? 1 : 0
        result = result.filter(item => Number(item.status) === status)
      }
      if (this.linkTypeIndex > 0) {
        const linkType = this.linkTypeOptions[this.linkTypeIndex]
        result = result.filter(item => item.linkType === linkType)
      }
      return result
    }
  },
  onShow() {
    this.loadList()
  },
  methods: {
    resolveImageUrl,
    async loadList() {
      this.loading = true
      this.error = ''
      try {
        const data = await getBannerList({ page: 1, size: 100 })
        this.list = data.records || []
      } catch (error) {
        console.error(error)
        this.error = 'Banner 加载失败'
        showError(error, 'Banner 加载失败')
      } finally {
        this.loading = false
      }
    },
    goForm(id) {
      uni.navigateTo({
        url: id ? `/pages/admin/banner-form?id=${id}` : '/pages/admin/banner-form'
      })
    },
    statusText(status) {
      return Number(status) === 1 ? '启用' : '禁用'
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
    },
    onLinkTypeChange(event) {
      this.linkTypeIndex = Number(event.detail.value)
    },
    handleSearch() {
      this.loadList()
    },
    handleReset() {
      this.searchForm.keyword = ''
      this.statusIndex = 0
      this.linkTypeIndex = 0
      this.loadList()
    },
    async confirmDelete(item) {
      const confirmed = await confirmDelete('确认删除', `确定删除 Banner #${item.id}「${item.title || '未命名'}」？`)
      if (!confirmed) return
      try {
        await deleteBanner(item.id)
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
  gap: 16rpx;
}

.picker-box {
  flex: 1;
  height: 72rpx;
  line-height: 72rpx;
  padding: 0 22rpx;
  border: 1rpx solid #e4e9f0;
  border-radius: 12rpx;
  background: #f8fafc;
  font-size: 26rpx;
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
  gap: 14rpx;
  margin-top: auto;
  padding-top: 12rpx;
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