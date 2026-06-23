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
      <image v-if="currentUser.avatar" class="avatar-image" :src="resolveImageUrl(currentUser.avatar)" mode="aspectFill" />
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

    <view v-if="canManage" class="card admin-entry-card">
      <view class="sub-title">管理后台</view>
      <view class="muted admin-tip">管理员可维护内容并审核用户游记。</view>
      <button class="primary-btn admin-btn" @click="goAdmin">进入管理后台</button>
    </view>

    <view v-if="!currentUser" class="admin-login-entry">
      <button class="outline-btn admin-login-btn" @click="goAdminLogin">管理员登录</button>
    </view>

    <view class="card note-entry-card">
      <view class="sub-title">我的AI路线</view>
      <view class="muted admin-tip">查看和管理AI生成的路线攻略。</view>
      <button class="primary-btn note-btn" @click="goMyPlans">我的AI路线</button>
    </view>

    <view class="card note-entry-card">
      <view class="sub-title">我的游记</view>
      <view class="muted admin-tip">发布旅行故事，查看审核状态并管理自己的游记。</view>
      <view class="note-action-row">
        <button class="primary-btn note-btn" @click="goNoteForm">发布游记</button>
        <button class="outline-btn note-btn" @click="goMyNotes">我的游记</button>
      </view>
    </view>

    <view v-if="currentUser" class="card interest-card">
      <view class="sub-title">我的兴趣画像</view>
      <view class="muted admin-tip">根据浏览、搜索、收藏和保存路线行为生成简单统计。</view>
      <button class="outline-btn interest-btn" :disabled="interestLoading" @click="loadInterestProfile">
        {{ interestLoading ? '统计中...' : '查看兴趣画像' }}
      </button>
      <view v-if="interestProfile" class="interest-profile">
        <view class="interest-section">
          <view class="interest-title">偏好城市 Top5</view>
          <view v-for="item in interestProfile.cityScores" :key="`city-${item.cityId}`" class="interest-row">
            <text>城市 #{{ item.cityId }}</text>
            <text>{{ item.score }} 分</text>
          </view>
          <view v-if="!interestProfile.cityScores.length" class="muted interest-empty">暂无城市偏好</view>
        </view>
        <view class="interest-section">
          <view class="interest-title">搜索关键词 Top10</view>
          <view v-for="item in interestProfile.keywordScores" :key="`keyword-${item.keyword}`" class="interest-row">
            <text>{{ item.keyword }}</text>
            <text>{{ item.score }} 分</text>
          </view>
          <view v-if="!interestProfile.keywordScores.length" class="muted interest-empty">暂无搜索关键词</view>
        </view>
        <view class="interest-section">
          <view class="interest-title">内容类型分数</view>
          <view v-for="item in interestProfile.typeScores" :key="`type-${item.targetType}`" class="interest-row">
            <text>{{ behaviorTypeText(item.targetType) }}</text>
            <text>{{ item.score }} 分</text>
          </view>
          <view v-if="!interestProfile.typeScores.length" class="muted interest-empty">暂无类型统计</view>
        </view>
      </view>
    </view>

    <SectionTitle title="我的收藏" />
    <view v-if="!currentUser">
      <EmptyState text="登录后查看收藏" />
    </view>
    <LoadingState v-else-if="loading" />
    <view v-else>
      <view v-for="item in favorites" :key="item.id" class="card favorite-card" @click="goFavoriteDetail(item)">
        <view class="favorite-main">
          <view>
            <view class="sub-title">{{ typeText(item.targetType) }} #{{ item.targetId }}</view>
            <view class="muted">收藏时间：{{ item.createdTime || '暂无' }}</view>
            <view class="detail-link">查看详情</view>
          </view>
          <button class="outline-btn cancel-favorite-btn" @click.stop="cancelFavorite(item)">取消收藏</button>
        </view>
      </view>
      <EmptyState v-if="!favorites.length" text="暂无收藏" />
    </view>
  </view>
</template>

<script>
import { getFavorites, removeFavorite } from '../../api/favorite'
import { getUserBehaviorProfile } from '../../api/userBehavior'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import SectionTitle from '../../components/SectionTitle.vue'
import { clearCurrentUser, getCurrentUser, getCurrentUserId, isAdmin } from '../../utils/auth'
import { resolveImageUrl } from '../../config'

