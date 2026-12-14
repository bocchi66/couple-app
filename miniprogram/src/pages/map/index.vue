<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { listPins, normalizeStringArray } from '@/api/diary'
import {
  calcDistanceMeters,
  formatDistance,
  listUserLocations,
  reportUserLocation,
} from '@/api/map'
import PinDetailModal from '@/components/PinDetailModal.vue'
import PinEditorModal, { type InitialPinDraft } from '@/components/PinEditorModal.vue'
import PoiSearchModal from '@/components/PoiSearchModal.vue'
import UnpairedGateCard from '@/components/UnpairedGateCard.vue'
import { useAuthStore } from '@/stores/auth'
import { useMapFocusStore } from '@/stores/mapFocus'
import { useThemeStore } from '@/stores/theme'
import type { PinRecord, PoiItem, UserLocationRecord } from '@/types/api'
import { formatRelativeTime } from '@/utils/date'
import { ensurePageAccess } from '@/utils/guard'

const CHINA_CENTER_LAT = 35.8617
const CHINA_CENTER_LNG = 104.1954
const CHINA_DEFAULT_SCALE = 4

const authStore = useAuthStore()
const themeStore = useThemeStore()
const mapFocusStore = useMapFocusStore()

const mapLat = ref(CHINA_CENTER_LAT)
const mapLng = ref(CHINA_CENTER_LNG)
const mapScale = ref(CHINA_DEFAULT_SCALE)

const pins = ref<PinRecord[]>([])
const locations = ref<UserLocationRecord[]>([])
const categoryFilter = ref<'all' | 'food' | 'travel'>('all')
const refreshing = ref(false)
const locating = ref(false)

const showPoiSearch = ref(false)
const showPinEditor = ref(false)
const pinDraft = ref<InitialPinDraft | PoiItem | null>(null)
const editingPin = ref<PinRecord | null>(null)

const showPinDetail = ref(false)
const activePin = ref<PinRecord | null>(null)
const showCitySheet = ref(false)

const filteredPins = computed(() => {
  if (categoryFilter.value === 'all') return pins.value
  return pins.value.filter((p) => p.category === categoryFilter.value)
})

const litCitiesCount = computed(() => {
  const set = new Set<string>()
  for (const p of pins.value) {
    const c = (p.city || '').trim()
    if (c) set.add(c)
  }
  return set.size
})

const cityPinGroups = computed(() => {
  const map = new Map<string, PinRecord[]>()
  for (const p of pins.value) {
    const cityName = (p.city || '').trim() || '其他地点'
    const list = map.get(cityName) || []
    list.push(p)
    map.set(cityName, list)
  }
  return Array.from(map.entries()).map(([city, list]) => ({
    city,
    pins: list,
  }))
})

const myLocation = computed(
  () => locations.value.find((l) => l.user === authStore.user?.id) || null
)

const partnerLocation = computed(
  () => locations.value.find((l) => l.user === authStore.partner?.id) || null
)

const isSharing = computed(() => myLocation.value?.sharing !== false)

const distanceLabel = computed(() => {
  const me = myLocation.value
  const ta = partnerLocation.value
  if (
    !me ||
    !ta ||
    !me.sharing ||
    !ta.sharing ||
    (!me.lat && !me.lng) ||
    (!ta.lat && !ta.lng)
  ) {
    return '暂未获取到双方距离'
  }
  const meters = calcDistanceMeters(me.lat, me.lng, ta.lat, ta.lng)
  return `相距 ${formatDistance(meters)}`
})

const partnerTimeLabel = computed(() => {
  const ta = partnerLocation.value
  if (!ta) return '对方暂未定位'
  if (!ta.sharing) return '对方已关闭共享'
  return ta.updated_at ? `对方 ${formatRelativeTime(ta.updated_at)}` : '对方已定位'
})

interface MarkerMeta {
  kind: 'pin' | 'self' | 'partner'
  pin?: PinRecord
  lat: number
  lng: number
}

