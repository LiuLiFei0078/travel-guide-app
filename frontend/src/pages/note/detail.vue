<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="note">
      <image v-if="note.coverImage" class="hero-image" :src="note.coverImage" mode="aspectFill" />
      <view v-else class="hero-image placeholder">暂无图片</view>

      <view class="card">
        <view class="title">{{ note.title }}</view>
        <view class="meta-row">
          <text class="tag">{{ note.cityName || '未知城市' }}</text>
          <text class="tag">{{ note.nickname || note.username || '旅行者' }}</text>
          <text class="tag">{{ note.viewCount || 0 }} 次浏览</text>
        </view>
        <view v-if="note.summary" class="summary">{{ note.summary }}</view>
        <view v-if="note.tags" class="note-tags">{{ note.tags }}</view>
      </view>

      <view class="card">
        <view class="sub-title">正文</view>
        <text class="content-text">{{ note.content }}</text>
      </view>

      <view v-if="isAuthor" class="card action-card">
        <button class="primary-btn action-btn" @click="goEdit">编辑</button>
        <button class="outline-btn action-btn danger" @click="confirmDelete">删除</button>
      </view>
    </view>
    <EmptyState v-else text="游记不存在" />
  </view>
</template>

<script>
import { deleteUserNote, getUserNoteDetail } from '../../api/userNote'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { getCurrentUser } from '../../utils/auth'

export default {
  components: { EmptyState, LoadingState },
  data() {
    return {
      id: '',
      loading: true,
      note: null,
      currentUser: null
    }
  },
  computed: {
    isAuthor() {
      return this.currentUser && this.note && Number(this.currentUser.id) === Number(this.note.userId)
    }
  },
  onLoad(options) {
    this.id = options.id || ''
    this.currentUser = getCurrentUser()
    this.loadNote()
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
    async loadNote() {
      this.loading = true
      try {
        this.note = await getUserNoteDetail(this.id)
      } catch (error) {
        console.error(error)
        this.note = null
      } finally {
        this.loading = false
      }
    },
    goEdit() {
      uni.navigateTo({ url: `/pages/note/form?id=${this.id}` })
    },
    confirmDelete() {
      uni.showModal({
        title: '删除游记',
        content: '确定删除这篇游记吗？',
        success: async (res) => {
          if (!res.confirm) return
          try {
            await deleteUserNote(this.id, this.currentUser.id)
            uni.showToast({ title: '已删除', icon: 'none' })
            uni.navigateBack()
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
.summary {
  margin-top: 18rpx;
  padding: 18rpx;
  border-radius: 14rpx;
  color: #596575;
  background: #f6f7fb;
  font-size: 26rpx;
  line-height: 1.6;
}

.note-tags {
  margin-top: 14rpx;
  color: #1f7a6b;
  font-size: 24rpx;
}

.content-text {
  display: block;
  margin-top: 18rpx;
  color: #303640;
  font-size: 28rpx;
  line-height: 1.8;
  white-space: pre-wrap;
}

.action-card {
  display: flex;
  gap: 16rpx;
}

.action-btn {
  flex: 1;
  margin: 0;
}

.danger {
  border-color: #c26a5a;
  color: #b75443;
}
</style>
