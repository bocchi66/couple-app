<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createAnniversary, deleteAnniversary, updateAnniversary } from '@/api/home'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { AnniversaryRecord } from '@/types/api'
import { formatDateOnly } from '@/utils/date'

const props = defineProps<{
  modelValue: boolean
  editingItem?: AnniversaryRecord | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved'): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const title = ref('')
const date = ref(formatDateOnly(new Date()))
const isLunar = ref(false)
const yearly = ref(true)
const pinned = ref(false)
const isMilestone = ref(false)
const saving = ref(false)
const deleting = ref(false)

const isEditing = computed(() => Boolean(props.editingItem))

watch(
  () => [props.modelValue, props.editingItem] as const,
  ([visible, item]) => {
    if (!visible) return
    if (item) {
      title.value = item.title || ''
      date.value = item.date || formatDateOnly(new Date())
      isLunar.value = Boolean(item.is_lunar)
      yearly.value = Boolean(item.yearly)
      pinned.value = Boolean(item.pinned)
      isMilestone.value = Boolean(item.is_milestone)
    } else {
      title.value = ''
      date.value = formatDateOnly(new Date())
      isLunar.value = false
      yearly.value = true
      pinned.value = false
      isMilestone.value = false
    }
  },
  { immediate: true }
)

function onDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  if (detail?.value) {
    date.value = String(detail.value)
  }
}

function onSwitchChange(target: 'lunar' | 'yearly' | 'pinned' | 'milestone', e: unknown) {
  const detail = (e as { detail?: { value?: boolean } })?.detail
  const checked = Boolean(detail?.value)
  if (target === 'lunar') isLunar.value = checked
  else if (target === 'yearly') yearly.value = checked
  else if (target === 'pinned') pinned.value = checked
  else isMilestone.value = checked
}

async function handleSave() {
  if (saving.value) return
  const cleanTitle = title.value.trim()
  if (!cleanTitle) {
    uni.showToast({ title: t('anniv.needTitle'), icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  if (!coupleId) {
    uni.showToast({ title: t('anniv.unpaired'), icon: 'none' })
    return
  }

  saving.value = true
  try {
    if (props.editingItem?.id) {
      await updateAnniversary(props.editingItem.id, {
        title: cleanTitle,
        date: date.value,
        is_lunar: isLunar.value,
        yearly: yearly.value,
        pinned: pinned.value,
        is_milestone: isMilestone.value,
      })
      uni.showToast({ title: t('anniv.updated'), icon: 'success' })
    } else {
      await createAnniversary({
        couple: coupleId,
        title: cleanTitle,
        date: date.value,
        is_lunar: isLunar.value,
        yearly: yearly.value,
        pinned: pinned.value,
        is_milestone: isMilestone.value,
      })
      uni.showToast({ title: t('anniv.added'), icon: 'success' })
    }
    popupVisible.value = false
    emit('saved')
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    saving.value = false
  }
}

function handleDelete() {
  if (deleting.value) return
  if (!props.editingItem?.id) return
  uni.showModal({
    title: t('anniv.delTitle'),
    content: t('anniv.delConfirm', { title: props.editingItem.title }),
    confirmColor: '#B5666E',
    success: async (res) => {
      if (!res.confirm || !props.editingItem?.id) return
      deleting.value = true
      try {
        await deleteAnniversary(props.editingItem.id)
        uni.showToast({ title: t('common.deleted'), icon: 'success' })
        popupVisible.value = false
        emit('saved')
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.deleteFailed')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        deleting.value = false
      }
    },
  })
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="center"
    custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="modal-wrap" :style="themeStore.themeStyleVars">
      <text class="modal-title">{{ isEditing ? t('anniv.editTitle') : t('anniv.newTitle') }}</text>

      <input
        v-model="title"
        class="er-input"
        type="text"
        maxlength="60"
        :placeholder="t('anniv.placeholder')"
      />

      <picker mode="date" :value="date" @change="onDateChange">
        <view class="er-input picker-row">
          <text class="label">{{ t('anniv.dateLabel') }}</text>
          <text class="val">{{ date }}</text>
        </view>
      </picker>

      <view class="switch-row">
        <text class="label">{{ t('anniv.lunarSwitch') }}</text>
        <switch :checked="isLunar" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('lunar', $event)" />
      </view>

      <view class="switch-row">
        <text class="label">{{ t('anniv.yearlySwitch') }}</text>
        <switch :checked="yearly" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('yearly', $event)" />
      </view>

      <view class="switch-row">
        <text class="label">{{ t('anniv.pinSwitch') }}</text>
        <switch :checked="pinned" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('pinned', $event)" />
      </view>

      <view class="switch-row">
        <text class="label">{{ t('anniv.milestoneSwitch') }}</text>
        <switch :checked="isMilestone" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('milestone', $event)" />
      </view>

      <view class="btn-col">
        <wd-button type="primary" block :loading="saving" @click="handleSave">
          {{ t('anniv.saveBtn') }}
        </wd-button>
        <wd-button
          v-if="isEditing"
          plain
          block
          :loading="deleting"
          @click="handleDelete"
        >
          {{ t('anniv.deleteBtn') }}
        </wd-button>
      </view>
    </view>
  </wd-popup>
</template>

<style lang="scss" scoped>
.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.modal-title {
  font-size: 34rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.er-input {
  height: 82rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 28rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4rpx 0;
}

.label {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.val {
  font-size: 26rpx;
  color: var(--er-text);
}

.btn-col {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
  margin-top: 8rpx;
}
</style>
