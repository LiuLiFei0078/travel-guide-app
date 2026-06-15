<script>
export default {
  onLaunch() {
    console.log('Travel guide app launched')
  }
}
</script>

<style>
page {
  min-height: 100%;
  background: #f6f7fb;
  color: #20242c;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
}

view,
text,
input,
textarea,
button {
  box-sizing: border-box;
}

.page {
  min-height: 100vh;
  padding: 24rpx;
  background: #f6f7fb;
}

.hero-image {
  width: 100%;
  height: 360rpx;
  border-radius: 16rpx;
  background: #dfe5ec;
  overflow: hidden;
}

.image-fill {
  width: 100%;
  height: 100%;
}

.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7d8794;
  background: #e6ebf1;
}

.card {
  margin-bottom: 24rpx;
  padding: 24rpx;
  border-radius: 16rpx;
  background: #ffffff;
  box-shadow: 0 8rpx 24rpx rgba(35, 45, 65, 0.06);
}

.title {
  color: #151922;
  font-size: 36rpx;
  font-weight: 700;
  line-height: 1.35;
}

.sub-title {
  color: #151922;
  font-size: 30rpx;
  font-weight: 700;
}

.muted {
  color: #7d8794;
  font-size: 26rpx;
  line-height: 1.6;
}

.line-clamp {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.primary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 72rpx;
  padding: 0 28rpx;
  border-radius: 999rpx;
  color: #ffffff;
  background: #1f7a6b;
  font-size: 28rpx;
}

.outline-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 72rpx;
  padding: 0 28rpx;
  border: 2rpx solid #1f7a6b;
  border-radius: 999rpx;
  color: #1f7a6b;
  background: #ffffff;
  font-size: 28rpx;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 12rpx;
}

.tag {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  color: #456156;
  background: #e7f3ee;
  font-size: 24rpx;
}
</style>
