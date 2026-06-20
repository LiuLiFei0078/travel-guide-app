<template>
  <view class="page">
    <view class="intro-card">
      <text class="title">我的AI路线</text>
      <text class="intro-text">查看和管理你保存的AI生成路线攻略。</text>
    </view>

    <view v-if="!currentUser" class="card">
      <EmptyState text="请先登录查看AI路线" />
      <button class="primary-btn login-btn" @click="goLogin">登录</button>
    </view>

    <LoadingState v-else-if="loading" />

    <view v-else>
      <view v-for="plan in plans" :key="plan.id" class="card plan-card" @click="goDetail(plan.id)">
        <view class="plan-main">
          <view class="plan-left">
            <view class="sub-title">{{ plan.title }}</view>
            <view class="plan-meta">
              <text class="tag">{{ plan.cityName }}</text>
              <text class="tag">{{ plan.days }}天</text>
              <text v-if="plan.source" class="tag">{{ plan.source === 'deepseek' ? 'AI生成' : '规则生成' }}</text>
            </view>
            <view v-if="plan.summary" class="muted plan-summary">{{ plan.summary }}</view>
            <view class="muted plan-time">{{ plan.createdTime }}</view>
          </view>
          <button class="outline-btn delete-btn" @click.stop="confirmDelete(plan)">删除</button>
        </view>
      </view>
      <EmptyState v-if="!plans.length" text="暂无AI路线" />
    </view>
  </view>
</template>

<script>
import { getMyUserRoutePlans, deleteUserRoutePlan } from '../../api/userRoutePlan'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { getCurrentUser, getCurrentUserId } from '../../utils/auth'
import { safeNavigateTo } from '../../utils/navigation'

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      loading: false,
      currentUser: null,
      plans: []
    }
  },
  onShow() {
    this.currentUser = getCurrentUser()
    this.loadPlans()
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
    async loadPlans() {
      const userId = getCurrentUserId()
      if (!userId) {
        console.warn('[AI路线] 当前用户ID为空，已阻止请求')
        this.plans = []
        this.loading = false
        return
      }
      this.loading = true
      try {
        this.plans = await getMyUserRoutePlans({
          userId,
          page: 1,
          size: 20
        })
      } catch (error) {
        console.error(error)
        this.plans = []
      } finally {
        this.loading = false
      }
    },
    goLogin() {
      safeNavigateTo('/pages/user/login')
    },
    goDetail(id) {
      safeNavigateTo(`/pages/route/user-plan-detail?id=${id}`)
    },
    confirmDelete(plan) {
      const userId = getCurrentUserId()
      if (!userId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        return
      }
      uni.showModal({
        title: '删除路线',
        content: `确定删除"${plan.title}"吗？`,
        success: async (res) => {
          if (res.confirm) {
            try {
              await deleteUserRoutePlan(plan.id, userId)
              this.plans = this.plans.filter((p) => p.id !== plan.id)
              uni.showToast({ title: '已删除', icon: 'none' })
            } catch (error) {
              console.error(error)
            }
          }
        }
      })
    }
  }
}
</script>

<style scoped>
.intro-card {
  margin-bottom: 24rpx;
  padding: 30rpx;
  border-radius: 18rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.intro-text {
  display: block;
  margin-top: 12rpx;
  color: #596575;
  font-size: 25rpx;
}

.login-btn {
  margin-top: 20rpx;
}

.plan-card {
  margin-bottom: 18rpx;
}

.plan-main {
  display: flex;
  gap: 18rpx;
  align-items: flex-start;
  justify-content: space-between;
}

.plan-left {
  min-width: 0;
  flex: 1;
}

.plan-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 12rpx;
}

.tag {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #e7f3ee;
  font-size: 22rpx;
}

.plan-summary {
  display: block;
  margin-top: 10rpx;
  line-height: 1.4;
}

.plan-time {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
}

.delete-btn {
  flex: 0 0 auto;
  min-height: 56rpx;
  margin: 0;
  padding: 0 18rpx;
  font-size: 22rpx;
  border-color: #c26a5a;
  color: #b75443;
}
</style>
