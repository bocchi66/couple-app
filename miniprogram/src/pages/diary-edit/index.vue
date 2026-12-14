<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { msgSecCheck } from '@/api/auth'
import {
  createDiary,
  getDiary,
  listPins,
  normalizeStringArray,
  updateDiary,
} from '@/api/diary'
import { uploadImageWithLiveSupport } from '@/api/upload'
import EmojiPickerModal from '@/components/EmojiPickerModal.vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { DiaryVisibility, PinRecord } from '@/types/api'
import { formatDateOnly } from '@/utils/date'
import { ensurePageAccess } from '@/utils/guard'
import { isLivePhotoUrl, stripLiveFragment } from '@/utils/livePhoto'

const authStore = useAuthStore()
const themeStore = useThemeStore()

const editingId = ref('')
const todayStr = formatDateOnly(new Date())
const diaryDate = ref(todayStr)
const visibility = ref<DiaryVisibility>('couple')
const mood = ref('开心')
const weather = ref('晴')
const content = ref('')
const images = ref<string[]>([])
const selectedPinId = ref('')
const pins = ref<PinRecord[]>([])

const uploading = ref(false)
const saving = ref(false)
const showEmojiModal = ref(false)

const moodTags = computed(() => {
  const custom = authStore.couple?.diary_mood_tags
  return Array.isArray(custom) && custom.length > 0
    ? custom
    : ['开心', '甜蜜', '平静', '充实', '想你', '疲惫']
})

const weatherTags = computed(() => {
  const custom = authStore.couple?.diary_weather_tags
  return Array.isArray(custom) && custom.length > 0
    ? custom
    : ['晴', '多云', '阴', '小雨', '大雨', '雪', '微风']
})

const pinPickerRange = computed(() => [
  '不关联足迹地点',
  ...pins.value.map((p) => (p.city ? `${p.name}（${p.city}）` : p.name)),
])

const selectedPinIndex = computed(() => {
  if (!selectedPinId.value) return 0
  const idx = pins.value.findIndex((p) => p.id === selectedPinId.value)
  return idx >= 0 ? idx + 1 : 0
})

onLoad(async (query) => {
  const id = typeof query?.id === 'string' ? query.id.trim() : ''
  editingId.value = id
  if (id) {
    uni.setNavigationBarTitle({ title: '编辑日记' })
  }

  try {
    const pinRes = await listPins(200)
    pins.value = pinRes.items || []
  } catch {
    pins.value = []
  }

  if (id) {
    try {
      const record = await getDiary(id)
      diaryDate.value = record.diary_date || formatDateOnly(new Date())
      visibility.value = record.visibility || 'couple'
      mood.value = record.mood || moodTags.value[0]
      weather.value = record.weather || weatherTags.value[0]
      content.value = record.content || ''
      images.value = normalizeStringArray(record.images)
      selectedPinId.value = record.pin || ''
    } catch (err) {
      const message = err instanceof Error ? err.message : '加载日记失败'
      uni.showToast({ title: message, icon: 'none' })
    }
  }
})

onShow(() => {
  ensurePageAccess()
})

function onDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  if (detail?.value) {
    diaryDate.value = String(detail.value)
  }
}

function onPinChange(e: unknown) {
  const detail = (e as { detail?: { value?: number | string } })?.detail
  const idx = Number(detail?.value) || 0
  if (idx === 0) {
    selectedPinId.value = ''
  } else {
    selectedPinId.value = pins.value[idx - 1]?.id || ''
  }
}

function onEmojiSelected(emoji: string) {
  content.value += emoji
}

