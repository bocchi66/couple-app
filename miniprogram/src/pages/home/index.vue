<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onHide, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import {
  fetchRecentActivities,
  listAnniversaries,
  listAnnouncements,
  listMoodsByMonth,
} from '@/api/home'
import { listDiaries, listPins } from '@/api/diary'
import { http } from '@/api/http'
import AnnouncementModal from '@/components/AnnouncementModal.vue'
import AnniversaryModal from '@/components/AnniversaryModal.vue'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import CustomTabBar from '@/components/CustomTabBar.vue'
import MoodCheckinModal from '@/components/MoodCheckinModal.vue'
import PreviewBanner from '@/components/PreviewBanner.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useMapFocusStore } from '@/stores/mapFocus'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import type {
  AnnouncementRecord,
  AnniversaryRecord,
  MoodRecord,
  RecentActivityItem,
} from '@/types/api'
import {
  calcAnniversaryCountdown,
  calcTogetherDuration,
  calcYmdTogether,
  formatDateOnly,
  formatRelativeTime,
  formatYearMonth,
  parseDateOnly,
  toLocalMidnight,
} from '@/utils/date'
import { resolveAvatarUrl } from '@/utils/avatar'
import { ensurePageAccess } from '@/utils/guard'
import {
  DEMO_PARTNER_ID,
  DEMO_SELF_ID,
  DEMO_START_DATE,
  getDemoActivities,
  getDemoAnniversaries,
  getDemoMoods,
  promptLoginOrPair,
} from '@/utils/guestDemo'
import { findMoodOption } from '@/utils/mood'

const authStore = useAuthStore()
const themeStore = useThemeStore()
const mapFocusStore = useMapFocusStore()
const remoteConfigStore = useRemoteConfigStore()
const { t, applyNavTitle } = useI18n()

const nowRef = ref<Date>(new Date())
let tickTimer: ReturnType<typeof setInterval> | null = null

const COUNTER_HINT_SEEN_KEY = 'er_counter_hint_seen'
const counterMode = ref<'days' | 'ymd' | 'live'>('days')
const hasSwitchedCounter = ref<boolean>(uni.getStorageSync(COUNTER_HINT_SEEN_KEY) === '1')
const refreshing = ref(false)
const anniversaries = ref<AnniversaryRecord[]>([])
const monthMoods = ref<MoodRecord[]>([])
const activities = ref<RecentActivityItem[]>([])

const currentYear = ref(new Date().getFullYear())
const currentMonth = ref(new Date().getMonth() + 1)
const selectedDate = ref(formatDateOnly(new Date()))
const moodCalExpanded = ref(false)
let moodHandleStartY = 0
let moodHandleActive = false
let moodHandleDragged = false

const diaryCount = ref(0)
const pinCount = ref(0)
const completedTodoCount = ref(0)

const showAnniversaryModal = ref(false)
const editingAnniversary = ref<AnniversaryRecord | null>(null)
const anniversaryFilter = ref<'all' | 'upcoming' | 'milestone' | 'past'>('all')
const showMoodModal = ref(false)

const READ_ANNOUNCEMENTS_KEY = 'er_read_announcement_ids'
function loadReadAnnouncementIds(): string[] {
  try {
    const raw = uni.getStorageSync(READ_ANNOUNCEMENTS_KEY)
    if (!raw) return []
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(parsed) ? parsed.map(String) : []
  } catch {
    return []
  }
}
const announcements = ref<AnnouncementRecord[]>([])
const readAnnouncementIds = ref<string[]>(loadReadAnnouncementIds())
const showAnnouncementModal = ref(false)
const announcementModalMode = ref<'latest' | 'list'>('list')
const autoPromptedAnnouncementId = ref('')

const unreadAnnouncements = computed(() => {
  const readSet = new Set(readAnnouncementIds.value)
  return announcements.value.filter((a) => !readSet.has(a.id))
})

function persistReadAnnouncementIds(ids: string[]) {
  readAnnouncementIds.value = ids
  uni.setStorageSync(READ_ANNOUNCEMENTS_KEY, JSON.stringify(ids))
}

function handleMarkAnnouncementRead(id: string) {
  if (!readAnnouncementIds.value.includes(id)) {
    persistReadAnnouncementIds([...readAnnouncementIds.value, id])
  }
}

function handleMarkAllAnnouncementsRead() {
  const merged = Array.from(
    new Set([...readAnnouncementIds.value, ...announcements.value.map((a) => a.id)])
  )
  persistReadAnnouncementIds(merged)
}

async function loadAnnouncements(autoPrompt = false) {
  try {
    const res = await listAnnouncements()
    announcements.value = res.items || []
    if (autoPrompt) {
      const latest = unreadAnnouncements.value[0]
      if (latest && autoPromptedAnnouncementId.value !== latest.id && !showAnnouncementModal.value) {
        autoPromptedAnnouncementId.value = latest.id
        announcementModalMode.value = 'latest'
        showAnnouncementModal.value = true
      }
    }
  } catch {
    // 忽略公告拉取失败
  }
}

function openAnnouncementsCenter() {
  announcementModalMode.value = 'list'
  showAnnouncementModal.value = true
  loadAnnouncements(false)
}

const myAvatarUrl = computed(() => resolveAvatarUrl(authStore.user))
const partnerAvatarUrl = computed(() => resolveAvatarUrl(authStore.partner))

const todayStr = computed(() => formatDateOnly(nowRef.value))

const effectiveStartDate = computed(() =>
  authStore.isPaired ? authStore.couple?.start_date || '' : DEMO_START_DATE
)
const effectiveSelfId = computed(() =>
  authStore.isPaired ? authStore.user?.id || '' : DEMO_SELF_ID
)
const effectivePartnerId = computed(() =>
  authStore.isPaired ? authStore.partner?.id || '' : DEMO_PARTNER_ID
)

const together = computed(() =>
  calcTogetherDuration(effectiveStartDate.value, nowRef.value)
)

const ymdTogether = computed(() =>
  calcYmdTogether(effectiveStartDate.value, nowRef.value)
)

const counterHeadline = computed(() => {
  if (!together.value.valid) return t('home.daysPlaceholder')
  if (counterMode.value === 'ymd') {
    const y = ymdTogether.value
    return t('home.ymdHeadline', { years: y.years, months: y.months, days: y.days })
  }
  if (counterMode.value === 'live') {
    const fullDays = Math.max(0, together.value.days - 1)
    return t('home.liveHeadline', {
      days: fullDays,
      hours: together.value.hours,
      minutes: together.value.minutes,
      seconds: together.value.seconds,
    })
  }
  return t('home.daysHeadline', { days: together.value.days })
})