const markerBundle = computed(() => {
  const markers: Record<string, unknown>[] = []
  const metaMap = new Map<number, MarkerMeta>()
  let nextId = 1

  for (const p of filteredPins.value) {
    if (!p.lat && !p.lng) continue
    const id = nextId++
    const prefix = p.category === 'travel' ? '✈️' : '🍜'
    markers.push({
      id,
      latitude: p.lat,
      longitude: p.lng,
      width: 26,
      height: 32,
      callout: {
        content: `${prefix} ${p.name}`,
        color: '#3D2C2E',
        fontSize: 12,
        borderRadius: 12,
        bgColor: '#FFFFFF',
        padding: 6,
        display: 'ALWAYS',
      },
    })
    metaMap.set(id, { kind: 'pin', pin: p, lat: p.lat, lng: p.lng })
  }

  const ta = partnerLocation.value
  if (ta && ta.sharing && (ta.lat || ta.lng)) {
    const id = nextId++
    markers.push({
      id,
      latitude: ta.lat,
      longitude: ta.lng,
      width: 28,
      height: 34,
      callout: {
        content: `💗 ${authStore.partner?.nickname || 'TA'}`,
        color: '#FFFFFF',
        fontSize: 12,
        borderRadius: 12,
        bgColor: themeStore.activePalette.primaryDark,
        padding: 6,
        display: 'ALWAYS',
      },
    })
    metaMap.set(id, { kind: 'partner', lat: ta.lat, lng: ta.lng })
  }

  const me = myLocation.value
  if (me && me.sharing && (me.lat || me.lng)) {
    const id = nextId++
    markers.push({
      id,
      latitude: me.lat,
      longitude: me.lng,
      width: 28,
      height: 34,
      callout: {
        content: `📍 ${authStore.user?.nickname || '我'}`,
        color: '#FFFFFF',
        fontSize: 12,
        borderRadius: 12,
        bgColor: '#4A7499',
        padding: 6,
        display: 'ALWAYS',
      },
    })
    metaMap.set(id, { kind: 'self', lat: me.lat, lng: me.lng })
  }

  return { markers, metaMap }
})

async function loadMapData() {
  if (!authStore.isPaired) return
  const [pRes, lRes] = await Promise.allSettled([listPins(200), listUserLocations()])
  if (pRes.status === 'fulfilled') {
    pins.value = (pRes.value.items || []).map((item) => ({
      ...item,
      images: normalizeStringArray(item.images),
    }))
  }
  if (lRes.status === 'fulfilled') {
    locations.value = lRes.value.items || []
  }
}

function focusCoordinate(lat: number, lng: number, scale = 14) {
  mapLat.value = lat
  mapLng.value = lng
  mapScale.value = scale
}

function resetNationalView() {
  mapLat.value = CHINA_CENTER_LAT
  mapLng.value = CHINA_CENTER_LNG
  mapScale.value = CHINA_DEFAULT_SCALE
}

onShow(async () => {
  const allowed = ensurePageAccess()
  if (!allowed) return
  if (!authStore.isPaired) return

  await loadMapData()

  const focusId = mapFocusStore.consumeFocusPinId()
  if (focusId) {
    const target = pins.value.find((p) => p.id === focusId)
    if (target) {
      if (target.lat || target.lng) {
        focusCoordinate(target.lat, target.lng, 14)
      }
      activePin.value = target
      showPinDetail.value = true
    }
  }
})

async function handleRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await loadMapData()
    uni.showToast({ title: '已刷新', icon: 'none' })
  } finally {
    refreshing.value = false
  }
}

function requestCurrentCoords(): Promise<{ lat: number; lng: number }> {
  return new Promise((resolve, reject) => {
    uni.getLocation({
      type: 'gcj02',
      success: (res) => {
        resolve({ lat: res.latitude, lng: res.longitude })
      },
      fail: (err) => {
        reject(err)
      },
    })
  })
}

function promptLocationPermission() {
  uni.showModal({
    title: '需要位置权限',
    content: '开启定位权限后，才能上报实时位置并与伴侣计算距离。是否前往设置开启？',
    confirmColor: themeStore.activePalette.primaryDark,
    success: (res) => {
      if (res.confirm) {
        uni.openSetting()
      }
    },
  })
}

