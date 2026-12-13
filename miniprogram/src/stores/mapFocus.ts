import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useMapFocusStore = defineStore('mapFocus', () => {
  const focusPinId = ref<string>('')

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

  return {
    focusPinId,
    focusPin,
    consumeFocusPinId,
  }
})
