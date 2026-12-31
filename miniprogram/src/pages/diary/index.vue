<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { msgSecCheck } from '@/api/auth'
import {
  createDiaryComment,
  createDiaryReaction,
  deleteDiary,
  deleteDiaryComment,
  deleteDiaryReaction,
  listDiaries,
  listDiaryComments,
  listDiaryReactions,
  listPins,
  normalizeStringArray,
} from '@/api/diary'
import { chooseLocalImages, uploadImage } from '@/api/upload'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import CustomTabBar from '@/components/CustomTabBar.vue'
import DiaryTodoSection from '@/components/DiaryTodoSection.vue'
import EmojiPickerModal from '@/components/EmojiPickerModal.vue'
import LivePhotoModal, { type LivePhotoSlideItem } from '@/components/LivePhotoModal.vue'
import PreviewBanner from '@/components/PreviewBanner.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useMapFocusStore } from '@/stores/mapFocus'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import type {
  DiaryCommentRecord,
  DiaryReactionRecord,
  DiaryRecord,
  PinRecord,
} from '@/types/api'
import { resolveAvatarUrl } from '@/utils/avatar'
import { formatUtcToLocalDate, formatUtcToLocalTime } from '@/utils/date'
import { ensurePageAccess } from '@/utils/guard'
import {
  DEMO_PARTNER_ID,
  DEMO_SELF_ID,
  getDemoDiaries,
  getDemoDiaryComments,
  getDemoDiaryReactions,
  getDemoPins,
  promptLoginOrPair,
} from '@/utils/guestDemo'
import { isLivePhotoUrl, stripLiveFragment } from '@/utils/livePhoto'

const authStore = useAuthStore()
const themeStore = useThemeStore()
const mapFocusStore = useMapFocusStore()
const remoteConfigStore = useRemoteConfigStore()
const { t, applyNavTitle } = useI18n()

const diaries = ref<DiaryRecord[]>([])
const comments = ref<DiaryCommentRecord[]>([])
const reactions = ref<DiaryReactionRecord[]>([])
const pins = ref<PinRecord[]>([])

const refreshing = ref(false)
const showSearch = ref(false)
const keyword = ref('')
const filterMode = ref<'all' | 'couple' | 'private'>('all')

const showEmojiModal = ref(false)
const reactionTargetDiaryId = ref('')

const showCommentModal = ref(false)
const commentTargetDiaryId = ref('')
const commentReplyToName = ref('')
const commentInput = ref('')
const commentImages = ref<string[]>([])
const uploadingCommentImg = ref(false)
const submittingComment = ref(false)

const activeMainTab = ref<'diary' | 'todo'>(remoteConfigStore.showDiary ? 'diary' : 'todo')
const todoSectionRef = ref<InstanceType<typeof DiaryTodoSection> | null>(null)
let hasScrolledInitialLatest = false

watch(
  () => remoteConfigStore.showDiary,
  (allowed) => {
    if (!allowed) {
      activeMainTab.value = 'todo'
      uni.setNavigationBarTitle({ title: t('house.tabTodo') })
      nextTick(() => {
        todoSectionRef.value?.loadData()
      })
    }
  }
)

const showLiveModal = ref(false)
const liveModalItems = ref<LivePhotoSlideItem[]>([])
const liveModalIndex = ref(0)

const focusedDiaryId = ref('')

const pinMap = computed(() => {
  const map = new Map<string, PinRecord>()
  for (const p of pins.value) {
    map.set(p.id, p)
  }
  return map
})

const filteredDiaries = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return diaries.value
    .filter((d) => {
      if (filterMode.value === 'couple' && d.visibility !== 'couple') return false
      if (filterMode.value === 'private' && d.visibility !== 'private') return false
      if (!kw) return true
      const pinName = d.pin ? pinMap.value.get(d.pin)?.name || '' : ''
      const haystack = `${d.content} ${d.mood} ${d.weather} ${d.diary_date} ${pinName}`.toLowerCase()
      return haystack.includes(kw)
    })
    .sort((a, b) => Number(Boolean(b.pinned)) - Number(Boolean(a.pinned)))
})