async function reportSelfLocation(focusAfter = true) {
  if (locating.value) return
  locating.value = true
  try {
    const coords = await requestCurrentCoords()
    const saved = await reportUserLocation({
      lat: coords.lat,
      lng: coords.lng,
      sharing: true,
    })
    const idx = locations.value.findIndex((l) => l.user === saved.user)
    if (idx >= 0) {
      const next = locations.value.slice()
      next[idx] = saved
      locations.value = next
    } else {
      locations.value = [...locations.value, saved]
    }
    if (focusAfter) {
      focusCoordinate(coords.lat, coords.lng, 14)
    }
    uni.showToast({ title: '已更新我的位置', icon: 'success' })
  } catch {
    promptLocationPermission()
  } finally {
    locating.value = false
  }
}

async function handleToggleSharing() {
  const nextSharing = !isSharing.value
  try {
    if (nextSharing) {
      await reportSelfLocation(false)
    } else {
      const saved = await reportUserLocation({ sharing: false })
      const idx = locations.value.findIndex((l) => l.user === saved.user)
      if (idx >= 0) {
        const next = locations.value.slice()
        next[idx] = saved
        locations.value = next
      }
      uni.showToast({ title: '已暂停位置共享', icon: 'none' })
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : '操作失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function focusPartner() {
  const ta = partnerLocation.value
  if (!ta || !ta.sharing || (!ta.lat && !ta.lng)) {
    uni.showToast({ title: '对方暂未共享位置', icon: 'none' })
    return
  }
  focusCoordinate(ta.lat, ta.lng, 14)
}

function onMarkerTap(e: unknown) {
  const detail = (e as { detail?: { markerId?: number } })?.detail
  const markerId = Number(detail?.markerId)
  const meta = markerBundle.value.metaMap.get(markerId)
  if (!meta) return
  if (meta.kind === 'pin' && meta.pin) {
    activePin.value = meta.pin
    showPinDetail.value = true
  } else {
    focusCoordinate(meta.lat, meta.lng, 14)
  }
}

function onPoiTap(e: unknown) {
  const detail = (e as { detail?: { name?: string; latitude?: number; longitude?: number } })?.detail
  if (!detail?.latitude || !detail?.longitude) return
  editingPin.value = null
  pinDraft.value = {
    name: detail.name || '',
    city: '',
    address: detail.name || '',
    lat: detail.latitude,
    lng: detail.longitude,
  }
  showPinEditor.value = true
}

function handleSelectPoi(poi: PoiItem) {
  editingPin.value = null
  pinDraft.value = poi
  showPinEditor.value = true
}

async function handleAddAtCurrentLocation() {
  try {
    const coords = await requestCurrentCoords()
    editingPin.value = null
    pinDraft.value = {
      name: '',
      city: '',
      address: '',
      lat: coords.lat,
      lng: coords.lng,
    }
    showPinEditor.value = true
  } catch {
    promptLocationPermission()
  }
}

function handlePinSaved(saved: PinRecord) {
  const idx = pins.value.findIndex((p) => p.id === saved.id)
  if (idx >= 0) {
    const next = pins.value.slice()
    next[idx] = { ...saved, images: normalizeStringArray(saved.images) }
    pins.value = next
  } else {
    pins.value = [{ ...saved, images: normalizeStringArray(saved.images) }, ...pins.value]
  }
  if (saved.lat || saved.lng) {
    focusCoordinate(saved.lat, saved.lng, 12)
  }
}

function handleEditPin(pin: PinRecord) {
  editingPin.value = pin
  pinDraft.value = null
  showPinEditor.value = true
}

function handlePinDeleted(pinId: string) {
  pins.value = pins.value.filter((p) => p.id !== pinId)
}

function handleSelectCityPin(pin: PinRecord) {
  showCitySheet.value = false
  if (pin.lat || pin.lng) {
    focusCoordinate(pin.lat, pin.lng, 14)
  }
  activePin.value = pin
  showPinDetail.value = true
}
</script>

<template>
  <view class="map-root" :style="themeStore.themeStyleVars">
    <view v-if="!authStore.isPaired" class="er-page">
      <UnpairedGateCard />
    </view>

    <view v-else class="map-stage">
      <map
        class="native-map"
        :latitude="mapLat"
        :longitude="mapLng"
        :scale="mapScale"
        :markers="markerBundle.markers"
        :show-location="true"
        @markertap="onMarkerTap"
        @callouttap="onMarkerTap"
        @poitap="onPoiTap"
      />

      <!-- 顶部悬浮工具栏与提示条 -->
      <view class="top-overlay">
        <view class="top-toolbar">
          <view class="cat-pills">
            <view
              v-for="tab in [
                { key: 'all', label: '全部' },
                { key: 'food', label: '美食' },
                { key: 'travel', label: '旅行' },
              ]"
              :key="tab.key"
              class="cat-pill"
              :class="{ active: categoryFilter === tab.key }"
              @click="categoryFilter = tab.key as 'all' | 'food' | 'travel'"
            >
              <text class="cat-pill-text">{{ tab.label }}</text>
            </view>
          </view>

          <view class="toolbar-right">
            <view class="city-badge" @click="showCitySheet = true">
              <text class="city-text">🏙️ {{ litCitiesCount }} 城</text>
            </view>
            <text class="tool-icon" @click="showPoiSearch = true">🔍</text>
            <text class="tool-icon" @click="handleRefresh">{{ refreshing ? '…' : '↻' }}</text>
          </view>
        </view>

        <view class="hint-strip">
          <text class="hint-text">提示：点右上角搜索店名/景点，或点击地图地点插图钉</text>
        </view>
      </view>

      <!-- 底部悬浮实时位置状态栏 -->
      <view class="bottom-card">
        <view class="bottom-head">
          <view class="dist-col">
            <text class="dist-title">{{ distanceLabel }}</text>
            <text class="dist-sub">{{ partnerTimeLabel }}</text>
          </view>
          <view class="ctrl-pills">
            <view class="ctrl-pill neutral" @click="resetNationalView">
              <text class="ctrl-text">🌐 全国</text>
            </view>
            <view
              class="ctrl-pill"
              :class="{ active: isSharing }"
              @click="handleToggleSharing"
            >
              <text class="ctrl-text">{{ isSharing ? '共享中' : '已关闭' }}</text>
            </view>
          </view>
        </view>

        <view class="user-cards">
          <view class="user-mini-card" @click="focusPartner">
            <view class="mini-avatar partner">
              <text class="mini-avatar-char">
                {{ (authStore.partner?.nickname || 'T').slice(0, 1) }}
              </text>
            </view>
            <view class="mini-info">
              <text class="mini-name">{{ authStore.partner?.nickname || 'TA' }}</text>
              <text class="mini-status">
                {{ partnerLocation?.sharing ? '已定位' : '未定位' }}
              </text>
            </view>
          </view>

          <view class="user-mini-card" @click="reportSelfLocation(true)">
            <view class="mini-avatar self">
              <text class="mini-avatar-char">
                {{ (authStore.user?.nickname || '我').slice(0, 1) }}
              </text>
            </view>
            <view class="mini-info">
              <text class="mini-name">{{ authStore.user?.nickname || '我' }}</text>
              <text class="mini-status">
                {{ locating ? '定位中…' : myLocation?.sharing ? '点击刷新' : '点击定位' }}
              </text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <PoiSearchModal
      v-model="showPoiSearch"
      @select="handleSelectPoi"
      @use-current-location="handleAddAtCurrentLocation"
    />

    <PinEditorModal
      v-model="showPinEditor"
      :initial-draft="pinDraft"
      :editing-pin="editingPin"
      @saved="handlePinSaved"
    />

    <PinDetailModal
      v-model="showPinDetail"
      :pin="activePin"
      @edit="handleEditPin"
      @deleted="handlePinDeleted"
    />

    <!-- 已点亮城市与足迹列表底部弹窗 -->
    <wd-popup
      v-model="showCitySheet"
      position="bottom"
      custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 20rpx 36rpx 48rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="city-sheet" :style="themeStore.themeStyleVars">
        <view class="sheet-handle" />
        <text class="sheet-title">已点亮 {{ litCitiesCount }} 座城市</text>
        <view v-if="cityPinGroups.length === 0" class="sheet-empty">
          <text class="sheet-empty-text">还没有记录足迹地点，去地图上打卡第一座城市吧</text>
        </view>
        <scroll-view v-else scroll-y class="sheet-scroll">
          <view class="city-groups">
            <view v-for="group in cityPinGroups" :key="group.city" class="city-group">
              <text class="city-group-title">{{ group.city }}（{{ group.pins.length }} 处）</text>
              <view
                v-for="p in group.pins"
                :key="p.id"
                class="city-pin-row"
                @click="handleSelectCityPin(p)"
              >
                <text class="city-pin-name">
                  {{ p.category === 'travel' ? '✈️' : '🍜' }} {{ p.name }}
                </text>
                <text class="city-pin-rating">★{{ p.rating }}</text>
              </view>
            </view>
          </view>
        </scroll-view>
      </view>
    </wd-popup>
  </view>
</template>

<style lang="scss" scoped>
.map-root {
  width: 100%;
  height: 100vh;
}

.map-stage {
  position: relative;
  width: 100%;
  height: 100%;
}

.native-map {
  width: 100%;
  height: 100%;
}

.top-overlay {
  position: fixed;
  top: 20rpx;
  left: 24rpx;
  right: 24rpx;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  z-index: 10;
}

.top-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 22rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.94);
  box-shadow: 0 6rpx 20rpx rgba(0, 0, 0, 0.08);
}

