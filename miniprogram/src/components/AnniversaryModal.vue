<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createAnniversary, deleteAnniversary, updateAnniversary } from '@/api/home'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import type { AnniversaryRecord } from '@/types/api'
import { formatDateOnly } from '@/utils/date'

export interface MilestoneDraft {
  id: string
  title: string
  date: string
}

const props = defineProps<{
  modelValue: boolean
  editingItem?: AnniversaryRecord | null
  editingMilestone?: MilestoneDraft | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved'): void
  (e: 'dismiss-milestone', dismissKey: string): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const title = ref('')
const date = ref(formatDateOnly(new Date()))
const isLunar = ref(false)
const yearly = ref(true)
const pinned = ref(false)
const saving = ref(false)
const deleting = ref(false)

const isEditing = computed(() => Boolean(props.editingItem || props.editingMilestone))

watch(
  () => [props.modelValue, props.editingItem, props.editingMilestone] as const,
  ([visible, item, milestone]) => {
    if (!visible) return
    if (item) {
      title.value = item.title || ''
      date.value = item.date || formatDateOnly(new Date())
      isLunar.value = Boolean(item.is_lunar)
      yearly.value = Boolean(item.yearly)
      pinned.value = Boolean(item.pinned)
    } else if (milestone) {
      title.value = milestone.title || ''
      date.value = milestone.date || formatDateOnly(new Date())
      isLunar.value = false
      yearly.value = false
      pinned.value = false
    } else {
      title.value = ''
      date.value = formatDateOnly(new Date())
      isLunar.value = false
      yearly.value = true
      pinned.value = false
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

function onSwitchChange(target: 'lunar' | 'yearly' | 'pinned', e: unknown) {
  const detail = (e as { detail?: { value?: boolean } })?.detail
  const checked = Boolean(detail?.value)
  if (target === 'lunar') isLunar.value = checked
  else if (target === 'yearly') yearly.value = checked
  else pinned.value = checked
}

async function handleSave() {
  if (saving.value) return
  const cleanTitle = title.value.trim()
  if (!cleanTitle) {
    uni.showToast({ title: '请输入纪念日名称', icon: 'none' })
    return
  }
  const coupleId = authStore.couple?.id
  if (!coupleId) {
    uni.showToast({ title: '尚未绑定伴侣', icon: 'none' })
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
      })
      uni.showToast({ title: '已更新纪念日', icon: 'success' })
    } else {
      await createAnniversary({
        couple: coupleId,
        title: cleanTitle,
        date: date.value,
        is_lunar: isLunar.value,
        yearly: yearly.value,
        pinned: pinned.value,
      })
      if (props.editingMilestone) {
        emit('dismiss-milestone', `${props.editingMilestone.id}:${props.editingMilestone.date}`)
        uni.showToast({ title: '已保存修改', icon: 'success' })
      } else {
        uni.showToast({ title: '已添加纪念日', icon: 'success' })
      }
    }
    popupVisible.value = false
    emit('saved')
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    saving.value = false
  }
}

function handleDelete() {
  if (deleting.value) return
  if (props.editingMilestone) {
    const target = props.editingMilestone
    uni.showModal({
      title: '删除纪念日',
      content: `确定要删除「${target.title}」吗？`,
      confirmColor: '#B5666E',
            success: (res) => {
        if (!res.confirm) return
        emit('dismiss-milestone', `${target.id}:${target.date}`)
        uni.showToast({ title: '已删除', icon: 'success' })
        popupVisible.value = false
      },
    })
    return
  }

  if (!props.editingItem?.id) return
  uni.showModal({
    title: '删除纪念日',
    content: `确定要删除「${props.editingItem.title}」吗？`,
    confirmColor: '#B5666E',
    success: async (res) => {
      if (!res.confirm || !props.editingItem?.id) return
      deleting.value = true
      try {
        await deleteAnniversary(props.editingItem.id)
        uni.showToast({ title: '已删除', icon: 'success' })
        popupVisible.value = false
        emit('saved')
      } catch (err) {
        const message = err instanceof Error ? err.message : '删除失败'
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
      <text class="modal-title">{{ isEditing ? '编辑纪念日' : '新增纪念日' }}</text>

      <input
        v-model="title"
        class="er-input"
        type="text"
        maxlength="60"
        placeholder="例如：在一起纪念日 / TA 的生日"
      />

      <picker mode="date" :value="date" @change="onDateChange">
        <view class="er-input picker-row">
          <text class="label">日期</text>
          <text class="val">{{ date }}</text>
        </view>
      </picker>

      <view class="switch-row">
        <text class="label">农历日期（按月日换算每年农历）</text>
        <switch :checked="isLunar" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('lunar', $event)" />
      </view>

      <view class="switch-row">
        <text class="label">每年重复倒计时</text>
        <switch :checked="yearly" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('yearly', $event)" />
      </view>

      <view class="switch-row">
        <text class="label">置顶显示</text>
        <switch :checked="pinned" :color="themeStore.activePalette.primaryDark" @change="onSwitchChange('pinned', $event)" />
      </view>

      <view class="btn-col">
        <wd-button type="primary" block :loading="saving" @click="handleSave">
          保存纪念日
        </wd-button>
        <wd-button
          v-if="isEditing"
          plain
          block
          :loading="deleting"
          @click="handleDelete"
        >
          删除纪念日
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