function promptPreviewAction() {
  promptLoginOrPair({
    isLoggedIn: authStore.isLoggedIn,
    primaryColor: themeStore.activePalette.primaryDark,
    t,
  })
}

async function loadAllDiaryData() {
  if (!authStore.isPaired) {
    diaries.value = getDemoDiaries()
    comments.value = getDemoDiaryComments()
    reactions.value = getDemoDiaryReactions()
    pins.value = getDemoPins()
    return
  }
  const [dRes, cRes, rRes, pRes] = await Promise.allSettled([
    listDiaries(1, 100),
    listDiaryComments(300),
    listDiaryReactions(300),
    listPins(200),
  ])
  if (dRes.status === 'fulfilled') {
    diaries.value = (dRes.value.items || []).map((item) => ({
      ...item,
      images: normalizeStringArray(item.images),
    }))
  }
  if (cRes.status === 'fulfilled') {
    comments.value = (cRes.value.items || []).map((item) => ({
      ...item,
      images: normalizeStringArray(item.images),
    }))
  }
  if (rRes.status === 'fulfilled') {
    reactions.value = rRes.value.items || []
  }
  if (pRes.status === 'fulfilled') {
    pins.value = (pRes.value.items || []).map((item) => ({
      ...item,
      images: normalizeStringArray(item.images),
    }))
  }
}

async function scrollToLatestDiary() {
  const list = filteredDiaries.value
  if (list.length === 0) return
  let latest = list[0]
  let bestKey = `${latest.diary_date || ''} ${latest.created || ''}`
  for (let i = 1; i < list.length; i++) {
    const item = list[i]
    const k = `${item.diary_date || ''} ${item.created || ''}`
    if (k > bestKey) {
      bestKey = k
      latest = item
    }
  }
  await nextTick()
  setTimeout(() => {
    uni.pageScrollTo({
      selector: `#diary-${latest.id}`,
      duration: 280,
    })
  }, 80)
}

function switchMainTab(tab: 'diary' | 'todo') {
  if (!remoteConfigStore.showDiary && tab === 'diary') return
  if (activeMainTab.value === tab) return
  activeMainTab.value = tab
  if (tab === 'todo') {
    nextTick(() => {
      todoSectionRef.value?.loadData()
    })
  }
}

onShow(async () => {
  uni.hideTabBar({ animation: false, fail: () => {} })
  ensurePageAccess({ allowUnpaired: true })

  await remoteConfigStore.fetchPublicConfig()
  if (remoteConfigStore.showDiary) {
    applyNavTitle('nav.diary')
  } else {
    uni.setNavigationBarTitle({ title: t('house.tabTodo') })
  }

  const pendingTab = mapFocusStore.consumePendingDiaryTab()
  if (!remoteConfigStore.showDiary) {
    activeMainTab.value = 'todo'
  } else if (pendingTab === 'todo') {
    activeMainTab.value = 'todo'
  } else if (pendingTab === 'diary') {
    activeMainTab.value = 'diary'
  }

  const focusId = !remoteConfigStore.isDiaryContentBlocked && authStore.isPaired ? mapFocusStore.consumeFocusDiaryId() : ''
  if (focusId) {
    activeMainTab.value = 'diary'
    filterMode.value = 'all'
    keyword.value = ''
  }

  await Promise.allSettled([
    !remoteConfigStore.isDiaryContentBlocked ? loadAllDiaryData() : Promise.resolve(),
    todoSectionRef.value ? todoSectionRef.value.loadData() : Promise.resolve(),
  ])

  if (!authStore.isPaired || remoteConfigStore.isDiaryContentBlocked) return

  if (focusId) {
    hasScrolledInitialLatest = true
    focusedDiaryId.value = focusId
    await nextTick()
    uni.pageScrollTo({
      selector: `#diary-${focusId}`,
      duration: 300,
    })
    setTimeout(() => {
      if (focusedDiaryId.value === focusId) {
        focusedDiaryId.value = ''
      }
    }, 3000)
  } else if (activeMainTab.value === 'diary') {
    const shouldJump = mapFocusStore.consumeScrollToLatestDiary() || !hasScrolledInitialLatest
    if (shouldJump && filteredDiaries.value.length > 0) {
      hasScrolledInitialLatest = true
      await scrollToLatestDiary()
    }
  }
})

