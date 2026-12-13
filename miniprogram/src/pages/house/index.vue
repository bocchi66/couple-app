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
  createTodo,
  deleteChoreTemplate,
  deleteTodo,
  fulfillCoupon,
  listChoreLogs,
  listChoreTemplates,
  listCoupons,
  listPointsLedger,
  listRewards,
  listTodos,
  redeemReward,
  seedDefaultChores,
  seedDefaultRewards,
  updateReward,
  updateTodo,
  useCoupon,
  withdrawChoreLog,
} from '@/api/house'
import { uploadImage } from '@/api/upload'
import EmojiPickerModal, { type EmojiCategoryKey } from '@/components/EmojiPickerModal.vue'
import UnpairedGateCard from '@/components/UnpairedGateCard.vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type {
  ChoreLogRecord,
  ChoreTemplateRecord,
  CouponRecord,
  PointsLedgerRecord,
  RewardRecord,
  TodoRecord,
} from '@/types/api'
import { formatDateOnly } from '@/utils/date'
import { ensurePageAccess } from '@/utils/guard'

const authStore = useAuthStore()
const themeStore = useThemeStore()

const activeTab = ref(0)
const refreshing = ref(false)

const todos = ref<TodoRecord[]>([])
const choreTemplates = ref<ChoreTemplateRecord[]>([])
const choreLogs = ref<ChoreLogRecord[]>([])
const ledger = ref<PointsLedgerRecord[]>([])
const rewards = ref<RewardRecord[]>([])
const coupons = ref<CouponRecord[]>([])

const todoSearch = ref('')
const choreSearch = ref('')
const rewardSearch = ref('')
const couponSearch = ref('')
const doneCollapsed = ref(false)

// 待办弹窗
const showTodoModal = ref(false)
const editingTodo = ref<TodoRecord | null>(null)
const todoTitle = ref('')
const todoAssignee = ref('')
const todoDue = ref('')
const todoChoreId = ref('')
const savingTodo = ref(false)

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

const todayStr = computed(() => formatDateOnly(new Date()))

const myBalance = computed(() => {
  const myId = authStore.user?.id
  if (!myId) return 0
  return ledger.value
    .filter((item) => item.user === myId)
    .reduce((sum, item) => sum + (item.delta || 0), 0)
})

const partnerBalance = computed(() => {
  const partnerId = authStore.partner?.id
  if (!partnerId) return 0
  return ledger.value
    .filter((item) => item.user === partnerId)
    .reduce((sum, item) => sum + (item.delta || 0), 0)
})

const performerOptions = computed(() => [
  { id: authStore.partner?.id || '', label: authStore.partner?.nickname || 'TA' },
  { id: authStore.user?.id || '', label: authStore.user?.nickname || '我' },
  { id: '', label: '双方均可' },
])

function getUserName(userId: string): string {
  if (!userId) return '双方'
  if (userId === authStore.user?.id) return authStore.user?.nickname || '我'
  if (userId === authStore.partner?.id) return authStore.partner?.nickname || 'TA'
  return 'TA'
}

const choreTemplateMap = computed(() => {
  const map = new Map<string, ChoreTemplateRecord>()
  for (const t of choreTemplates.value) {
    map.set(t.id, t)
  }
  return map
})

const filteredPendingTodos = computed(() => {
  const kw = todoSearch.value.trim().toLowerCase()
  return todos.value.filter((t) => {
    if (t.done) return false
    if (!kw) return true
    const choreNameStr = t.chore_template ? choreTemplateMap.value.get(t.chore_template)?.name || '' : ''
    return `${t.title} ${t.due} ${choreNameStr}`.toLowerCase().includes(kw)
  })
})

const filteredDoneTodos = computed(() => {
  const kw = todoSearch.value.trim().toLowerCase()
  return todos.value.filter((t) => {
    if (!t.done) return false
    if (!kw) return true
    const choreNameStr = t.chore_template ? choreTemplateMap.value.get(t.chore_template)?.name || '' : ''
    return `${t.title} ${t.due} ${choreNameStr}`.toLowerCase().includes(kw)
  })
})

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
  const myId = authStore.user?.id
  const kw = couponSearch.value.trim().toLowerCase()
  return coupons.value.filter((c) => {
    if (c.status !== 'requested' || c.owner === myId) return false
    if (!kw) return true
    return `${c.reward_name} ${c.use_note || ''}`.toLowerCase().includes(kw)
  })
})

