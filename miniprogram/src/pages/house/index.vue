<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { msgSecCheck } from '@/api/auth'
import {
  cancelCouponUse,
  confirmChoreLog,
  createChoreLog,
  createChoreTemplate,
  createReward,
  deleteChoreTemplate,
  fulfillCoupon,
  listChoreLogs,
  listChoreTemplates,
  listCoupons,
  listPointsLedger,
  listRewards,
  redeemReward,
  seedDefaultChores,
  seedDefaultRewards,
  updateReward,
  useCoupon,
  withdrawChoreLog,
} from '@/api/house'
import { uploadImage } from '@/api/upload'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import CustomTabBar from '@/components/CustomTabBar.vue'
import EmojiPickerModal, { type EmojiCategoryKey } from '@/components/EmojiPickerModal.vue'
import PreviewBanner from '@/components/PreviewBanner.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import type {
  ChoreLogRecord,
  ChoreTemplateRecord,
  CouponRecord,
  PointsLedgerRecord,
  RewardRecord,
} from '@/types/api'
import { formatUtcToLocalDate, formatUtcToLocalDateTime } from '@/utils/date'
import { ensurePageAccess } from '@/utils/guard'
import {
  DEMO_PARTNER_ID,
  DEMO_SELF_ID,
  getDemoChoreLogs,
  getDemoChoreTemplates,
  getDemoCoupons,
  getDemoPointsLedger,
  getDemoRewards,
  promptLoginOrPair,
} from '@/utils/guestDemo'

const authStore = useAuthStore()
const remoteConfigStore = useRemoteConfigStore()
const themeStore = useThemeStore()
const { t, applyNavTitle } = useI18n()

const activeTab = ref(0)
const refreshing = ref(false)

const choreTemplates = ref<ChoreTemplateRecord[]>([])
const choreLogs = ref<ChoreLogRecord[]>([])
const ledger = ref<PointsLedgerRecord[]>([])
const rewards = ref<RewardRecord[]>([])
const coupons = ref<CouponRecord[]>([])

const choreSearch = ref('')
const rewardSearch = ref('')
const couponSearch = ref('')

// 家务模板弹窗
const showChoreModal = ref(false)
const choreIcon = ref('🏠')
const choreName = ref('')
const chorePoints = ref('10')
const savingChore = ref(false)

// 快速打卡弹窗
const showCheckinModal = ref(false)
const checkinTemplate = ref<ChoreTemplateRecord | null>(null)
const checkinNote = ref('')
const checkinPhoto = ref('')
const uploadingPhoto = ref(false)
const submittingCheckin = ref(false)

// 确认打卡弹窗
const showConfirmLogModal = ref(false)
const confirmTargetLog = ref<ChoreLogRecord | null>(null)
const confirmBonus = ref(0)
const confirmingLog = ref(false)

// 新增奖励弹窗
const showRewardModal = ref(false)
const rewardIcon = ref('🎁')
const rewardName = ref('')
const rewardCost = ref('30')
const rewardPerformer = ref('')
const rewardValidDays = ref('30')
const savingReward = ref(false)

// 导入默认家务 / 商品 & 积分账本 & Emoji 选择器
const seedingChores = ref(false)
const seedingRewards = ref(false)
const showLedgerModal = ref(false)
const showEmojiPicker = ref(false)
const emojiTarget = ref<'chore' | 'reward'>('reward')
const emojiDefaultCategory = ref<EmojiCategoryKey>('reward')

// 用券备注弹窗
const showUseCouponModal = ref(false)
const useTargetCoupon = ref<CouponRecord | null>(null)
const useCouponNote = ref('')
const submittingUse = ref(false)

// 兑现备注弹窗
const showFulfillModal = ref(false)
const fulfillTargetCoupon = ref<CouponRecord | null>(null)
const fulfillAction = ref<'fulfill' | 'return'>('fulfill')
const fulfillNote = ref('')
const submittingFulfill = ref(false)

const effectiveSelfId = computed(() =>
  authStore.isPaired ? authStore.user?.id || '' : DEMO_SELF_ID
)
const effectivePartnerId = computed(() =>
  authStore.isPaired ? authStore.partner?.id || '' : DEMO_PARTNER_ID
)

const myBalance = computed(() => {
  const myId = effectiveSelfId.value
  if (!myId) return 0
  return ledger.value
    .filter((item) => item.user === myId)
    .reduce((sum, item) => sum + (item.delta || 0), 0)
})

const partnerBalance = computed(() => {
  const partnerId = effectivePartnerId.value
  if (!partnerId) return 0
  return ledger.value
    .filter((item) => item.user === partnerId)
    .reduce((sum, item) => sum + (item.delta || 0), 0)
})

const performerOptions = computed(() => [
  { id: authStore.partner?.id || '', label: authStore.partner?.nickname || t('common.ta') },
  { id: authStore.user?.id || '', label: authStore.user?.nickname || t('common.me') },
  { id: '', label: t('common.both') },
])

function getUserName(userId: string): string {
  if (!userId) return t('common.both')
  if (userId === DEMO_SELF_ID) return t('common.me')
  if (userId === DEMO_PARTNER_ID) return t('common.ta')
  if (userId === authStore.user?.id) return authStore.user?.nickname || t('common.me')
  if (userId === authStore.partner?.id) return authStore.partner?.nickname || t('common.ta')
  return t('common.ta')
}