onPullDownRefresh(async () => {
  try {
    if (authStore.isPaired) {
      await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: true })
    }
    await loadAllDiaryData()
  } finally {
    uni.stopPullDownRefresh()
  }
})

async function handleRefresh() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    if (activeMainTab.value === 'todo') {
      await todoSectionRef.value?.loadData()
    } else {
      await loadAllDiaryData()
    }
    uni.showToast({ title: t('common.refreshed'), icon: 'none' })
  } finally {
    refreshing.value = false
  }
}

function getAuthorName(userId: string): string {
  if (userId === DEMO_SELF_ID) return t('common.me')
  if (userId === DEMO_PARTNER_ID) return t('common.ta')
  if (userId === authStore.user?.id) return authStore.user?.nickname || t('common.me')
  if (userId === authStore.partner?.id) return authStore.partner?.nickname || t('common.ta')
  return t('common.ta')
}

function getAuthorAvatarUrl(userId: string): string {
  if (userId === authStore.user?.id) return resolveAvatarUrl(authStore.user)
  if (userId === authStore.partner?.id) return resolveAvatarUrl(authStore.partner)
  return ''
}

function formatCreatedHHmm(raw?: string): string {
  return formatUtcToLocalTime(raw)
}

function getDiaryMeta(d: DiaryRecord): string {
  const datePart = d.diary_date || formatUtcToLocalDate(d.created)
  const timePart = formatCreatedHHmm(d.created)
  const dateTimePart = timePart ? `${datePart} ${timePart}` : datePart
  return [dateTimePart, d.mood, d.weather].filter(Boolean).join(' · ')
}

function getDiaryComments(diaryId: string) {
  return comments.value.filter((c) => c.diary === diaryId)
}

interface AggregatedReaction {
  emoji: string
  count: number
  myReactionId: string
}

function getAggregatedReactions(diaryId: string): AggregatedReaction[] {
  const list = reactions.value.filter((r) => r.diary === diaryId)
  const map = new Map<string, AggregatedReaction>()
  for (const r of list) {
    const existing = map.get(r.emoji) || {
      emoji: r.emoji,
      count: 0,
      myReactionId: '',
    }
    existing.count += 1
    if (r.user === (authStore.isPaired ? authStore.user?.id : DEMO_SELF_ID)) {
      existing.myReactionId = r.id
    }
    map.set(r.emoji, existing)
  }
  return Array.from(map.values())
}

async function toggleReaction(diaryId: string, emoji: string) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!coupleId || !userId) return

  const existing = reactions.value.find(
    (r) => r.diary === diaryId && r.user === userId && r.emoji === emoji
  )
  try {
    if (existing) {
      await deleteDiaryReaction(existing.id)
      reactions.value = reactions.value.filter((r) => r.id !== existing.id)
    } else {
      const created = await createDiaryReaction({
        couple: coupleId,
        diary: diaryId,
        user: userId,
        emoji,
      })
      reactions.value = [...reactions.value, created]
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  }
}

function openEmojiForDiary(diaryId: string) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  reactionTargetDiaryId.value = diaryId
  showEmojiModal.value = true
}

function onEmojiSelected(emoji: string) {
  if (!reactionTargetDiaryId.value) return
  toggleReaction(reactionTargetDiaryId.value, emoji)
}

function openCommentForDiary(diaryId: string) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  commentTargetDiaryId.value = diaryId
  commentReplyToName.value = ''
  commentInput.value = ''
  commentImages.value = []
  showCommentModal.value = true
}