const myCoupons = computed(() => {
  const myId = authStore.user?.id
  const kw = couponSearch.value.trim().toLowerCase()
  return coupons.value.filter((c) => {
    if (c.owner !== myId) return false
    if (!kw) return true
    return `${c.reward_name} ${c.use_note || ''} ${c.reply_note || ''}`.toLowerCase().includes(kw)
  })
})

const chorePickerRange = computed(() => [
  '不关联家务',
  ...choreTemplates.value.map((t) => `${t.icon || '🏠'} ${t.name} (+${t.points}分)`),
])

const selectedChoreIndex = computed(() => {
  if (!todoChoreId.value) return 0
  const idx = choreTemplates.value.findIndex((t) => t.id === todoChoreId.value)
  return idx >= 0 ? idx + 1 : 0
})

const assigneeOptions = computed(() => [
  { id: '', label: '不指定' },
  { id: authStore.user?.id || '', label: authStore.user?.nickname || '我' },
  { id: authStore.partner?.id || '', label: authStore.partner?.nickname || 'TA' },
])

async function loadAllHouseData() {
  if (!authStore.isPaired) return
  const [tRes, ctRes, clRes, lRes, rRes, cRes] = await Promise.allSettled([
    listTodos(),
    listChoreTemplates(),
    listChoreLogs(),
    listPointsLedger(),
    listRewards(),
    listCoupons(),
  ])
  if (tRes.status === 'fulfilled') todos.value = tRes.value.items || []
  if (ctRes.status === 'fulfilled') choreTemplates.value = ctRes.value.items || []
  if (clRes.status === 'fulfilled') choreLogs.value = clRes.value.items || []
  if (lRes.status === 'fulfilled') ledger.value = lRes.value.items || []
  if (rRes.status === 'fulfilled') rewards.value = rRes.value.items || []
  if (cRes.status === 'fulfilled') coupons.value = cRes.value.items || []
}

onShow(() => {
  const allowed = ensurePageAccess()
  if (!allowed) return
  if (authStore.isPaired) {
    loadAllHouseData()
  }
})

async function handleRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await loadAllHouseData()
    uni.showToast({ title: '已刷新', icon: 'none' })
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

// --- 待办交互 ---
function isOverdue(t: TodoRecord): boolean {
  return Boolean(!t.done && t.due && t.due < todayStr.value)
}

function openCreateTodo() {
  editingTodo.value = null
  todoTitle.value = ''
  todoAssignee.value = authStore.user?.id || ''
  todoDue.value = todayStr.value
  todoChoreId.value = ''
  showTodoModal.value = true
}

function openEditTodo(t: TodoRecord) {
  editingTodo.value = t
  todoTitle.value = t.title
  todoAssignee.value = t.assignee || ''
  todoDue.value = t.due || ''
  todoChoreId.value = t.chore_template || ''
  showTodoModal.value = true
}

function onTodoDueChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  if (detail?.value) todoDue.value = String(detail.value)
}

function onTodoChoreChange(e: unknown) {
  const detail = (e as { detail?: { value?: number | string } })?.detail
  const idx = Number(detail?.value) || 0
  todoChoreId.value = idx === 0 ? '' : choreTemplates.value[idx - 1]?.id || ''
}