const filteredChoreTemplates = computed(() => {
  const kw = choreSearch.value.trim().toLowerCase()
  if (!kw) return choreTemplates.value
  return choreTemplates.value.filter((t) => t.name.toLowerCase().includes(kw))
})

const filteredChoreLogs = computed(() => {
  const kw = choreSearch.value.trim().toLowerCase()
  if (!kw) return choreLogs.value
  return choreLogs.value.filter((l) =>
    `${l.template_name} ${l.note} ${getUserName(l.user)}`.toLowerCase().includes(kw)
  )
})

const filteredRewards = computed(() => {
  const kw = rewardSearch.value.trim().toLowerCase()
  return rewards.value.filter((r) => {
    if (r.active === false) return false
    if (!kw) return true
    return r.name.toLowerCase().includes(kw)
  })
})

const pendingFulfillCoupons = computed(() => {
  const myId = effectiveSelfId.value
  const kw = couponSearch.value.trim().toLowerCase()
  return coupons.value.filter((c) => {
    if (c.status !== 'requested' || c.owner === myId) return false
    if (!kw) return true
    return `${c.reward_name} ${c.use_note || ''}`.toLowerCase().includes(kw)
  })
})

const myCoupons = computed(() => {
  const myId = effectiveSelfId.value
  const kw = couponSearch.value.trim().toLowerCase()
  return coupons.value.filter((c) => {
    if (c.owner !== myId) return false
    if (!kw) return true
    return `${c.reward_name} ${c.use_note || ''} ${c.reply_note || ''}`.toLowerCase().includes(kw)
  })
})

function promptPreviewAction() {
  promptLoginOrPair({
    isLoggedIn: authStore.isLoggedIn,
    primaryColor: themeStore.activePalette.primaryDark,
    t,
  })
}

async function loadAllHouseData() {
  if (!authStore.isPaired) {
    choreTemplates.value = getDemoChoreTemplates()
    choreLogs.value = getDemoChoreLogs()
    ledger.value = getDemoPointsLedger()
    rewards.value = getDemoRewards()
    coupons.value = getDemoCoupons()
    return
  }
  const [ctRes, clRes, lRes, rRes, cRes] = await Promise.allSettled([
    listChoreTemplates(),
    listChoreLogs(),
    listPointsLedger(),
    listRewards(),
    listCoupons(),
  ])
  if (ctRes.status === 'fulfilled') choreTemplates.value = ctRes.value.items || []
  if (clRes.status === 'fulfilled') choreLogs.value = clRes.value.items || []
  if (lRes.status === 'fulfilled') ledger.value = lRes.value.items || []
  if (rRes.status === 'fulfilled') rewards.value = rRes.value.items || []
  if (cRes.status === 'fulfilled') coupons.value = cRes.value.items || []
}

onShow(async () => {
  uni.hideTabBar({ animation: false, fail: () => {} })
  await remoteConfigStore.fetchPublicConfig()
  if (!remoteConfigStore.showHouse) {
    uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    return
  }
  applyNavTitle('nav.house')
  ensurePageAccess({ allowUnpaired: true })
  loadAllHouseData()
})

async function handleRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await loadAllHouseData()
    uni.showToast({ title: t('common.refreshed'), icon: 'none' })
  } finally {
    refreshing.value = false
  }
}

function onSwiperChange(e: unknown) {
  const detail = (e as { detail?: { current?: number } })?.detail
  if (typeof detail?.current === 'number') {
    activeTab.value = detail.current
  }
}

// --- 家务交互 ---
function openCreateChore() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  choreIcon.value = '🏠'
  choreName.value = ''
  chorePoints.value = '10'
  showChoreModal.value = true
}