function cycleCounterMode() {
  if (!hasSwitchedCounter.value) {
    hasSwitchedCounter.value = true
    uni.setStorageSync(COUNTER_HINT_SEEN_KEY, '1')
  }
  if (counterMode.value === 'days') counterMode.value = 'ymd'
  else if (counterMode.value === 'ymd') counterMode.value = 'live'
  else counterMode.value = 'days'
}

const visibleModules = computed(() =>
  themeStore.homeModules.filter((m) => m.visible)
)

interface DisplayAnniversaryEntry {
  key: string
  title: string
  subtitle: string
  daysLeft: number
  isToday: boolean
  isPast: boolean
  pinned: boolean
  isMilestone: boolean
  rawItem: AnniversaryRecord
  nextSolarDateStr?: string
}

const sortedAnniversaries = computed<DisplayAnniversaryEntry[]>(() => {
  return anniversaries.value
    .map((item) => {
      const cd = calcAnniversaryCountdown(item, nowRef.value)
      return {
        key: item.id,
        title: item.title,
        subtitle: cd.lunarLabel
          ? cd.lunarLabel
          : item.yearly
            ? t('home.solarYearly', { date: cd.nextSolarDateStr })
            : t('home.solarOnce', { date: cd.nextSolarDateStr }),
        daysLeft: cd.daysLeft,
        isToday: cd.isToday,
        isPast: cd.isPast,
        pinned: Boolean(item.pinned),
        isMilestone: Boolean(item.is_milestone),
        rawItem: item,
        nextSolarDateStr: cd.nextSolarDateStr,
      }
    })
    .sort((a, b) => {
      if (a.pinned !== b.pinned) return a.pinned ? -1 : 1
      const aScore = a.isPast ? 100000 - a.daysLeft : a.daysLeft
      const bScore = b.isPast ? 100000 - b.daysLeft : b.daysLeft
      return aScore - bScore
    })
})

const filteredAnniversaries = computed<DisplayAnniversaryEntry[]>(() => {
  const f = anniversaryFilter.value
  if (f === 'all') return sortedAnniversaries.value
  if (f === 'upcoming') return sortedAnniversaries.value.filter((item) => !item.isPast)
  if (f === 'milestone') return sortedAnniversaries.value.filter((item) => item.isMilestone)
  return sortedAnniversaries.value.filter((item) => item.isPast)
})

const loggedDaysInMonth = computed(() => {
  const set = new Set<string>()
  for (const m of monthMoods.value) {
    if (m.date) set.add(m.date)
  }
  return set.size
})

const myTodayMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === todayStr.value && m.user === effectiveSelfId.value
  ) || null
)

const partnerTodayMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === todayStr.value && m.user === effectivePartnerId.value
  ) || null
)

const selectedDayMyMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === selectedDate.value && m.user === effectiveSelfId.value
  ) || null
)

const selectedDayPartnerMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === selectedDate.value && m.user === effectivePartnerId.value
  ) || null
)

interface CalendarCell {
  key: string
  day: number | null
  dateStr: string
  isToday: boolean
  outsideMonth: boolean
  myEmoji: string
  partnerEmoji: string
}

const calendarCells = computed<CalendarCell[]>(() => {
  const year = currentYear.value
  const month = currentMonth.value
  const firstDay = new Date(year, month - 1, 1)
  const leadingEmpty = firstDay.getDay()
  const daysInMonth = new Date(year, month, 0).getDate()
  const totalCells = Math.ceil((leadingEmpty + daysInMonth) / 7) * 7

  const moodMap = new Map<string, { myEmoji: string; partnerEmoji: string }>()
  for (const m of monthMoods.value) {
    const opt = findMoodOption(m.mood, authStore.couple?.custom_moods)
    const emoji = opt?.emoji || '💗'
    const entry = moodMap.get(m.date) || { myEmoji: '', partnerEmoji: '' }
    if (m.user === effectiveSelfId.value) {
      entry.myEmoji = emoji
    } else if (m.user === effectivePartnerId.value) {
      entry.partnerEmoji = emoji
    }
    moodMap.set(m.date, entry)
  }

  const cells: CalendarCell[] = []
  for (let i = 0; i < totalCells; i++) {
    const d = new Date(year, month - 1, 1 - leadingEmpty + i)
    const dateStr = formatDateOnly(d)
    const emojis = moodMap.get(dateStr)
    const outsideMonth = d.getMonth() + 1 !== month || d.getFullYear() !== year
    cells.push({
      key: dateStr,
      day: d.getDate(),
      dateStr,
      isToday: dateStr === todayStr.value,
      outsideMonth,
      myEmoji: emojis?.myEmoji || '',
      partnerEmoji: emojis?.partnerEmoji || '',
    })
  }

  return cells
})

const moodRowCount = computed(() => Math.max(1, Math.ceil(calendarCells.value.length / 7)))

const moodActiveRowIndex = computed(() => {
  const idx = calendarCells.value.findIndex((c) => c.dateStr === selectedDate.value)
  return idx >= 0 ? Math.floor(idx / 7) : 0
})

const moodBodyClipStyle = computed(() => {
  const rowH = 82
  const gap = 8
  const rows = moodCalExpanded.value ? moodRowCount.value : 1
  const h = rows * rowH + Math.max(0, rows - 1) * gap
  return `height:${h}rpx;`
})

const moodGridAnimStyle = computed(() => {
  if (moodCalExpanded.value) {
    return 'transform:translateY(0);'
  }
  const offset = moodActiveRowIndex.value * 90
  return `transform:translateY(-${offset}rpx);`
})

const canStepNextMood = computed(() => {
  const now = new Date()
  const curY = now.getFullYear()
  const curM = now.getMonth() + 1
  if (moodCalExpanded.value) {
    return currentYear.value < curY || (currentYear.value === curY && currentMonth.value < curM)
  }
  const todayStart = new Date(curY, curM - 1, now.getDate())
  const currentWeekStart = new Date(todayStart.getFullYear(), todayStart.getMonth(), todayStart.getDate() - todayStart.getDay())
  const parsed = parseDateOnly(selectedDate.value)
  const sel = parsed ? toLocalMidnight(parsed) : todayStart
  const selWeekStart = new Date(sel.getFullYear(), sel.getMonth(), sel.getDate() - sel.getDay())
  return selWeekStart.getTime() < currentWeekStart.getTime()
})

function startTicker() {
  stopTicker()
  nowRef.value = new Date()
  tickTimer = setInterval(() => {
    nowRef.value = new Date()
  }, 1000)
}

function stopTicker() {
  if (tickTimer) {
    clearInterval(tickTimer)
    tickTimer = null
  }
}

async function loadAnniversaries() {
  const res = await listAnniversaries()
  anniversaries.value = res.items || []
}

