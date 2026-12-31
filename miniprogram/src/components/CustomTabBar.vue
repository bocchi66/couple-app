<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from '@/composables/useI18n'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'

export type TabKey = 'home' | 'diary' | 'map' | 'house' | 'profile'

const props = defineProps<{
  active: TabKey
}>()

const remoteConfigStore = useRemoteConfigStore()
const themeStore = useThemeStore()
const { t } = useI18n()

interface TabItem {
  key: TabKey
  icon: string
  activeIcon?: string
  label: string
  url: string
}

const tabs = computed<TabItem[]>(() => {
  const list: TabItem[] = []
  if (remoteConfigStore.showHome) {
    list.push({ key: 'home', icon: 'heart', activeIcon: 'heart-filled', label: t('tab.home'), url: '/pages/home/index' })
  }
  list.push(
    remoteConfigStore.showDiary
      ? { key: 'diary', icon: 'books', label: t('tab.diary'), url: '/pages/diary/index' }
      : { key: 'diary', icon: 'list', label: t('house.tabTodo'), url: '/pages/diary/index' }
  )
  if (remoteConfigStore.showMap) {
    list.push({ key: 'map', icon: 'location', label: t('tab.map'), url: '/pages/map/index' })
  }
  if (remoteConfigStore.showHouse) {
    list.push({ key: 'house', icon: 'home', label: t('tab.house'), url: '/pages/house/index' })
  }
  list.push({ key: 'profile', icon: 'user', label: t('tab.profile'), url: '/pages/profile/index' })
  return list
})

function switchTab(item: TabItem) {
  if (item.key === props.active) return
  uni.switchTab({ url: item.url })
}

const tabBarStyle = computed(() => {
  if (!themeStore.liquidGlass.enabled) {
    return themeStore.themeStyleVars
  }
  const glassBg = themeStore.isDark
    ? 'rgba(38, 30, 33, 0.86)'
    : 'rgba(255, 255, 255, 0.86)'
  return `${themeStore.themeStyleVars};background-color:${glassBg}`
})
</script>

<template>
  <view
    class="er-tabbar"
    :class="{ glass: themeStore.liquidGlass.enabled }"
    :style="tabBarStyle"
  >
    <view
      v-for="item in tabs"
      :key="item.key"
      class="er-tab-item"
      :class="{ active: active === item.key }"
      @click="switchTab(item)"
    >
      <view class="er-tab-icon-pill">
        <wd-icon
          :name="active === item.key && item.activeIcon ? item.activeIcon : item.icon"
          size="20px"
          :color="active === item.key ? themeStore.activePalette.primaryDark : themeStore.activePalette.textMuted"
        />
      </view>
      <text class="er-tab-label">{{ item.label }}</text>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.er-tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 120;
  height: 104rpx;
  padding-bottom: env(safe-area-inset-bottom);
  background-color: var(--er-surface);
  border-top: 1rpx solid var(--er-border);
  display: flex;
  align-items: center;
  justify-content: space-around;
  box-sizing: content-box;

  &.glass {
    backdrop-filter: blur(20px) saturate(1.5);
    -webkit-backdrop-filter: blur(20px) saturate(1.5);
    border-top: 1rpx solid var(--er-glass-border, rgba(255, 255, 255, 0.85));
    box-shadow: 0 -8rpx 28rpx rgba(31, 20, 24, 0.08);
  }
}

.er-tab-item {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4rpx;

  &.active {
    .er-tab-icon-pill {
      background-color: var(--er-pill-bg);
    }

    .er-tab-label {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.er-tab-icon-pill {
  padding: 6rpx 24rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.2s ease;
}

.er-tab-label {
  font-size: 21rpx;
  color: var(--er-text-muted);
}
</style>