async function handleSaveChore() {
  if (savingChore.value) return
  const name = choreName.value.trim()
  const points = Math.max(1, parseInt(chorePoints.value, 10) || 10)
  const coupleId = authStore.couple?.id
  if (!name || !coupleId) {
    uni.showToast({ title: t('house.choreNamePlaceholder'), icon: 'none' })
    return
  }
  savingChore.value = true
  try {
    await createChoreTemplate({
      couple: coupleId,
      name,
      icon: choreIcon.value.trim() || '🧹',
      points,
    })
    showChoreModal.value = false
    await loadAllHouseData()
    uni.showToast({ title: t('common.save'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingChore.value = false
  }
}

function handleDeleteChoreTemplate(tpl: ChoreTemplateRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.showModal({
    title: t('common.delete'),
    content: `${tpl.name}`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteChoreTemplate(tpl.id)
        choreTemplates.value = choreTemplates.value.filter((item) => item.id !== tpl.id)
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function openCheckin(t: ChoreTemplateRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  checkinTemplate.value = t
  checkinNote.value = ''
  checkinPhoto.value = ''
  showCheckinModal.value = true
}

function chooseCheckinPhoto() {
  if (uploadingPhoto.value) return
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      const path = res.tempFilePaths?.[0]
      if (!path) return
      uploadingPhoto.value = true
      try {
        const uploaded = await uploadImage(path)
        checkinPhoto.value = uploaded.publicUrl
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        uploadingPhoto.value = false
      }
    },
  })
}

async function handleSubmitCheckin() {
  if (submittingCheckin.value || uploadingPhoto.value) return
  const tpl = checkinTemplate.value
  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!tpl || !coupleId || !userId) return

  submittingCheckin.value = true
  try {
    await createChoreLog({
      couple: coupleId,
      user: userId,
      template: tpl.id,
      template_name: tpl.name,
      points: tpl.points,
      photo: checkinPhoto.value,
      note: checkinNote.value.trim(),
    })
    showCheckinModal.value = false
    await loadAllHouseData()
    uni.showToast({ title: t('house.chorePending'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingCheckin.value = false
  }
}

async function handleWithdrawLog(log: ChoreLogRecord) {
  uni.showModal({
    title: t('house.choreWithdraw'),
    content: `${log.template_name}`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await withdrawChoreLog(log.id)
        await loadAllHouseData()
        uni.showToast({ title: t('house.choreWithdraw'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function openConfirmLog(log: ChoreLogRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  confirmTargetLog.value = log
  confirmBonus.value = 0
  showConfirmLogModal.value = true
}

async function handleConfirmLogAction(action: 'confirm' | 'reject') {
  if (confirmingLog.value || !confirmTargetLog.value) return
  confirmingLog.value = true
  try {
    await confirmChoreLog(confirmTargetLog.value.id, action, confirmBonus.value)
    showConfirmLogModal.value = false
    await loadAllHouseData()
    uni.showToast({ title: action === 'confirm' ? t('house.choreConfirmed') : t('common.confirm'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    confirmingLog.value = false
  }
}

// --- 商店交互 ---
function openEmojiFor(target: 'chore' | 'reward') {
  emojiTarget.value = target
  emojiDefaultCategory.value = target === 'chore' ? 'chore' : 'reward'
  showEmojiPicker.value = true
}

function onEmojiPicked(emoji: string) {
  if (emojiTarget.value === 'chore') {
    choreIcon.value = emoji
  } else {
    rewardIcon.value = emoji
  }
}

async function handleSeedDefaultChores() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  if (seedingChores.value || !authStore.couple?.id) return
  seedingChores.value = true
  try {
    await seedDefaultChores(authStore.couple.id)
    await loadAllHouseData()
    uni.showToast({ title: t('common.save'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    seedingChores.value = false
  }
}

async function handleSeedDefaultRewards() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  if (seedingRewards.value || !authStore.couple?.id) return
  seedingRewards.value = true
  try {
    await seedDefaultRewards(authStore.couple.id, authStore.partner?.id || '')
    await loadAllHouseData()
    uni.showToast({ title: t('common.save'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    seedingRewards.value = false
  }
}

function openCreateReward() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  rewardIcon.value = '🎁'
  rewardName.value = ''
  rewardCost.value = '30'
  rewardPerformer.value = authStore.partner?.id || authStore.user?.id || ''
  rewardValidDays.value = '30'
  showRewardModal.value = true
}

async function handleSaveReward() {
  if (savingReward.value) return
  const name = rewardName.value.trim()
  const cost = Math.max(1, parseInt(rewardCost.value, 10) || 20)
  const validDays = Math.max(0, parseInt(rewardValidDays.value, 10) || 30)
  const coupleId = authStore.couple?.id
  if (!name || !coupleId) {
    uni.showToast({ title: t('house.rewardNamePlaceholder'), icon: 'none' })
    return
  }
  savingReward.value = true
  try {
    await createReward({
      couple: coupleId,
      name,
      icon: rewardIcon.value.trim() || '🎁',
      cost,
      performer: rewardPerformer.value,
      valid_days: validDays,
    })
    showRewardModal.value = false
    await loadAllHouseData()
    uni.showToast({ title: t('common.save'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingReward.value = false
  }
}

function handleRedeem(r: RewardRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  if (myBalance.value < r.cost) {
    uni.showToast({ title: t('common.opFailed'), icon: 'none' })
    return
  }
  uni.showModal({
    title: t('house.redeemBtn', { cost: r.cost }),
    content: `${r.name}`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await redeemReward(r.id)
        await loadAllHouseData()
        uni.showToast({ title: t('common.save'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function handleArchiveReward(r: RewardRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.showModal({
    title: t('house.offShelfTitle'),
    content: t('house.offShelfConfirm', { name: r.name }),
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await updateReward(r.id, { active: false })
        rewards.value = rewards.value.filter((item) => item.id !== r.id)
        uni.showToast({ title: t('house.offShelf'), icon: 'none' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

// --- 券包交互 ---
function openUseCouponModal(c: CouponRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  useTargetCoupon.value = c
  useCouponNote.value = ''
  showUseCouponModal.value = true
}

async function handleSubmitUseCoupon() {
  if (submittingUse.value || !useTargetCoupon.value) return
  submittingUse.value = true
  try {
    await useCoupon(useTargetCoupon.value.id, useCouponNote.value.trim())
    showUseCouponModal.value = false
    await loadAllHouseData()
    uni.showToast({ title: t('house.couponWaiting'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingUse.value = false
  }
}

async function handleCancelCoupon(c: CouponRecord) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  try {
    await cancelCouponUse(c.id)
    await loadAllHouseData()
    uni.showToast({ title: t('house.choreWithdraw'), icon: 'none' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  }
}

function openFulfillModal(c: CouponRecord, action: 'fulfill' | 'return') {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  fulfillTargetCoupon.value = c
  fulfillAction.value = action
  fulfillNote.value = ''
  showFulfillModal.value = true
}

async function handleSubmitFulfill() {
  if (submittingFulfill.value || !fulfillTargetCoupon.value) return
  submittingFulfill.value = true
  try {
    await fulfillCoupon(
      fulfillTargetCoupon.value.id,
      fulfillAction.value,
      fulfillNote.value.trim()
    )
    showFulfillModal.value = false
    await loadAllHouseData()
    uni.showToast({
      title: fulfillAction.value === 'fulfill' ? t('house.couponConfirm') : t('house.couponDefer'),
      icon: 'success',
    })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingFulfill.value = false
  }
}

function handleFabTap() {
  if (activeTab.value === 0) openCreateChore()
  else if (activeTab.value === 1) openCreateReward()
}
</script>

<template>
  <view
    class="house-root"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <view class="house-shell">
      <!-- 1. 顶栏 -->
      <view class="top-bar">
        <text class="top-title">{{ t('house.title') }}</text>
        <view class="top-right">
          <view class="points-pill" @click="showLedgerModal = true">
            <text class="points-text">{{ t('house.pointsBadge', { n: myBalance }) }}</text>
          </view>
          <text class="refresh-btn" @click="handleRefresh">{{ refreshing ? '…' : '↻' }}</text>
        </view>
      </view>

      <view v-if="!authStore.isPaired" style="padding: 0 36rpx 12rpx;">
        <PreviewBanner />
      </view>

      <!-- 2. 三合一 Tab 栏（家务 / 商店 / 券包） -->
      <view class="tab-bar">
        <view
          v-for="(label, idx) in [t('house.tabChore'), t('house.tabShop'), t('house.tabCoupon')]"
          :key="idx"
          class="tab-item"
          :class="{ active: activeTab === idx }"
          @click="activeTab = idx"
        >
          <text class="tab-text">{{ label }}</text>
          <view v-if="activeTab === idx" class="tab-indicator" />
        </view>
      </view>

      <!-- 3. 左右滑动三屏内容 -->
      <swiper class="house-swiper" :current="activeTab" @change="onSwiperChange">
        <!-- Tab 0: 家务 -->
        <swiper-item>
          <scroll-view scroll-y class="tab-scroll">
            <view class="tab-inner">
              <view class="search-box">
                <text class="search-icon">🔍</text>
                <input
                  v-model="choreSearch"
                  class="search-input"
                  type="text"
                  :placeholder="t('house.searchPlaceholder')"
                />
              </view>

              <text class="sec-title">{{ t('house.choreTemplateTitle') }}</text>

              <view v-if="filteredChoreTemplates.length === 0" class="er-card empty-card seed-card">
                <text class="empty-text">
                  {{ choreSearch.trim() ? t('common.empty') : t('house.choreEmpty') }}
                </text>
                <wd-button
                  v-if="!choreSearch.trim()"
                  size="small"
                  type="primary"
                  :loading="seedingChores"
                  @click="handleSeedDefaultChores"
                >
                  {{ t('house.importDefaultChores') }}
                </wd-button>
              </view>

              <view v-else class="chore-grid">
                <view
                  v-for="tpl in filteredChoreTemplates"
                  :key="tpl.id"
                  class="er-card chore-tpl-card"
                  @click="openCheckin(tpl)"
                >
                  <view class="tpl-left">
                    <text class="tpl-title">{{ tpl.icon || '🏠' }} {{ tpl.name }}</text>
                    <text class="tpl-pts">+{{ t('house.ptsUnit', { n: tpl.points }) }}</text>
                  </view>
                  <text class="trash-btn" @click.stop="handleDeleteChoreTemplate(tpl)">🗑</text>
                </view>
              </view>

              <text class="sec-title">{{ t('house.choreRecentTitle') }}</text>

              <view v-if="filteredChoreLogs.length === 0" class="er-card empty-card">
                <text class="empty-text">{{ t('house.choreNoLogs') }}</text>
              </view>

              <view v-else class="card-stack">
                <view v-for="log in filteredChoreLogs" :key="log.id" class="er-card log-card">
                  <view class="log-left">
                    <text class="log-title">{{ getUserName(log.user) }} · {{ log.template_name }}</text>
                    <text class="log-time">{{ formatUtcToLocalDateTime(log.created) }}</text>
                    <text v-if="log.note" class="log-note">{{ log.note }}</text>
                  </view>

                  <view class="log-right">
                    <template v-if="log.status === 'pending'">
                      <view v-if="log.user === authStore.user?.id" class="log-actions">
                        <text class="status-muted">{{ t('house.chorePending') }}</text>
                        <text class="pill-action" @click="handleWithdrawLog(log)">{{ t('house.choreWithdraw') }}</text>
                      </view>
                      <view v-else class="log-actions">
                        <text class="pill-action primary" @click="openConfirmLog(log)">{{ t('house.choreConfirm') }}</text>
                      </view>
                    </template>
                    <text v-else-if="log.status === 'rejected'" class="status-muted">{{ t('common.cancel') }}</text>
                    <text v-else class="status-confirmed">
                      {{ log.status === 'auto' ? t('house.choreAuto') : t('house.choreConfirmed') }} +{{ log.points + (log.bonus || 0) }}
                    </text>
                  </view>
                </view>
              </view>
            </view>
          </scroll-view>
        </swiper-item>

        <!-- Tab 2: 商店 -->
        <swiper-item>
          <scroll-view scroll-y class="tab-scroll">
            <view class="tab-inner">
              <view class="search-box">
                <text class="search-icon">🔍</text>
                <input
                  v-model="rewardSearch"
                  class="search-input"
                  type="text"
                  :placeholder="t('house.searchPlaceholder')"
                />
              </view>

              <view v-if="filteredRewards.length === 0" class="er-card empty-card seed-card">
                <text class="empty-text">
                  {{ rewardSearch.trim() ? t('common.empty') : t('house.shopEmpty') }}
                </text>
                <wd-button
                  v-if="!rewardSearch.trim()"
                  size="small"
                  type="primary"
                  :loading="seedingRewards"
                  @click="handleSeedDefaultRewards"
                >
                  {{ t('house.importDefaultRewards') }}
                </wd-button>
              </view>

              <view v-else class="card-stack">
                <view v-for="r in filteredRewards" :key="r.id" class="er-card reward-card">
                  <text class="reward-icon">{{ r.icon || '🎁' }}</text>
                  <view class="reward-mid">
                    <text class="reward-name">{{ r.name }}</text>
                    <text class="reward-sub">
                      {{ t('house.rewardMeta', { name: getUserName(r.performer), valid: r.valid_days ? t('house.rewardValid', { n: r.valid_days }) : t('house.rewardForever') }) }}
                    </text>
                  </view>
                  <view class="reward-right">
                    <view
                      class="redeem-pill"
                      :class="{ disabled: myBalance < r.cost }"
                      @click="handleRedeem(r)"
                    >
                      <text class="redeem-text">{{ t('house.redeemBtn', { cost: r.cost }) }}</text>
                    </view>
                    <text class="archive-link" @click="handleArchiveReward(r)">{{ t('house.offShelf') }}</text>
                  </view>
                </view>
              </view>
            </view>
          </scroll-view>
        </swiper-item>

        <!-- Tab 3: 券包 -->
        <swiper-item>
          <scroll-view scroll-y class="tab-scroll">
            <view class="tab-inner">
              <view class="search-box">
                <text class="search-icon">🔍</text>
                <input
                  v-model="couponSearch"
                  class="search-input"
                  type="text"
                  :placeholder="t('house.searchPlaceholder')"
                />
              </view>

              <template v-if="pendingFulfillCoupons.length > 0">
                <text class="sec-title">{{ t('house.couponConfirm') }} ({{ pendingFulfillCoupons.length }})</text>
                <view class="card-stack">
                  <view v-for="c in pendingFulfillCoupons" :key="c.id" class="er-card coupon-card">
                    <text class="reward-icon">{{ c.reward_icon || '🎟️' }}</text>
                    <view class="reward-mid">
                      <text class="reward-name">{{ c.reward_name }}</text>
                      <text class="reward-sub">
                        {{ getUserName(c.owner) }}{{ c.use_note ? `: ${c.use_note}` : '' }}
                      </text>
                    </view>
                    <view class="coupon-btns">
                      <text class="pill-action primary" @click="openFulfillModal(c, 'fulfill')">{{ t('house.couponConfirm') }}</text>
                      <text class="pill-action" @click="openFulfillModal(c, 'return')">{{ t('house.couponDefer') }}</text>
                    </view>
                  </view>
                </view>
              </template>

              <text class="sec-title">{{ t('house.couponTitle') }} ({{ myCoupons.length }})</text>

              <view v-if="myCoupons.length === 0" class="er-card empty-card">
                <text class="empty-text">{{ t('house.couponEmpty') }}</text>
              </view>

              <view v-else class="card-stack">
                <view v-for="c in myCoupons" :key="c.id" class="er-card coupon-card">
                  <text class="reward-icon">{{ c.reward_icon || '🎟️' }}</text>
                  <view class="reward-mid">
                    <text class="reward-name">{{ c.reward_name }}</text>
                    <text class="reward-sub">
                      <template v-if="c.status === 'unused'">
                        {{ c.expires_at ? formatUtcToLocalDate(c.expires_at) : t('house.rewardForever') }}
                      </template>
                      <template v-else-if="c.status === 'requested'">
                        {{ t('house.couponWaiting') }}{{ c.use_note ? ` (${c.use_note})` : '' }}
                      </template>
                      <template v-else-if="c.status === 'fulfilled'">
                        {{ t('house.couponUsed') }}{{ c.reply_note ? ` · ${c.reply_note}` : '' }}
                      </template>
                      <template v-else>{{ t('house.couponExpired') }}</template>
                    </text>
                  </view>
                  <view v-if="c.status === 'unused'" class="outline-pill" @click="openUseCouponModal(c)">
                    <text class="outline-pill-text">{{ t('house.couponUse') }}</text>
                  </view>
                  <view v-else-if="c.status === 'requested'" class="outline-pill" @click="handleCancelCoupon(c)">
                    <text class="outline-pill-text">{{ t('house.choreWithdraw') }}</text>
                  </view>
                </view>
              </view>
            </view>
          </scroll-view>
        </swiper-item>
      </swiper>

      <!-- 悬浮 + 按钮（仅 家务 / 商店 显示） -->
      <view v-if="activeTab < 2" class="fab-btn" @click="handleFabTap">
        <text class="fab-plus">+</text>
      </view>
    </view>

    <!-- 弹窗 2：新增家务项目 -->
    <wd-popup
      v-model="showChoreModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ t('house.choreModalTitle') }}</text>
        <view class="chip-group">
          <text class="field-label">{{ t('house.iconLabel') }}</text>
          <view class="emoji-picker-field" @click="openEmojiFor('chore')">
            <text class="emoji-preview">{{ choreIcon }}</text>
            <text class="emoji-pick-link">{{ t('house.pickEmoji') }}</text>
          </view>
        </view>
        <input v-model="choreName" class="er-input" type="text" maxlength="40" :placeholder="t('house.choreNamePlaceholder')" />
        <input v-model="chorePoints" class="er-input" type="number" :placeholder="t('house.pointsRewardLabel')" />
        <wd-button type="primary" block :loading="savingChore" @click="handleSaveChore">{{ t('house.saveTemplate') }}</wd-button>
      </view>
    </wd-popup>

    <!-- 弹窗 3：快速打卡 -->
    <wd-popup
      v-model="showCheckinModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">
          {{ t('house.checkinModalTitle', { name: `${checkinTemplate?.icon || ''} ${checkinTemplate?.name || ''}` }) }} (+{{ checkinTemplate?.points }})
        </text>
        <input v-model="checkinNote" class="er-input" type="text" maxlength="200" :placeholder="t('house.checkinNotePlaceholder')" />
        <view class="photo-row">
          <wd-button size="small" plain :loading="uploadingPhoto" @click="chooseCheckinPhoto">
            {{ t('house.checkinPhoto') }}
          </wd-button>
          <image v-if="checkinPhoto" class="checkin-thumb" :src="checkinPhoto" mode="aspectFill" />
        </view>
        <wd-button type="primary" block :loading="submittingCheckin" @click="handleSubmitCheckin">
          {{ t('house.submitCheckin') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 弹窗 4：确认/驳回家务打卡 -->
    <wd-popup
      v-model="showConfirmLogModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ t('house.bonusModalTitle') }}</text>
        <text class="field-label">
          {{ t('house.bonusHint', { name: getUserName(confirmTargetLog?.user || ''), task: confirmTargetLog?.template_name || '', pts: confirmTargetLog?.points || 0 }) }}
        </text>
        <view class="chip-row">
          <view
            v-for="b in [0, 5, 10]"
            :key="b"
            class="sel-chip"
            :class="{ active: confirmBonus === b }"
            @click="confirmBonus = b"
          >
            <text class="sel-chip-text">+{{ b }}</text>
          </view>
        </view>
        <view class="btn-pair">
          <wd-button plain block :loading="confirmingLog" @click="handleConfirmLogAction('reject')">{{ t('common.cancel') }}</wd-button>
          <wd-button type="primary" block :loading="confirmingLog" @click="handleConfirmLogAction('confirm')">{{ t('house.confirmGivePoints') }}</wd-button>
        </view>
      </view>
    </wd-popup>

    <!-- 弹窗 5：上架新奖励（对齐截图 1） -->
    <wd-popup
      v-model="showRewardModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 44rpx; padding: 40rpx 36rpx 32rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="reward-modal-title">{{ t('house.rewardModalTitle') }}</text>

        <input
          v-model="rewardName"
          class="er-input"
          type="text"
          maxlength="60"
          :placeholder="t('house.rewardNamePlaceholder')"
        />

        <view class="chip-group">
          <text class="field-label">{{ t('house.rewardEmojiLabel') }}</text>
          <view class="emoji-picker-field" @click="openEmojiFor('reward')">
            <text class="emoji-preview">{{ rewardIcon }}</text>
            <text class="emoji-pick-link">{{ t('house.pickEmoji') }}</text>
          </view>
        </view>

        <view class="labeled-box">
          <text class="box-float-label">{{ t('house.rewardCostLabel') }}</text>
          <input v-model="rewardCost" class="box-input" type="number" placeholder="30" />
        </view>

        <view class="labeled-box">
          <text class="box-float-label">{{ t('house.rewardValidDaysLabel') }}</text>
          <input v-model="rewardValidDays" class="box-input" type="number" placeholder="30" />
        </view>

        <view class="chip-group">
          <text class="field-label">{{ t('house.rewardPerformerLabel') }}</text>
          <view class="chip-row">
            <view
              v-for="opt in performerOptions"
              :key="opt.label"
              class="sel-chip"
              :class="{ active: rewardPerformer === opt.id }"
              @click="rewardPerformer = opt.id"
            >
              <text class="sel-chip-text">{{ opt.label }}</text>
            </view>
          </view>
        </view>

        <view class="dialog-footer-actions">
          <text class="dialog-text-btn" @click="showRewardModal = false">{{ t('common.cancel') }}</text>
          <text class="dialog-text-btn primary" @click="handleSaveReward">
            {{ savingReward ? t('common.loading') : t('house.rewardPublishBtn') }}
          </text>
        </view>
      </view>
    </wd-popup>

    <!-- 弹窗 6：发起使用券 -->
    <wd-popup
      v-model="showUseCouponModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ t('house.useCouponTitle', { name: useTargetCoupon?.reward_name || '' }) }}</text>
        <input v-model="useCouponNote" class="er-input" type="text" maxlength="120" :placeholder="t('house.useCouponPlaceholder')" />
        <wd-button type="primary" block :loading="submittingUse" @click="handleSubmitUseCoupon">{{ t('house.sendUseRequest') }}</wd-button>
      </view>
    </wd-popup>

    <!-- 弹窗 7：兑现或退回 -->
    <wd-popup
      v-model="showFulfillModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">
          {{ fulfillAction === 'fulfill' ? t('house.couponConfirm') : t('house.deferModalTitle') }}
        </text>
        <input v-model="fulfillNote" class="er-input" type="text" maxlength="120" :placeholder="t('house.deferPlaceholder')" />
        <wd-button type="primary" block :loading="submittingFulfill" @click="handleSubmitFulfill">
          {{ fulfillAction === 'fulfill' ? t('house.couponConfirm') : t('house.confirmDefer') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 弹窗 8：积分账本（对齐截图 2） -->
    <wd-popup
      v-model="showLedgerModal"
      position="bottom"
      custom-style="border-top-left-radius: 40rpx; border-top-right-radius: 40rpx; padding: 24rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <view class="handle-bar" />
        <text class="ledger-title">{{ t('house.ledgerTitle') }}</text>

        <view class="ledger-cards">
          <view class="ledger-card mine">
            <text class="ledger-who">{{ authStore.user?.nickname || t('common.me') }}</text>
            <text class="ledger-score mine">{{ t('house.ptsUnit', { n: myBalance }) }}</text>
          </view>
          <view class="ledger-card partner">
            <text class="ledger-who">{{ authStore.partner?.nickname || t('common.ta') }}</text>
            <text class="ledger-score">{{ t('house.ptsUnit', { n: partnerBalance }) }}</text>
          </view>
        </view>

        <scroll-view scroll-y class="ledger-scroll">
          <view v-if="ledger.length === 0" class="empty-card">
            <text class="empty-text">{{ t('house.ledgerEmpty') }}</text>
          </view>
          <view v-else class="ledger-list">
            <view v-for="item in ledger" :key="item.id" class="ledger-row">
              <view class="ledger-left">
                <text class="ledger-reason">{{ getUserName(item.user) }} · {{ item.reason }}</text>
                <text class="ledger-time">{{ formatUtcToLocalDateTime(item.created) }}</text>
              </view>
              <text class="ledger-delta" :class="{ neg: item.delta < 0 }">
                {{ item.delta >= 0 ? `+${item.delta}` : item.delta }}
              </text>
            </view>
          </view>
        </scroll-view>
      </view>
    </wd-popup>

    <EmojiPickerModal
      v-model="showEmojiPicker"
      :title="t('emoji.defaultTitle')"
      :default-category="emojiDefaultCategory"
      @select="onEmojiPicked"
    />

    <CustomTabBar active="house" />
  </view>
</template>

<style lang="scss" scoped>
.house-root {
  position: relative;
  width: 100%;
  height: 100vh;
  background-color: var(--er-bg);
  color: var(--er-text);
}

.house-shell {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
  padding-bottom: calc(104rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 36rpx 12rpx;
}

.top-title {
  font-size: 42rpx;
  font-weight: 700;
  color: var(--er-text);
}

.top-right {
  display: flex;
  align-items: center;
  gap: 18rpx;
}

.points-pill {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.points-text {
  font-size: 25rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.refresh-btn {
  font-size: 36rpx;
  color: var(--er-text-muted);
  padding: 4rpx 8rpx;
}

.tab-bar {
  display: flex;
  border-bottom: 1rpx solid var(--er-border);
  padding: 0 24rpx;
}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16rpx 0 14rpx;
  position: relative;

  &.active .tab-text {
    color: var(--er-primary-dark);
    font-weight: 700;
  }
}

.tab-text {
  font-size: 28rpx;
  color: var(--er-text-muted);
}

.tab-indicator {
  position: absolute;
  bottom: 0;
  width: 56rpx;
  height: 6rpx;
  border-radius: 999rpx;
  background-color: var(--er-primary-dark);
}

.house-swiper {
  flex: 1;
  min-height: 0;
}

.tab-scroll {
  height: 100%;
}

.tab-inner {
  padding: 24rpx 32rpx 150rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 14rpx;
  height: 78rpx;
  padding: 0 24rpx;
  border-radius: 24rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);
}

.search-icon {
  font-size: 28rpx;
}

.search-input {
  flex: 1;
  font-size: 25rpx;
  color: var(--er-text);
}

.sec-title {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-text);

  &.muted {
    color: var(--er-text-muted);
  }
}

.empty-card {
  padding: 36rpx 32rpx;
  text-align: center;
}

.empty-text {
  font-size: 25rpx;
  color: var(--er-text-muted);
}

.card-stack {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.todo-card {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 26rpx 28rpx;
}

.check-circle {
  width: 40rpx;
  height: 40rpx;
  border-radius: 999rpx;
  border: 3rpx solid var(--er-text-muted);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.checked {
    border-color: var(--er-primary-dark);
    background-color: var(--er-pill-bg);
  }
}

.check-mark {
  font-size: 24rpx;
  color: var(--er-primary-dark);
  font-weight: 700;
}

.todo-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.todo-title-line {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.todo-title {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--er-text);

  &.done {
    color: var(--er-text-muted);
  }
}

.overdue-badge {
  font-size: 20rpx;
  color: #c94a4a;
  background-color: rgba(201, 74, 74, 0.14);
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
}

.todo-meta {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.trash-btn {
  font-size: 28rpx;
  color: var(--er-text-muted);
  padding: 8rpx;
  flex-shrink: 0;
}

.done-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 8rpx;
}

.clear-done-btn {
  font-size: 24rpx;
  color: #c94a4a;
}

.chore-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.chore-tpl-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 22rpx;
  gap: 8rpx;
}

.tpl-left {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  min-width: 0;
}

.tpl-title {
  font-size: 27rpx;
  font-weight: 600;
  color: var(--er-text);
}

.tpl-pts {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.log-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 24rpx 28rpx;
}

.log-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.log-title {
  font-size: 27rpx;
  font-weight: 600;
  color: var(--er-text);
}

.log-time,
.log-note {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.log-actions {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.status-muted {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.status-confirmed {
  font-size: 25rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.pill-action {
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  font-size: 23rpx;
  color: var(--er-text);

  &.primary {
    background-color: var(--er-pill-bg);
    color: var(--er-primary-dark);
    font-weight: 600;
  }
}

.reward-card,
.coupon-card {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 26rpx 28rpx;
}

.reward-icon {
  font-size: 48rpx;
  flex-shrink: 0;
}

.reward-mid {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.reward-name {
  font-size: 29rpx;
  font-weight: 700;
  color: var(--er-text);
}

.reward-sub {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.reward-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10rpx;
  flex-shrink: 0;
}

.redeem-pill {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-primary-dark);

  &.disabled {
    background-color: var(--er-border);

    .redeem-text {
      color: var(--er-text-muted);
    }
  }
}

.redeem-text {
  font-size: 23rpx;
  font-weight: 600;
  color: #ffffff;
}

.archive-link {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.coupon-btns {
  display: flex;
  gap: 10rpx;
}

.outline-pill {
  padding: 10rpx 26rpx;
  border-radius: 999rpx;
  border: 1rpx solid var(--er-border);
  background-color: var(--er-surface);
  flex-shrink: 0;
}

.outline-pill-text {
  font-size: 24rpx;
  font-weight: 600;
  color: var(--er-text);
}

.fab-btn {
  position: fixed;
  right: 36rpx;
  bottom: calc(140rpx + env(safe-area-inset-bottom));
  width: 104rpx;
  height: 104rpx;
  border-radius: 999rpx;
  background-color: var(--er-primary-dark);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 24rpx rgba(0, 0, 0, 0.16);
  z-index: 20;
}

.fab-plus {
  font-size: 48rpx;
  color: #ffffff;
  line-height: 1;
}

.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.modal-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.er-input {
  height: 80rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 26rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picker-val {
  font-size: 25rpx;
  color: var(--er-text);
}

.field-label {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.due-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.today-link {
  font-size: 24rpx;
  color: var(--er-primary-dark);
}

.chip-group {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.chip-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.sel-chip {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  border: 1rpx solid transparent;

  &.active {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary);

    .sel-chip-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.sel-chip-text {
  font-size: 24rpx;
  color: var(--er-text);
}

.photo-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.checkin-thumb {
  width: 96rpx;
  height: 96rpx;
  border-radius: 16rpx;
}

.btn-pair {
  display: flex;
  gap: 16rpx;
}

.seed-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 18rpx;
}

.emoji-picker-field {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 88rpx;
  padding: 0 26rpx;
  border-radius: 22rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
}

.emoji-preview {
  font-size: 42rpx;
}

.emoji-pick-link {
  font-size: 25rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.reward-modal-title {
  font-size: 38rpx;
  font-weight: 600;
  color: var(--er-text);
}

.labeled-box {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: 14rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
}

.box-float-label {
  font-size: 21rpx;
  color: var(--er-text-muted);
}

.box-input {
  font-size: 28rpx;
  color: var(--er-text);
  height: 48rpx;
}

.dialog-footer-actions {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 36rpx;
  padding-top: 8rpx;
}

.dialog-text-btn {
  font-size: 28rpx;
  color: var(--er-text-muted);
  padding: 8rpx 12rpx;

  &.primary {
    color: var(--er-primary-dark);
    font-weight: 600;
  }
}

.handle-bar {
  width: 72rpx;
  height: 8rpx;
  border-radius: 999rpx;
  background-color: var(--er-border);
  align-self: center;
}

.ledger-title {
  font-size: 36rpx;
  font-weight: 600;
  color: var(--er-text);
}

.ledger-cards {
  display: flex;
  gap: 18rpx;
}

.ledger-card {
  flex: 1;
  padding: 22rpx 24rpx;
  border-radius: 24rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;

  &.mine {
    background-color: var(--er-pill-bg);
  }

  &.partner {
    background-color: var(--er-bg);
  }
}

.ledger-who {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.ledger-score {
  font-size: 40rpx;
  font-weight: 700;
  color: var(--er-text);

  &.mine {
    color: var(--er-primary-dark);
  }
}

.ledger-scroll {
  max-height: 520rpx;
}

.ledger-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.ledger-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 6rpx 0;
}

.ledger-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.ledger-reason {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--er-text);
}

.ledger-time {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.ledger-delta {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
  flex-shrink: 0;

  &.neg {
    color: #c94a4a;
  }
}
</style>
