<template>
  <view class="page">
    <AdminPageHeader title="管理后台" desc="当前为本地开发管理入口，生产环境需要增加管理员权限控制。" :showBack="false" />

    <view class="overview-section">
      <view class="section-title">数据概览</view>
      <view class="overview-grid">
        <view class="overview-card" v-for="item in overviewData" :key="item.key">
          <view class="overview-icon">{{ item.icon }}</view>
          <view class="overview-info">
            <view class="overview-value">{{ item.value }}</view>
            <view class="overview-label">{{ item.label }}</view>
          </view>
        </view>
      </view>
      <button class="outline-btn refresh-overview-btn" :loading="overviewLoading" @click="loadOverview">刷新数据概览</button>
    </view>

    <view class="menu-section">
      <view class="section-title">功能管理</view>
      <view v-for="item in menus" :key="item.url" class="card menu-card" @click="goPage(item.url)">
        <view class="menu-icon">{{ item.icon }}</view>
        <view class="menu-content">
          <view class="sub-title">{{ item.title }}</view>
          <view class="muted">{{ item.desc }}</view>
        </view>
        <view class="arrow">›</view>
      </view>
    </view>

    <button class="outline-btn block-btn" @click="goMine">返回我的</button>
    <button class="outline-btn block-btn" @click="goHome">返回首页</button>
  </view>
</template>

<script>
import { getBannerList } from '../../api/banner'
import { getCityList } from '../../api/city'
import { getSpotList } from '../../api/spot'
import { getGuideList } from '../../api/guide'
import { getRouteList } from '../../api/route'
import { getAdminUserNoteList } from '../../api/userNote'
import { getResultTotal } from '../../utils/admin'
import { requireAdmin } from '../../utils/adminAuth'
import { getCurrentUserId } from '../../utils/auth'
import AdminPageHeader from '../../components/AdminPageHeader.vue'

export default {
  components: { AdminPageHeader },
  data() {
    return {
      overviewLoading: false,
      overviewData: [
        { key: 'banner', label: 'Banner', value: '-', icon: '📷' },
        { key: 'city', label: '城市', value: '-', icon: '🌆' },
        { key: 'spot', label: '景点', value: '-', icon: '🏞️' },
        { key: 'guide', label: '攻略', value: '-', icon: '📝' },
        { key: 'route', label: '路线', value: '-', icon: '🗺️' },
        { key: 'note', label: '游记', value: '-', icon: '✍️' }
      ],
      menus: [
        { title: 'Banner 管理', desc: '维护首页轮播图和跳转目标', url: '/pages/admin/banner-list', icon: '📷' },
        { title: '城市管理', desc: '维护城市基础内容', url: '/pages/admin/city-list', icon: '🌆' },
        { title: '景点管理', desc: '维护景点、票价和游玩提示', url: '/pages/admin/spot-list', icon: '🏞️' },
        { title: '攻略管理', desc: '维护攻略文章内容', url: '/pages/admin/guide-list', icon: '📝' },
        { title: '路线管理', desc: '维护路线和路线明细入口', url: '/pages/admin/route-list', icon: '🗺️' },
        { title: '用户游记审核', desc: '审核用户发布的旅行攻略与游记', url: '/pages/admin/user-note-list', icon: '✍️' }
      ]
    }
  },
  onShow() {
    if (!requireAdmin()) {
      return
    }
    this.loadOverview()
  },
  methods: {
    async loadOverview() {
      this.overviewLoading = true
      const promises = [
        getBannerList({ page: 1, size: 1 }).catch(() => ({})),
        getCityList({ page: 1, size: 1 }).catch(() => ({})),
        getSpotList({ page: 1, size: 1 }).catch(() => ({})),
        getGuideList({ page: 1, size: 1 }).catch(() => ({})),
        getRouteList({ page: 1, size: 1 }).catch(() => ({})),
        getAdminUserNoteList({ adminUserId: getCurrentUserId(), page: 1, size: 1 }).catch(() => ({}))
      ]
      const results = await Promise.all(promises)
      this.overviewData = this.overviewData.map((item, index) => ({
        ...item,
        value: this.getTotalValue(results[index])
      }))
      this.overviewLoading = false
    },
    getTotalValue(result) {
      const total = getResultTotal(result)
      return total > 0 ? total : '已接入'
    },
    goPage(url) {
      uni.navigateTo({ url })
    },
    goMine() {
      uni.switchTab({ url: '/pages/mine/index' })
    },
    goHome() {
      uni.switchTab({ url: '/pages/home/index' })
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
.overview-section {
  margin-bottom: 32rpx;
}

.section-title {
  margin-bottom: 16rpx;
  padding-left: 8rpx;
  color: #151922;
  font-size: 28rpx;
  font-weight: 600;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.overview-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16rpx 8rpx;
  border-radius: 12rpx;
  background: #ffffff;
  box-shadow: 0 2rpx 8rpx rgba(35, 45, 65, 0.04);
}

.overview-icon {
  font-size: 36rpx;
  margin-bottom: 8rpx;
}

.overview-value {
  color: #151922;
  font-size: 32rpx;
  font-weight: 700;
}

.overview-label {
  color: #7d8794;
  font-size: 20rpx;
  margin-top: 4rpx;
}

.refresh-overview-btn {
  width: 100%;
  margin: 0;
}

.menu-section {
  margin-bottom: 24rpx;
}

.menu-card {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 16rpx;
}

.menu-icon {
  font-size: 36rpx;
}

.menu-content {
  flex: 1;
  min-width: 0;
}

.arrow {
  color: #1f7a6b;
  font-size: 48rpx;
  line-height: 1;
}

.block-btn {
  width: 100%;
  margin-top: 18rpx;
}
</style>
