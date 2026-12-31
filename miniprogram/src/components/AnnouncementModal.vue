<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { resolveAnnouncementImageUrls } from '@/api/home'
import { useI18n } from '@/composables/useI18n'
import { useThemeStore } from '@/stores/theme'
import type { AnnouncementRecord } from '@/types/api'
import { formatUtcToLocalDate, formatUtcToLocalDateTime } from '@/utils/date'

const props = defineProps<{
  modelValue: boolean
  mode: 'latest' | 'list'
  announcements: AnnouncementRecord[]
  readIds: string[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'mark-read', id: string): void
  (e: 'mark-all-read'): void
}>()

const themeStore = useThemeStore()
const { t } = useI18n()

const activeTab = ref<'unread' | 'history'>('unread')
const selectedAnnouncement = ref<AnnouncementRecord | null>(null)
const currentImageIdx = ref(0)

watch(
  () => props.modelValue,
  (visible) => {
    selectedAnnouncement.value = null
    currentImageIdx.value = 0
    if (visible) {
      activeTab.value = 'unread'
    }
  }
)

const readSet = computed(() => new Set(props.readIds))

const unreadList = computed(() =>
  props.announcements.filter((item) => !readSet.value.has(item.id))
)

const pinnedList = computed(() =>
  props.announcements.filter((item) => Boolean(item.pinned))
)

const normalUnreadList = computed(() =>
  unreadList.value.filter((item) => !item.pinned)
)

const historyList = computed(() =>
  props.announcements.filter((item) => readSet.value.has(item.id))
)

const latestUnread = computed(() => unreadList.value[0] || null)

const detailItem = computed(() =>
  props.mode === 'latest' ? latestUnread.value : selectedAnnouncement.value
)

const detailImages = computed(() =>
  detailItem.value ? resolveAnnouncementImageUrls(detailItem.value) : []
)

const isDetailUnread = computed(() =>
  Boolean(detailItem.value && !readSet.value.has(detailItem.value.id))
)

function closeModal() {
  selectedAnnouncement.value = null
  emit('update:modelValue', false)
}

function handleMarkRead(id: string) {
  emit('mark-read', id)
  selectedAnnouncement.value = null
  if (props.mode === 'latest') {
    closeModal()
  }
}

function handleMarkAllRead() {
  emit('mark-all-read')
}

function openDetail(item: AnnouncementRecord) {
  currentImageIdx.value = 0
  selectedAnnouncement.value = item
}

function backToList() {
  currentImageIdx.value = 0
  selectedAnnouncement.value = null
}

function formatTime(raw: string): string {
  return formatUtcToLocalDateTime(raw)
}

function getPreviewText(item: AnnouncementRecord): string {
  const clean = (item.content || '').trim()
  if (clean) return clean
  return resolveAnnouncementImageUrls(item).length > 0 ? t('ann.imageTag') : t('ann.tapDetail')
}

function previewAnnouncementImage(urls: string[], currentUrl: string) {
  if (!urls.length) return
  uni.previewImage({ urls, current: currentUrl })
}

function onDetailSwiperChange(e: unknown) {
  const detail = (e as { detail?: { current?: number } })?.detail
  currentImageIdx.value = Number(detail?.current ?? 0)
}
</script>

