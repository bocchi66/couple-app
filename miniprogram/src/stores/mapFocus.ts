import { ref } from 'vue'
import { defineStore } from 'pinia'
import { useRemoteConfigStore } from '@/stores/remoteConfig'

export const useMapFocusStore = defineStore('mapFocus', () => {
  const focusPinId = ref<string>('')
  const focusDiaryId = ref<string>('')
  const pendingDiaryTab = ref<'diary' | 'todo' | ''>('')
  const scrollToLatestDiary = ref(false)

  function focusPin(pinId: string) {
    if (!pinId || !useRemoteConfigStore().showMap) return
    focusPinId.value = pinId
    uni.switchTab({ url: '/pages/map/index' })
  }

  function consumeFocusPinId(): string {
    const id = focusPinId.value
    focusPinId.value = ''
    return id
  }

  function focusDiary(diaryId: string) {
    if (!diaryId) return
    focusDiaryId.value = diaryId
    pendingDiaryTab.value = 'diary'
    uni.switchTab({ url: '/pages/diary/index' })
  }

  function consumeFocusDiaryId(): string {
    const id = focusDiaryId.value
    focusDiaryId.value = ''
    return id
  }

  function openDiaryTodoTab() {
    pendingDiaryTab.value = 'todo'
    uni.switchTab({ url: '/pages/diary/index' })
  }

  function consumePendingDiaryTab(): 'diary' | 'todo' | '' {
    const tab = pendingDiaryTab.value
    pendingDiaryTab.value = ''
    return tab
  }

  function requestScrollToLatestDiary() {
    scrollToLatestDiary.value = true
  }

  function consumeScrollToLatestDiary(): boolean {
    const val = scrollToLatestDiary.value
    scrollToLatestDiary.value = false
    return val
  }

  return {
    focusPinId,
    focusDiaryId,
    pendingDiaryTab,
    scrollToLatestDiary,
    focusPin,
    consumeFocusPinId,
    focusDiary,
    consumeFocusDiaryId,
    openDiaryTodoTab,
    consumePendingDiaryTab,
    requestScrollToLatestDiary,
    consumeScrollToLatestDiary,
  }
})
