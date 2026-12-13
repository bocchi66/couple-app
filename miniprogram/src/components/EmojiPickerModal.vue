<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useThemeStore } from '@/stores/theme'

export type EmojiCategoryKey = 'chore' | 'reward' | 'love' | 'face' | 'daily'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    title?: string
    defaultCategory?: EmojiCategoryKey
  }>(),
  {
    title: '选择表情',
    defaultCategory: 'love',
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'select', emoji: string): void
}>()

const themeStore = useThemeStore()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const categories: Array<{ key: EmojiCategoryKey; label: string; items: string[] }> = [
  {
    key: 'chore',
    label: '家务',
    items: ['🏠', '🍽️', '🗑️', '🛒', '🍳', '👕', '🚿', '🛏️', '🌱', '📦', '🛠️', '✨'],
  },
  {
    key: 'reward',
    label: '心愿',
    items: ['🎁', '🥤', '💆', '✨', '🍲', '🎬', '🍰', '💐', '🎟️', '🛍️', '☕', '✈️'],
  },
  {
    key: 'love',
    label: '爱意',
    items: ['❤️', '💗', '😘', '😍', '🤗', '💕', '💍', '🌹', '💞', '💓', '💌', '💖'],
  },
  {
    key: 'face',
    label: '表情',
    items: ['😊', '😂', '🤣', '😢', '😌', '😋', '😜', '😴', '😭', '💭', '🍵', '😉'],
  },
  {
    key: 'daily',
    label: '生活',
    items: ['☀️', '⛅', '🌧️', '❄️', '🌈', '🌸', '🍀', '🔥', '👍', '👏', '🎉', '💯'],
  },
]

const activeTab = ref<EmojiCategoryKey>(props.defaultCategory)

watch(
  () => [props.modelValue, props.defaultCategory] as const,
  ([visible, defCat]) => {
    if (visible && defCat) {
      activeTab.value = defCat
    }
  },
  { immediate: true }
)

const currentItems = computed(
  () => categories.find((c) => c.key === activeTab.value)?.items || categories[0].items
)

function handleSelect(emoji: string) {
  emit('select', emoji)
  popupVisible.value = false
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="bottom"
    :z-index="120"
    custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 32rpx 36rpx 48rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="emoji-modal" :style="themeStore.themeStyleVars">
      <view class="modal-head">
        <text class="modal-title">{{ title }}</text>
        <text class="modal-close" @click="popupVisible = false">关闭</text>
      </view>

      <view class="cat-tabs">
        <view
          v-for="cat in categories"
          :key="cat.key"
          class="cat-tab"
          :class="{ active: activeTab === cat.key }"
          @click="activeTab = cat.key"
        >
          <text class="cat-text">{{ cat.label }}</text>
        </view>
      </view>

      <view class="emoji-grid">
        <view
          v-for="emoji in currentItems"
          :key="emoji"
          class="emoji-cell"
          @click="handleSelect(emoji)"
        >
          <text class="emoji-char">{{ emoji }}</text>
        </view>
      </view>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.emoji-modal {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
}

.modal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.modal-title {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--er-text);
}

.modal-close {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.cat-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
}

.cat-tab {
  padding: 10rpx 20rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);

  &.active {
    background-color: var(--er-pill-bg);

    .cat-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.cat-text {
  font-size: 24rpx;
  color: var(--er-text);
}

.emoji-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14rpx;
}

.emoji-cell {
  height: 82rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  display: flex;
  align-items: center;
  justify-content: center;
}

.emoji-char {
  font-size: 40rpx;
}
</style>
