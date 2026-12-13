import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'

export function ensurePageAccess(options?: { allowUnpaired?: boolean }): boolean {
  const themeStore = useThemeStore()
  themeStore.applyNativeChrome()

  const authStore = useAuthStore()
  if (!authStore.isLoggedIn) {
    uni.reLaunch({ url: '/pages/login/index' })
    return false
  }

  authStore.syncCoupleStatus({ redirectOnUnbound: true }).catch(() => {
    // 网络异常时保留本地缓存状态，避免阻塞页面浏览
  })

  if (!authStore.isPaired && !authStore.unpairedBrowseMode && !options?.allowUnpaired) {
    uni.reLaunch({ url: '/pages/pairing/index' })
    return false
  }

  return true
}
