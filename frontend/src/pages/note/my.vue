<template>
  <view class="page">
    <view class="card head-card">
      <view>
        <view class="title">我的游记</view>
        <view class="muted">管理你发布的旅行故事</view>
      </view>
      <button class="primary-btn publish-btn" @click="goPublish">发布游记</button>
    </view>

    <view v-if="!currentUser" class="card">
      <EmptyState text="登录后查看我的游记" />
      <button class="primary-btn login-btn" @click="goLogin">去登录</button>
    </view>

    <view v-else>
      <view class="status-tabs">
        <view
          v-for="tab in statusTabs"
          :key="tab.value"
          class="status-tab"
          :class="{ active: status === tab.value }"
          @click="changeStatus(tab.value)"
        >
          {{ tab.label }}
        </view>
      </view>

      <LoadingState v-if="loading && !notes.length" />
      <view v-else>
        <view v-for="note in notes" :key="note.id" class="card note-card">
          <view class="note-title">{{ note.title }}</view>
          <view class="meta-row">
            <text class="tag">{{ note.statusText }}</text>
            <text class="tag">{{ note.cityName || '未知城市' }}</text>
            <text class="tag">{{ note.viewCount || 0 }} 次浏览</text>
          </view>
          <view class="muted line-clamp">{{ note.summary || note.content }}</view>
          <view v-if="note.status === 2 && note.rejectReason" class="reject-reason">驳回原因：{{ note.rejectReason }}</view>
          <view class="action-row">
            <button class="outline-btn small-btn" @click="viewNote(note)">查看</button>
            <button class="primary-btn small-btn" @click="editNote(note.id)">编辑</button>
            <button class="outline-btn small-btn danger" @click="confirmDelete(note.id)">删除</button>
          </view>
        </view>
        <EmptyState v-if="!notes.length" text="暂无游记" />
      </view>
    </view>
  </view>
</template>

<script>
import { deleteUserNote, getMyUserNoteList } from '../../api/userNote'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { getCurrentUser } from '../../utils/auth'

export default {
  components: { EmptyState, LoadingState },
  data() {
    return {
      currentUser: null,
      status: '',
      statusTabs: [
        { label: '全部', value: '' },
        { label: '待审核', value: 0 },
        { label: '已发布', value: 1 },
        { label: '已驳回', value: 2 }
      ],
      loading: false,
      notes: []
    }
  },
  onShow() {
    this.currentUser = getCurrentUser()
    this.loadNotes()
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
    async loadNotes() {
      if (!this.currentUser) {
        this.notes = []
        return
      }
      this.loading = true
      try {
        const data = await getMyUserNoteList({
          userId: this.currentUser.id,
          page: 1,
          size: 100,
          status: this.status === '' ? undefined : this.status
        })
        this.notes = data.records || []
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    changeStatus(status) {
      this.status = status
      this.loadNotes()
    },
    goLogin() {
      uni.navigateTo({ url: '/pages/user/login' })
    },
    goPublish() {
      uni.navigateTo({ url: '/pages/note/form' })
    },
    viewNote(note) {
      if (note.status === 1) {
        uni.navigateTo({ url: `/pages/note/detail?id=${note.id}` })
        return
      }
      uni.showModal({
        title: note.title,
        content: note.summary || note.content || '暂无内容',
        showCancel: false
      })
    },
    editNote(id) {
      uni.navigateTo({ url: `/pages/note/form?id=${id}` })
    },
    confirmDelete(id) {
      uni.showModal({
        title: '删除游记',
        content: '确定删除这篇游记吗？',
        success: async (res) => {
          if (!res.confirm) return
          try {
            await deleteUserNote(id, this.currentUser.id)
            uni.showToast({ title: '已删除', icon: 'none' })
            this.loadNotes()
          } catch (error) {
            console.error(error)
          }
        }
      })
    }
  }
}
</script>

<style scoped>
.head-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18rpx;
}

.publish-btn,
.login-btn {
  margin: 0;
}

.status-tabs {
  display: flex;
  gap: 12rpx;
  margin-bottom: 20rpx;
  overflow-x: auto;
}

.status-tab {
  flex: 0 0 auto;
  padding: 14rpx 22rpx;
  border-radius: 999rpx;
  color: #596575;
  background: #ffffff;
  font-size: 25rpx;
}

.status-tab.active {
  color: #ffffff;
  background: #1f7a6b;
}

.note-title {
  color: #151922;
  font-size: 30rpx;
  font-weight: 700;
}

.reject-reason {
  margin-top: 12rpx;
  padding: 14rpx;
  border-radius: 12rpx;
  color: #a43f3f;
  background: #fff0ee;
  font-size: 24rpx;
}

.action-row {
  display: flex;
  gap: 12rpx;
  margin-top: 18rpx;
}

.small-btn {
  flex: 1;
  min-height: 62rpx;
  margin: 0;
  padding: 0 14rpx;
  font-size: 24rpx;
}

.danger {
  border-color: #c26a5a;
  color: #b75443;
}
</style>