async function loadMoods() {
  if (!authStore.isPaired) {
    monthMoods.value = getDemoMoods(currentYear.value, currentMonth.value)
    return
  }
  const ym = formatYearMonth(currentYear.value, currentMonth.value)
  const res = await listMoodsByMonth(ym)
  monthMoods.value = res.items || []
}

const visibleActivities = computed(() => {
  return activities.value.filter((a) => {
    if (!remoteConfigStore.showDiary && (a.type === 'diary' || a.type === 'comment')) return false
    if (!remoteConfigStore.showMap && (a.type === 'pin' || a.target_tab === 'map')) return false
    if (!remoteConfigStore.showHouse && (a.type === 'chore' || a.type === 'coupon' || a.target_tab === 'house')) {
      return false
    }
    return true
  })
})
async function loadActivities() {
  const res = await fetchRecentActivities()
  activities.value = res.items || []
}

async function loadStats() {
  const [dRes, pRes, tRes] = await Promise.allSettled([
    listDiaries(1, 1),
    listPins(1),
    http.get<{ totalItems: number }>('/api/collections/todos/records', {
      page: 1,
      perPage: 1,
      filter: 'done=true',
    }),
  ])
  if (dRes.status === 'fulfilled') diaryCount.value = dRes.value.totalItems || 0
  if (pRes.status === 'fulfilled') pinCount.value = pRes.value.totalItems || 0
  if (tRes.status === 'fulfilled') completedTodoCount.value = tRes.value.totalItems || 0
}

function loadDemoHomeData() {
  anniversaries.value = getDemoAnniversaries()
  monthMoods.value = getDemoMoods(currentYear.value, currentMonth.value)
  activities.value = getDemoActivities()
  diaryCount.value = 2
  pinCount.value = 2
  completedTodoCount.value = 1
}

async function loadAllHomeData(autoPromptAnnouncements = false) {
  if (!authStore.isPaired) {
    loadDemoHomeData()
    return
  }
  await Promise.allSettled([
    loadAnniversaries(),
    loadMoods(),
    loadActivities(),
    loadStats(),
    loadAnnouncements(autoPromptAnnouncements),
  ])
}

async function handleManualRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await remoteConfigStore.fetchPublicConfig(true)
    if (authStore.isPaired) {
      await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: true })
    }
    await loadAllHomeData()
    uni.showToast({ title: t('common.refreshed'), icon: 'none' })
  } finally {
    refreshing.value = false
  }
}

onShow(async () => {
  uni.hideTabBar({ animation: false, fail: () => {} })
  await remoteConfigStore.fetchPublicConfig(true)
  if (!remoteConfigStore.showHome) {
    uni.switchTab({ url: '/pages/diary/index' })
    return
  }
  applyNavTitle('nav.home')
  ensurePageAccess({ allowUnpaired: true })
  startTicker()
  if (authStore.isPaired) {
    loadAllHomeData(true)
  } else {
    loadDemoHomeData()
    if (authStore.isLoggedIn) {
      loadAnnouncements(true)
    }
  }
})

onHide(() => {
  stopTicker()
})

onUnmounted(() => {
  stopTicker()
})

onPullDownRefresh(async () => {
  try {
    await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: true })
    await loadAllHomeData()
  } finally {
    uni.stopPullDownRefresh()
  }
})

async function onStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  const dateStr = String(detail?.value || '').trim()
  if (!dateStr) return
  try {
    await authStore.updateStartDate(dateStr)
    uni.showToast({ title: t('home.startDateUpdated'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('home.startDateFail')
    uni.showToast({ title: message, icon: 'none' })
  }
}

function promptPreviewAction() {
  promptLoginOrPair({
    isLoggedIn: authStore.isLoggedIn,
    primaryColor: themeStore.activePalette.primaryDark,
    t,
  })
}

function openMoodCheckin() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  showMoodModal.value = true
}

function openCreateAnniversary() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  editingAnniversary.value = null
  showAnniversaryModal.value = true
}

function openEditAnniversary(entry: DisplayAnniversaryEntry) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  editingAnniversary.value = entry.rawItem
  showAnniversaryModal.value = true
}

function shiftMonth(delta: number) {
  let y = currentYear.value
  let m = currentMonth.value + delta
  if (m < 1) {
    y -= 1
    m = 12
  } else if (m > 12) {
    y += 1
    m = 1
  }
  currentYear.value = y
  currentMonth.value = m
  loadMoods().catch(() => {})
}

function stepMoodCalendar(delta: -1 | 1) {
  if (delta > 0 && !canStepNextMood.value) return
  if (moodCalExpanded.value) {
    shiftMonth(delta)
    return
  }
  const parsed = parseDateOnly(selectedDate.value)
  const base = parsed ? toLocalMidnight(parsed) : new Date()
  let next = new Date(base.getFullYear(), base.getMonth(), base.getDate() + delta * 7)
  const today = new Date()
  const todayMid = new Date(today.getFullYear(), today.getMonth(), today.getDate())
  if (next.getTime() > todayMid.getTime()) {
    next = todayMid
  }
  selectedDate.value = formatDateOnly(next)
  const ny = next.getFullYear()
  const nm = next.getMonth() + 1
  if (ny !== currentYear.value || nm !== currentMonth.value) {
    currentYear.value = ny
    currentMonth.value = nm
    loadMoods().catch(() => {})
  }
}

function jumpMoodToday() {
  const today = new Date()
  selectedDate.value = formatDateOnly(today)
  const ny = today.getFullYear()
  const nm = today.getMonth() + 1
  if (ny !== currentYear.value || nm !== currentMonth.value) {
    currentYear.value = ny
    currentMonth.value = nm
    loadMoods().catch(() => {})
  }
}

function selectDay(cell: CalendarCell) {
  if (!cell.dateStr) return
  selectedDate.value = cell.dateStr
  const parsed = parseDateOnly(cell.dateStr)
  if (parsed && (parsed.year !== currentYear.value || parsed.month !== currentMonth.value)) {
    currentYear.value = parsed.year
    currentMonth.value = parsed.month
    loadMoods().catch(() => {})
  }
}

function onMoodHandleTouchStart(e: unknown) {
  const touches = (e as { touches?: Array<{ clientY?: number }> })?.touches
  moodHandleStartY = touches?.[0]?.clientY ?? 0
  moodHandleActive = true
  moodHandleDragged = false
}

function onMoodHandleTouchMove(e: unknown) {
  if (!moodHandleActive || moodHandleDragged) return
  const touches = (e as { touches?: Array<{ clientY?: number }> })?.touches
  const y = touches?.[0]?.clientY ?? 0
  const deltaY = y - moodHandleStartY
  if (!moodCalExpanded.value && deltaY > 24) {
    moodHandleDragged = true
    moodCalExpanded.value = true
  } else if (moodCalExpanded.value && deltaY < -24) {
    moodHandleDragged = true
    moodCalExpanded.value = false
  }
}

