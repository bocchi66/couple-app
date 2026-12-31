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

function goLogin() {
  uni.navigateTo({ url: '/pages/login/index' })
}

function goPairing() {
  uni.reLaunch({ url: '/pages/pairing/index' })
}

function goProfile() {
  uni.switchTab({ url: '/pages/profile/index' })
}
</script>

<template>
  <view v-if="!authStore.isLoggedIn" class="er-card gate-card">
    <text class="gate-badge">{{ t('gate.guestBadge') }}</text>
    <text class="gate-title">{{ t('gate.guestTitle') }}</text>
    <text class="gate-desc">{{ t('gate.guestDesc') }}</text>
    <view class="gate-actions">
      <wd-button type="primary" block @click="goLogin">{{ t('gate.loginNow') }}</wd-button>
      <wd-button plain block @click="goProfile">{{ t('gate.goProfile') }}</wd-button>
    </view>
  </view>

  <view v-else class="er-card gate-card">
    <text class="gate-badge">{{ t('gate.unpairedBadge') }}</text>
    <text class="gate-title">{{ t('gate.unpairedTitle') }}</text>
    <text class="gate-desc">{{ t('gate.unpairedDesc') }}</text>
    <view class="gate-actions">
      <wd-button type="primary" block @click="goPairing">{{ t('gate.goPairing') }}</wd-button>
      <wd-button plain block @click="goProfile">{{ t('gate.goProfile') }}</wd-button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.gate-card {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.gate-badge {
  align-self: flex-start;
  font-size: 22rpx;
  color: var(--er-primary-dark);
  background-color: rgba(232, 160, 168, 0.18);
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
}

.gate-title {
  font-size: 36rpx;
  font-weight: 600;
  color: var(--er-text);
}

.gate-desc {
  font-size: 26rpx;
  line-height: 1.65;
  color: var(--er-text-muted);
}

.gate-actions {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 12rpx;
}
</style>
