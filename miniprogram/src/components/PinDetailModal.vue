<script setup lang="ts">
import { computed, ref } from 'vue'
import { normalizeStringArray } from '@/api/diary'
import { deletePin } from '@/api/map'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { PinRecord } from '@/types/api'
import { formatUtcToLocalDate } from '@/utils/date'
import { promptLoginOrPair } from '@/utils/guestDemo'

const props = defineProps<{
  modelValue: boolean
  pin: PinRecord | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'edit', pin: PinRecord): void
  (e: 'deleted', pinId: string): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()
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
  if (!authStore.isPaired) {
    promptLoginOrPair({
      isLoggedIn: authStore.isLoggedIn,
      primaryColor: themeStore.activePalette.primaryDark,
      t,
    })
    return
  }
  popupVisible.value = false
  emit('edit', props.pin)
}

function handleDelete() {
  if (!props.pin || deleting.value) return
  if (!authStore.isPaired) {
    promptLoginOrPair({
      isLoggedIn: authStore.isLoggedIn,
      primaryColor: themeStore.activePalette.primaryDark,
      t,
    })
    return
  }
  const target = props.pin
  uni.showModal({
    title: t('pinDetail.delTitle'),
    content: t('pinDetail.delMsg', { name: target.name }),
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      deleting.value = true
      try {
        await deletePin(target.id)
        uni.showToast({ title: t('common.deleted'), icon: 'success' })
        popupVisible.value = false
        emit('deleted', target.id)
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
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
          {{ pin.category === 'travel' ? `✈️ ${t('map.catTravel')}` : `🍜 ${t('map.catFood')}` }}
        </text>
        <text class="date-text">{{ t('pinDetail.visitedAt', { date: pin.visited_at || formatUtcToLocalDate(pin.created) }) }}</text>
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
        <wd-button plain block @click="handleEdit">{{ t('common.edit') }}</wd-button>
        <wd-button plain block :loading="deleting" @click="handleDelete">{{ t('common.delete') }}</wd-button>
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
