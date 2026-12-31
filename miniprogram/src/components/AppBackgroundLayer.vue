<script setup lang="ts">
import { computed } from 'vue'
import { useThemeStore } from '@/stores/theme'

const themeStore = useThemeStore()

const bgType = computed(() => themeStore.appBackground.type)
const customImagePath = computed(() => themeStore.appBackground.customImagePath)
const scrimAlpha = computed(() => themeStore.appBackground.scrimAlpha)
const isDark = computed(() => themeStore.isDark)
const liquidGlassEnabled = computed(() => themeStore.liquidGlass.enabled)

const patternStyle = computed(() => {
  const scale = Math.min(1, Math.max(0.18, 1 - scrimAlpha.value))
  if (bgType.value === 'grid') {
    const lineAlpha = (isDark.value ? 0.24 : 0.14) * scale
    const lineColor = isDark.value
      ? `rgba(255, 255, 255, ${lineAlpha.toFixed(3)})`
      : `rgba(61, 44, 46, ${lineAlpha.toFixed(3)})`
    return {
      backgroundImage: `linear-gradient(to right, ${lineColor} 1px, transparent 1px), linear-gradient(to bottom, ${lineColor} 1px, transparent 1px)`,
      backgroundSize: '44rpx 44rpx',
    }
  }
  if (bgType.value === 'dot') {
    const dotAlpha = (isDark.value ? 0.28 : 0.2) * scale
    const dotColor = isDark.value
      ? `rgba(255, 255, 255, ${dotAlpha.toFixed(3)})`
      : `rgba(61, 44, 46, ${dotAlpha.toFixed(3)})`
    return {
      backgroundImage: `radial-gradient(${dotColor} 2rpx, transparent 2rpx)`,
      backgroundSize: '40rpx 40rpx',
    }
  }
  return {}
})

const imageScrimStyle = computed(() => {
  const a = isDark.value
    ? Math.min(0.88, Math.max(0.35, 0.38 + scrimAlpha.value * 0.48))
    : Math.min(0.85, Math.max(0.1, 0.12 + scrimAlpha.value * 0.68))
  return {
    opacity: a,
  }
})
</script>

<template>
  <view class="app-bg-layer">
    <!-- 液态玻璃默认柔和渐变底纹 -->
    <view v-if="bgType === 'none' && liquidGlassEnabled" class="glass-ambient">
      <view class="ambient-blob top-left" />
      <view class="ambient-blob bottom-right" />
    </view>

    <!-- 方格纸 / 点阵纸 -->
    <view
      v-else-if="bgType === 'grid' || bgType === 'dot'"
      class="pattern-layer"
      :style="patternStyle"
    />

    <!-- 自定义背景图 + 柔和度蒙层 -->
    <template v-else-if="bgType === 'custom_image' && customImagePath">
      <image class="bg-image" :src="customImagePath" mode="aspectFill" />
      <view class="bg-scrim" :style="imageScrimStyle" />
    </template>
  </view>
</template>

<style lang="scss" scoped>
.app-bg-layer {
  position: fixed;
  inset: 0;
  z-index: 0 !important;
  pointer-events: none;
  overflow: hidden;
  background-color: var(--er-bg);
}

.glass-ambient {
  position: absolute;
  inset: 0;
}

.ambient-blob {
  position: absolute;
  border-radius: 9999rpx;
  filter: blur(80rpx);
  opacity: 0.42;

  &.top-left {
    width: 560rpx;
    height: 560rpx;
    top: -120rpx;
    left: -120rpx;
    background-color: var(--er-primary);
  }

  &.bottom-right {
    width: 620rpx;
    height: 620rpx;
    bottom: -140rpx;
    right: -140rpx;
    background-color: var(--er-primary-dark);
    opacity: 0.28;
  }
}

.pattern-layer {
  position: absolute;
  inset: 0;
}

.bg-image {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.bg-scrim {
  position: absolute;
  inset: 0;
  background-color: var(--er-bg);
}
</style>