function onMoodHandleTouchEnd() {
  moodHandleActive = false
}

function onMoodHandleTap() {
  if (moodHandleDragged) {
    moodHandleDragged = false
    return
  }
  moodCalExpanded.value = !moodCalExpanded.value
}

function goDiaryPage() {
  uni.switchTab({ url: '/pages/diary/index' })
}

function goMapPage() {
  if (!remoteConfigStore.showMap) return
  uni.switchTab({ url: '/pages/map/index' })
}

function goTodoTab() {
  mapFocusStore.openDiaryTodoTab()
}

function getMoodDisplay(moodKey?: string) {
  if (!moodKey) return { emoji: '😶', label: t('home.moodPending') }
  const opt = findMoodOption(moodKey, authStore.couple?.custom_moods)
  return opt ? { emoji: opt.emoji, label: opt.label } : { emoji: '💗', label: moodKey }
}

function getActivityIcon(type: string): string {
  if (type === 'diary') return '📖'
  if (type === 'comment') return '💬'
  if (type === 'chore') return '🧹'
  if (type === 'coupon') return '🎟️'
  if (type === 'pin') return '📍'
  if (type === 'todo') return '✅'
  return '💗'
}

function handleActivityTap(item: RecentActivityItem) {
  if (item.type === 'todo') {
    mapFocusStore.openDiaryTodoTab()
    return
  }
  if (item.target_tab === 'map' && !remoteConfigStore.showMap) {
    return
  }
  if (item.target_tab === 'house' && !remoteConfigStore.showHouse) {
    return
  }
  const tabMap: Record<string, string> = {
    home: '/pages/home/index',
    diary: '/pages/diary/index',
    map: '/pages/map/index',
    house: '/pages/house/index',
    profile: '/pages/profile/index',
  }
  const url = tabMap[item.target_tab]
  if (url && item.target_tab !== 'home') {
    uni.switchTab({ url })
  }
}
</script>

