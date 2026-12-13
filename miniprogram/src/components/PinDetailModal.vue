<script setup lang="ts">
import { computed, ref } from 'vue'
import { normalizeStringArray } from '@/api/diary'
import { deletePin } from '@/api/map'
import { useThemeStore } from '@/stores/theme'
import type { PinRecord } from '@/types/api'

const props = defineProps<{
  modelValue: boolean
  pin: PinRecord | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'edit', pin: PinRecord): void
  (e: 'deleted', pinId: string): void
}>()

const themeStore = useThemeStore()
const deleting = ref(false)

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const pinImages = computed(() => (props.pin ? normalizeStringArray(props.pin.images) : []))

function previewPhoto(url: string) {
  uni.previewImage({ urls: pinImages.value, current: url })
}

function handleEdit() {
  if (!props.pin) return
  popupVisible.value = false
  emit('edit', props.pin)
}

function handleDelete() {
  if (!props.pin || deleting.value) return
  const target = props.pin
  uni.showModal({
    title: '删除足迹',
    content: `确定要删除足迹「${target.name}」吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      deleting.value = true
      try {
        await deletePin(target.id)
        uni.showToast({ title: '已删除足迹', icon: 'success' })
        popupVisible.value = false
        emit('deleted', target.id)
      } catch (err) {
        const message = err instanceof Error ? err.message : '删除失败'
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        deleting.value = false
      }
    },
  })
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="bottom"
    custom-style="border-top-left-radius: 40rpx; border-top-right-radius: 40rpx; padding: 24rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view v-if="pin" class="modal-wrap" :style="themeStore.themeStyleVars">
      <view class="handle-bar" />

      <view class="head-line">
        <text class="cat-badge">
          {{ pin.category === 'travel' ? '✈️ 旅行足迹' : '🍜 美食探店' }}
        </text>
        <text class="date-text">{{ pin.visited_at || (pin.created || '').slice(0, 10) }}</text>
      </view>

      <text class="pin-name">{{ pin.name }}</text>

      <text class="pin-stars">{{ '★'.repeat(pin.rating || 5) }}{{ '☆'.repeat(Math.max(0, 5 - (pin.rating || 5))) }}</text>

      <text v-if="pin.city || pin.address" class="pin-addr">
        📍 {{ [pin.city, pin.address].filter(Boolean).join(' · ') }}
      </text>

      <text v-if="pin.review" class="pin-review">{{ pin.review }}</text>

      <view v-if="pinImages.length > 0" class="photo-grid">
        <image
          v-for="img in pinImages"
          :key="img"
          class="grid-img"
          :src="img"
          mode="aspectFill"
          @click="previewPhoto(img)"
        />
      </view>

      <view class="btn-row">
        <wd-button plain block @click="handleEdit">编辑足迹</wd-button>
        <wd-button plain block :loading="deleting" @click="handleDelete">删除</wd-button>
      </view>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
  align-self: center;
}

.head-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cat-badge {
  font-size: 23rpx;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
}

.date-text {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.pin-name {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--er-text);
}

.pin-stars {
  font-size: 28rpx;
  color: var(--er-primary-dark);
  letter-spacing: 4rpx;
}

.pin-addr {
  font-size: 25rpx;
  color: var(--er-text-muted);
}

.pin-review {
  font-size: 27rpx;
  line-height: 1.6;
  color: var(--er-text);
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10rpx;
}

.grid-img {
  width: 100%;
  height: 180rpx;
  border-radius: 18rpx;
}

.btn-row {
  display: flex;
  gap: 16rpx;
  margin-top: 8rpx;
}
</style>
