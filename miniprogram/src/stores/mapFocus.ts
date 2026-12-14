import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useMapFocusStore = defineStore('mapFocus', () => {
  const focusPinId = ref<string>('')
  const focusDiaryId = ref<string>('')

  function focusPin(pinId: string) {
    if (!pinId) return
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
    uni.switchTab({ url: '/pages/diary/index' })
  }

  function consumeFocusDiaryId(): string {
    const id = focusDiaryId.value
    focusDiaryId.value = ''
    return id
  }

  return {
    focusPinId,
    focusDiaryId,
    focusPin,
    consumeFocusPinId,
    focusDiary,
    consumeFocusDiaryId,
  }
})
