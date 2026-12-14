<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onHide, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import {
  fetchRecentActivities,
  listAnniversaries,
  listAnnouncements,
  listMoodsByMonth,
} from '@/api/home'
import AnnouncementModal from '@/components/AnnouncementModal.vue'
import AnniversaryModal, { type MilestoneDraft } from '@/components/AnniversaryModal.vue'
import MoodCheckinModal from '@/components/MoodCheckinModal.vue'
import UnpairedGateCard from '@/components/UnpairedGateCard.vue'
import { useAuthStore } from '@/stores/auth'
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
  calcUpcomingMilestones,
  calcYmdTogether,
  formatDateOnly,
  formatRelativeTime,
  formatYearMonth,
} from '@/utils/date'
import { resolveAvatarUrl } from '@/utils/avatar'
import { ensurePageAccess } from '@/utils/guard'
import { findMoodOption } from '@/utils/mood'

const authStore = useAuthStore()
const themeStore = useThemeStore()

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

const showAnniversaryModal = ref(false)
const editingAnniversary = ref<AnniversaryRecord | null>(null)
const editingMilestone = ref<MilestoneDraft | null>(null)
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

const HIDDEN_MILESTONES_KEY = 'er_hidden_milestones'
function loadHiddenMilestones(): string[] {
  try {
    const raw = uni.getStorageSync(HIDDEN_MILESTONES_KEY)
    if (!raw) return []
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(parsed) ? parsed.map(String) : []
  } catch {
    return []
  }
}
const hiddenMilestones = ref<string[]>(loadHiddenMilestones())

const myAvatarUrl = computed(() => resolveAvatarUrl(authStore.user))
const partnerAvatarUrl = computed(() => resolveAvatarUrl(authStore.partner))

const todayStr = computed(() => formatDateOnly(nowRef.value))

const together = computed(() =>
  calcTogetherDuration(authStore.couple?.start_date || '', nowRef.value)
)

const ymdTogether = computed(() =>
  calcYmdTogether(authStore.couple?.start_date || '', nowRef.value)
)

const counterHeadline = computed(() => {
  if (!together.value.valid) return '在一起第 -- 天'
  if (counterMode.value === 'ymd') {
    const y = ymdTogether.value
    return `${y.years} 年 ${y.months} 个月 ${y.days} 天`
  }
  if (counterMode.value === 'live') {
    const fullDays = Math.max(0, together.value.days - 1)
    return `${fullDays} 天 ${together.value.hours}:${together.value.minutes}:${together.value.seconds}`
  }
  return `在一起第 ${together.value.days} 天`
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
  rawItem: AnniversaryRecord | null
  nextSolarDateStr?: string
}

const sortedAnniversaries = computed<DisplayAnniversaryEntry[]>(() => {
  const customList: DisplayAnniversaryEntry[] = anniversaries.value
    .map((item) => {
      const cd = calcAnniversaryCountdown(item, nowRef.value)
      return {
        key: item.id,
        title: item.title,
        subtitle: cd.lunarLabel
          ? cd.lunarLabel
          : `${item.yearly ? '每年公历' : '公历'} ${cd.nextSolarDateStr}`,
        daysLeft: cd.daysLeft,
        isToday: cd.isToday,
        isPast: cd.isPast,
        pinned: Boolean(item.pinned),
        isMilestone: false,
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

  const startDateStr = authStore.couple?.start_date || ''
  const milestones = startDateStr
    ? calcUpcomingMilestones(startDateStr, nowRef.value)
        .filter(
          (ms) =>
            !hiddenMilestones.value.includes(`${ms.id}:${ms.nextSolarDateStr}`) &&
            !customList.some(
              (c) => c.nextSolarDateStr === ms.nextSolarDateStr || c.title === ms.title
            )
        )
        .map((ms) => ({
          key: ms.id,
          title: ms.title,
          subtitle: ms.subtitle,
          daysLeft: ms.daysLeft,
          isToday: ms.isToday,
          isPast: false,
          pinned: false,
          isMilestone: true,
          rawItem: null,
          nextSolarDateStr: ms.nextSolarDateStr,
        }))
    : []

  return [...customList, ...milestones]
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
    (m) => m.date === todayStr.value && m.user === authStore.user?.id
  ) || null
)

const partnerTodayMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === todayStr.value && m.user === authStore.partner?.id
  ) || null
)

const selectedDayMyMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === selectedDate.value && m.user === authStore.user?.id
  ) || null
)