<template>
  <view
    class="er-page home-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <template v-if="remoteConfigStore.showHome">
    <!-- 1. 顶栏（自定义标题 + 右侧公告通知与刷新图标） -->
    <view class="top-bar">
      <text class="top-title">{{ authStore.couple?.home_title || t('common.appName') }}</text>
      <view class="top-actions">
        <view class="icon-btn" @click="openAnnouncementsCenter">
          <text class="icon-char">🔔</text>
          <view v-if="unreadAnnouncements.length > 0" class="unread-dot" />
        </view>
        <view class="icon-btn" @click="handleManualRefresh">
          <text class="icon-char">{{ refreshing ? '…' : '↻' }}</text>
        </view>
      </view>
    </view>

    <PreviewBanner v-if="!authStore.isPaired" />

      <!-- 2. 在一起天数大卡片（固定置顶） -->
      <view
        class="hero-card"
        :class="{
          'has-bg': Boolean(themeStore.heroBgUrl),
          'hero-glass': themeStore.liquidGlass.heroCardGlass,
        }"
      >
        <image
          v-if="themeStore.heroBgUrl"
          class="hero-bg-img"
          :class="{ blurred: themeStore.heroBgBlur }"
          :src="themeStore.heroBgUrl"
          mode="aspectFill"
        />
        <view class="hero-overlay" />
        <view class="hero-content" @click="cycleCounterMode">
          <!-- 样式 1：经典居中 -->
          <template v-if="themeStore.heroCardLayout === 'classic'">
            <view class="couple-row">
              <image v-if="myAvatarUrl" class="hero-mini-avatar" :src="myAvatarUrl" mode="aspectFill" />
              <text class="couple-names">
                {{ authStore.user?.nickname || t('common.me') }}  💗  {{ authStore.partner?.nickname || t('common.ta') }}
              </text>
              <image v-if="partnerAvatarUrl" class="hero-mini-avatar" :src="partnerAvatarUrl" mode="aspectFill" />
            </view>

            <text class="days-headline">
              {{ counterHeadline }}
            </text>

            <text v-if="!hasSwitchedCounter" class="mode-hint">{{ t('home.modeHint') }}</text>

            <view @click.stop>
              <picker v-if="authStore.isPaired" mode="date" :value="effectiveStartDate" @change="onStartDateChange">
                <view class="start-date-row">
                  <text class="start-date-text">
                    {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                  </text>
                </view>
              </picker>
              <view v-else class="start-date-row" @click="promptPreviewAction">
                <text class="start-date-text">
                  {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                </text>
              </view>
            </view>
          </template>

          <!-- 样式 2：双人画报 -->
          <template v-else-if="themeStore.heroCardLayout === 'poster_stats'">
            <view class="poster-avatars">
              <view class="poster-person">
                <image v-if="myAvatarUrl" class="poster-avatar" :src="myAvatarUrl" mode="aspectFill" />
                <view v-else class="poster-avatar poster-avatar-fallback">
                  <text class="poster-initial">{{ (authStore.user?.nickname || t('common.me')).slice(0, 1) }}</text>
                </view>
                <text class="poster-name">{{ authStore.user?.nickname || t('common.me') }}</text>
                <text class="poster-role">{{ t('common.me') }}</text>
              </view>

              <text class="poster-heart">💗</text>

              <view class="poster-person">
                <image v-if="partnerAvatarUrl" class="poster-avatar" :src="partnerAvatarUrl" mode="aspectFill" />
                <view v-else class="poster-avatar poster-avatar-fallback">
                  <text class="poster-initial">{{ (authStore.partner?.nickname || t('common.ta')).slice(0, 1) }}</text>
                </view>
                <text class="poster-name">{{ authStore.partner?.nickname || t('common.ta') }}</text>
                <text class="poster-role">{{ t('common.ta') }}</text>
              </view>
            </view>

            <text class="days-headline poster-headline">{{ counterHeadline }}</text>
            <text v-if="!hasSwitchedCounter" class="mode-hint">{{ t('home.modeHint') }}</text>

            <view @click.stop>
              <picker v-if="authStore.isPaired" mode="date" :value="effectiveStartDate" @change="onStartDateChange">
                <view class="start-date-row">
                  <text class="start-date-text">
                    {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                  </text>
                </view>
              </picker>
              <view v-else class="start-date-row" @click="promptPreviewAction">
                <text class="start-date-text">
                  {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                </text>
              </view>
            </view>

            <view class="poster-stats-row" @click.stop>
              <view v-if="remoteConfigStore.showDiary" class="poster-stat-col" @click="goDiaryPage">
                <text class="poster-stat-num">{{ diaryCount }}</text>
                <text class="poster-stat-label">{{ t('home.statDiaries') }}</text>
              </view>
              <view v-if="remoteConfigStore.showMap" class="poster-stat-col" @click="goMapPage">
                <text class="poster-stat-num">{{ pinCount }}</text>
                <text class="poster-stat-label">{{ t('home.statPins') }}</text>
              </view>
              <view class="poster-stat-col" @click="goTodoTab">
                <text class="poster-stat-num">{{ completedTodoCount }}</text>
                <text class="poster-stat-label">{{ t('home.statTodos') }}</text>
              </view>
            </view>
          </template>

          <!-- 样式 3：杂志大数字 -->
          <template v-else-if="themeStore.heroCardLayout === 'editorial'">
            <view class="editorial-top">
              <view class="editorial-avatars">
                <view class="stack-avatars">
                  <image v-if="myAvatarUrl" class="stack-avatar first" :src="myAvatarUrl" mode="aspectFill" />
                  <view v-else class="stack-avatar first stack-fallback">
                    <text class="stack-initial">{{ (authStore.user?.nickname || t('common.me')).slice(0, 1) }}</text>
                  </view>
                  <image v-if="partnerAvatarUrl" class="stack-avatar second" :src="partnerAvatarUrl" mode="aspectFill" />
                  <view v-else class="stack-avatar second stack-fallback">
                    <text class="stack-initial">{{ (authStore.partner?.nickname || t('common.ta')).slice(0, 1) }}</text>
                  </view>
                </view>
                <text class="editorial-names">
                  {{ authStore.user?.nickname || t('common.me') }} &amp; {{ authStore.partner?.nickname || t('common.ta') }}
                </text>
              </view>
              <text class="editorial-heart">💗</text>
            </view>

            <view class="editorial-mid">
              <view v-if="together.valid && counterMode === 'days'" class="editorial-num-row">
                <text class="editorial-big-num">{{ together.days }}</text>
                <text class="editorial-unit">DAYS TOGETHER</text>
              </view>
              <text v-else class="days-headline editorial-serif-headline">{{ counterHeadline }}</text>

              <view @click.stop>
                <picker v-if="authStore.isPaired" mode="date" :value="effectiveStartDate" @change="onStartDateChange">
                  <view class="editorial-since-row">
                    <text class="start-date-text">
                      {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                    </text>
                  </view>
                </picker>
                <view v-else class="editorial-since-row" @click="promptPreviewAction">
                  <text class="start-date-text">
                    {{ t('home.startDatePrefix', { date: effectiveStartDate || t('home.clickToSet') }) }}
                  </text>
                </view>
              </view>
            </view>

            <view class="editorial-stats-bar" @click.stop>
              <view v-if="remoteConfigStore.showDiary" class="editorial-stat-item" @click="goDiaryPage">
                <wd-icon name="books" size="14px" />
                <text class="editorial-stat-text">{{ diaryCount }} {{ t('home.statDiariesShort') }}</text>
              </view>
              <view v-if="remoteConfigStore.showMap" class="editorial-stat-item" @click="goMapPage">
                <wd-icon name="location" size="14px" />
                <text class="editorial-stat-text">{{ pinCount }} {{ t('home.statPinsShort') }}</text>
              </view>
              <view class="editorial-stat-item" @click="goTodoTab">
                <wd-icon name="check-circle" size="14px" />
                <text class="editorial-stat-text">{{ completedTodoCount }} {{ t('home.statTodosShort') }}</text>
              </view>
            </view>
          </template>

          <!-- 样式 4：紧凑横幅 -->
          <template v-else>
            <view class="compact-top">
              <view class="compact-left">
                <text class="days-headline compact-headline">{{ counterHeadline }}</text>
                <view @click.stop>
                  <picker v-if="authStore.isPaired" mode="date" :value="effectiveStartDate" @change="onStartDateChange">
                    <text class="compact-sub">
                      {{ authStore.user?.nickname || t('common.me') }} ♥ {{ authStore.partner?.nickname || t('common.ta') }} · {{ effectiveStartDate || t('home.clickToSet') }} ✎
                    </text>
                  </picker>
                  <text v-else class="compact-sub" @click="promptPreviewAction">
                    {{ authStore.user?.nickname || t('common.me') }} ♥ {{ authStore.partner?.nickname || t('common.ta') }} · {{ effectiveStartDate || t('home.clickToSet') }} ✎
                  </text>
                </view>
              </view>
              <view class="stack-avatars large">
                <image v-if="myAvatarUrl" class="stack-avatar lg first" :src="myAvatarUrl" mode="aspectFill" />
                <view v-else class="stack-avatar lg first stack-fallback">
                  <text class="stack-initial">{{ (authStore.user?.nickname || t('common.me')).slice(0, 1) }}</text>
                </view>
                <image v-if="partnerAvatarUrl" class="stack-avatar lg second" :src="partnerAvatarUrl" mode="aspectFill" />
                <view v-else class="stack-avatar lg second stack-fallback">
                  <text class="stack-initial">{{ (authStore.partner?.nickname || t('common.ta')).slice(0, 1) }}</text>
                </view>
              </view>
            </view>

            <view class="compact-stats-row" @click.stop>
              <view v-if="remoteConfigStore.showDiary" class="compact-stat-pill" @click="goDiaryPage">
                <text class="compact-stat-text">{{ t('tab.diary') }} {{ diaryCount }}</text>
              </view>
              <view v-if="remoteConfigStore.showMap" class="compact-stat-pill" @click="goMapPage">
                <text class="compact-stat-text">{{ t('home.statMapShort') }} {{ pinCount }}</text>
              </view>
              <view class="compact-stat-pill" @click="goTodoTab">
                <text class="compact-stat-text">{{ t('home.statTodoShort') }} {{ completedTodoCount }}</text>
              </view>
            </view>
          </template>
        </view>
      </view>

      <!-- 3. 按「个性化装扮」配置的顺序与开关渲染首页模块 -->
      <template v-for="mod in visibleModules" :key="mod.key">
        <!-- 模块：今日心情（左右并排 2 张独立白卡） -->
        <view v-if="mod.key === 'today_mood'" class="mood-pair-row">
          <view class="er-card mood-half-card" @click="openMoodCheckin">
            <text class="mood-who">{{ t('home.myMood', { name: authStore.user?.nickname || t('common.me') }) }}</text>
            <view class="mood-state-row">
              <text class="mood-big-emoji">{{ getMoodDisplay(myTodayMood?.mood).emoji }}</text>
              <text class="mood-state-label">{{ getMoodDisplay(myTodayMood?.mood).label }}</text>
            </view>
            <text class="mood-note">
              {{ myTodayMood?.note || (myTodayMood ? t('home.clickUpdateMood') : t('home.clickCheckMood')) }}
            </text>
          </view>

          <view class="er-card mood-half-card">
            <text class="mood-who">{{ t('home.taMood', { name: authStore.partner?.nickname || t('common.ta') }) }}</text>
            <view class="mood-state-row">
              <text class="mood-big-emoji">{{ getMoodDisplay(partnerTodayMood?.mood).emoji }}</text>
              <text class="mood-state-label">{{ getMoodDisplay(partnerTodayMood?.mood).label }}</text>
            </view>
            <text class="mood-note">
              {{ partnerTodayMood?.note || t('home.taNoMood') }}
            </text>
          </view>
        </view>

        <!-- 模块：心情日历（默认周视图，支持展开月视图） -->
        <view v-else-if="mod.key === 'mood_calendar'" class="er-card section-card">
          <view class="cal-top-bar">
            <view class="cal-title-col">
              <text class="cal-title">{{ t('home.moodCalendar') }}</text>
              <text class="cal-sub">{{ t('home.moodCalSub', { n: loggedDaysInMonth }) }}</text>
            </view>
            <view class="cal-month-switch">
              <text class="cal-nav" @click="stepMoodCalendar(-1)">‹</text>
              <text class="cal-month">
                {{ currentYear }}-{{ String(currentMonth).padStart(2, '0') }}
              </text>
              <text class="cal-today-btn" @click="jumpMoodToday">{{ t('home.todayBtn') }}</text>
              <text class="cal-nav" :class="{ disabled: !canStepNextMood }" @click="stepMoodCalendar(1)">›</text>
            </view>
          </view>

          <view class="cal-weekdays">
            <text
              v-for="wk in ['home.weekSun', 'home.weekMon', 'home.weekTue', 'home.weekWed', 'home.weekThu', 'home.weekFri', 'home.weekSat']"
              :key="wk"
              class="weekday"
            >
              {{ t(wk) }}
            </text>
          </view>

          <view class="cal-body-clip" :style="moodBodyClipStyle">
            <view class="cal-grid" :style="moodGridAnimStyle">
              <view
                v-for="cell in calendarCells"
                :key="cell.key"
                class="cal-cell"
                :class="{
                  outside: cell.outsideMonth,
                  selected: cell.dateStr === selectedDate,
                  today: cell.isToday,
                }"
                @click="selectDay(cell)"
              >
                <text class="cell-day">{{ cell.day }}</text>
                <view class="cell-emojis">
                  <text v-if="cell.myEmoji" class="cell-emoji">{{ cell.myEmoji }}</text>
                  <text v-if="cell.partnerEmoji" class="cell-emoji">{{ cell.partnerEmoji }}</text>
                </view>
              </view>
            </view>
          </view>

          <view class="cal-handle-wrap">
            <view
              class="cal-handle-pill"
              @touchstart.stop="onMoodHandleTouchStart"
              @touchmove.stop.prevent="onMoodHandleTouchMove"
              @touchend.stop="onMoodHandleTouchEnd"
              @touchcancel.stop="onMoodHandleTouchEnd"
              @click.stop="onMoodHandleTap"
            >
              <view class="cal-handle-bar" />
            </view>
          </view>

          <view class="day-detail">
            <view class="day-detail-head">
              <text class="day-detail-date">{{ selectedDate }}</text>
              <text
                v-if="selectedDate === todayStr"
                class="day-detail-action"
                @click="openMoodCheckin"
              >
                {{ selectedDayMyMood ? t('common.edit') : t('home.checkinBtn') }}
              </text>
            </view>
            <text class="day-detail-line">
              {{ authStore.user?.nickname || t('common.me') }}：{{ getMoodDisplay(selectedDayMyMood?.mood).emoji }}
              {{ selectedDayMyMood ? getMoodDisplay(selectedDayMyMood?.mood).label : t('home.emptyMood') }}
              {{ selectedDayMyMood?.note ? ` · ${selectedDayMyMood.note}` : '' }}
            </text>
            <text class="day-detail-line">
              {{ authStore.partner?.nickname || t('common.ta') }}：{{ getMoodDisplay(selectedDayPartnerMood?.mood).emoji }}
              {{ selectedDayPartnerMood ? getMoodDisplay(selectedDayPartnerMood?.mood).label : t('home.emptyMood') }}
              {{ selectedDayPartnerMood?.note ? ` · ${selectedDayPartnerMood.note}` : '' }}
            </text>
          </view>
        </view>

        <!-- 模块：纪念日（外部标题 + 分类胶囊 + 独立堆叠卡片） -->
        <view v-else-if="mod.key === 'anniversaries'" class="section-block">
          <view class="outer-head">
            <text class="outer-title">{{ t('home.anniversaries') }}</text>
            <text class="outer-action" @click="openCreateAnniversary">{{ t('home.add') }}</text>
          </view>

          <view class="anniv-filter-row">
            <view
              v-for="tab in [
                { key: 'all', label: t('common.all') },
                { key: 'upcoming', label: t('home.annivCatUpcoming') },
                { key: 'milestone', label: t('home.annivCatMilestone') },
                { key: 'past', label: t('home.annivCatPast') },
              ]"
              :key="tab.key"
              class="filter-pill anniv-filter-chip"
              :class="{ active: anniversaryFilter === tab.key }"
              @click="anniversaryFilter = tab.key as 'all' | 'upcoming' | 'milestone' | 'past'"
            >
              <text class="anniv-filter-text">{{ tab.label }}</text>
            </view>
          </view>

          <view v-if="filteredAnniversaries.length === 0" class="er-card empty-card">
            <text class="empty-hint">{{ t('home.noAnniversary') }}</text>
          </view>

          <view v-else class="anniv-stack">
            <view
              v-for="entry in filteredAnniversaries"
              :key="entry.key"
              class="er-card anniv-item-card"
              :class="{ pinned: entry.pinned }"
              @click="openEditAnniversary(entry)"
            >
              <view class="anniv-left">
                <view class="anniv-title-line">
                  <text class="anniv-title">{{ entry.title }}</text>
                  <text v-if="entry.pinned" class="pin-badge">📌</text>
                  <text v-else-if="entry.isMilestone" class="pin-badge">✨</text>
                </view>
                <text class="anniv-sub">{{ entry.subtitle }}</text>
              </view>

              <view class="anniv-right">
                <text v-if="entry.isToday" class="countdown-today">{{ t('home.todayTag') }}</text>
                <text v-else-if="entry.isPast" class="countdown-past">
                  {{ t('home.passedDays', { n: Math.abs(entry.daysLeft) }) }}
                </text>
                <view v-else class="countdown-stack">
                  <text class="countdown-big">{{ entry.daysLeft }}</text>
                  <text class="countdown-unit">{{ t('home.daysAfter') }}</text>
                </view>
              </view>
            </view>
          </view>
        </view>

        <!-- 模块：最近动态（外部标题 + 细线分隔单卡片） -->
        <view v-else-if="mod.key === 'recent_activity'" class="section-block">
          <view class="outer-head">
            <text class="outer-title">{{ t('home.recentActivity') }}</text>
          </view>

          <view class="er-card activity-card">
            <text v-if="visibleActivities.length === 0" class="empty-hint">
              {{ t('home.noActivity') }}
            </text>

            <template v-else>
              <view
                v-for="(act, idx) in visibleActivities"
                :key="act.id"
                class="activity-row"
                :class="{ bordered: idx > 0 }"
                @click="handleActivityTap(act)"
              >
                <text class="activity-icon">{{ getActivityIcon(act.type) }}</text>
                <view class="activity-main">
                  <text class="activity-title">{{ act.actor_name }} · {{ act.title }}</text>
                  <text class="activity-summary">{{ act.summary }}</text>
                </view>
                <text class="activity-time">{{ formatRelativeTime(act.created) }}</text>
              </view>
            </template>
          </view>
        </view>
      </template>

    <AnniversaryModal
      v-model="showAnniversaryModal"
      :editing-item="editingAnniversary"
      @saved="loadAnniversaries"
    />

    <MoodCheckinModal
      v-model="showMoodModal"
      :date="todayStr"
      :existing-mood="myTodayMood"
      @saved="loadMoods"
    />

    <AnnouncementModal
      v-model="showAnnouncementModal"
      :mode="announcementModalMode"
      :announcements="announcements"
      :read-ids="readAnnouncementIds"
      @mark-read="handleMarkAnnouncementRead"
      @mark-all-read="handleMarkAllAnnouncementsRead"
    />

    <CustomTabBar active="home" />
    </template>
  </view>
</template>

<style lang="scss" scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  padding-bottom: calc(148rpx + env(safe-area-inset-bottom));
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4rpx 8rpx;
}

.top-title {
  font-size: 42rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.icon-btn {
  position: relative;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 999rpx;
}

.icon-char {
  font-size: 34rpx;
  color: var(--er-text-muted);
}

.unread-dot {
  position: absolute;
  top: 10rpx;
  right: 10rpx;
  width: 14rpx;
  height: 14rpx;
  border-radius: 999rpx;
  background-color: #e53935;
}

.hero-card {
  position: relative;
  overflow: hidden;
  border-radius: 40rpx;
  padding: 48rpx 36rpx;
  background: linear-gradient(135deg, var(--er-primary) 0%, var(--er-primary-dark) 100%);
  color: #ffffff;
}

.hero-card.hero-glass:not(.has-bg) {
  background: var(--er-glass-surface, rgba(255, 255, 255, 0.56));
  backdrop-filter: blur(var(--er-glass-blur, 14px)) saturate(1.45);
  -webkit-backdrop-filter: blur(var(--er-glass-blur, 14px)) saturate(1.45);
  border: 1rpx solid var(--er-glass-border, rgba(255, 255, 255, 0.78));
  box-shadow: var(--er-glass-shadow, 0 12rpx 36rpx rgba(31, 20, 24, 0.08)),
    inset 0 2rpx 0 rgba(255, 255, 255, 0.45);
  color: var(--er-text);

  .hero-mini-avatar {
    border-color: var(--er-glass-border, rgba(255, 255, 255, 0.78));
  }

  .start-date-row {
    background-color: var(--er-pill-bg);
  }

  .start-date-text {
    color: var(--er-primary-dark);
  }
}

.hero-card.hero-glass.has-bg {
  border: 1rpx solid var(--er-glass-border, rgba(255, 255, 255, 0.78));
  box-shadow: var(--er-glass-shadow, 0 12rpx 36rpx rgba(31, 20, 24, 0.08)),
    inset 0 2rpx 0 rgba(255, 255, 255, 0.45);

  .hero-overlay {
    backdrop-filter: blur(4px);
    -webkit-backdrop-filter: blur(4px);
  }
}

.hero-bg-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;

  &.blurred {
    filter: blur(8rpx);
    transform: scale(1.06);
  }
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(40, 28, 30, 0.25) 0%, rgba(40, 28, 30, 0.52) 100%);
}

.hero-card:not(.has-bg) .hero-overlay {
  display: none;
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12rpx;
}

.couple-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.hero-mini-avatar {
  width: 48rpx;
  height: 48rpx;
  border-radius: 999rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.8);
}

