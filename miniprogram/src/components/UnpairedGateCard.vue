<script setup lang="ts">
function goPairing() {
  uni.reLaunch({ url: '/pages/pairing/index' })
}

function goProfile() {
  uni.switchTab({ url: '/pages/profile/index' })
}
</script>

<template>
  <view class="er-card gate-card">
    <text class="gate-badge">未绑定模式</text>
    <text class="gate-title">完成伴侣配对后解锁双人空间</text>
    <text class="gate-desc">
      你当前处于未绑定浏览状态，仅「我的」页面开放修改个人信息。生成或输入 6 位邀请码绑定伴侣后，即可开启首页计时、日记、足迹地图与家的全部能力。
    </text>
    <view class="gate-actions">
      <wd-button type="primary" block @click="goPairing">去配对</wd-button>
      <wd-button plain block @click="goProfile">前往「我的」</wd-button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.gate-card {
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