const selectedDayPartnerMood = computed(() =>
  monthMoods.value.find(
    (m) => m.date === selectedDate.value && m.user === authStore.partner?.id
  ) || null
)

interface CalendarCell {
  key: string
  day: number | null
  dateStr: string
  isToday: boolean
  myEmoji: string
  partnerEmoji: string
}

const calendarCells = computed<CalendarCell[]>(() => {
  const year = currentYear.value
  const month = currentMonth.value
  const firstDay = new Date(year, month - 1, 1)
  const leadingEmpty = (firstDay.getDay() + 6) % 7
  const daysInMonth = new Date(year, month, 0).getDate()

  const moodMap = new Map<string, { myEmoji: string; partnerEmoji: string }>()
  for (const m of monthMoods.value) {
    const opt = findMoodOption(m.mood, authStore.couple?.custom_moods)
    const emoji = opt?.emoji || '💗'
    const entry = moodMap.get(m.date) || { myEmoji: '', partnerEmoji: '' }
    if (m.user === authStore.user?.id) {
      entry.myEmoji = emoji
    } else if (m.user === authStore.partner?.id) {
      entry.partnerEmoji = emoji
    }
    moodMap.set(m.date, entry)
  }

  const cells: CalendarCell[] = []
  for (let i = 0; i < leadingEmpty; i++) {
    cells.push({
      key: `empty_${i}`,
      day: null,
      dateStr: '',
      isToday: false,
      myEmoji: '',
      partnerEmoji: '',
    })
  }

  for (let d = 1; d <= daysInMonth; d++) {
    const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const emojis = moodMap.get(dateStr)
    cells.push({
      key: dateStr,
      day: d,
      dateStr,
      isToday: dateStr === todayStr.value,
      myEmoji: emojis?.myEmoji || '',
      partnerEmoji: emojis?.partnerEmoji || '',
    })
  }

  return cells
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
  const ym = formatYearMonth(currentYear.value, currentMonth.value)
  const res = await listMoodsByMonth(ym)
  monthMoods.value = res.items || []
}

async function loadActivities() {
  const res = await fetchRecentActivities()
  activities.value = res.items || []
}

async function loadAllHomeData(autoPromptAnnouncements = false) {
  if (!authStore.isPaired) return
  await Promise.allSettled([
    loadAnniversaries(),
    loadMoods(),
    loadActivities(),
    loadAnnouncements(autoPromptAnnouncements),
  ])
}

async function handleManualRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: true })
    await loadAllHomeData()
    uni.showToast({ title: '已刷新', icon: 'none' })
  } finally {
    refreshing.value = false
  }
}

