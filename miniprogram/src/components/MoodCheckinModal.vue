<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createMood, updateMood } from '@/api/home'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { MoodRecord } from '@/types/api'
import { getAllMoodOptions } from '@/utils/mood'

const props = defineProps<{
  modelValue: boolean
  date: string
  existingMood?: MoodRecord | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved'): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const moodOptions = computed(() => getAllMoodOptions(authStore.couple?.custom_moods))
const selectedKey = ref('happy')
const note = ref('')
const saving = ref(false)

watch(
  () => [props.modelValue, props.existingMood] as const,
  ([visible, existing]) => {
    if (!visible) return
    selectedKey.value = existing?.mood || 'happy'
    note.value = existing?.note || ''
  },
  { immediate: true }
)

async function handleSubmit() {
  if (saving.value) return
  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!coupleId || !userId) {
    uni.showToast({ title: t('diaryEdit.needPair'), icon: 'none' })
    return
  }

  saving.value = true
  try {
    if (props.existingMood?.id) {
      await updateMood(props.existingMood.id, {
        mood: selectedKey.value,
        note: note.value.trim(),
      })
      uni.showToast({ title: t('mood.updated'), icon: 'success' })
    } else {
      await createMood({
        couple: coupleId,
        user: userId,
        date: props.date,
        mood: selectedKey.value,
        note: note.value.trim(),
      })
      uni.showToast({ title: t('mood.saved'), icon: 'success' })
    }
    popupVisible.value = false
    emit('saved')
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="center"
    custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="modal-wrap" :style="themeStore.themeStyleVars">
      <text class="modal-title">{{ t('mood.title', { date }) }}</text>

      <view class="mood-grid">
        <view
          v-for="opt in moodOptions"
          :key="opt.key"
          class="mood-item"
          :class="{ active: selectedKey === opt.key }"
          @click="selectedKey = opt.key"
        >
          <text class="mood-emoji">{{ opt.emoji }}</text>
          <text class="mood-label">{{ opt.label }}</text>
        </view>
      </view>

      <textarea
        v-model="note"
        class="mood-textarea"
        maxlength="120"
        :placeholder="t('mood.notePlaceholder')"
      />

      <wd-button type="primary" block :loading="saving" @click="handleSubmit">
        {{ t('mood.saveBtn') }}
      </wd-button>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.modal-title {
  font-size: 34rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.modal-date {
  font-size: 24rpx;
  color: var(--er-text-muted);
  margin-top: -10rpx;
}

.mood-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14rpx;
}

.mood-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
  padding: 16rpx 8rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 2rpx solid transparent;

  &.active {
    border-color: var(--er-primary);
    background-color: rgba(232, 160, 168, 0.16);
  }
}

.mood-emoji {
  font-size: 40rpx;
}

.mood-label {
  font-size: 22rpx;
  color: var(--er-text);
}

.mood-textarea {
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
</style>
