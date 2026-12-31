<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listDiaries, listPins, normalizeStringArray } from '@/api/diary'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import LivePhotoModal, { type LivePhotoSlideItem } from '@/components/LivePhotoModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useMapFocusStore } from '@/stores/mapFocus'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import { ensurePageAccess } from '@/utils/guard'
import { formatUtcToLocalDate } from '@/utils/date'
import { isLivePhotoUrl, stripLiveFragment } from '@/utils/livePhoto'

const authStore = useAuthStore()
const themeStore = useThemeStore()
const mapFocusStore = useMapFocusStore()
const remoteConfigStore = useRemoteConfigStore()
const { t, applyNavTitle } = useI18n()

type SourceFilter = 'all' | 'diary' | 'pin'

interface PhotoItem extends LivePhotoSlideItem {
  source: 'diary' | 'pin'
  sourceId: string
  date: string
}

const sourceFilter = ref<SourceFilter>('all')
const allPhotos = ref<PhotoItem[]>([])
const loading = ref(false)

const showLiveModal = ref(false)
const liveModalIndex = ref(0)

async function loadPhotos() {
  if (!authStore.isPaired) return
  loading.value = true
  try {
    const [dRes, pRes] = await Promise.allSettled([
      remoteConfigStore.showDiary ? listDiaries(1, 200) : Promise.resolve({ items: [] }),
      remoteConfigStore.showMap ? listPins(200) : Promise.resolve({ items: [] }),
    ])
    const collected: PhotoItem[] = []

    if (remoteConfigStore.showDiary && dRes.status === 'fulfilled') {
      for (const d of dRes.value.items || []) {
        const imgs = normalizeStringArray(d.images)
        const dateStr = d.diary_date || formatUtcToLocalDate(d.created)
        const meta = [d.mood, d.weather].filter(Boolean).join(' · ')
        for (const url of imgs) {
          collected.push({
            url,
            source: 'diary',
            sourceId: d.id,
            date: dateStr,
            title: meta || t('album.defaultDiaryTitle'),
            snippet: d.content || '',
          })
        }
      }
    }

    if (remoteConfigStore.showMap && pRes.status === 'fulfilled') {
      for (const p of pRes.value.items || []) {
        const imgs = normalizeStringArray(p.images)
        const dateStr = p.visited_at || formatUtcToLocalDate(p.created)
        for (const url of imgs) {
          collected.push({
            url,
            source: 'pin',
            sourceId: p.id,
            date: dateStr,
            title: p.city ? `${p.name}（${p.city}）` : p.name,
            snippet: p.review || p.address || '',
          })
        }
      }
    }

    collected.sort((a, b) => b.date.localeCompare(a.date))
    allPhotos.value = collected
  } finally {
    loading.value = false
  }
}

const filteredPhotos = computed(() => {
  if (sourceFilter.value === 'all') return allPhotos.value
  return allPhotos.value.filter((p) => p.source === sourceFilter.value)
})

interface PhotoGroup {
  label: string
  items: Array<{ item: PhotoItem; globalIndex: number }>
}

const groupedPhotos = computed<PhotoGroup[]>(() => {
  const map = new Map<string, Array<{ item: PhotoItem; globalIndex: number }>>()
  filteredPhotos.value.forEach((item, idx) => {
    const m = /^(\d{4})-(\d{2})/.exec(item.date)
    const label = m ? `${m[1]}-${m[2]}` : t('album.earlier')
    const list = map.get(label) || []
    list.push({ item, globalIndex: idx })
    map.set(label, list)
  })
  return Array.from(map.entries()).map(([label, items]) => ({
    label,
    items,
  }))
})

onShow(async () => {
  await remoteConfigStore.fetchPublicConfig()
  if (!remoteConfigStore.showAlbum) {
    uni.navigateBack({
      fail: () => {
        uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
      },
    })
    return
  }
  applyNavTitle('nav.album')
  const allowed = ensurePageAccess({ requireAuth: true })
  if (!allowed) return
  loadPhotos()
})

function previewPhoto(globalIndex: number) {
  liveModalIndex.value = globalIndex
  showLiveModal.value = true
}

function handleJumpToSource(item: LivePhotoSlideItem) {
  if (!item.sourceId) return
  if (item.source === 'pin' && remoteConfigStore.showMap) {
    mapFocusStore.focusPin(item.sourceId)
  } else if (item.source === 'diary' && remoteConfigStore.showDiary) {
    mapFocusStore.focusDiary(item.sourceId)
  }
}
</script>

<template>
  <view
    class="er-page album-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <view v-if="remoteConfigStore.showDiary && remoteConfigStore.showMap" class="filter-row">
      <view
        v-for="tab in [
          { key: 'all', label: t('common.all') },
          { key: 'diary', label: t('album.tabDiary') },
          { key: 'pin', label: t('album.tabPin') },
        ]"
        :key="tab.key"
        class="filter-pill"
        :class="{ active: sourceFilter === tab.key }"
        @click="sourceFilter = tab.key as SourceFilter"
      >
        <text class="filter-text">{{ tab.label }}</text>
      </view>
    </view>

    <view v-if="loading && allPhotos.length === 0" class="er-card empty-card">
      <text class="empty-text">{{ t('album.loading') }}</text>
    </view>

    <view v-else-if="groupedPhotos.length === 0" class="er-card empty-card">
      <text class="empty-text">{{ t('album.empty') }}</text>
    </view>

    <view v-else class="groups-col">
      <view v-for="group in groupedPhotos" :key="group.label" class="group-block">
        <text class="group-title">{{ t('album.count', { label: group.label, n: group.items.length }) }}</text>
        <view class="photo-grid">
          <view
            v-for="entry in group.items"
            :key="`${group.label}_${entry.globalIndex}`"
            class="photo-tile-wrap"
            @click="previewPhoto(entry.globalIndex)"
          >
            <image
              class="photo-tile"
              :src="stripLiveFragment(entry.item.url)"
              mode="aspectFill"
            />
            <view v-if="isLivePhotoUrl(entry.item.url)" class="live-badge">
              <text class="live-badge-text">LIVE</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <LivePhotoModal
      v-model="showLiveModal"
      :items="filteredPhotos"
      :initial-index="liveModalIndex"
      @jump="handleJumpToSource"
    />
  </view>
</template>

<style lang="scss" scoped>
.album-page {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  padding-bottom: 60rpx;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.filter-pill {
  padding: 12rpx 28rpx;
  border-radius: 24rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);

  &.active {
    background-color: var(--er-pill-bg);
    border-color: transparent;

    .filter-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.filter-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.empty-card {
  padding: 40rpx 32rpx;
  text-align: center;
}

.empty-text {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.groups-col {
  display: flex;
  flex-direction: column;
  gap: 28rpx;
}

.group-block {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.group-title {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-text);
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12rpx;
}

.photo-tile-wrap {
  position: relative;
  width: 100%;
  height: 214rpx;
  border-radius: 20rpx;
  overflow: hidden;
}

.photo-tile {
  width: 100%;
  height: 100%;
}

.live-badge {
  position: absolute;
  right: 8rpx;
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
</style>