export default {
  components: {
    EmptyState,
    LoadingState,
    SectionTitle
  },
  data() {
    return {
      loading: false,
      interestLoading: false,
      currentUser: null,
      favorites: [],
      interestProfile: null
    }
  },
  computed: {
    avatarText() {
      return (this.currentUser?.nickname || this.currentUser?.username || '旅').slice(0, 1)
    },
    canManage() {
      return isAdmin()
    }
  },
  onShow() {
    this.currentUser = getCurrentUser()
    this.loadFavorites()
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
    resolveImageUrl,
    async loadFavorites() {
      if (!this.currentUser || this.currentUser.id == null) {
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
    goAdminLogin() {
      uni.navigateTo({
        url: '/pages/admin/login'
      })
    },
    goMyPlans() {
      if (!getCurrentUserId()) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        uni.navigateTo({ url: '/pages/user/login' })
        return
      }
      uni.navigateTo({
        url: '/pages/route/my-plans'
      })
    },
    goNoteForm() {
      if (!getCurrentUserId()) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        uni.navigateTo({ url: '/pages/user/login' })
        return
      }
      uni.navigateTo({
        url: '/pages/note/form'
      })
    },
    goMyNotes() {
      if (!getCurrentUserId()) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        uni.navigateTo({ url: '/pages/user/login' })
        return
      }
      uni.navigateTo({
        url: '/pages/note/my'
      })
    },
    logout() {
      clearCurrentUser()
      this.currentUser = null
      this.favorites = []
      this.interestProfile = null
      uni.showToast({ title: '已退出登录', icon: 'none' })
    },
    async loadInterestProfile() {
      if (!this.currentUser || this.currentUser.id == null) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        return
      }
      this.interestLoading = true
      try {
        const data = await getUserBehaviorProfile(this.currentUser.id)
        this.interestProfile = {
          cityScores: data.cityScores || [],
          keywordScores: data.keywordScores || [],
          typeScores: data.typeScores || []
        }
      } catch (error) {
        console.error(error)
        uni.showToast({ title: '兴趣统计加载失败', icon: 'none' })
      } finally {
        this.interestLoading = false
      }
    },
    goFavoriteDetail(item) {
      const map = {
        spot: '/pages/spot/detail',
        guide: '/pages/guide/detail',
        route: '/pages/route/detail',
        note: '/pages/note/detail',
        'user-note': '/pages/note/detail'
      }
      const path = map[item.targetType]
      if (!path) {
        uni.showToast({ title: '暂不支持查看该类型内容', icon: 'none' })
        return
      }
      uni.navigateTo({
        url: `${path}?id=${item.targetId}`
      })
    },
    async cancelFavorite(item) {
      if (!this.currentUser || this.currentUser.id == null) {
        return
      }
      try {
        await removeFavorite({
          userId: this.currentUser.id,
          targetId: item.targetId,
          targetType: item.targetType
        })
        this.favorites = this.favorites.filter((favorite) => favorite.id !== item.id)
        uni.showToast({ title: '已取消收藏', icon: 'none' })
      } catch (error) {
        console.error(error)
      }
    },
    typeText(type) {
      const map = {
        spot: '景点',
        guide: '攻略',
        route: '路线',
        note: '游记',
        'user-note': '游记'
      }
      return map[type] || type || '收藏'
    },
    behaviorTypeText(type) {
      const map = {
        CITY: '城市',
        SPOT: '景点',
        GUIDE: '攻略',
        ROUTE: '路线',
        KEYWORD: '关键词'
      }
      return map[type] || type || '未知类型'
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

.favorite-main {
  display: flex;
  gap: 18rpx;
  align-items: center;
  justify-content: space-between;
}

.detail-link {
  margin-top: 10rpx;
  color: #1f7a6b;
  font-size: 24rpx;
  font-weight: 700;
}

.cancel-favorite-btn {
  flex: 0 0 auto;
  min-height: 60rpx;
  margin: 0;
  padding: 0 22rpx;
  font-size: 24rpx;
}

.admin-entry-card {
  margin-top: 24rpx;
}

.note-entry-card {
  margin-top: 24rpx;
}

.interest-card {
  margin-top: 24rpx;
}

.admin-tip {
  margin-top: 10rpx;
}

.admin-btn {
  margin-top: 18rpx;
}

.admin-login-entry {
  margin-top: 20rpx;
}

.admin-login-btn {
  width: 100%;
  min-height: 64rpx;
  margin: 0;
  font-size: 25rpx;
}

.note-action-row {
  display: flex;
  gap: 16rpx;
  margin-top: 18rpx;
}

.note-btn {
  flex: 1;
  margin: 0;
}

.interest-btn {
  width: 100%;
  min-height: 64rpx;
  margin: 18rpx 0 0;
  font-size: 25rpx;
}

.interest-profile {
  display: grid;
  gap: 18rpx;
  margin-top: 20rpx;
}

.interest-section {
  padding: 16rpx;
  border-radius: 14rpx;
  background: #f6f8fb;
}

.interest-title {
  margin-bottom: 10rpx;
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.interest-row {
  display: flex;
  justify-content: space-between;
  gap: 18rpx;
  padding: 10rpx 0;
  color: #384454;
  font-size: 24rpx;
  border-bottom: 1rpx solid #e8edf3;
}

.interest-row:last-child {
  border-bottom: none;
}

.interest-empty {
  font-size: 24rpx;
}
</style>
