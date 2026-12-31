<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from '@/composables/useI18n'
import { useThemeStore } from '@/stores/theme'

const props = defineProps<{
  modelValue: boolean
  docType: 'terms' | 'privacy'
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const themeStore = useThemeStore()
const { t } = useI18n()

const title = computed(() =>
  props.docType === 'terms' ? t('legal.termsTitle') : t('legal.privacyTitle')
)

function closeModal() {
  emit('update:modelValue', false)
}
</script>

<template>
  <wd-popup
    :model-value="modelValue"
    position="center"
    custom-style="width: 660rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view class="legal-modal" :style="themeStore.themeStyleVars">
      <text class="legal-title">{{ title }}</text>
      <scroll-view scroll-y class="legal-scroll">
        <text class="legal-body" user-select>
          {{ docType === 'terms' ? t('legal.termsBody') : t('legal.privacyBody') }}
        </text>
      </scroll-view>
      <wd-button type="primary" block @click="closeModal">{{ t('legal.readBtn') }}</wd-button>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.legal-modal {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.legal-title {
  font-size: 34rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.legal-scroll {
  max-height: 680rpx;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.legal-body {
  font-size: 25rpx;
  line-height: 1.7;
  color: var(--er-text);
  white-space: pre-wrap;
}
</style>