<template>
  <wd-popup
    :model-value="modelValue"
    position="center"
    custom-style="width: 650rpx; border-radius: 36rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view class="ann-modal" :style="themeStore.themeStyleVars">
      <!-- 完整公告详情视图（启动自动弹窗 或 列表点击某条通知） -->
      <template v-if="detailItem">
        <view class="modal-head">
          <view class="title-wrap">
            <text v-if="detailItem.pinned" class="badge-pin">{{ t('ann.pinnedBadge') }}</text>
            <text v-else-if="mode === 'latest'" class="badge-new">{{ t('ann.newBadge') }}</text>
            <text class="modal-title">{{ detailItem.title || t('ann.defaultTitle') }}</text>
          </view>
        </view>
        <text v-if="detailItem.created" class="ann-time">
          {{ formatTime(detailItem.created) }}
        </text>
        <scroll-view scroll-y class="detail-scroll">
          <view class="detail-body">
            <text v-if="detailItem.content" class="ann-content" user-select>
              {{ detailItem.content }}
            </text>
            <view v-if="detailImages.length === 1" class="detail-img-wrap" @click="previewAnnouncementImage(detailImages, detailImages[0])">
              <image
                class="ann-img"
                :src="detailImages[0]"
                mode="aspectFit"
                show-menu-by-longpress
              />
              <text class="img-zoom-hint">{{ t('ann.zoomHint') }}</text>
            </view>
            <view v-else-if="detailImages.length > 1" class="detail-swiper-wrap">
              <swiper
                class="ann-swiper"
                :indicator-dots="true"
                :circular="true"
                @change="onDetailSwiperChange"
              >
                <swiper-item v-for="(imgUrl, idx) in detailImages" :key="`${imgUrl}_${idx}`">
                  <image
                    class="ann-swiper-img"
                    :src="imgUrl"
                    mode="aspectFit"
                    show-menu-by-longpress
                    @click="previewAnnouncementImage(detailImages, imgUrl)"
                  />
                </swiper-item>
              </swiper>
              <text class="img-zoom-hint">
                {{ currentImageIdx + 1 }} / {{ detailImages.length }} · {{ t('ann.zoomHint') }}
              </text>
            </view>
          </view>
        </scroll-view>
        <view class="detail-actions">
          <view v-if="mode === 'list'" class="action-slot">
            <wd-button
              plain
              block
              @click="backToList"
            >
              {{ t('ann.backList') }}
            </wd-button>
          </view>
          <view v-if="isDetailUnread" class="action-slot">
            <wd-button
              type="primary"
              block
              @click="handleMarkRead(detailItem.id)"
            >
              {{ t('ann.markRead') }}
            </wd-button>
          </view>
          <view v-else-if="mode === 'list'" class="action-slot">
            <wd-button
              type="primary"
              block
              @click="backToList"
            >
              {{ t('ann.gotIt') }}
            </wd-button>
          </view>
        </view>
      </template>

      <!-- 通知列表视图（对齐 Android 系统通知弹窗） -->
      <template v-else>
        <view class="modal-head">
          <text class="modal-title">{{ t('ann.listTitle') }}</text>
          <text
            v-if="unreadList.length > 0"
            class="mark-all-btn"
            @click="handleMarkAllRead"
          >
            {{ t('ann.markAllRead') }}
          </text>
        </view>

        <view class="tab-bar">
          <view
            class="tab-item"
            :class="{ active: activeTab === 'unread' }"
            @click="activeTab = 'unread'"
          >
            <text class="tab-text">{{ t('ann.tabUnread', { n: unreadList.length }) }}</text>
          </view>
          <view
            class="tab-item"
            :class="{ active: activeTab === 'history' }"
            @click="activeTab = 'history'"
          >
            <text class="tab-text">{{ t('ann.tabHistory', { n: historyList.length }) }}</text>
          </view>
        </view>

        <view v-if="activeTab === 'unread' && pinnedList.length === 0 && normalUnreadList.length === 0" class="empty-box">
          <text class="empty-text">{{ t('ann.emptyUnread') }}</text>
        </view>
        <view v-else-if="activeTab === 'history' && historyList.length === 0" class="empty-box">
          <text class="empty-text">{{ t('ann.emptyHistory') }}</text>
        </view>

        <scroll-view v-else scroll-y class="list-scroll">
          <view class="list-col">
            <template v-if="activeTab === 'unread'">
              <template v-if="pinnedList.length > 0">
                <text class="sec-label">{{ t('ann.pinnedSection') }}</text>
                <view
                  v-for="item in pinnedList"
                  :key="`pin_${item.id}`"
                  class="ann-card pinned"
                  @click="openDetail(item)"
                >
                  <view class="ann-card-top">
                    <view class="ann-card-title-row">
                      <text class="badge-pin-mini">{{ t('ann.pinnedBadge') }}</text>
                      <view v-if="!readSet.has(item.id)" class="unread-mini-dot" />
                      <text class="ann-card-title">{{ item.title || t('ann.defaultTitle') }}</text>
                    </view>
                    <text v-if="item.created" class="ann-card-date">
                      {{ formatUtcToLocalDate(item.created) }}
                    </text>
                  </view>
                  <view class="ann-card-bottom">
                    <text class="ann-card-preview">{{ getPreviewText(item) }}</text>
                    <view v-if="resolveAnnouncementImageUrls(item).length > 0" class="thumb-wrap">
                      <image
                        class="ann-card-thumb"
                        :src="resolveAnnouncementImageUrls(item)[0]"
                        mode="aspectFill"
                      />
                      <text v-if="resolveAnnouncementImageUrls(item).length > 1" class="thumb-more">
                        +{{ resolveAnnouncementImageUrls(item).length - 1 }}
                      </text>
                    </view>
                  </view>
                </view>
              </template>

              <text v-if="pinnedList.length > 0 && normalUnreadList.length > 0" class="sec-label">
                {{ t('ann.unreadSection') }}
              </text>
              <view
                v-for="item in normalUnreadList"
                :key="item.id"
                class="ann-card"
                @click="openDetail(item)"
              >
                <view class="ann-card-top">
                  <text class="ann-card-title">{{ item.title || t('ann.defaultTitle') }}</text>
                  <text v-if="item.created" class="ann-card-date">
                    {{ formatUtcToLocalDate(item.created) }}
                  </text>
                </view>
                <view class="ann-card-bottom">
                  <text class="ann-card-preview">{{ getPreviewText(item) }}</text>
                  <view v-if="resolveAnnouncementImageUrls(item).length > 0" class="thumb-wrap">
                    <image
                      class="ann-card-thumb"
                      :src="resolveAnnouncementImageUrls(item)[0]"
                      mode="aspectFill"
                    />
                    <text v-if="resolveAnnouncementImageUrls(item).length > 1" class="thumb-more">
                      +{{ resolveAnnouncementImageUrls(item).length - 1 }}
                    </text>
                  </view>
                </view>
              </view>
            </template>

            <template v-else>
              <view
                v-for="item in historyList"
                :key="item.id"
                class="ann-card"
                :class="{ pinned: Boolean(item.pinned) }"
                @click="openDetail(item)"
              >
                <view class="ann-card-top">
                  <view class="ann-card-title-row">
                    <text v-if="item.pinned" class="badge-pin-mini">{{ t('ann.pinnedBadge') }}</text>
                    <text class="ann-card-title">{{ item.title || t('ann.defaultTitle') }}</text>
                  </view>
                  <text v-if="item.created" class="ann-card-date">
                    {{ formatUtcToLocalDate(item.created) }}
                  </text>
                </view>
                <view class="ann-card-bottom">
                  <text class="ann-card-preview">{{ getPreviewText(item) }}</text>
                  <view v-if="resolveAnnouncementImageUrls(item).length > 0" class="thumb-wrap">
                    <image
                      class="ann-card-thumb"
                      :src="resolveAnnouncementImageUrls(item)[0]"
                      mode="aspectFill"
                    />
                    <text v-if="resolveAnnouncementImageUrls(item).length > 1" class="thumb-more">
                      +{{ resolveAnnouncementImageUrls(item).length - 1 }}
                    </text>
                  </view>
                </view>
              </view>
            </template>
          </view>
        </scroll-view>

        <view class="footer-row">
          <text class="close-link" @click="closeModal">{{ t('common.close') }}</text>
        </view>
      </template>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.ann-modal {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.modal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.title-wrap {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex: 1;
  min-width: 0;
}

.badge-new {
  flex-shrink: 0;
  font-size: 20rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: var(--er-primary-dark);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.badge-pin {
  flex-shrink: 0;
  font-size: 20rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.badge-pin-mini {
  flex-shrink: 0;
  font-size: 19rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 2rpx 10rpx;
  border-radius: 999rpx;
}

.unread-mini-dot {
  width: 12rpx;
  height: 12rpx;
  border-radius: 999rpx;
  background-color: #e55353;
  flex-shrink: 0;
}

.sec-label {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--er-text-muted);
  padding: 4rpx 4rpx 0;
}

.ann-card-title-row {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.thumb-wrap {
  position: relative;
  width: 92rpx;
  height: 92rpx;
  flex-shrink: 0;
}

.thumb-more {
  position: absolute;
  right: 4rpx;
  bottom: 4rpx;
  padding: 2rpx 8rpx;
  border-radius: 999rpx;
  font-size: 18rpx;
  color: #ffffff;
  background-color: rgba(0, 0, 0, 0.62);
}

.detail-swiper-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  margin-bottom: 12rpx;
}

.ann-swiper {
  width: 100%;
  height: 420rpx;
  border-radius: 18rpx;
  overflow: hidden;
  background-color: var(--er-bg);
}

.ann-swiper-img {
  width: 100%;
  height: 100%;
}

.modal-title {
  font-size: 34rpx;
  font-weight: 700;
  color: var(--er-text);
}

.mark-all-btn {
  font-size: 24rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  flex-shrink: 0;
}

.tab-bar {
  display: flex;
  background-color: #ffffff;
  border-bottom: 1rpx solid var(--er-border);
}

.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20rpx 0;
  border-bottom: 4rpx solid transparent;

  &.active {
    border-bottom-color: var(--er-primary-dark);

    .tab-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.tab-text {
  font-size: 27rpx;
  color: var(--er-text-muted);
}

.empty-box {
  padding: 68rpx 20rpx;
  text-align: center;
}

.empty-text {
  font-size: 27rpx;
  color: var(--er-text-muted);
}

.list-scroll {
  height: 56vh;
}

.list-col {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.ann-card {
  height: 176rpx;
  padding: 20rpx 24rpx;
  border-radius: 24rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 10rpx;
}

.ann-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14rpx;
}

.ann-card-title {
  flex: 1;
  min-width: 0;
  font-size: 28rpx;
  font-weight: 700;
  color: var(--er-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ann-card-date {
  flex-shrink: 0;
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.ann-card-bottom {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.ann-card-preview {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  line-height: 1.4;
  color: var(--er-text-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.ann-card-thumb {
  width: 92rpx;
  height: 92rpx;
  border-radius: 14rpx;
  flex-shrink: 0;
}

.ann-time {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.detail-scroll {
  max-height: 58vh;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.detail-img-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.ann-img {
  width: 100%;
  height: 420rpx;
  border-radius: 18rpx;
  background-color: var(--er-bg);
}

.img-zoom-hint {
  font-size: 21rpx;
  color: var(--er-text-muted);
}

.ann-content {
  font-size: 27rpx;
  line-height: 1.65;
  color: var(--er-text);
  white-space: pre-wrap;
  word-break: break-word;
}

.detail-actions {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.action-slot {
  flex: 1;
  min-width: 0;
}

.footer-row {
  display: flex;
  justify-content: flex-end;
  padding-top: 8rpx;
}

.close-link {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
  padding: 8rpx 16rpx;
}
</style>
