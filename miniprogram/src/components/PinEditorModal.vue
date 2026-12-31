<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { msgSecCheck } from '@/api/auth'
import { normalizeStringArray } from '@/api/diary'
import { createPin, updatePin } from '@/api/map'
import { uploadImage } from '@/api/upload'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { PinCategory, PinRecord, PoiItem } from '@/types/api'
import { formatDateOnly } from '@/utils/date'

export interface InitialPinDraft {
  name: string
  city: string
  address: string
  lat: number
  lng: number
  poi_id?: string
  adcode?: string
}

const props = defineProps<{
  modelValue: boolean
  initialDraft?: InitialPinDraft | PoiItem | null
  editingPin?: PinRecord | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved', pin: PinRecord): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const category = ref<PinCategory>('food')
const name = ref('')
const city = ref('')
const address = ref('')
const visitedAt = ref(formatDateOnly(new Date()))
const rating = ref(5)
const review = ref('')
const images = ref<string[]>([])
const lat = ref(0)
const lng = ref(0)
const poiId = ref('')
const adcode = ref('')

const uploading = ref(false)
const saving = ref(false)

watch(
  () => [props.modelValue, props.editingPin, props.initialDraft] as const,
  ([visible, editing, draft]) => {
    if (!visible) return
    if (editing) {
      category.value = editing.category === 'travel' ? 'travel' : 'food'
      name.value = editing.name || ''
      city.value = editing.city || ''
      address.value = editing.address || ''
      visitedAt.value = editing.visited_at || formatDateOnly(new Date())
      rating.value = editing.rating || 5
      review.value = editing.review || ''
      images.value = normalizeStringArray(editing.images)
      lat.value = editing.lat
      lng.value = editing.lng
      poiId.value = editing.poi_id || ''
      adcode.value = editing.adcode || ''
      return
    }

    category.value = 'food'
    visitedAt.value = formatDateOnly(new Date())
    rating.value = 5
    review.value = ''
    images.value = []

    if (draft) {
      const asPoi = draft as Partial<PoiItem> & Partial<InitialPinDraft>
      name.value = asPoi.name || ''
      city.value = asPoi.city || ''
      address.value = asPoi.address || ''
      lat.value = typeof asPoi.lat === 'number' ? asPoi.lat : Number(asPoi.latitude) || 0
      lng.value = typeof asPoi.lng === 'number' ? asPoi.lng : Number(asPoi.longitude) || 0
      poiId.value = asPoi.poi_id || asPoi.id || ''
      adcode.value = asPoi.adcode || ''
    } else {
      name.value = ''
      city.value = ''
      address.value = ''
      lat.value = 0
      lng.value = 0
      poiId.value = ''
      adcode.value = ''
    }
  },
  { immediate: true }
)

function onDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  if (detail?.value) {
    visitedAt.value = String(detail.value)
  }
}

function handleChoosePhotos() {
  if (uploading.value) return
  const remain = 9 - images.value.length
  if (remain <= 0) {
    uni.showToast({ title: t('diaryEdit.maxPhotos'), icon: 'none' })
    return
  }
  uni.chooseImage({
    count: remain,
    sizeType: ['compressed'],
    success: async (res) => {
      const paths = res.tempFilePaths || []
      if (paths.length === 0) return
      uploading.value = true
      try {
        for (const p of paths) {
          const uploaded = await uploadImage(p)
          images.value = [...images.value, uploaded.publicUrl]
        }
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        uploading.value = false
      }
    },
  })
}

function removeImage(idx: number) {
  images.value = images.value.filter((_, i) => i !== idx)
}