function handleChooseImages() {
  if (uploading.value) return
  const remain = 9 - images.value.length
  if (remain <= 0) {
    uni.showToast({ title: '最多上传 9 张图片', icon: 'none' })
    return
  }

  uni.chooseImage({
    count: remain,
    sizeType: ['original', 'compressed'],
    success: async (res) => {
      const paths = res.tempFilePaths || []
      if (paths.length === 0) return
      uploading.value = true
      try {
        for (const p of paths) {
          const uploaded = await uploadImageWithLiveSupport(p)
          images.value = [...images.value, uploaded.publicUrl]
        }
      } catch (err) {
        const message = err instanceof Error ? err.message : '上传图片失败'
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

function previewImage(url: string) {
  const cleanUrls = images.value.map((u) => stripLiveFragment(u))
  uni.previewImage({ urls: cleanUrls, current: stripLiveFragment(url) })
}

async function handleSubmit() {
  if (saving.value || uploading.value) return
  const cleanContent = content.value.trim()
  if (!cleanContent && images.value.length === 0) {
    uni.showToast({ title: '写点文字或上传一张照片吧', icon: 'none' })
    return
  }

  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!coupleId || !userId) {
    uni.showToast({ title: '请先登录并完成配对', icon: 'none' })
    return
  }

  saving.value = true
  try {
    if (cleanContent) {
      const check = await msgSecCheck(cleanContent, 2)
      if (!check.passed) {
        uni.showToast({ title: '内容包含违规词汇，请修改后再发布', icon: 'none' })
        return
      }
    }

    if (editingId.value) {
      await updateDiary(editingId.value, {
        content: cleanContent,
        mood: mood.value,
        weather: weather.value,
        images: images.value,
        visibility: visibility.value,
        diary_date: diaryDate.value,
        pin: selectedPinId.value,
      })
      uni.showToast({ title: '日记已更新', icon: 'success' })
    } else {
      await createDiary({
        couple: coupleId,
        author: userId,
        content: cleanContent,
        mood: mood.value,
        weather: weather.value,
        images: images.value,
        visibility: visibility.value,
        diary_date: diaryDate.value,
        pin: selectedPinId.value,
      })
      uni.showToast({ title: '已保存日记', icon: 'success' })
    }

    setTimeout(() => {
      uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/diary/index' }) })
    }, 300)
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <view class="er-page edit-page" :style="themeStore.themeStyleVars">
    <view class="er-card form-card">
      <view class="row-between">
        <picker mode="date" :value="diaryDate" :end="todayStr" @change="onDateChange">
          <view class="meta-pill">
            <text class="meta-text">📅 {{ diaryDate }} ›</text>
          </view>
        </picker>

        <view class="vis-switch">
          <view
            class="vis-pill"
            :class="{ active: visibility === 'couple' }"
            @click="visibility = 'couple'"
          >
            <text class="vis-text">共享给 TA</text>
          </view>
          <view
            class="vis-pill"
            :class="{ active: visibility === 'private' }"
            @click="visibility = 'private'"
          >
            <text class="vis-text">仅自己</text>
          </view>
        </view>
      </view>

      <view class="tag-section">
        <text class="tag-label">心情</text>
        <view class="tag-wrap">
          <view
            v-for="m in moodTags"
            :key="m"
            class="tag-pill"
            :class="{ active: mood === m }"
            @click="mood = m"
          >
            <text class="tag-text">{{ m }}</text>
          </view>
        </view>
      </view>

      <view class="tag-section">
        <text class="tag-label">天气</text>
        <view class="tag-wrap">
          <view
            v-for="w in weatherTags"
            :key="w"
            class="tag-pill"
            :class="{ active: weather === w }"
            @click="weather = w"
          >
            <text class="tag-text">{{ w }}</text>
          </view>
        </view>
      </view>

      <textarea
        v-model="content"
        class="diary-textarea"
        maxlength="5000"
        placeholder="记录今天的小事、心动瞬间或想对 TA 说的话..."
      />

      <view class="toolbar-row">
        <text class="emoji-btn" @click="showEmojiModal = true">☺ 插入 Emoji</text>
        <text class="count-hint">{{ content.length }}/5000</text>
      </view>

      <view class="tag-section">
        <text class="tag-label">照片（{{ images.length }}/9）</text>
        <view class="photo-grid">
          <view v-for="(img, idx) in images" :key="img" class="photo-slot">
            <image class="slot-img" :src="stripLiveFragment(img)" mode="aspectFill" @click="previewImage(img)" />
            <view v-if="isLivePhotoUrl(img)" class="live-badge">
              <text class="live-badge-text">LIVE</text>
            </view>
            <view class="slot-del" @click.stop="removeImage(idx)">
              <text class="slot-del-x">×</text>
            </view>
          </view>
          <view v-if="images.length < 9" class="photo-add" @click="handleChooseImages">
            <text class="add-plus">{{ uploading ? '…' : '+' }}</text>
          </view>
        </view>
      </view>

      <picker
        mode="selector"
        :range="pinPickerRange"
        :value="selectedPinIndex"
        @change="onPinChange"
      >
        <view class="pin-picker">
          <text class="pin-label">关联足迹地点</text>
          <text class="pin-val">{{ pinPickerRange[selectedPinIndex] }} ›</text>
        </view>
      </picker>
    </view>

    <wd-button
      type="primary"
      block
      :loading="saving || uploading"
      @click="handleSubmit"
    >
      {{ editingId ? '保存修改' : '发布日记' }}
    </wd-button>

    <EmojiPickerModal
      v-model="showEmojiModal"
      title="插入 Emoji"
      @select="onEmojiSelected"
    />
  </view>
</template>

<style lang="scss" scoped>
.edit-page {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  padding-bottom: 60rpx;
}

.form-card {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.row-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
}

.meta-pill {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
}

.meta-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.vis-switch {
  display: flex;
  background-color: var(--er-bg);
  border-radius: 999rpx;
  padding: 4rpx;
}

.vis-pill {
  padding: 8rpx 20rpx;
  border-radius: 999rpx;

  &.active {
    background-color: var(--er-pill-bg);

    .vis-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.vis-text {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.tag-section {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.tag-label {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.tag-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.tag-pill {
  padding: 8rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  border: 1rpx solid transparent;

  &.active {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary);

    .tag-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.tag-text {
  font-size: 24rpx;
  color: var(--er-text);
}

.diary-textarea {
  width: 100%;
  min-height: 260rpx;
  padding: 24rpx;
  border-radius: 24rpx;
  background-color: var(--er-bg);
  font-size: 28rpx;
  line-height: 1.6;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: -10rpx;
}

.emoji-btn {
  font-size: 25rpx;
  color: var(--er-primary-dark);
  padding: 6rpx 12rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.count-hint {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12rpx;
}

.photo-slot {
  position: relative;
  width: 100%;
  height: 186rpx;
}

.slot-img {
  width: 100%;
  height: 100%;
  border-radius: 18rpx;
}

.live-badge {
  position: absolute;
  left: 8rpx;
  bottom: 8rpx;
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
  background-color: rgba(0, 0, 0, 0.58);
}

.live-badge-text {
  font-size: 18rpx;
  font-weight: 700;
  color: #ffffff;
}

.slot-del {
  position: absolute;
  top: 8rpx;
  right: 8rpx;
  width: 40rpx;
  height: 40rpx;
  border-radius: 999rpx;
  background-color: rgba(0, 0, 0, 0.56);
  display: flex;
  align-items: center;
  justify-content: center;
}

.slot-del-x {
  color: #ffffff;
  font-size: 28rpx;
  line-height: 1;
}

.photo-add {
  height: 186rpx;
  border-radius: 18rpx;
  background-color: var(--er-bg);
  border: 2rpx dashed var(--er-border);
  display: flex;
  align-items: center;
  justify-content: center;
}

.add-plus {
  font-size: 48rpx;
  color: var(--er-text-muted);
}

.pin-picker {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
}

.pin-label {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.pin-val {
  font-size: 26rpx;
  color: var(--er-text);
}
</style>
