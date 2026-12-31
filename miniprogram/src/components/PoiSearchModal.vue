<script setup lang="ts">
import { computed, ref } from 'vue'
import { searchPoi } from '@/api/auth'
import { useI18n } from '@/composables/useI18n'
import { useThemeStore } from '@/stores/theme'
import type { PoiItem } from '@/types/api'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'select', poi: PoiItem): void
  (e: 'useCurrentLocation'): void
}>()

const themeStore = useThemeStore()
const { t } = useI18n()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const keywords = ref('')
const loading = ref(false)
const results = ref<PoiItem[]>([])
const searched = ref(false)

async function handleSearch() {
  const kw = keywords.value.trim()
  if (!kw) {
    uni.showToast({ title: t('poi.needKw'), icon: 'none' })
    return
  }
  if (loading.value) return
  loading.value = true
  searched.value = true
  try {
    const res = await searchPoi({ keywords: kw, page: 1, page_size: 15 })
    results.value = res.items || []
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    loading.value = false
  }
}

function selectItem(poi: PoiItem) {
  popupVisible.value = false
  emit('select', poi)
}

function handleUseCurrent() {
  popupVisible.value = false
  emit('useCurrentLocation')
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="bottom"
    custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 28rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="modal-wrap" :style="themeStore.themeStyleVars">
      <view class="handle-bar" />
      <view class="head-row">
        <text class="modal-title">{{ t('poi.title') }}</text>
        <text class="current-link" @click="handleUseCurrent">{{ t('poi.useCurrent') }}</text>
      </view>

      <view class="search-row">
        <input
          v-model="keywords"
          class="search-input"
          type="text"
          confirm-type="search"
          :placeholder="t('poi.placeholder')"
          @confirm="handleSearch"
        />
        <wd-button size="small" type="primary" :loading="loading" @click="handleSearch">
          {{ t('poi.searchBtn') }}
        </wd-button>
      </view>

      <scroll-view scroll-y class="result-list">
        <view v-if="results.length === 0" class="empty-box">
          <text class="empty-text">
            {{ searched ? t('poi.noResult') : t('poi.empty') }}
          </text>
        </view>

        <view
          v-for="item in results"
          :key="item.id || `${item.name}_${item.longitude}`"
          class="poi-row"
          @click="selectItem(item)"
        >
          <text class="poi-name">{{ item.name }}</text>
          <text class="poi-addr">
            {{ [item.city || item.province, item.district, item.address].filter(Boolean).join(' · ') }}
          </text>
        </view>
      </scroll-view>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
  align-self: center;
}

.head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.modal-title {
  font-size: 34rpx;
  font-weight: 700;
  color: var(--er-text);
}

.current-link {
  font-size: 25rpx;
  color: var(--er-primary-dark);
}

.search-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.search-input {
  flex: 1;
  height: 80rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 27rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.result-list {
  max-height: 520rpx;
}

.empty-box {
  padding: 40rpx 12rpx;
  text-align: center;
}

.empty-text {
  font-size: 25rpx;
  color: var(--er-text-muted);
}

.poi-row {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: 20rpx 12rpx;
  border-bottom: 1rpx solid var(--er-border);
}

.poi-name {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--er-text);
}

.poi-addr {
  font-size: 23rpx;
  color: var(--er-text-muted);
}
</style>
