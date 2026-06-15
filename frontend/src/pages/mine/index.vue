<template>
  <view class="page">
    <view v-if="!currentUser" class="card profile-card">
      <view class="avatar">未</view>
      <view class="profile-content">
        <view class="title">未登录</view>
        <view class="muted">登录后可以查看和管理收藏。</view>
        <view class="action-row">
          <button class="primary-btn small-btn" @click="goLogin">登录</button>
          <button class="outline-btn small-btn" @click="goRegister">注册</button>
        </view>
      </view>
    </view>

    <view v-else class="card profile-card">
      <image v-if="currentUser.avatar" class="avatar-image" :src="currentUser.avatar" mode="aspectFill" />
      <view v-else class="avatar">{{ avatarText }}</view>
      <view class="profile-content">
        <view class="title">{{ currentUser.nickname || currentUser.username }}</view>
        <view class="muted">@{{ currentUser.username }}</view>
        <view class="action-row">
          <button class="primary-btn small-btn" @click="goProfile">个人资料</button>
          <button class="outline-btn small-btn" @click="logout">退出登录</button>
        </view>
      </view>
    </view>

    <view class="card admin-entry-card">
      <view class="sub-title">管理后台</view>
      <view class="muted admin-tip">当前为本地开发管理入口，生产环境需要增加管理员权限控制。</view>
      <button class="primary-btn admin-btn" @click="goAdmin">进入管理后台</button>
    </view>

    <SectionTitle title="我的收藏" />
    <view v-if="!currentUser">
      <EmptyState text="登录后查看收藏" />
    </view>
    <LoadingState v-else-if="loading" />
    <view v-else>
      <view v-for="item in favorites" :key="item.id" class="card favorite-card">
        <view class="sub-title">{{ typeText(item.targetType) }} #{{ item.targetId }}</view>
        <view class="muted">收藏时间：{{ item.createdTime || '暂无' }}</view>
      </view>
      <EmptyState v-if="!favorites.length" text="暂无收藏" />
    </view>
  </view>
</template>

<script>
import { getFavorites } from '../../api/favorite'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import { clearCurrentUser, getCurrentUser } from '../../utils/auth'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle
  },
  data() {
    return {
      loading: false,
      currentUser: null,
      favorites: []
    }
  },
  computed: {
    avatarText() {
      return (this.currentUser?.nickname || this.currentUser?.username || '旅').slice(0, 1)
    }
  },
  onShow() {
    this.currentUser = getCurrentUser()
    this.loadFavorites()
  },
  methods: {
    async loadFavorites() {
      if (!this.currentUser) {
        this.favorites = []
        this.loading = false
        return
      }

      this.loading = true
      try {
        const data = await getFavorites({
          userId: this.currentUser.id,
          page: 1,
          size: 20
        })
        this.favorites = data.records || []
      } catch (error) {
        console.error(error)
        this.favorites = []
      } finally {
        this.loading = false
      }
    },
    goLogin() {
      uni.navigateTo({
        url: '/pages/user/login'
      })
    },
    goRegister() {
      uni.navigateTo({
        url: '/pages/user/register'
      })
    },
    goProfile() {
      uni.navigateTo({
        url: '/pages/user/profile'
      })
    },
    goAdmin() {
      uni.navigateTo({
        url: '/pages/admin/index'
      })
    },
    logout() {
      clearCurrentUser()
      this.currentUser = null
      this.favorites = []
      uni.showToast({ title: '已退出登录', icon: 'none' })
    },
    typeText(type) {
      const map = {
        spot: '景点',
        guide: '攻略',
        route: '路线'
      }
      return map[type] || type || '收藏'
    }
  }
}
</script>

<style scoped>
.profile-card {
  display: flex;
  align-items: center;
  gap: 22rpx;
}

.profile-content {
  min-width: 0;
  flex: 1;
}

.avatar,
.avatar-image {
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 36rpx;
  font-weight: 700;
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 18rpx;
}

.small-btn {
  margin: 0;
  min-height: 64rpx;
  padding: 0 22rpx;
  font-size: 26rpx;
}

.favorite-card {
  margin-bottom: 18rpx;
}

.admin-entry-card {
  margin-top: 24rpx;
}

.admin-tip {
  margin-top: 10rpx;
}

.admin-btn {
  margin-top: 18rpx;
}
</style>
