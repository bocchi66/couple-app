<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listDiaries, listPins, normalizeStringArray } from '@/api/diary'
import LivePhotoModal, { type LivePhotoSlideItem } from '@/components/LivePhotoModal.vue'
import { useAuthStore } from '@/stores/auth'
import { useMapFocusStore } from '@/stores/mapFocus'
import { useThemeStore } from '@/stores/theme'
import { ensurePageAccess } from '@/utils/guard'
import { isLivePhotoUrl, stripLiveFragment } from '@/utils/livePhoto'

const authStore = useAuthStore()
const themeStore = useThemeStore()
const mapFocusStore = useMapFocusStore()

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
    const [dRes, pRes] = await Promise.allSettled([listDiaries(1, 200), listPins(200)])
    const collected: PhotoItem[] = []

    if (dRes.status === 'fulfilled') {
      for (const d of dRes.value.items || []) {
        const imgs = normalizeStringArray(d.images)
        const dateStr = (d.diary_date || d.created || '').slice(0, 10)
        const meta = [d.mood, d.weather].filter(Boolean).join(' · ')
        for (const url of imgs) {
          collected.push({
            url,
            source: 'diary',
            sourceId: d.id,
            date: dateStr,
            title: meta || '双人日记',
            snippet: d.content || '',
          })
        }
      }
    }

    if (pRes.status === 'fulfilled') {
      for (const p of pRes.value.items || []) {
        const imgs = normalizeStringArray(p.images)
        const dateStr = (p.visited_at || p.created || '').slice(0, 10)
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
    const label = m ? `${m[1]}年${Number(m[2])}月` : '更早'
    const list = map.get(label) || []
    list.push({ item, globalIndex: idx })
    map.set(label, list)
  })
  return Array.from(map.entries()).map(([label, items]) => ({
    label,
    items,
  }))
})

onShow(() => {
  const allowed = ensurePageAccess()
  if (!allowed) return
  loadPhotos()
})

function previewPhoto(globalIndex: number) {
  liveModalIndex.value = globalIndex
  showLiveModal.value = true
}

function handleJumpToSource(item: LivePhotoSlideItem) {
  if (!item.sourceId) return
  if (item.source === 'pin') {
    mapFocusStore.focusPin(item.sourceId)
  } else if (item.source === 'diary') {
    mapFocusStore.focusDiary(item.sourceId)
  }
}
</script>

<template>
  <view class="er-page album-page" :style="themeStore.themeStyleVars">
    <view class="filter-row">
      <view
        v-for="tab in [
          { key: 'all', label: '全部' },
          { key: 'diary', label: '日记' },
          { key: 'pin', label: '足迹' },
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
      <text class="empty-text">正在加载照片墙...</text>
    </view>

    <view v-else-if="groupedPhotos.length === 0" class="er-card empty-card">
      <text class="empty-text">还没有上传照片，写日记或打卡足迹时添加的照片会汇集在这里</text>
    </view>

    <view v-else class="groups-col">
      <view v-for="group in groupedPhotos" :key="group.label" class="group-block">
        <text class="group-title">{{ group.label }} ({{ group.items.length }} 张)</text>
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
