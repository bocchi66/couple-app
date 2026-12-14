<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { resolveAnnouncementImageUrl } from '@/api/home'
import { useThemeStore } from '@/stores/theme'
import type { AnnouncementRecord } from '@/types/api'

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

const activeTab = ref<'unread' | 'history'>('unread')
const selectedAnnouncement = ref<AnnouncementRecord | null>(null)

watch(
  () => props.modelValue,
  (visible) => {
    selectedAnnouncement.value = null
    if (visible) {
      activeTab.value = 'unread'
    }
  }
)

const readSet = computed(() => new Set(props.readIds))

const unreadList = computed(() =>
  props.announcements.filter((item) => !readSet.value.has(item.id))
)

const historyList = computed(() =>
  props.announcements.filter((item) => readSet.value.has(item.id))
)

const displayList = computed(() =>
  activeTab.value === 'unread' ? unreadList.value : historyList.value
)

const latestUnread = computed(() => unreadList.value[0] || null)

const detailItem = computed(() =>
  props.mode === 'latest' ? latestUnread.value : selectedAnnouncement.value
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
  selectedAnnouncement.value = item
}

function backToList() {
  selectedAnnouncement.value = null
}

function formatTime(raw: string): string {
  if (!raw) return ''
  const iso = raw.includes('T') ? raw : raw.replace(' ', 'T')
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return raw.slice(0, 16)
  const y = dt.getFullYear()
  const m = String(dt.getMonth() + 1).padStart(2, '0')
  const d = String(dt.getDate()).padStart(2, '0')
  const hh = String(dt.getHours()).padStart(2, '0')
  const mm = String(dt.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${hh}:${mm}`
}

function getPreviewText(item: AnnouncementRecord): string {
  const clean = (item.content || '').trim()
  if (clean) return clean
  return resolveAnnouncementImageUrl(item) ? '[图片公告]' : '点击查看详情'
}

function previewAnnouncementImage(item: AnnouncementRecord) {
  const url = resolveAnnouncementImageUrl(item)
  if (!url) return
  uni.previewImage({ urls: [url], current: url })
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
            <text v-if="mode === 'latest'" class="badge-new">新公告</text>
            <text class="modal-title">{{ detailItem.title || '系统公告' }}</text>
          </view>
        </view>
        <text v-if="detailItem.created" class="ann-time">
          {{ formatTime(detailItem.created) }}
        </text>
        <scroll-view scroll-y class="detail-scroll">
          <view
            v-if="resolveAnnouncementImageUrl(detailItem)"
            class="detail-img-wrap"
            @click="previewAnnouncementImage(detailItem)"
          >
            <image
              class="ann-img"
              :src="resolveAnnouncementImageUrl(detailItem)"
              mode="widthFix"
            />
            <text class="img-zoom-hint">点击图片可放大查看</text>
          </view>
          <text v-if="detailItem.content" class="ann-content">
            {{ detailItem.content }}
          </text>
        </scroll-view>
        <view class="detail-actions">
          <wd-button
            v-if="mode === 'list'"
            plain
            custom-class="action-btn"
            @click="backToList"
          >
            返回列表
          </wd-button>
          <wd-button
            v-if="isDetailUnread"
            type="primary"
            block
            custom-class="action-btn"
            @click="handleMarkRead(detailItem.id)"
          >
            已读
          </wd-button>
          <wd-button
            v-else-if="mode === 'list'"
            type="primary"
            block
            custom-class="action-btn"
            @click="backToList"
          >
            知道了
          </wd-button>
        </view>
      </template>

      <!-- 通知列表视图（对齐 Android 系统通知弹窗） -->
      <template v-else>
        <view class="modal-head">
          <text class="modal-title">系统通知</text>
          <text
            v-if="unreadList.length > 0"
            class="mark-all-btn"
            @click="handleMarkAllRead"
          >
            一键全部已读
          </text>
        </view>

        <view class="tab-bar">
          <view
            class="tab-item"
            :class="{ active: activeTab === 'unread' }"
            @click="activeTab = 'unread'"
          >
            <text class="tab-text">未读 ({{ unreadList.length }})</text>
          </view>
          <view
            class="tab-item"
            :class="{ active: activeTab === 'history' }"
            @click="activeTab = 'history'"
          >
            <text class="tab-text">历史 ({{ historyList.length }})</text>
          </view>
        </view>

        <view v-if="displayList.length === 0" class="empty-box">
          <text class="empty-text">
            {{ activeTab === 'unread' ? '暂无未读公告' : '暂无历史公告' }}
          </text>
        </view>

        <scroll-view v-else scroll-y class="list-scroll">
          <view class="list-col">
            <view
              v-for="item in displayList"
              :key="item.id"
              class="ann-card"
              @click="openDetail(item)"
            >
              <view class="ann-card-top">
                <text class="ann-card-title">{{ item.title || '系统公告' }}</text>
                <text v-if="item.created" class="ann-card-date">
                  {{ item.created.slice(0, 10) }}
                </text>
              </view>
              <view class="ann-card-bottom">
                <text class="ann-card-preview">{{ getPreviewText(item) }}</text>
                <image
                  v-if="resolveAnnouncementImageUrl(item)"
                  class="ann-card-thumb"
                  :src="resolveAnnouncementImageUrl(item)"
                  mode="aspectFill"
                />
              </view>
            </view>
          </view>
        </scroll-view>

        <view class="footer-row">
          <text class="close-link" @click="closeModal">关闭</text>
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
  height: 620rpx;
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
  max-height: 640rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.detail-img-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  margin-bottom: 12rpx;
}

.ann-img {
  width: 100%;
  border-radius: 18rpx;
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
}

.detail-actions {
  display: flex;
  align-items: center;
  gap: 16rpx;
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
