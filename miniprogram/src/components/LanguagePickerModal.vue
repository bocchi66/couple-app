<script setup lang="ts">
import { useI18n } from '@/composables/useI18n'
import type { Locale } from '@/i18n/types'
import { useThemeStore } from '@/stores/theme'

defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'changed', locale: Locale): void
}>()

const themeStore = useThemeStore()
const { t, locale, localeOptions, setLocale } = useI18n()

function handleSelect(next: Locale) {
  setLocale(next)
  emit('changed', next)
  emit('update:modelValue', false)
  uni.showToast({ title: t('lang.switched'), icon: 'none' })
}
</script>

<template>
  <wd-popup
    :model-value="modelValue"
    position="center"
    custom-style="width: 600rpx; border-radius: 32rpx; padding: 34rpx; background: var(--er-surface); box-sizing: border-box;"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view class="lang-modal" :style="themeStore.themeStyleVars">
      <text class="lang-title">{{ t('lang.title') }}</text>
      <view class="lang-list">
        <view
          v-for="opt in localeOptions"
          :key="opt.key"
          class="lang-item"
          :class="{ active: locale === opt.key }"
          @click="handleSelect(opt.key)"
        >
          <text class="lang-item-label">{{ opt.label }}</text>
          <text v-if="locale === opt.key" class="lang-check">✓</text>
        </view>
      </view>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.lang-modal {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.lang-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.lang-list {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.lang-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 2rpx solid transparent;

  &.active {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary);

    .lang-item-label {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.lang-item-label {
  font-size: 28rpx;
  color: var(--er-text);
}

.lang-check {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}
</style>