async function handleSave() {
  if (saving.value || uploading.value) return
  const cleanName = name.value.trim()
  if (!cleanName) {
    uni.showToast({ title: t('pinEdit.needName'), icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!coupleId || !userId) {
    uni.showToast({ title: t('diaryEdit.needPair'), icon: 'none' })
    return
  }

  saving.value = true
  try {
    const textToCheck = [cleanName, review.value.trim()].filter(Boolean).join(' ')
    if (textToCheck) {
      const check = await msgSecCheck(textToCheck, 2)
      if (!check.passed) {
        uni.showToast({ title: t('diaryEdit.secBlocked'), icon: 'none' })
        return
      }
    }

    let saved: PinRecord
    if (props.editingPin?.id) {
      saved = await updatePin(props.editingPin.id, {
        category: category.value,
        name: cleanName,
        city: city.value.trim(),
        address: address.value.trim(),
        rating: rating.value,
        review: review.value.trim(),
        images: images.value,
        visited_at: visitedAt.value,
      })
      uni.showToast({ title: t('pinEdit.updated'), icon: 'success' })
    } else {
      saved = await createPin({
        couple: coupleId,
        author: userId,
        category: category.value,
        poi_id: poiId.value,
        name: cleanName,
        address: address.value.trim(),
        lat: lat.value,
        lng: lng.value,
        adcode: adcode.value,
        city: city.value.trim(),
        rating: rating.value,
        review: review.value.trim(),
        images: images.value,
        visited_at: visitedAt.value,
      })
      uni.showToast({ title: t('pinEdit.created'), icon: 'success' })
    }
    popupVisible.value = false
    emit('saved', saved)
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="bottom"
    custom-style="border-top-left-radius: 40rpx; border-top-right-radius: 40rpx; padding: 24rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <scroll-view scroll-y class="sheet-scroll">
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <view class="handle-bar" />
        <text class="modal-title">{{ editingPin ? t('pinEdit.editTitle') : t('pinEdit.newTitle') }}</text>

        <view class="cat-row">
          <view
            class="cat-chip"
            :class="{ active: category === 'food' }"
            @click="category = 'food'"
          >
            <text class="cat-text">🍜 {{ t('map.catFood') }}</text>
          </view>
          <view
            class="cat-chip"
            :class="{ active: category === 'travel' }"
            @click="category = 'travel'"
          >
            <text class="cat-text">✈️ {{ t('map.catTravel') }}</text>
          </view>
        </view>

        <input
          v-model="name"
          class="er-input"
          type="text"
          maxlength="80"
          :placeholder="t('pinEdit.namePlaceholder')"
        />

        <input
          v-model="city"
          class="er-input"
          type="text"
          maxlength="40"
          :placeholder="t('pinEdit.cityPlaceholder')"
        />

        <input
          v-model="address"
          class="er-input"
          type="text"
          maxlength="200"
          :placeholder="t('pinEdit.addrPlaceholder')"
        />

        <picker mode="date" :value="visitedAt" @change="onDateChange">
          <view class="er-input picker-row">
            <text class="picker-label">{{ t('pinEdit.visitedAt') }}</text>
            <text class="picker-val">{{ visitedAt }} 📅</text>
          </view>
        </picker>

        <view class="rating-row">
          <text class="rating-label">{{ t('pinEdit.rating') }}：</text>
          <view class="stars-wrap">
            <text
              v-for="s in [1, 2, 3, 4, 5]"
              :key="s"
              class="star-icon"
              :class="{ active: s <= rating }"
              @click="rating = s"
            >
              ★
            </text>
          </view>
        </view>

        <textarea
          v-model="review"
          class="review-textarea"
          maxlength="1000"
          :placeholder="t('pinEdit.reviewPlaceholder')"
        />

        <view class="photo-bar">
          <view class="photo-btn" @click="handleChoosePhotos">
            <text class="photo-btn-text">
              {{ uploading ? t('common.loading') : `🖼️ ${t('pinEdit.photos', { n: images.length })}` }}
            </text>
          </view>
        </view>

        <view v-if="images.length > 0" class="thumb-row">
          <view v-for="(img, idx) in images" :key="img" class="thumb-box">
            <image class="thumb-img" :src="img" mode="aspectFill" />
            <view class="thumb-del" @click="removeImage(idx)">
              <text class="thumb-del-x">×</text>
            </view>
          </view>
        </view>

        <wd-button
          type="primary"
          block
          :loading="saving || uploading"
          @click="handleSave"
        >
          {{ t('pinEdit.save') }}
        </wd-button>
      </view>
    </scroll-view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.sheet-scroll {
  max-height: 78vh;
}

.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
  align-self: center;
}

.modal-title {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--er-text);
}

.cat-row {
  display: flex;
  gap: 16rpx;
}

.cat-chip {
  padding: 12rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 2rpx solid transparent;

  &.active {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary-dark);

    .cat-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.cat-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.er-input {
  height: 82rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 27rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picker-label {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.picker-val {
  font-size: 26rpx;
  color: var(--er-text);
}

.rating-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.rating-label {
  font-size: 26rpx;
  color: var(--er-text);
}

.stars-wrap {
  display: flex;
  gap: 10rpx;
}

.star-icon {
  font-size: 40rpx;
  color: var(--er-border);

  &.active {
    color: var(--er-primary-dark);
  }
}

.review-textarea {
  width: 100%;
  height: 150rpx;
  padding: 20rpx 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 26rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.photo-bar {
  display: flex;
}

.photo-btn {
  padding: 12rpx 24rpx;
  border-radius: 999rpx;
  border: 1rpx solid var(--er-border);
  background-color: var(--er-surface);
}

.photo-btn-text {
  font-size: 24rpx;
  color: var(--er-primary-dark);
}

.thumb-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.thumb-box {
  position: relative;
  width: 130rpx;
  height: 130rpx;
}

.thumb-img {
  width: 100%;
  height: 100%;
  border-radius: 16rpx;
}

.thumb-del {
  position: absolute;
  top: 4rpx;
  right: 4rpx;
  width: 34rpx;
  height: 34rpx;
  border-radius: 999rpx;
  background-color: rgba(0, 0, 0, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
}

.thumb-del-x {
  color: #ffffff;
  font-size: 24rpx;
}
</style>