function openReplyComment(diaryId: string, authorName: string) {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  commentTargetDiaryId.value = diaryId
  commentReplyToName.value = authorName
  commentInput.value = ''
  commentImages.value = []
  showCommentModal.value = true
}

async function handleChooseCommentImages() {
  if (uploadingCommentImg.value) return
  const remain = 3 - commentImages.value.length
  if (remain <= 0) {
    uni.showToast({ title: t('diary.commentMaxImg'), icon: 'none' })
    return
  }
  uploadingCommentImg.value = true
  try {
    const paths = await chooseLocalImages({
      count: remain,
      sizeType: ['compressed'],
    })
    for (const p of paths) {
      const uploaded = await uploadImage(p)
      commentImages.value = [...commentImages.value, uploaded.publicUrl]
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none', duration: 2500 })
  } finally {
    uploadingCommentImg.value = false
  }
}

function removeCommentImage(idx: number) {
  commentImages.value = commentImages.value.filter((_, i) => i !== idx)
}

async function handleSubmitComment() {
  if (submittingComment.value || uploadingCommentImg.value) return
  const content = commentInput.value.trim()
  if (!content && commentImages.value.length === 0) {
    uni.showToast({ title: t('diary.commentNeedInput'), icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  const userId = authStore.user?.id
  if (!coupleId || !userId || !commentTargetDiaryId.value) return

  submittingComment.value = true
  try {
    if (content) {
      const check = await msgSecCheck(content, 2)
      if (!check.passed) {
        uni.showToast({ title: t('diary.commentSecBlocked'), icon: 'none' })
        return
      }
    }
    const created = await createDiaryComment({
      couple: coupleId,
      diary: commentTargetDiaryId.value,
      author: userId,
      content,
      images: commentImages.value,
      reply_to_name: commentReplyToName.value || '',
    })
    comments.value = [
      ...comments.value,
      { ...created, images: normalizeStringArray(created.images) },
    ]
    showCommentModal.value = false
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    submittingComment.value = false
  }
}

function handleDeleteComment(commentId: string) {
  uni.showModal({
    title: t('diary.delCommentTitle'),
    content: t('diary.delCommentMsg'),
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteDiaryComment(commentId)
        comments.value = comments.value.filter((c) => c.id !== commentId)
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function handleDeleteDiary(d: DiaryRecord) {
  uni.showModal({
    title: t('diary.delDiaryTitle'),
    content: t('diary.delDiaryMsg'),
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await deleteDiary(d.id)
        diaries.value = diaries.value.filter((item) => item.id !== d.id)
        uni.showToast({ title: t('common.deleted'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      }
    },
  })
}

function previewImages(urls: string[], current: string) {
  const cleanUrls = urls.map((u) => stripLiveFragment(u))
  uni.previewImage({
    urls: cleanUrls,
    current: stripLiveFragment(current),
  })
}

function openDiaryMedia(d: DiaryRecord, index: number) {
  liveModalItems.value = d.images.map((url) => ({
    url,
    date: d.diary_date || formatUtcToLocalDate(d.created),
  }))
  liveModalIndex.value = index
  showLiveModal.value = true
}

function handleFabClick() {
  if (activeMainTab.value === 'todo') {
    todoSectionRef.value?.openCreateTodo()
  } else {
    goCreateDiary()
  }
}

function goCreateDiary() {
  if (remoteConfigStore.isDiaryContentBlocked) {
    uni.showToast({ title: t('diary.unavailable'), icon: 'none' })
    return
  }
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.navigateTo({ url: '/pages/diary-edit/index' })
}

function goEditDiary(id: string) {
  if (remoteConfigStore.isDiaryContentBlocked) {
    uni.showToast({ title: t('diary.unavailable'), icon: 'none' })
    return
  }
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.navigateTo({ url: `/pages/diary-edit/index?id=${id}` })
}

function goAlbum() {
  if (!authStore.isPaired) {
    promptPreviewAction()
    return
  }
  uni.navigateTo({ url: '/pages/album/index' })
}
</script>

<template>
  <view
    class="er-page diary-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <!-- 1. 顶栏（开启日记时显示 日记 | 待办 切换；关闭日记时仅显示 待办） -->
    <view class="top-bar">
      <view v-if="remoteConfigStore.showDiary" class="main-tabs">
        <text
          class="main-tab-btn"
          :class="{ active: activeMainTab === 'diary' }"
          @click="switchMainTab('diary')"
        >
          {{ t('diary.title') }}
        </text>
        <text
          class="main-tab-btn"
          :class="{ active: activeMainTab === 'todo' }"
          @click="switchMainTab('todo')"
        >
          {{ t('house.tabTodo') }}
        </text>
      </view>
      <text v-else class="top-title">{{ t('house.tabTodo') }}</text>
      <view class="top-actions">
        <view v-if="!remoteConfigStore.isDiaryContentBlocked && activeMainTab === 'diary'" class="icon-btn" @click="showSearch = !showSearch">
          <text class="icon-char">🔍</text>
        </view>
        <view v-if="remoteConfigStore.showAlbum && !remoteConfigStore.isDiaryContentBlocked && activeMainTab === 'diary'" class="icon-btn" @click="goAlbum">
          <text class="icon-char">🖼️</text>
        </view>
        <view class="icon-btn" @click="handleRefresh">
          <text class="icon-char">{{ refreshing ? '…' : '↻' }}</text>
        </view>
      </view>
    </view>

    <PreviewBanner v-if="!authStore.isPaired" />

      <view v-if="activeMainTab === 'todo'" class="todo-host">
        <DiaryTodoSection ref="todoSectionRef" />
      </view>

      <view v-else-if="remoteConfigStore.isDiaryContentBlocked" class="er-card empty-card">
        <text class="empty-text">{{ t('diary.unavailable') }}</text>
      </view>

      <template v-else>
      <!-- 搜索栏 -->
      <view v-if="showSearch" class="search-wrap">
        <input
          v-model="keyword"
          class="search-input"
          type="text"
          :placeholder="t('diary.searchPlaceholder')"
        />
        <text v-if="keyword" class="search-clear" @click="keyword = ''">{{ t('common.clear') }}</text>
      </view>

      <!-- 2. 可见性筛选胶囊 -->
      <view class="filter-row">
        <view
          v-for="tab in [
            { key: 'all', label: t('common.all') },
            { key: 'couple', label: t('diary.tabCouple') },
            { key: 'private', label: t('diary.tabPrivate') },
          ]"
          :key="tab.key"
          class="filter-pill"
          :class="{ active: filterMode === tab.key }"
          @click="filterMode = tab.key as 'all' | 'couple' | 'private'"
        >
          <text class="filter-text">{{ tab.label }}</text>
        </view>
      </view>

      <!-- 3. 日记卡片流 -->
      <view v-if="filteredDiaries.length === 0" class="er-card empty-card">
        <text class="empty-text">{{ t('diary.empty') }}</text>
      </view>

      <view v-else class="diary-list">
        <view
          v-for="d in filteredDiaries"
          :id="`diary-${d.id}`"
          :key="d.id"
          class="er-card diary-card"
          :class="{ focused: focusedDiaryId === d.id, pinned: Boolean(d.pinned) }"
        >
          <view class="card-header">
            <view class="author-left">
              <view class="avatar-circle">
                <image
                  v-if="getAuthorAvatarUrl(d.author)"
                  class="avatar-img"
                  :src="getAuthorAvatarUrl(d.author)"
                  mode="aspectFill"
                />
                <text v-else class="avatar-char">{{ getAuthorName(d.author).slice(0, 1) }}</text>
              </view>
              <view class="author-info">
                <view class="name-line">
                  <text class="author-name">{{ getAuthorName(d.author) }}</text>
                  <text v-if="d.pinned" class="pinned-badge">📌 {{ t('diary.pinnedTag') }}</text>
                  <text v-if="d.visibility === 'private'" class="private-badge">{{ t('diary.onlySelf') }}</text>
                </view>
                <text class="meta-line">{{ getDiaryMeta(d) }}</text>
              </view>
            </view>

            <view v-if="d.author === authStore.user?.id" class="owner-actions">
              <text class="owner-btn" @click="goEditDiary(d.id)">✎</text>
              <text class="owner-btn" @click="handleDeleteDiary(d)">🗑</text>
            </view>
          </view>

          <text v-if="d.content" class="diary-content">{{ d.content }}</text>

          <!-- 图片 -->
          <view v-if="d.images.length === 1" class="single-img-wrap" @click="openDiaryMedia(d, 0)">
            <image
              class="single-img"
              :src="stripLiveFragment(d.images[0])"
              mode="aspectFill"
            />
            <view v-if="isLivePhotoUrl(d.images[0])" class="live-badge">
              <text class="live-badge-text">LIVE</text>
            </view>
          </view>
          <view v-else-if="d.images.length > 1" class="multi-img-grid">
            <view
              v-for="(img, idx) in d.images"
              :key="`${img}_${idx}`"
              class="grid-img-wrap"
              @click="openDiaryMedia(d, idx)"
            >
              <image
                class="grid-img"
                :src="stripLiveFragment(img)"
                mode="aspectFill"
              />
              <view v-if="isLivePhotoUrl(img)" class="live-badge">
                <text class="live-badge-text">LIVE</text>
              </view>
            </view>
          </view>

          <!-- 关联足迹 -->
          <view
            v-if="d.pin && pinMap.get(d.pin)"
            class="pin-chip"
            @click="remoteConfigStore.showMap && mapFocusStore.focusPin(d.pin)"
          >
            <text class="pin-chip-text">📍 {{ pinMap.get(d.pin)?.name }}{{ remoteConfigStore.showMap ? ' ›' : '' }}</text>
          </view>

          <!-- 表情回应与评论按钮栏 -->
          <view class="react-bar">
            <view class="react-pills">
              <view
                v-for="agg in getAggregatedReactions(d.id)"
                :key="agg.emoji"
                class="react-pill"
                :class="{ mine: Boolean(agg.myReactionId) }"
                @click="toggleReaction(d.id, agg.emoji)"
              >
                <text class="react-text">{{ agg.emoji }} {{ agg.count }}</text>
              </view>
            </view>
            <view class="react-actions">
              <text class="react-action-btn" @click="openEmojiForDiary(d.id)">☺+</text>
              <text class="react-action-btn" @click="openCommentForDiary(d.id)">💬</text>
            </view>
          </view>

          <!-- 评论区 -->
          <view v-if="getDiaryComments(d.id).length > 0" class="comments-box">
            <view
              v-for="c in getDiaryComments(d.id)"
              :key="c.id"
              class="comment-item"
              @click="openReplyComment(d.id, getAuthorName(c.author))"
            >
              <view class="comment-row">
                <text class="comment-text">
                  <text class="comment-author">{{ getAuthorName(c.author) }}</text>
                  <template v-if="c.reply_to_name">
                    <text class="comment-reply-word"> {{ t('diary.replyWord') }} </text>
                    <text class="comment-author">{{ c.reply_to_name }}</text>
                  </template>
                  <text>：{{ c.content || (c.images?.length ? t('diary.imageTag') : '') }}</text>
                </text>
                <text
                  v-if="c.author === authStore.user?.id"
                  class="comment-del"
                  @click.stop="handleDeleteComment(c.id)"
                >
                  {{ t('common.delete') }}
                </text>
              </view>
              <view v-if="c.images && c.images.length > 0" class="comment-img-row">
                <image
                  v-for="(cImg, cIdx) in c.images"
                  :key="`${c.id}_${cIdx}`"
                  class="comment-thumb"
                  :src="stripLiveFragment(cImg)"
                  mode="aspectFill"
                  @click="previewImages(c.images || [], cImg)"
                />
              </view>
            </view>
          </view>
        </view>
      </view>
      </template>

      <!-- 右下角 FAB（日记或待办） -->
      <view v-if="activeMainTab === 'todo' || !remoteConfigStore.isDiaryContentBlocked" class="fab-btn" @click="handleFabClick">
        <text class="fab-icon">{{ activeMainTab === 'todo' ? '+' : '✎' }}</text>
      </view>

    <EmojiPickerModal
      v-model="showEmojiModal"
      :title="t('emoji.defaultTitle')"
      @select="onEmojiSelected"
    />

    <wd-popup
      v-model="showCommentModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="comment-modal" :style="themeStore.themeStyleVars">
        <text class="modal-title">
          {{ commentReplyToName ? t('diary.replyTitle', { name: commentReplyToName }) : t('diary.commentTitle') }}
        </text>
        <textarea
          v-model="commentInput"
          class="comment-textarea"
          maxlength="500"
          :placeholder="commentReplyToName ? t('diary.replyPlaceholder', { name: commentReplyToName }) : t('diary.commentPlaceholder')"
        />
        <view class="comment-upload-section">
          <text class="comment-upload-label">{{ t('diary.commentPhotos', { n: commentImages.length }) }}</text>
          <view class="comment-upload-grid">
            <view v-for="(cImg, cIdx) in commentImages" :key="`${cImg}_${cIdx}`" class="comment-slot">
              <image class="comment-slot-img" :src="cImg" mode="aspectFill" @click="previewImages(commentImages, cImg)" />
              <view class="comment-slot-del" @click.stop="removeCommentImage(cIdx)">
                <text class="comment-slot-del-x">×</text>
              </view>
            </view>
            <view v-if="commentImages.length < 3" class="comment-slot-add" @click="handleChooseCommentImages">
              <text class="comment-slot-plus">{{ uploadingCommentImg ? '…' : '+' }}</text>
            </view>
          </view>
        </view>
        <wd-button
          type="primary"
          block
          :loading="submittingComment || uploadingCommentImg"
          :disabled="submittingComment || uploadingCommentImg"
          @click="handleSubmitComment"
        >
          {{ t('diary.sendComment') }}
        </wd-button>
      </view>
    </wd-popup>

    <LivePhotoModal
      v-model="showLiveModal"
      :items="liveModalItems"
      :initial-index="liveModalIndex"
    />

    <CustomTabBar active="diary" />
  </view>
</template>

<style lang="scss" scoped>
.diary-page {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  padding-bottom: calc(220rpx + env(safe-area-inset-bottom));
}

.todo-host {
  position: static !important;
  z-index: auto !important;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4rpx 8rpx;
}

.main-tabs {
  display: flex;
  align-items: baseline;
  gap: 28rpx;
}

.main-tab-btn {
  font-size: 34rpx;
  font-weight: 600;
  color: var(--er-text-muted);
  padding-bottom: 6rpx;
  border-bottom: 4rpx solid transparent;

  &.active {
    font-size: 42rpx;
    font-weight: 700;
    color: var(--er-text);
    border-bottom-color: var(--er-primary-dark);
  }
}

.comment-reply-word {
  color: var(--er-text-muted);
}

.top-title {
  font-size: 42rpx;
  font-weight: 700;
  color: var(--er-text);
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.icon-btn {
  width: 64rpx;
  height: 64rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.icon-char {
  font-size: 34rpx;
  color: var(--er-text-muted);
}

.search-wrap {
  display: flex;
  align-items: center;
  gap: 14rpx;
  padding: 0 24rpx;
  height: 76rpx;
  border-radius: 24rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);
}

.search-input {
  flex: 1;
  font-size: 26rpx;
  color: var(--er-text);
}

.search-clear {
  font-size: 24rpx;
  color: var(--er-primary-dark);
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.filter-pill {
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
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

.diary-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.diary-card {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  padding: 30rpx 32rpx;
  transition: box-shadow 0.25s ease, border-color 0.25s ease;

  &.pinned {
    border-color: var(--er-primary);
  }

  &.focused {
    border: 2rpx solid var(--er-primary-dark);
    box-shadow: 0 8rpx 28rpx rgba(232, 160, 168, 0.35);
  }
}

.pinned-badge {
  font-size: 20rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 2rpx 12rpx;
  border-radius: 999rpx;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.author-left {
  display: flex;
  align-items: center;
  gap: 18rpx;
}

.avatar-circle {
  width: 72rpx;
  height: 72rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.avatar-img {
  width: 100%;
  height: 100%;
}

.avatar-char {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.author-info {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.name-line {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.author-name {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-text);
}

.private-badge {
  font-size: 20rpx;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 2rpx 12rpx;
  border-radius: 999rpx;
}

.meta-line {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.owner-actions {
  display: flex;
  align-items: center;
  gap: 18rpx;
}

.owner-btn {
  font-size: 30rpx;
  color: var(--er-text-muted);
  padding: 6rpx;
}

.diary-content {
  font-size: 29rpx;
  line-height: 1.6;
  color: var(--er-text);
  white-space: pre-wrap;
}

.single-img-wrap {
  position: relative;
  width: 70%;
  border-radius: 24rpx;
  overflow: hidden;
}

.single-img {
  width: 100%;
  height: 360rpx;
  border-radius: 24rpx;
}

.multi-img-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10rpx;
}

.grid-img-wrap {
  position: relative;
  width: 100%;
  height: 190rpx;
  border-radius: 18rpx;
  overflow: hidden;
}

.grid-img {
  width: 100%;
  height: 100%;
  border-radius: 18rpx;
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

.pin-chip {
  align-self: flex-start;
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
}

.pin-chip-text {
  font-size: 23rpx;
  color: var(--er-primary-dark);
}

.react-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14rpx;
}

.react-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  flex: 1;
}

.react-pill {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  border: 1rpx solid transparent;

  &.mine {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary);
  }
}

.react-text {
  font-size: 23rpx;
  color: var(--er-text);
}

.react-actions {
  display: flex;
  align-items: center;
  gap: 18rpx;
}

.react-action-btn {
  font-size: 28rpx;
  color: var(--er-text-muted);
  padding: 4rpx 6rpx;
}

.comments-box {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 18rpx 22rpx;
  border-radius: 22rpx;
  background-color: var(--er-bg);
}

.comment-item {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.comment-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14rpx;
}

.comment-img-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
}

.comment-thumb {
  width: 112rpx;
  height: 112rpx;
  border-radius: 14rpx;
}

.comment-text {
  flex: 1;
  font-size: 24rpx;
  line-height: 1.5;
  color: var(--er-text);
}

.comment-author {
  font-weight: 600;
}

.comment-del {
  font-size: 22rpx;
  color: var(--er-text-muted);
  flex-shrink: 0;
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

.fab-icon {
  font-size: 40rpx;
  color: #ffffff;
}

.comment-modal {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.modal-title {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.comment-textarea {
  width: 100%;
  height: 180rpx;
  padding: 20rpx 24rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  font-size: 26rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.comment-upload-section {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.comment-upload-label {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.comment-upload-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12rpx;
}

.comment-slot {
  position: relative;
  height: 130rpx;
}

.comment-slot-img {
  width: 100%;
  height: 100%;
  border-radius: 16rpx;
}

.comment-slot-del {
  position: absolute;
  top: 6rpx;
  right: 6rpx;
  width: 34rpx;
  height: 34rpx;
  border-radius: 999rpx;
  background-color: rgba(0, 0, 0, 0.56);
  display: flex;
  align-items: center;
  justify-content: center;
}

.comment-slot-del-x {
  color: #ffffff;
  font-size: 24rpx;
  line-height: 1;
}

.comment-slot-add {
  height: 130rpx;
  border-radius: 16rpx;
  background-color: var(--er-bg);
  border: 2rpx dashed var(--er-border);
  display: flex;
  align-items: center;
  justify-content: center;
}

.comment-slot-plus {
  font-size: 40rpx;
  color: var(--er-text-muted);
}
</style>