.cat-pills {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.cat-pill {
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  background-color: #f2f2f2;

  &.active {
    background-color: var(--er-pill-bg);

    .cat-pill-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.cat-pill-text {
  font-size: 24rpx;
  color: #3d2c2e;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.city-badge {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.city-text {
  font-size: 22rpx;
  color: var(--er-primary-dark);
  font-weight: 600;
}

.tool-icon {
  font-size: 32rpx;
  color: #555555;
  padding: 4rpx;
}

.hint-strip {
  align-self: center;
  padding: 8rpx 22rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.9);
}

.hint-text {
  font-size: 21rpx;
  color: #666666;
}

.bottom-card {
  position: fixed;
  left: 24rpx;
  right: 24rpx;
  bottom: 24rpx;
  padding: 24rpx 26rpx;
  border-radius: 32rpx;
  background-color: var(--er-surface);
  box-shadow: 0 8rpx 28rpx rgba(0, 0, 0, 0.12);
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  z-index: 10;
}

.bottom-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.dist-col {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.dist-title {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-text);
}

.dist-sub {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.ctrl-pills {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.ctrl-pill {
  padding: 10rpx 20rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);

  &.active {
    background-color: var(--er-pill-bg);

    .ctrl-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.ctrl-text {
  font-size: 23rpx;
  color: var(--er-text);
}

.user-cards {
  display: flex;
  gap: 16rpx;
}

.user-mini-card {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 14rpx;
  padding: 16rpx 18rpx;
  border-radius: 22rpx;
  background-color: var(--er-bg);
}

.mini-avatar {
  width: 56rpx;
  height: 56rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.partner {
    background-color: var(--er-pill-bg);
    border: 2rpx solid var(--er-primary);
  }

  &.self {
    background-color: rgba(74, 116, 153, 0.16);
    border: 2rpx solid #4a7499;
  }
}

.mini-avatar-char {
  font-size: 24rpx;
  font-weight: 700;
  color: var(--er-text);
}

.mini-info {
  display: flex;
  flex-direction: column;
  gap: 2rpx;
  min-width: 0;
}

.mini-name {
  font-size: 25rpx;
  font-weight: 600;
  color: var(--er-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-status {
  font-size: 21rpx;
  color: var(--er-text-muted);
}

.city-sheet {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.sheet-handle {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
  align-self: center;
  margin-bottom: 6rpx;
}

.sheet-title {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--er-text);
}

.sheet-empty {
  padding: 48rpx 20rpx;
  text-align: center;
}

.sheet-empty-text {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.sheet-scroll {
  max-height: 620rpx;
}

.city-groups {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.city-group {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.city-group-title {
  font-size: 27rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.city-pin-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-pill-bg);
}

.city-pin-name {
  flex: 1;
  min-width: 0;
  font-size: 26rpx;
  color: var(--er-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.city-pin-rating {
  flex-shrink: 0;
  font-size: 24rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}
</style>
