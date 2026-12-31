<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from '@/composables/useI18n'
import { extractLiveVideoUrl, stripLiveFragment } from '@/utils/livePhoto'

export interface LivePhotoSlideItem {
  url: string
  source?: 'diary' | 'pin'
  sourceId?: string
  date?: string
  title?: string
  snippet?: string
}

const props = defineProps<{
  modelValue: boolean
  items: LivePhotoSlideItem[]
  initialIndex: number
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'jump', item: LivePhotoSlideItem): void
}>()

const { t } = useI18n()

const currentIndex = ref(0)
const isPlaying = ref(false)
const playKey = ref(0)

const activeItem = computed(() => props.items[currentIndex.value] || null)
const activeVideoUrl = computed(() =>
  activeItem.value ? extractLiveVideoUrl(activeItem.value.url) : null
)

function triggerPlayIfLive(index: number) {
  const item = props.items[index]
  if (!item) {
    isPlaying.value = false
    return
  }
  const videoUrl = extractLiveVideoUrl(item.url)
  if (videoUrl) {
    playKey.value += 1
    isPlaying.value = true
  } else {
    isPlaying.value = false
  }
}

watch(
  () => [props.modelValue, props.initialIndex, props.items.length] as const,
  ([visible, idx]) => {
    if (!visible) {
      isPlaying.value = false
      return
    }
    const safeIdx = Math.max(0, Math.min(idx || 0, Math.max(0, props.items.length - 1)))
    currentIndex.value = safeIdx
    triggerPlayIfLive(safeIdx)
  },
  { immediate: true }
)

function onSwiperChange(e: unknown) {
  const detail = (e as { detail?: { current?: number } })?.detail
  const idx = Number(detail?.current ?? 0)
  currentIndex.value = idx
  triggerPlayIfLive(idx)
}

function toggleReplay() {
  if (!activeVideoUrl.value) return
  if (isPlaying.value) {
    isPlaying.value = false
  } else {
    playKey.value += 1
    isPlaying.value = true
  }
}

function replayOnLongPress() {
  if (!activeVideoUrl.value) return
  playKey.value += 1
  isPlaying.value = true
}

function stopPlay() {
  isPlaying.value = false
}

function closeModal() {
  isPlaying.value = false
  emit('update:modelValue', false)
}

function handleJump() {
  if (!activeItem.value) return
  const item = activeItem.value
  closeModal()
  emit('jump', item)
}
</script>

<template>
  <view v-if="modelValue" class="live-overlay">
    <!-- 顶部栏 -->
    <view class="top-bar">
      <view
        v-if="activeVideoUrl"
        class="live-pill"
        :class="{ active: isPlaying }"
        @click="toggleReplay"
      >
        <text class="live-pill-icon">{{ isPlaying ? '❚❚' : '▶' }}</text>
        <text class="live-pill-text">{{ isPlaying ? t('live.playing') : t('live.replay') }}</text>
      </view>
      <view v-else class="spacer" />

      <view class="top-right">
        <text v-if="items.length > 1" class="counter-text">
          {{ currentIndex + 1 }} / {{ items.length }}
        </text>
        <view class="close-btn" @click="closeModal">
          <text class="close-x">×</text>
        </view>
      </view>
    </view>

    <!-- 大图轮播 -->
    <swiper
      class="media-swiper"
      :current="currentIndex"
      :duration="260"
      @change="onSwiperChange"
    >
      <swiper-item v-for="(item, idx) in items" :key="`${item.url}_${idx}`">
        <view class="slide-box" @longpress="replayOnLongPress">
          <image
            class="slide-img"
            :src="stripLiveFragment(item.url)"
            mode="aspectFit"
            show-menu-by-longpress
          />
          <video
            v-if="idx === currentIndex && isPlaying && extractLiveVideoUrl(item.url)"
            :key="`vid_${idx}_${playKey}`"
            class="slide-video"
            :src="extractLiveVideoUrl(item.url)!"
            autoplay
            :controls="false"
            :loop="false"
            :show-center-play-btn="false"
            :show-play-btn="false"
            :show-fullscreen-btn="false"
            :enable-progress-gesture="false"
            object-fit="contain"
            @ended="stopPlay"
            @error="stopPlay"
          />
        </view>
      </swiper-item>
    </swiper>

    <!-- 底部来源信息与跳转栏 -->
    <view
      v-if="activeItem && (activeItem.sourceId || activeItem.title || activeItem.snippet)"
      class="bottom-bar"
      @click="handleJump"
    >
      <view class="bottom-meta">
        <text v-if="activeItem.source" class="source-tag">
          {{ activeItem.source === 'pin' ? t('live.sourcePin') : t('live.sourceDiary') }}
        </text>
        <text v-if="activeItem.date" class="source-date">{{ activeItem.date }}</text>
      </view>
      <text v-if="activeItem.title" class="bottom-title">{{ activeItem.title }}</text>
      <text v-if="activeItem.snippet" class="bottom-snippet">{{ activeItem.snippet }}</text>
      <text v-if="activeItem.sourceId" class="bottom-jump">{{ t('live.jumpHint') }}</text>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.live-overlay {
  position: fixed;
  inset: 0;
  z-index: 300;
  background-color: #000000;
  display: flex;
  flex-direction: column;
}

.top-bar {
  position: relative;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: calc(env(safe-area-inset-top) + 24rpx) 28rpx 16rpx;
}

.spacer {
  flex: 1;
}

.live-pill {
  display: flex;
  align-items: center;
  gap: 10rpx;
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.18);

  &.active {
    background-color: rgba(232, 160, 168, 0.88);
  }
}

.live-pill-icon,
.live-pill-text {
  font-size: 24rpx;
  font-weight: 600;
  color: #ffffff;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.counter-text {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.85);
}

.close-btn {
  width: 64rpx;
  height: 64rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-x {
  font-size: 38rpx;
  line-height: 1;
  color: #ffffff;
}

.media-swiper {
  flex: 1;
  width: 100%;
}

.slide-box {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.slide-img,
.slide-video {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.bottom-bar {
  position: relative;
  z-index: 10;
  padding: 22rpx 32rpx calc(env(safe-area-inset-bottom) + 28rpx);
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.82) 35%);
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.bottom-meta {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.source-tag {
  font-size: 22rpx;
  color: #ffffff;
  background-color: rgba(255, 255, 255, 0.22);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.source-date {
  font-size: 23rpx;
  color: rgba(255, 255, 255, 0.78);
}

.bottom-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #ffffff;
}

.bottom-snippet {
  font-size: 25rpx;
  line-height: 1.45;
  color: rgba(255, 255, 255, 0.86);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.bottom-jump {
  font-size: 23rpx;
  color: #f3b8bf;
  margin-top: 4rpx;
}
</style>