.couple-names {
  font-size: 28rpx;
  font-weight: 600;
  opacity: 0.96;
}

.days-headline {
  font-size: 48rpx;
  font-weight: 700;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.mode-hint {
  font-size: 21rpx;
  opacity: 0.78;
}

.start-date-row {
  margin-top: 4rpx;
  padding: 6rpx 18rpx;
  border-radius: 999rpx;
  background-color: rgba(255, 255, 255, 0.18);
}

.start-date-text {
  font-size: 23rpx;
  color: #ffffff;
}

.poster-avatars {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 28rpx;
}

.poster-person {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.poster-avatar {
  width: 112rpx;
  height: 112rpx;
  border-radius: 999rpx;
  border: 3rpx solid rgba(255, 255, 255, 0.85);
}

.poster-avatar-fallback {
  background-color: rgba(255, 255, 255, 0.24);
  display: flex;
  align-items: center;
  justify-content: center;
}

.poster-initial {
  font-size: 40rpx;
  font-weight: 700;
}

.poster-name {
  font-size: 28rpx;
  font-weight: 600;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.poster-role {
  font-size: 21rpx;
  opacity: 0.78;
}

.poster-heart {
  font-size: 36rpx;
  margin-bottom: 36rpx;
}

.poster-headline {
  font-size: 42rpx;
}

.poster-stats-row {
  width: 100%;
  margin-top: 12rpx;
  display: flex;
  gap: 12rpx;
}

.poster-stat-col {
  flex: 1;
  padding: 10rpx 6rpx;
  border-radius: 18rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4rpx;
}

.poster-stat-num {
  font-size: 38rpx;
  font-weight: 700;
}

.poster-stat-label {
  font-size: 21rpx;
  opacity: 0.82;
}

.editorial-top {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.editorial-avatars {
  display: flex;
  align-items: center;
  gap: 14rpx;
  min-width: 0;
}

.stack-avatars {
  position: relative;
  width: 100rpx;
  height: 60rpx;
  flex-shrink: 0;

  &.large {
    width: 124rpx;
    height: 76rpx;
  }
}

.stack-avatar {
  position: absolute;
  top: 0;
  width: 60rpx;
  height: 60rpx;
  border-radius: 999rpx;
  border: 3rpx solid rgba(255, 255, 255, 0.85);

  &.first {
    left: 0;
    z-index: 2;
  }

  &.second {
    left: 38rpx;
    z-index: 1;
  }

  &.lg {
    width: 76rpx;
    height: 76rpx;

    &.second {
      left: 46rpx;
    }
  }
}

.stack-fallback {
  background-color: rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
}

.stack-initial {
  font-size: 24rpx;
  font-weight: 700;
}

.editorial-names {
  font-size: 26rpx;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.editorial-heart {
  font-size: 32rpx;
}

.editorial-mid {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6rpx;
}

.editorial-num-row {
  display: flex;
  align-items: baseline;
  gap: 14rpx;
}

.editorial-big-num {
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 76rpx;
  font-weight: 700;
  line-height: 1.05;
}

.editorial-unit {
  font-size: 22rpx;
  letter-spacing: 2rpx;
  opacity: 0.82;
}

.editorial-serif-headline {
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 44rpx;
}

.editorial-since-row {
  padding: 4rpx 0;
}

.editorial-stats-bar {
  width: 100%;
  margin-top: 6rpx;
  padding: 14rpx 18rpx;
  border-radius: 22rpx;
  background-color: rgba(255, 255, 255, 0.16);
  display: flex;
  align-items: center;
  justify-content: space-around;
  box-sizing: border-box;
}

.editorial-stat-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.editorial-stat-text {
  font-size: 23rpx;
  font-weight: 500;
}

.compact-top {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.compact-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6rpx;
}

.compact-headline {
  font-size: 38rpx;
  text-align: left;
}

.compact-sub {
  font-size: 23rpx;
  opacity: 0.84;
}

.compact-stats-row {
  width: 100%;
  margin-top: 8rpx;
  display: flex;
  gap: 12rpx;
}

.compact-stat-pill {
  flex: 1;
  padding: 12rpx 8rpx;
  border-radius: 18rpx;
  background-color: rgba(255, 255, 255, 0.18);
  text-align: center;
}

.compact-stat-text {
  font-size: 23rpx;
  font-weight: 500;
}

.hero-card:not(.has-bg):not(.hero-glass) {
  .editorial-stats-bar,
  .compact-stat-pill {
    background-color: var(--er-pill-bg);
  }
}

.mood-pair-row {
  display: flex;
  gap: 18rpx;
}

.mood-half-card {
  flex: 1;
  min-width: 0;
  padding: 28rpx 26rpx;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.mood-who {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.mood-state-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.mood-big-emoji {
  font-size: 40rpx;
}

.mood-state-label {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--er-text);
  word-break: break-word;
  line-height: 1.3;
}

.mood-note {
  font-size: 24rpx;
  line-height: 1.45;
  color: var(--er-text-muted);
  white-space: pre-wrap;
  word-break: break-word;
}

.section-card {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.cal-top-bar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.cal-title-col {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.cal-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--er-text);
}

.cal-sub {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.cal-month-switch {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.cal-nav {
  font-size: 34rpx;
  color: var(--er-text-muted);
  padding: 0 8rpx;

  &.disabled {
    opacity: 0.3;
  }
}

.cal-today-btn {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.cal-handle-wrap {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cal-handle-pill {
  width: 160rpx;
  height: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cal-handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
}

.day-detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.day-detail-action {
  font-size: 23rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.cal-month {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--er-text);
}

.cal-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  text-align: center;
}

.weekday {
  font-size: 22rpx;
  color: var(--er-text-muted);
  padding: 6rpx 0;
}

.cal-body-clip {
  overflow: hidden;
  transition: height 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8rpx;
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}

.cal-cell {
  height: 82rpx;
  box-sizing: border-box;
  border-radius: 16rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2rpx;
  background-color: var(--er-bg);
  border: 2rpx solid transparent;

  &.outside {
    opacity: 0.4;
  }

  &.today {
    border-color: var(--er-primary);
  }

  &.selected {
    border-color: var(--er-primary-dark);
    background-color: var(--er-pill-bg);
  }
}

.cell-day {
  font-size: 23rpx;
  color: var(--er-text);
}

.cell-emojis {
  display: flex;
  gap: 2rpx;
  min-height: 24rpx;
}

.cell-emoji {
  font-size: 20rpx;
  line-height: 1;
}

.day-detail {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: 16rpx 20rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
}

.day-detail-date {
  font-size: 23rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.day-detail-line {
  font-size: 24rpx;
  color: var(--er-text);
}

.section-block {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.outer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6rpx 8rpx 0;
}

.outer-title {
  font-size: 34rpx;
  font-weight: 700;
  color: var(--er-text);
}

.outer-action {
  font-size: 26rpx;
  color: var(--er-primary-dark);
  font-weight: 600;
}

.empty-card {
  padding: 28rpx 32rpx;
}

.empty-hint {
  font-size: 25rpx;
  color: var(--er-text-muted);
}

.anniv-stack {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.anniv-filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.anniv-filter-chip {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);

  .anniv-filter-text {
    font-size: 23rpx;
    color: var(--er-text-muted);
  }

  &.active {
    background-color: var(--er-primary-dark);
    border-color: var(--er-primary-dark);

    .anniv-filter-text {
      color: #ffffff;
      font-weight: 600;
    }
  }
}

.anniv-item-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 28rpx 32rpx;

  &.pinned {
    border-color: var(--er-primary);
  }
}

.anniv-left {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.anniv-title-line {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.anniv-title {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-text);
}

.pin-badge {
  font-size: 20rpx;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.anniv-sub {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.anniv-right {
  display: flex;
  align-items: center;
}

.countdown-stack {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.countdown-big {
  font-size: 44rpx;
  font-weight: 700;
  line-height: 1;
  color: var(--er-primary-dark);
}

.countdown-unit {
  font-size: 21rpx;
  color: var(--er-text-muted);
  margin-top: 4rpx;
}

.countdown-today {
  font-size: 26rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.countdown-past {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.activity-card {
  padding: 12rpx 32rpx;
  display: flex;
  flex-direction: column;
}

.activity-row {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 22rpx 0;

  &.bordered {
    border-top: 1rpx solid var(--er-border);
  }
}

.activity-icon {
  font-size: 32rpx;
  flex-shrink: 0;
}

.activity-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.activity-title {
  font-size: 27rpx;
  font-weight: 600;
  color: var(--er-text);
}

.activity-summary {
  font-size: 24rpx;
  color: var(--er-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.activity-time {
  font-size: 22rpx;
  color: var(--er-text-muted);
  flex-shrink: 0;
}
</style>
