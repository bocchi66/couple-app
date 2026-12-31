<script lang="ts">
export default {
  options: {
    styleIsolation: 'shared',
  },
}
</script>

<script setup lang="ts">
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const { t } = useI18n()

function handleAction() {
  if (!authStore.isLoggedIn) {
    uni.navigateTo({ url: '/pages/login/index' })
  } else {
    uni.navigateTo({ url: '/pages/pairing/index' })
  }
}
</script>

<template>
  <view v-if="!authStore.isPaired" class="preview-banner">
    <text class="preview-text">
      {{ authStore.isLoggedIn ? t('preview.bannerUnpaired') : t('preview.bannerGuest') }}
    </text>
    <view class="preview-btn" @click="handleAction">
      <text class="preview-btn-text">
        {{ authStore.isLoggedIn ? t('preview.goPairShort') : t('preview.goLoginShort') }}
      </text>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.preview-banner {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 14rpx 22rpx;
  border-radius: 22rpx;
  background-color: var(--er-pill-bg);
  border: 1rpx solid var(--er-border);
}

.preview-text {
  flex: 1;
  font-size: 23rpx;
  color: var(--er-text);
  line-height: 1.4;
}

.preview-btn {
  flex-shrink: 0;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  background-color: var(--er-primary-dark);
}

.preview-btn-text {
  font-size: 22rpx;
  font-weight: 600;
  color: #ffffff;
}
</style>
