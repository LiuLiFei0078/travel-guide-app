<template>
  <view class="poi-picker">
    <view class="search-bar">
      <input
        v-model="keyword"
        class="search-input"
        :placeholder="placeholder"
        @confirm="handleSearch"
      />
      <button class="outline-btn search-btn" @click="handleSearch">搜索</button>
    </view>

    <view v-if="errorMsg" class="error-tip">{{ errorMsg }}</view>

    <LoadingState v-if="loading" />

    <view v-if="candidates.length" class="candidates-list">
      <view
        v-for="poi in candidates"
        :key="poi.amapPoiId"
        class="poi-item"
        :class="{ selected: isSelected(poi) }"
        @click="selectPoi(poi)"
      >
        <view class="poi-name">{{ poi.name }}</view>
        <view class="poi-address">{{ poi.address }}</view>
        <view class="poi-meta">
          <text class="poi-tag">{{ poi.type || '地点' }}</text>
          <text v-if="poi.city" class="poi-tag">{{ poi.city }}</text>
          <text v-if="poi.district" class="poi-tag">{{ poi.district }}</text>
        </view>
        <view v-if="poi.longitude && poi.latitude" class="poi-coord">
          经纬度: {{ poi.longitude }}, {{ poi.latitude }}
        </view>
      </view>
    </view>

    <EmptyState v-if="!loading && searched && !candidates.length" text="未找到相关地点" />

    <view v-if="selectedList.length" class="selected-panel">
      <view class="selected-title">已选择 ({{ selectedList.length }})</view>
      <view v-for="(poi, idx) in selectedList" :key="idx" class="selected-item">
        <view class="selected-info">
          <view class="selected-name">{{ poi.name }}</view>
          <view class="selected-addr">{{ poi.address }}</view>
        </view>
        <button class="outline-btn remove-btn" @click="removePoi(idx)">移除</button>
      </view>
    </view>
  </view>
</template>

<script>
import { searchAmapPois } from '../api/amap'
import EmptyState from './EmptyState.vue'
import LoadingState from './LoadingState.vue'

export default {
  name: 'AmapPoiPicker',
  components: {
    EmptyState,
    LoadingState
  },
  props: {
    modelValue: {
      type: [Array, Object],
      default: null
    },
    mode: {
      type: String,
      default: 'single'
    },
    city: {
      type: String,
      default: ''
    },
    placeholder: {
      type: String,
      default: '请输入地点名称'
    }
  },
  emits: ['update:modelValue', 'selected', 'remove'],
  data() {
    return {
      keyword: '',
      candidates: [],
      loading: false,
      searched: false,
      errorMsg: ''
    }
  },
  computed: {
    selectedList() {
      if (this.mode === 'single') {
        return this.modelValue ? [this.modelValue] : []
      }
      return this.modelValue || []
    }
  },
  methods: {
    async handleSearch() {
      const kw = this.keyword.trim()
      if (!kw) {
        this.errorMsg = '请输入搜索关键词'
        return
      }
      this.loading = true
      this.searched = true
      this.errorMsg = ''
      this.candidates = []
      try {
        const result = await searchAmapPois({
          keyword: kw,
          city: this.city || ''
        })
        this.candidates = result || []
        if (!this.candidates.length) {
          this.errorMsg = '未找到相关地点'
        }
      } catch (error) {
        console.error('高德POI搜索失败', error)
        this.errorMsg = '高德 Web 服务未配置或搜索失败'
      } finally {
        this.loading = false
      }
    },
    isSelected(poi) {
      return this.selectedList.some((s) => s.amapPoiId === poi.amapPoiId)
    },
    selectPoi(poi) {
      if (this.mode === 'single') {
        this.$emit('update:modelValue', poi)
        this.$emit('selected', poi)
      } else {
        const list = [...this.selectedList]
        const idx = list.findIndex((s) => s.amapPoiId === poi.amapPoiId)
        if (idx >= 0) {
          list.splice(idx, 1)
        } else {
          list.push(poi)
        }
        this.$emit('update:modelValue', list)
        this.$emit('selected', poi)
      }
    },
    removePoi(idx) {
      if (this.mode === 'single') {
        this.$emit('update:modelValue', null)
      } else {
        const list = [...this.selectedList]
        const removed = list.splice(idx, 1)[0]
        this.$emit('update:modelValue', list)
        this.$emit('remove', removed)
      }
    }
  }
}
</script>

<style scoped>
.poi-picker {
  margin-top: 16rpx;
}

.search-bar {
  display: flex;
  gap: 12rpx;
}

.search-input {
  flex: 1;
  height: 72rpx;
  padding: 0 20rpx;
  border: 1rpx solid #dce1e8;
  border-radius: 14rpx;
  background: #ffffff;
  font-size: 26rpx;
}

.search-btn {
  flex: 0 0 auto;
  margin: 0;
  padding: 0 24rpx;
  height: 72rpx;
  font-size: 24rpx;
}

.error-tip {
  margin-top: 16rpx;
  padding: 16rpx;
  border-radius: 12rpx;
  color: #b75443;
  background: #fef2f0;
  font-size: 24rpx;
}

.candidates-list {
  margin-top: 16rpx;
}

.poi-item {
  padding: 20rpx;
  margin-bottom: 12rpx;
  border: 1rpx solid #eef1f5;
  border-radius: 14rpx;
  background: #ffffff;
}

.poi-item.selected {
  border-color: #1f7a6b;
  background: #e7f3ee;
}

.poi-name {
  color: #151922;
  font-size: 28rpx;
  font-weight: 700;
}

.poi-address {
  margin-top: 6rpx;
  color: #596575;
  font-size: 24rpx;
}

.poi-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 8rpx;
}

.poi-tag {
  padding: 2rpx 12rpx;
  border-radius: 999rpx;
  color: #7d8794;
  background: #f6f7fb;
  font-size: 20rpx;
}

.poi-coord {
  margin-top: 6rpx;
  color: #7d8794;
  font-size: 20rpx;
}

.selected-panel {
  margin-top: 24rpx;
  padding: 20rpx;
  border-radius: 14rpx;
  background: #f6f7fb;
}

.selected-title {
  margin-bottom: 12rpx;
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.selected-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 0;
  border-bottom: 1rpx solid #eef1f5;
}

.selected-item:last-child {
  border-bottom: none;
}

.selected-info {
  min-width: 0;
  flex: 1;
}

.selected-name {
  color: #151922;
  font-size: 26rpx;
  font-weight: 700;
}

.selected-addr {
  margin-top: 4rpx;
  color: #596575;
  font-size: 22rpx;
}

.remove-btn {
  flex: 0 0 auto;
  margin: 0;
  padding: 0 16rpx;
  font-size: 20rpx;
  border-color: #c26a5a;
  color: #b75443;
}
</style>