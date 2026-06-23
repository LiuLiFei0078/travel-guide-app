<template>
  <view class="page">
    <LoadingState v-if="loading" />
    <view v-else-if="guide">
      <view class="hero-image">
        <image v-if="getGuideCoverImage()" class="image-fill" :src="getGuideCoverImage()" mode="aspectFill" @click="handlePreviewImage(getGuideCoverImage())" />
        <view v-else class="image-fill placeholder">暂无攻略封面</view>
      </view>
      <view class="card">
        <view class="detail-head">
          <view class="title head-title">{{ guide.title }}</view>
          <button class="outline-btn favorite-btn" @click="toggleFavorite">{{ favoriteButtonText }}</button>
        </view>
        <view class="muted summary">{{ guide.summary || '暂无摘要' }}</view>
        <view class="meta-row">
          <text v-if="guide.tags" class="tag">{{ guide.tags }}</text>
          <text class="tag">浏览 {{ guide.viewCount || 0 }}</text>
        </view>
      </view>
      <view class="card">
        <view class="sub-title">正文内容</view>
        <view v-if="formattedContent.length" class="guide-content">
          <view
            v-for="(block, index) in formattedContent"
            :key="index"
            :class="['guide-block', 'guide-' + block.type]"
          >
            <image
              v-if="block.type === 'image'"
              class="content-image"
              :src="resolveImageUrl(block.url)"
              mode="aspectFill"
              @click="handlePreviewImage(block.url, contentImageList)"
            />
            <template v-else>
              <text v-if="block.type === 'list'" class="list-dot">•</text>
              <text class="guide-text">{{ block.text }}</text>
            </template>
          </view>
        </view>
        <view v-else class="muted content-text">暂无正文内容</view>
      </view>
    </view>
    <EmptyState v-else text="攻略不存在" />
  </view>
</template>

<script>
import { getGuideDetail } from '../../api/guide'
import { addFavorite, checkFavorite, removeFavorite } from '../../api/favorite'
import { recordUserBehavior } from '../../api/userBehavior'
import EmptyState from '../../components/EmptyState.vue'
import LoadingState from '../../components/LoadingState.vue'
import { resolveImageUrl } from '../../config'
import { getCurrentUserId } from '../../utils/auth'
import { safeNavigateTo } from '../../utils/navigation'
import { previewImage } from '../../utils/imagePreview'

export default {
  components: {
    EmptyState,
    LoadingState
  },
  data() {
    return {
      id: '',
      loading: true,
      guide: null,
      favored: false,
      currentUserId: null
    }
  },
  computed: {
    favoriteButtonText() {
      if (!this.currentUserId) {
        return '登录后收藏'
      }
      return this.favored ? '取消收藏' : '收藏'
    },
    formattedContent() {
      return this.formatGuideContent(this.guide?.content)
    },
    contentImageList() {
      return this.formattedContent
        .filter((block) => block.type === 'image')
        .map((block) => block.url)
    }
  },
  onLoad(options) {
    this.id = options.id
    this.loadDetail()
  },
  onShow() {
    this.currentUserId = getCurrentUserId()
    if (this.guide) {
      this.loadFavoriteStatus()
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
  },
  methods: {
    resolveImageUrl,
    getGuideCoverImage() {
      const image = this.guide?.coverImage || this.guide?.cover_image || this.guide?.imageUrl || this.guide?.image || ''
      return resolveImageUrl(image)
    },
    handlePreviewImage(url, list) {
      previewImage(url, list)
    },
    formatGuideContent(content) {
      if (!content) {
        return []
      }

      return String(content)
        .replace(/```(?:json|markdown)?/gi, '')
        .replace(/```/g, '')
        .split(/\n+/)
        .map((line) => line.trim())
        .filter(Boolean)
        .filter((line) => !/^(json|markdown)$/i.test(line))
        .map((line) => {
          const imageMatch = line.match(/^!\[[^\]]*]\(([^)]+)\)$/)
          if (imageMatch && imageMatch[1]) {
            return {
              type: 'image',
              url: imageMatch[1].trim()
            }
          }

          if (/^#{1,6}\s+/.test(line)) {
            return {
              type: 'heading',
              text: line.replace(/^#{1,6}\s+/, '').replace(/\*\*/g, '').trim()
            }
          }

          if (/^[-*]\s+/.test(line)) {
            return {
              type: 'list',
              text: line.replace(/^[-*]\s+/, '').replace(/\*\*/g, '').trim()
            }
          }

          if (/^\d+[.)、]\s*/.test(line)) {
            return {
              type: 'list',
              text: line.replace(/^\d+[.)、]\s*/, '').replace(/\*\*/g, '').trim()
            }
          }

          return {
            type: 'paragraph',
            text: line.replace(/\*\*/g, '').replace(/`/g, '').trim()
          }
        })
        .filter((block) => block.text || block.url)
    },
    async loadDetail() {
      this.loading = true
      try {
        this.guide = await getGuideDetail(this.id)
        this.recordGuideBehavior('VIEW', 1)
        await this.loadFavoriteStatus()
      } catch (error) {
        console.error(error)
      } finally {
        this.loading = false
      }
    },
    async loadFavoriteStatus() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        this.favored = false
        return
      }

      this.favored = await checkFavorite({
        userId: this.currentUserId,
        targetId: this.id,
        targetType: 'guide'
      })
    },
    async toggleFavorite() {
      this.currentUserId = getCurrentUserId()
      if (!this.currentUserId) {
        uni.showToast({ title: '请先登录', icon: 'none' })
        safeNavigateTo('/pages/user/login')
        return
      }

      try {
        if (this.favored) {
          await removeFavorite({
            userId: this.currentUserId,
            targetId: this.id,
            targetType: 'guide'
          })
          this.favored = false
          uni.showToast({ title: '已取消收藏', icon: 'none' })
          return
        }
        await addFavorite({
          userId: this.currentUserId,
          targetId: this.id,
          targetType: 'guide'
        })
        this.recordGuideBehavior('FAVORITE', 3)
        this.favored = true
        uni.showToast({ title: '已收藏', icon: 'none' })
      } catch (error) {
        console.error(error)
      }
    },
    recordGuideBehavior(behaviorType, score) {
      const userId = getCurrentUserId()
      if (!userId || !this.guide) {
        return
      }
      recordUserBehavior({
        userId,
        behaviorType,
        targetType: 'GUIDE',
        targetId: this.guide.id || this.id,
        cityId: this.guide.cityId || null,
        score
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.detail-head {
  display: flex;
  gap: 20rpx;
  align-items: flex-start;
  justify-content: space-between;
}

.head-title {
  flex: 1;
}

.summary,
.content-text {
  margin-top: 16rpx;
}

.favorite-btn {
  flex: 0 0 auto;
}

.guide-content {
  margin-top: 12rpx;
}

.guide-block {
  margin-top: 18rpx;
  color: #384454;
  font-size: 28rpx;
  line-height: 1.75;
}

.guide-heading {
  margin-top: 28rpx;
  color: #151922;
  font-size: 31rpx;
  font-weight: 700;
  line-height: 1.45;
}

.guide-list {
  display: flex;
  gap: 12rpx;
  align-items: flex-start;
}

.list-dot {
  flex: 0 0 auto;
  color: #1f7a6b;
  font-size: 30rpx;
  font-weight: 700;
  line-height: 1.6;
}

.guide-text {
  flex: 1;
}

.content-image {
  width: 100%;
  height: 320rpx;
  border-radius: 14rpx;
  background: #dfe5ec;
}
</style>