async function handleSaveTodo() {
  if (savingTodo.value) return
  const title = todoTitle.value.trim()
  if (!title) {
    uni.showToast({ title: '请输入待办标题', icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  if (!coupleId) return

  savingTodo.value = true
  try {
    const check = await msgSecCheck(title, 2)
    if (!check.passed) {
      uni.showToast({ title: '待办内容包含违规词汇', icon: 'none' })
      return
    }
    if (editingTodo.value?.id) {
      await updateTodo(editingTodo.value.id, {
        title,
        assignee: todoAssignee.value,
        due: todoDue.value,
        chore_template: todoChoreId.value,
      })
      uni.showToast({ title: '待办已更新', icon: 'success' })
    } else {
      await createTodo({
        couple: coupleId,
        title,
        assignee: todoAssignee.value,
        due: todoDue.value,
        chore_template: todoChoreId.value,
      })
      uni.showToast({ title: '已添加待办', icon: 'success' })
    }
    showTodoModal.value = false
    await loadAllHouseData()
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingTodo.value = false
  }
}

async function toggleTodoDone(t: TodoRecord) {
  const nextDone = !t.done
  const myId = authStore.user?.id || ''
  const coupleId = authStore.couple?.id || ''
  try {
    await updateTodo(t.id, {
      done: nextDone,
      done_by: nextDone ? myId : '',
    })
    if (nextDone && t.chore_template && coupleId && myId) {
      const tpl = choreTemplateMap.value.get(t.chore_template)
      if (tpl) {
        await createChoreLog({
          couple: coupleId,
          user: myId,
          template: tpl.id,
          template_name: tpl.name,
          points: tpl.points,
          note: `完成待办「${t.title}」`,
        })
      }
    }
    await loadAllHouseData()
  } catch (err) {
    const message = err instanceof Error ? err.message : '更新状态失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function handleDeleteTodo(t: TodoRecord) {
  uni.showModal({
    title: '删除待办',
    content: `确定删除「${t.title}」吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteTodo(t.id)
        todos.value = todos.value.filter((item) => item.id !== t.id)
      } catch (err) {
        const message = err instanceof Error ? err.message : '删除失败'
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function handleClearDoneTodos() {
  const doneList = todos.value.filter((t) => t.done)
  if (doneList.length === 0) return
  uni.showModal({
    title: '清空已完成待办',
    content: `确定清空全部 ${doneList.length} 条已完成待办吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      await Promise.allSettled(doneList.map((t) => deleteTodo(t.id)))
      await loadAllHouseData()
      uni.showToast({ title: '已清空', icon: 'success' })
    },
  })
}

// --- 家务交互 ---
function openCreateChore() {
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
    uni.showToast({ title: '请输入家务名称', icon: 'none' })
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
    uni.showToast({ title: '已添加家务项目', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '添加失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingChore.value = false
  }
}

function handleDeleteChoreTemplate(t: ChoreTemplateRecord) {
  uni.showModal({
    title: '删除家务项目',
    content: `确定删除「${t.name}」吗？历史打卡记录不受影响。`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteChoreTemplate(t.id)
        choreTemplates.value = choreTemplates.value.filter((item) => item.id !== t.id)
      } catch (err) {
        const message = err instanceof Error ? err.message : '删除失败'
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function openCheckin(t: ChoreTemplateRecord) {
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
        const message = err instanceof Error ? err.message : '上传图片失败'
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
    uni.showToast({ title: '已提交打卡，等待 TA 确认', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '打卡失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingCheckin.value = false
  }
}

async function handleWithdrawLog(log: ChoreLogRecord) {
  uni.showModal({
    title: '撤回打卡',
    content: `确定撤回「${log.template_name}」这条打卡吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await withdrawChoreLog(log.id)
        await loadAllHouseData()
        uni.showToast({ title: '已撤回', icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : '撤回失败'
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function openConfirmLog(log: ChoreLogRecord) {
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
    uni.showToast({ title: action === 'confirm' ? '已确认入账' : '已驳回', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '操作失败'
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
  if (seedingChores.value || !authStore.couple?.id) return
  seedingChores.value = true
  try {
    await seedDefaultChores(authStore.couple.id)
    await loadAllHouseData()
    uni.showToast({ title: '已导入 6 项默认家务', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '导入失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    seedingChores.value = false
  }
}

async function handleSeedDefaultRewards() {
  if (seedingRewards.value || !authStore.couple?.id) return
  seedingRewards.value = true
  try {
    await seedDefaultRewards(authStore.couple.id, authStore.partner?.id || '')
    await loadAllHouseData()
    uni.showToast({ title: '已导入 4 项默认商品', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '导入失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    seedingRewards.value = false
  }
}

function openCreateReward() {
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
    uni.showToast({ title: '请输入奖励名称', icon: 'none' })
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
    uni.showToast({ title: '已上架奖励', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingReward.value = false
  }
}

function handleRedeem(r: RewardRecord) {
  if (myBalance.value < r.cost) {
    uni.showToast({ title: `积分不足（还差 ${r.cost - myBalance.value} 分）`, icon: 'none' })
    return
  }
  uni.showModal({
    title: '兑换奖励',
    content: `确认消耗 ${r.cost} 积分兑换「${r.name}」吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await redeemReward(r.id)
        await loadAllHouseData()
        uni.showToast({ title: '兑换成功，已放入券包', icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : '兑换失败'
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function handleArchiveReward(r: RewardRecord) {
  uni.showModal({
    title: '下架奖励',
    content: `确定下架「${r.name}」吗？`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await updateReward(r.id, { active: false })
        rewards.value = rewards.value.filter((item) => item.id !== r.id)
        uni.showToast({ title: '已下架', icon: 'none' })
      } catch (err) {
        const message = err instanceof Error ? err.message : '下架失败'
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

// --- 券包交互 ---
function openUseCouponModal(c: CouponRecord) {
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
    uni.showToast({ title: '已发起使用，等待 TA 兑现', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '使用失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingUse.value = false
  }
}

async function handleCancelCoupon(c: CouponRecord) {
  try {
    await cancelCouponUse(c.id)
    await loadAllHouseData()
    uni.showToast({ title: '已撤回使用请求', icon: 'none' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '撤回失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function openFulfillModal(c: CouponRecord, action: 'fulfill' | 'return') {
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
      title: fulfillAction.value === 'fulfill' ? '已确认兑现' : '已退回对方券包',
      icon: 'success',
    })
  } catch (err) {
    const message = err instanceof Error ? err.message : '操作失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingFulfill.value = false
  }
}

function handleFabTap() {
  if (activeTab.value === 0) openCreateTodo()
  else if (activeTab.value === 1) openCreateChore()
  else if (activeTab.value === 2) openCreateReward()
}
</script>

<template>
  <view class="house-root" :style="themeStore.themeStyleVars">
    <view v-if="!authStore.isPaired" class="er-page">
      <UnpairedGateCard />
    </view>

    <view v-else class="house-shell">
      <!-- 1. 顶栏 -->
      <view class="top-bar">
        <text class="top-title">家</text>
        <view class="top-right">
          <view class="points-pill" @click="showLedgerModal = true">
            <text class="points-text">✪ {{ myBalance }} 分</text>
          </view>
          <text class="refresh-btn" @click="handleRefresh">{{ refreshing ? '…' : '↻' }}</text>
        </view>
      </view>

      <!-- 2. 四合一 Tab 栏 -->
      <view class="tab-bar">
        <view
          v-for="(label, idx) in ['待办', '家务', '商店', '券包']"
          :key="label"
          class="tab-item"
          :class="{ active: activeTab === idx }"
          @click="activeTab = idx"
        >
          <text class="tab-text">{{ label }}</text>
          <view v-if="activeTab === idx" class="tab-indicator" />
        </view>
      </view>

      <!-- 3. 左右滑动四屏内容 -->
      <swiper class="house-swiper" :current="activeTab" @change="onSwiperChange">
        <!-- Tab 0: 待办 -->
        <swiper-item>
          <scroll-view scroll-y class="tab-scroll">
            <view class="tab-inner">
              <view class="search-box">
                <text class="search-icon">🔍</text>
                <input
                  v-model="todoSearch"
                  class="search-input"
                  type="text"
                  placeholder="搜索待办标题、截止日期、关联家务..."
                />
              </view>

              <text class="sec-title">待完成 ({{ filteredPendingTodos.length }})</text>

              <view v-if="filteredPendingTodos.length === 0" class="er-card empty-card">
                <text class="empty-text">暂无待完成事项</text>
              </view>

              <view v-else class="card-stack">
                <view
                  v-for="t in filteredPendingTodos"
                  :key="t.id"
                  class="er-card todo-card"
                >
                  <view class="check-circle" @click="toggleTodoDone(t)" />
                  <view class="todo-main" @click="openEditTodo(t)">
                    <view class="todo-title-line">
                      <text class="todo-title">{{ t.title }}</text>
                      <text v-if="isOverdue(t)" class="overdue-badge">已过期</text>
                    </view>
                    <text class="todo-meta">
                      {{ [t.assignee ? `负责：${getUserName(t.assignee)}` : '', t.due ? `截止：${t.due}` : ''].filter(Boolean).join(' · ') || '点击编辑' }}
                    </text>
                  </view>
                  <text class="trash-btn" @click="handleDeleteTodo(t)">🗑</text>
                </view>
              </view>

              <view v-if="filteredDoneTodos.length > 0" class="done-head">
                <view class="done-toggle" @click="doneCollapsed = !doneCollapsed">
                  <text class="sec-title muted">
                    已完成 ({{ filteredDoneTodos.length }}) {{ doneCollapsed ? '⌄' : '⌃' }}
                  </text>
                </view>
                <text class="clear-done-btn" @click="handleClearDoneTodos">清空已完成</text>
              </view>

              <view v-if="!doneCollapsed && filteredDoneTodos.length > 0" class="card-stack">
                <view
                  v-for="t in filteredDoneTodos"
                  :key="t.id"
                  class="er-card todo-card"
                >
                  <view class="check-circle checked" @click="toggleTodoDone(t)">
                    <text class="check-mark">✓</text>
                  </view>
                  <view class="todo-main">
                    <text class="todo-title done">{{ t.title }}</text>
                    <text class="todo-meta">
                      {{ [t.assignee ? `负责：${getUserName(t.assignee)}` : '', t.due ? `截止：${t.due}` : ''].filter(Boolean).join(' · ') }}
                    </text>
                  </view>
                  <text class="trash-btn" @click="handleDeleteTodo(t)">🗑</text>
                </view>
              </view>
            </view>
          </scroll-view>
        </swiper-item>

        <!-- Tab 1: 家务 -->
        <swiper-item>
          <scroll-view scroll-y class="tab-scroll">
            <view class="tab-inner">
              <view class="search-box">
                <text class="search-icon">🔍</text>
                <input
                  v-model="choreSearch"
                  class="search-input"
                  type="text"
                  placeholder="搜索家务项目或打卡记录..."
                />
              </view>

              <text class="sec-title">点一下快速打卡</text>

              <view v-if="filteredChoreTemplates.length === 0" class="er-card empty-card seed-card">
                <text class="empty-text">
                  {{ choreSearch.trim() ? '没有找到匹配的家务项目' : '还没有家务项目，可直接导入默认清单或点击 + 自定义' }}
                </text>
                <wd-button
                  v-if="!choreSearch.trim()"
                  size="small"
                  type="primary"
                  :loading="seedingChores"
                  @click="handleSeedDefaultChores"
                >
                  导入默认家务（6 项）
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
                    <text class="tpl-pts">+{{ tpl.points }} 分</text>
                  </view>
                  <text class="trash-btn" @click.stop="handleDeleteChoreTemplate(tpl)">🗑</text>
                </view>
              </view>

              <text class="sec-title">最近打卡记录</text>

              <view v-if="filteredChoreLogs.length === 0" class="er-card empty-card">
                <text class="empty-text">还没有打卡记录</text>
              </view>

              <view v-else class="card-stack">
                <view v-for="log in filteredChoreLogs" :key="log.id" class="er-card log-card">
                  <view class="log-left">
                    <text class="log-title">{{ getUserName(log.user) }} · {{ log.template_name }}</text>
                    <text class="log-time">{{ (log.created || '').slice(0, 16).replace('T', ' ') }}</text>
                    <text v-if="log.note" class="log-note">{{ log.note }}</text>
                  </view>

                  <view class="log-right">
                    <template v-if="log.status === 'pending'">
                      <view v-if="log.user === authStore.user?.id" class="log-actions">
                        <text class="status-muted">待确认</text>
                        <text class="pill-action" @click="handleWithdrawLog(log)">撤回</text>
                      </view>
                      <view v-else class="log-actions">
                        <text class="pill-action primary" @click="openConfirmLog(log)">确认/驳回</text>
                      </view>
                    </template>
                    <text v-else-if="log.status === 'rejected'" class="status-muted">已驳回</text>
                    <text v-else class="status-confirmed">
                      {{ log.status === 'auto' ? '自动入账' : '已确认' }} +{{ log.points + (log.bonus || 0) }}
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
                  placeholder="搜索奖励名称..."
                />
              </view>

              <view v-if="filteredRewards.length === 0" class="er-card empty-card seed-card">
                <text class="empty-text">
                  {{ rewardSearch.trim() ? '没有找到匹配的奖励商品' : '商店里还没有商品，可一键导入默认奖励或点击 + 上架' }}
                </text>
                <wd-button
                  v-if="!rewardSearch.trim()"
                  size="small"
                  type="primary"
                  :loading="seedingRewards"
                  @click="handleSeedDefaultRewards"
                >
                  导入默认商品（4 项）
                </wd-button>
              </view>

              <view v-else class="card-stack">
                <view v-for="r in filteredRewards" :key="r.id" class="er-card reward-card">
                  <text class="reward-icon">{{ r.icon || '🎁' }}</text>
                  <view class="reward-mid">
                    <text class="reward-name">{{ r.name }}</text>
                    <text class="reward-sub">
                      由 {{ getUserName(r.performer) }} 履行 · 有效期 {{ r.valid_days || '永久' }}{{ r.valid_days ? ' 天' : '' }}
                    </text>
                  </view>
                  <view class="reward-right">
                    <view
                      class="redeem-pill"
                      :class="{ disabled: myBalance < r.cost }"
                      @click="handleRedeem(r)"
                    >
                      <text class="redeem-text">{{ r.cost }} 分兑换</text>
                    </view>
                    <text class="archive-link" @click="handleArchiveReward(r)">下架</text>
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
                  placeholder="搜索券名或使用备注..."
                />
              </view>

              <template v-if="pendingFulfillCoupons.length > 0">
                <text class="sec-title">待我兑现 ({{ pendingFulfillCoupons.length }})</text>
                <view class="card-stack">
                  <view v-for="c in pendingFulfillCoupons" :key="c.id" class="er-card coupon-card">
                    <text class="reward-icon">{{ c.reward_icon || '🎟️' }}</text>
                    <view class="reward-mid">
                      <text class="reward-name">{{ c.reward_name }}</text>
                      <text class="reward-sub">
                        {{ getUserName(c.owner) }} 申请使用{{ c.use_note ? `：${c.use_note}` : '' }}
                      </text>
                    </view>
                    <view class="coupon-btns">
                      <text class="pill-action primary" @click="openFulfillModal(c, 'fulfill')">兑现</text>
                      <text class="pill-action" @click="openFulfillModal(c, 'return')">退回</text>
                    </view>
                  </view>
                </view>
              </template>

              <text class="sec-title">我的券包 ({{ myCoupons.length }})</text>

              <view v-if="myCoupons.length === 0" class="er-card empty-card">
                <text class="empty-text">还没有兑换过券，去「商店」看看吧</text>
              </view>

              <view v-else class="card-stack">
                <view v-for="c in myCoupons" :key="c.id" class="er-card coupon-card">
                  <text class="reward-icon">{{ c.reward_icon || '🎟️' }}</text>
                  <view class="reward-mid">
                    <text class="reward-name">{{ c.reward_name }}</text>
                    <text class="reward-sub">
                      <template v-if="c.status === 'unused'">
                        可使用 · {{ c.expires_at ? `有效期至 ${c.expires_at.slice(0, 10)}` : '长期有效' }}
                      </template>
                      <template v-else-if="c.status === 'requested'">
                        已申请使用，等待 TA 确认{{ c.use_note ? `（${c.use_note}）` : '' }}
                      </template>
                      <template v-else-if="c.status === 'fulfilled'">
                        已兑现{{ c.reply_note ? ` · ${c.reply_note}` : '' }}
                      </template>
                      <template v-else>已过期</template>
                    </text>
                  </view>
                  <view v-if="c.status === 'unused'" class="outline-pill" @click="openUseCouponModal(c)">
                    <text class="outline-pill-text">使用</text>
                  </view>
                  <view v-else-if="c.status === 'requested'" class="outline-pill" @click="handleCancelCoupon(c)">
                    <text class="outline-pill-text">撤回</text>
                  </view>
                </view>
              </view>
            </view>
          </scroll-view>
        </swiper-item>
      </swiper>

      <!-- 悬浮 + 按钮（仅 待办 / 家务 / 商店 显示） -->
      <view v-if="activeTab < 3" class="fab-btn" @click="handleFabTap">
        <text class="fab-plus">+</text>
      </view>
    </view>

    <!-- 弹窗 1：待办新建/编辑 -->
    <wd-popup
      v-model="showTodoModal"
      position="center"
      custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ editingTodo ? '编辑待办' : '新增待办' }}</text>
        <input v-model="todoTitle" class="er-input" type="text" maxlength="120" placeholder="待办事项内容" />

        <view class="chip-group">
          <text class="field-label">负责人</text>
          <view class="chip-row">
            <view
              v-for="opt in assigneeOptions"
              :key="opt.label"
              class="sel-chip"
              :class="{ active: todoAssignee === opt.id }"
              @click="todoAssignee = opt.id"
            >
              <text class="sel-chip-text">{{ opt.label }}</text>
            </view>
          </view>
        </view>

        <view class="chip-group">
          <view class="due-head">
            <text class="field-label">截止日期</text>
            <text class="today-link" @click="todoDue = todayStr">选今天</text>
          </view>
          <picker mode="date" :value="todoDue || todayStr" @change="onTodoDueChange">
            <view class="er-input picker-row">
              <text class="picker-val">{{ todoDue || '点击选择日期（可选）' }}</text>
              <text class="field-label">📅</text>
            </view>
          </picker>
        </view>

        <picker mode="selector" :range="chorePickerRange" :value="selectedChoreIndex" @change="onTodoChoreChange">
          <view class="er-input picker-row">
            <text class="field-label">关联家务</text>
            <text class="picker-val">{{ chorePickerRange[selectedChoreIndex] }} ›</text>
          </view>
        </picker>

        <wd-button type="primary" block :loading="savingTodo" @click="handleSaveTodo">保存待办</wd-button>
      </view>
    </wd-popup>

    <!-- 弹窗 2：新增家务项目 -->
    <wd-popup
      v-model="showChoreModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">新增家务项目</text>
        <view class="chip-group">
          <text class="field-label">家务图标 Emoji</text>
          <view class="emoji-picker-field" @click="openEmojiFor('chore')">
            <text class="emoji-preview">{{ choreIcon }}</text>
            <text class="emoji-pick-link">点击选择 Emoji</text>
          </view>
        </view>
        <input v-model="choreName" class="er-input" type="text" maxlength="40" placeholder="家务名称（如 洗碗）" />
        <input v-model="chorePoints" class="er-input" type="number" placeholder="完成后基础积分（如 10）" />
        <wd-button type="primary" block :loading="savingChore" @click="handleSaveChore">保存项目</wd-button>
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
          打卡：{{ checkinTemplate?.icon }} {{ checkinTemplate?.name }} (+{{ checkinTemplate?.points }}分)
        </text>
        <input v-model="checkinNote" class="er-input" type="text" maxlength="200" placeholder="打卡备注（可选）" />
        <view class="photo-row">
          <wd-button size="small" plain :loading="uploadingPhoto" @click="chooseCheckinPhoto">
            {{ checkinPhoto ? '重新选择照片' : '附带成果照片（可选）' }}
          </wd-button>
          <image v-if="checkinPhoto" class="checkin-thumb" :src="checkinPhoto" mode="aspectFill" />
        </view>
        <wd-button type="primary" block :loading="submittingCheckin" @click="handleSubmitCheckin">
          提交打卡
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
        <text class="modal-title">确认 TA 的家务打卡</text>
        <text class="field-label">
          {{ confirmTargetLog?.template_name }}（基础 +{{ confirmTargetLog?.points }} 分）
        </text>
        <view class="chip-row">
          <view
            v-for="b in [0, 5, 10]"
            :key="b"
            class="sel-chip"
            :class="{ active: confirmBonus === b }"
            @click="confirmBonus = b"
          >
            <text class="sel-chip-text">{{ b === 0 ? '不额外加分' : `夸夸 +${b} 分` }}</text>
          </view>
        </view>
        <view class="btn-pair">
          <wd-button plain block :loading="confirmingLog" @click="handleConfirmLogAction('reject')">驳回</wd-button>
          <wd-button type="primary" block :loading="confirmingLog" @click="handleConfirmLogAction('confirm')">确认入账</wd-button>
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
        <text class="reward-modal-title">上架新奖励</text>

        <input
          v-model="rewardName"
          class="er-input"
          type="text"
          maxlength="60"
          placeholder="奖励名称（如 按摩券）"
        />

        <view class="chip-group">
          <text class="field-label">奖励图标 Emoji</text>
          <view class="emoji-picker-field" @click="openEmojiFor('reward')">
            <text class="emoji-preview">{{ rewardIcon }}</text>
            <text class="emoji-pick-link">点击选择 Emoji</text>
          </view>
        </view>

        <view class="labeled-box">
          <text class="box-float-label">所需积分</text>
          <input v-model="rewardCost" class="box-input" type="number" placeholder="30" />
        </view>

        <view class="labeled-box">
          <text class="box-float-label">有效天数（0 表示长期有效）</text>
          <input v-model="rewardValidDays" class="box-input" type="number" placeholder="30" />
        </view>

        <view class="chip-group">
          <text class="field-label">由谁履行</text>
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
          <text class="dialog-text-btn" @click="showRewardModal = false">取消</text>
          <text class="dialog-text-btn primary" @click="handleSaveReward">
            {{ savingReward ? '上架中…' : '上架' }}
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
        <text class="modal-title">使用「{{ useTargetCoupon?.reward_name }}」</text>
        <input v-model="useCouponNote" class="er-input" type="text" maxlength="120" placeholder="想对 TA 说的备注（如：今晚想喝三分糖）" />
        <wd-button type="primary" block :loading="submittingUse" @click="handleSubmitUseCoupon">递出使用申请</wd-button>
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
          {{ fulfillAction === 'fulfill' ? '确认已兑现' : '暂缓退回' }}「{{ fulfillTargetCoupon?.reward_name }}」
        </text>
        <input v-model="fulfillNote" class="er-input" type="text" maxlength="120" placeholder="给对方的留言（可选）" />
        <wd-button type="primary" block :loading="submittingFulfill" @click="handleSubmitFulfill">确认</wd-button>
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
        <text class="ledger-title">积分账本</text>

        <view class="ledger-cards">
          <view class="ledger-card mine">
            <text class="ledger-who">{{ authStore.user?.nickname || '我' }}</text>
            <text class="ledger-score mine">{{ myBalance }} 分</text>
          </view>
          <view class="ledger-card partner">
            <text class="ledger-who">{{ authStore.partner?.nickname || 'TA' }}</text>
            <text class="ledger-score">{{ partnerBalance }} 分</text>
          </view>
        </view>

        <scroll-view scroll-y class="ledger-scroll">
          <view v-if="ledger.length === 0" class="empty-card">
            <text class="empty-text">暂无积分流水记录</text>
          </view>
          <view v-else class="ledger-list">
            <view v-for="item in ledger" :key="item.id" class="ledger-row">
              <view class="ledger-left">
                <text class="ledger-reason">{{ getUserName(item.user) }} · {{ item.reason }}</text>
                <text class="ledger-time">{{ (item.created || '').slice(0, 16).replace('T', ' ') }}</text>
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
      title="选择图标 Emoji"
      :default-category="emojiDefaultCategory"
      @select="onEmojiPicked"
    />
  </view>
</template>

<style lang="scss" scoped>
.house-root {
  width: 100%;
  height: 100vh;
  background-color: var(--er-bg);
  color: var(--er-text);
}

.house-shell {
  display: flex;
  flex-direction: column;
  height: 100%;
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
  bottom: 48rpx;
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