onShow(() => {
  const allowed = ensurePageAccess()
  if (!allowed) return
  if (authStore.isPaired) {
    startTicker()
    loadAllHomeData(true)
  } else if (authStore.isLoggedIn) {
    loadAnnouncements(true)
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
    uni.showToast({ title: '已更新在一起日期', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '更新日期失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function openCreateAnniversary() {
  editingAnniversary.value = null
  editingMilestone.value = null
  showAnniversaryModal.value = true
}

function openEditAnniversary(entry: DisplayAnniversaryEntry) {
  if (entry.isMilestone || !entry.rawItem) {
    editingAnniversary.value = null
    editingMilestone.value = {
      id: entry.key,
      title: entry.title,
      date: entry.nextSolarDateStr || formatDateOnly(nowRef.value),
    }
    showAnniversaryModal.value = true
    return
  }
  editingMilestone.value = null
  editingAnniversary.value = entry.rawItem
  showAnniversaryModal.value = true
}

function handleDismissMilestone(dismissKey: string) {
  if (!hiddenMilestones.value.includes(dismissKey)) {
    hiddenMilestones.value = [...hiddenMilestones.value, dismissKey]
    uni.setStorageSync(HIDDEN_MILESTONES_KEY, JSON.stringify(hiddenMilestones.value))
  }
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

function selectDay(cell: CalendarCell) {
  if (!cell.dateStr) return
  selectedDate.value = cell.dateStr
}

function getMoodDisplay(moodKey?: string) {
  if (!moodKey) return { emoji: '😶', label: '待打卡' }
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
  <view class="er-page home-page" :style="themeStore.themeStyleVars">
    <UnpairedGateCard v-if="!authStore.isPaired" />

    <template v-else>
      <!-- 1. 顶栏（自定义标题 + 右侧公告通知与刷新图标） -->
      <view class="top-bar">
        <text class="top-title">{{ authStore.couple?.home_title || '我们俩' }}</text>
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

      <!-- 2. 在一起天数大卡片（固定置顶） -->
      <view class="hero-card" :class="{ 'has-bg': Boolean(themeStore.heroBgUrl) }">
        <image
          v-if="themeStore.heroBgUrl"
          class="hero-bg-img"
          :class="{ blurred: themeStore.heroBgBlur }"
          :src="themeStore.heroBgUrl"
          mode="aspectFill"
        />
        <view class="hero-overlay" />
        <view class="hero-content" @click="cycleCounterMode">
          <view class="couple-row">
            <image v-if="myAvatarUrl" class="hero-mini-avatar" :src="myAvatarUrl" mode="aspectFill" />
            <text class="couple-names">
              {{ authStore.user?.nickname || '我' }}  💗  {{ authStore.partner?.nickname || 'TA' }}
            </text>
            <image v-if="partnerAvatarUrl" class="hero-mini-avatar" :src="partnerAvatarUrl" mode="aspectFill" />
          </view>

          <text class="days-headline">
            {{ counterHeadline }}
          </text>

          <text v-if="!hasSwitchedCounter" class="mode-hint">点击切换显示格式</text>

          <view @click.stop>
            <picker mode="date" :value="authStore.couple?.start_date || ''" @change="onStartDateChange">
              <view class="start-date-row">
                <text class="start-date-text">
                  始于 {{ authStore.couple?.start_date || '点击设置' }} ✎
                </text>
              </view>
            </picker>
          </view>
        </view>
      </view>

      <!-- 3. 按「个性化装扮」配置的顺序与开关渲染首页模块 -->
      <template v-for="mod in visibleModules" :key="mod.key">
        <!-- 模块：今日心情（左右并排 2 张独立白卡） -->
        <view v-if="mod.key === 'today_mood'" class="mood-pair-row">
          <view class="er-card mood-half-card" @click="showMoodModal = true">
            <text class="mood-who">{{ authStore.user?.nickname || '我' }}的心情</text>
            <view class="mood-state-row">
              <text class="mood-big-emoji">{{ getMoodDisplay(myTodayMood?.mood).emoji }}</text>
              <text class="mood-state-label">{{ getMoodDisplay(myTodayMood?.mood).label }}</text>
            </view>
            <text class="mood-note">
              {{ myTodayMood?.note || (myTodayMood ? '点击更新心情' : '点击记录今日心情') }}
            </text>
          </view>

          <view class="er-card mood-half-card">
            <text class="mood-who">{{ authStore.partner?.nickname || 'TA' }}的心情</text>
            <view class="mood-state-row">
              <text class="mood-big-emoji">{{ getMoodDisplay(partnerTodayMood?.mood).emoji }}</text>
              <text class="mood-state-label">{{ getMoodDisplay(partnerTodayMood?.mood).label }}</text>
            </view>
            <text class="mood-note">
              {{ partnerTodayMood?.note || 'TA 今天还没有打卡' }}
            </text>
          </view>
        </view>

        <!-- 模块：心情日历 -->
        <view v-else-if="mod.key === 'mood_calendar'" class="er-card section-card">
          <view class="cal-top-bar">
            <view class="cal-title-col">
              <text class="cal-title">心情日历</text>
              <text class="cal-sub">本月已记 {{ loggedDaysInMonth }} 天</text>
            </view>
            <view class="cal-month-switch">
              <text class="cal-nav" @click="shiftMonth(-1)">‹</text>
              <text class="cal-month">{{ currentYear }}年{{ currentMonth }}月</text>
              <text class="cal-nav" @click="shiftMonth(1)">›</text>
            </view>
          </view>

          <view class="cal-weekdays">
            <text v-for="w in ['一', '二', '三', '四', '五', '六', '日']" :key="w" class="weekday">
              {{ w }}
            </text>
          </view>

          <view class="cal-grid">
            <view
              v-for="cell in calendarCells"
              :key="cell.key"
              class="cal-cell"
              :class="{
                empty: !cell.day,
                selected: cell.dateStr === selectedDate,
                today: cell.isToday,
              }"
              @click="selectDay(cell)"
            >
              <template v-if="cell.day">
                <text class="cell-day">{{ cell.day }}</text>
                <view class="cell-emojis">
                  <text v-if="cell.myEmoji" class="cell-emoji">{{ cell.myEmoji }}</text>
                  <text v-if="cell.partnerEmoji" class="cell-emoji">{{ cell.partnerEmoji }}</text>
                </view>
              </template>
            </view>
          </view>

          <view class="day-detail">
            <text class="day-detail-date">{{ selectedDate }} 心情详情</text>
            <text class="day-detail-line">
              {{ authStore.user?.nickname || '我' }}：{{ getMoodDisplay(selectedDayMyMood?.mood).emoji }}
              {{ selectedDayMyMood ? getMoodDisplay(selectedDayMyMood?.mood).label : '未记录' }}
              {{ selectedDayMyMood?.note ? ` · ${selectedDayMyMood.note}` : '' }}
            </text>
            <text class="day-detail-line">
              {{ authStore.partner?.nickname || 'TA' }}：{{ getMoodDisplay(selectedDayPartnerMood?.mood).emoji }}
              {{ selectedDayPartnerMood ? getMoodDisplay(selectedDayPartnerMood?.mood).label : '未记录' }}
              {{ selectedDayPartnerMood?.note ? ` · ${selectedDayPartnerMood.note}` : '' }}
            </text>
          </view>
        </view>

        <!-- 模块：纪念日（外部标题 + 独立堆叠卡片） -->
        <view v-else-if="mod.key === 'anniversaries'" class="section-block">
          <view class="outer-head">
            <text class="outer-title">纪念日</text>
            <text class="outer-action" @click="openCreateAnniversary">+ 添加</text>
          </view>

          <view v-if="sortedAnniversaries.length === 0" class="er-card empty-card">
            <text class="empty-hint">还没有纪念日，点击右上角添加一个重要日子吧</text>
          </view>

          <view v-else class="anniv-stack">
            <view
              v-for="entry in sortedAnniversaries"
              :key="entry.key"
              class="er-card anniv-item-card"
              :class="{ pinned: entry.pinned }"
              @click="openEditAnniversary(entry)"
            >
              <view class="anniv-left">
                <view class="anniv-title-line">
                  <text class="anniv-title">{{ entry.title }}</text>
                  <text v-if="entry.pinned" class="pin-badge">置顶</text>
                  <text v-else-if="entry.isMilestone" class="pin-badge">里程碑</text>
                </view>
                <text class="anniv-sub">{{ entry.subtitle }}</text>
              </view>

              <view class="anniv-right">
                <text v-if="entry.isToday" class="countdown-today">就是今天</text>
                <text v-else-if="entry.isPast" class="countdown-past">
                  已过 {{ Math.abs(entry.daysLeft) }} 天
                </text>
                <view v-else class="countdown-stack">
                  <text class="countdown-big">{{ entry.daysLeft }}</text>
                  <text class="countdown-unit">天后</text>
                </view>
              </view>
            </view>
          </view>
        </view>

        <!-- 模块：最近动态（外部标题 + 细线分隔单卡片） -->
        <view v-else-if="mod.key === 'recent_activity'" class="section-block">
          <view class="outer-head">
            <text class="outer-title">最近动态</text>
          </view>

          <view class="er-card activity-card">
            <text v-if="activities.length === 0" class="empty-hint">
              最近还没有动态，去写篇日记或打个卡吧
            </text>

            <template v-else>
              <view
                v-for="(act, idx) in activities"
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
    </template>

    <AnniversaryModal
      v-model="showAnniversaryModal"
      :editing-item="editingAnniversary"
      :editing-milestone="editingMilestone"
      @saved="loadAnniversaries"
      @dismiss-milestone="handleDismissMilestone"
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
  </view>
</template>

<style lang="scss" scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  padding-bottom: 48rpx;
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
}

.mood-note {
  font-size: 24rpx;
  color: var(--er-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
  gap: 16rpx;
}

.cal-nav {
  font-size: 34rpx;
  color: var(--er-text-muted);
  padding: 0 8rpx;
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

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8rpx;
}

.cal-cell {
  min-height: 78rpx;
  border-radius: 16rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2rpx;
  background-color: var(--er-bg);
  border: 2rpx solid transparent;

  &.empty {
    background-color: transparent;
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
