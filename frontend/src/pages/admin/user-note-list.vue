<template>
  <view class="page">
    <AdminPageHeader title="用户游记审核" desc="审核用户发布的旅行攻略与游记内容" />

    <view class="card filter-card">
      <input class="input" v-model="keyword" placeholder="搜索标题或摘要" confirm-type="search" @confirm="loadNotes" />
      <picker mode="selector" :range="statusOptions" range-key="label" :value="statusIndex" @change="onStatusChange">
        <view class="picker-box">{{ statusOptions[statusIndex].label }}</view>
      </picker>
      <picker mode="selector" :range="cityOptions" range-key="name" :value="cityIndex" @change="onCityChange">
        <view class="picker-box">{{ selectedCityName }}</view>
      </picker>
      <view class="filter-actions">
        <button class="primary-btn small-btn" @click="loadNotes">搜索</button>
        <button class="outline-btn small-btn" @click="resetFilter">重置</button>
      </view>
    </view>

    <LoadingState v-if="loading" />
    <view v-else>
      <view v-for="note in notes" :key="note.id" class="card note-card">
        <view class="note-head">
          <view class="sub-title">{{ note.title }}</view>
          <view class="status-tag" :class="`status-${note.status}`">{{ note.statusText }}</view>
        </view>
        <view class="muted line-clamp">{{ note.summary || note.content }}</view>
        <view class="meta-row">
          <text class="tag">{{ note.nickname || note.username || '未知用户' }}</text>
          <text class="tag">{{ note.cityName || '未知城市' }}</text>
          <text class="tag">{{ note.viewCount || 0 }} 次浏览</text>
        </view>
        <view v-if="note.rejectReason" class="reject-reason">驳回原因：{{ note.rejectReason }}</view>
        <view class="action-row">
          <button class="outline-btn small-btn" @click="previewNote(note)">查看</button>
          <button class="primary-btn small-btn" @click="confirmApprove(note.id)">通过</button>
          <button class="outline-btn small-btn" @click="confirmReject(note.id)">驳回</button>
          <button class="outline-btn small-btn danger" @click="confirmDelete(note.id)">删除</button>
        </view>
      </view>
      <EmptyState v-if="!notes.length" text="暂无用户游记" />
    </view>
  </view>
</template>

<script>
import { getCityList } from '../../api/city'
import { adminDeleteUserNote, approveUserNote, getAdminUserNoteList, rejectUserNote } from '../../api/userNote'
import AdminPageHeader from '../../components/AdminPageHeader.vue'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { requireAdmin } from '../../utils/adminAuth'
import { getCurrentUserId } from '../../utils/auth'

export default {
  components: { AdminPageHeader, EmptyState, LoadingState },
  data() {
    return {
      keyword: '',
      statusIndex: 0,
      statusOptions: [
        { label: '全部状态', value: '' },
        { label: '待审核', value: 0 },
        { label: '已发布', value: 1 },
        { label: '已驳回', value: 2 }
      ],
      cityIndex: 0,
      cityOptions: [{ id: '', name: '全部城市' }],
      loading: false,
      notes: []
    }
  },
  computed: {
    selectedCityName() {
      return this.cityOptions[this.cityIndex]?.name || '全部城市'
    },
    currentStatus() {
      return this.statusOptions[this.statusIndex]?.value
    },
    currentCityId() {
      return this.cityOptions[this.cityIndex]?.id || ''
    }
  },
  onShow() {
    if (!requireAdmin()) {
      return
    }
    this.loadCities()
    this.loadNotes()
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
    async loadNotes() {
      this.loading = true
      try {
        const data = await getAdminUserNoteList({
          adminUserId: getCurrentUserId(),
          page: 1,
          size: 100,
          keyword: this.keyword || undefined,
          status: this.currentStatus === '' ? undefined : this.currentStatus,
          cityId: this.currentCityId || undefined
        })
        this.notes = data.records || []
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    onStatusChange(event) {
      this.statusIndex = Number(event.detail.value)
      this.loadNotes()
    },
    onCityChange(event) {
      this.cityIndex = Number(event.detail.value)
      this.loadNotes()
    },
    resetFilter() {
      this.keyword = ''
      this.statusIndex = 0
      this.cityIndex = 0
      this.loadNotes()
    },
    previewNote(note) {
      uni.showModal({
        title: note.title,
        content: note.content || note.summary || '暂无内容',
        showCancel: false
      })
    },
    confirmApprove(id) {
      uni.showModal({
        title: '审核通过',
        content: '确定通过这篇游记吗？',
        success: async (res) => {
          if (!res.confirm) return
          await approveUserNote(id, getCurrentUserId())
          uni.showToast({ title: '已通过', icon: 'none' })
          this.loadNotes()
        }
      })
    },
    confirmReject(id) {
      uni.showModal({
        title: '驳回游记',
        content: '确定驳回这篇游记吗？将使用默认驳回原因。',
        success: async (res) => {
          if (!res.confirm) return
          await rejectUserNote(id, { rejectReason: '内容不符合发布要求' }, getCurrentUserId())
          uni.showToast({ title: '已驳回', icon: 'none' })
          this.loadNotes()
        }
      })
    },
    confirmDelete(id) {
      uni.showModal({
        title: '删除游记',
        content: '确定删除这篇用户游记吗？',
        success: async (res) => {
          if (!res.confirm) return
          await adminDeleteUserNote(id, getCurrentUserId())
          uni.showToast({ title: '已删除', icon: 'none' })
          this.loadNotes()
        }
      })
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

.filter-actions,
.action-row {
  display: flex;
  gap: 12rpx;
}

.small-btn {
  flex: 1;
  min-height: 62rpx;
  margin: 0;
  padding: 0 12rpx;
  font-size: 23rpx;
}

.note-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14rpx;
  margin-bottom: 12rpx;
}

.status-tag {
  flex: 0 0 auto;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  color: #596575;
  background: #eef1f5;
  font-size: 22rpx;
}

.status-0 {
  color: #9a6a22;
  background: #fff4db;
}

.status-1 {
  color: #1f7a6b;
  background: #e7f3ee;
}

.status-2 {
  color: #a43f3f;
  background: #fff0ee;
}

.reject-reason {
  margin-top: 12rpx;
  padding: 12rpx;
  border-radius: 12rpx;
  color: #a43f3f;
  background: #fff0ee;
  font-size: 24rpx;
}

.action-row {
  margin-top: 18rpx;
}

.danger {
  border-color: #c26a5a;
  color: #b75443;
}
</style>
