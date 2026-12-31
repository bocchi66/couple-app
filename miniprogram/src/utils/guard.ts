import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'

const TAB_ROUTES = new Set([
  'pages/home/index',
  'pages/diary/index',
  'pages/map/index',
  'pages/house/index',
  'pages/profile/index',
])

let redirecting = false

function isTabBarRoute(): boolean {
  try {
    const pages = getCurrentPages()
    const current = pages[pages.length - 1]
    return Boolean(current?.route && TAB_ROUTES.has(current.route))
  } catch {
    return false
  }
}

export function ensurePageAccess(options?: {
  allowUnpaired?: boolean
  requireAuth?: boolean
}): boolean {
  const themeStore = useThemeStore()
  themeStore.applyNativeChrome()
  if (isTabBarRoute()) {
    uni.hideTabBar({ animation: false, fail: () => {} })
  }

  const authStore = useAuthStore()
  if (!authStore.isLoggedIn) {
    if (options?.requireAuth && !redirecting) {
      redirecting = true
      setTimeout(() => {
        redirecting = false
      }, 800)
      uni.navigateTo({ url: '/pages/login/index' })
    }
    return false
  }

  authStore.syncCoupleStatus({ redirectOnUnbound: true }).catch(() => {
    // 网络异常时保留本地缓存状态，避免阻塞页面浏览
  })

  if (!authStore.isPaired && !authStore.unpairedBrowseMode && !options?.allowUnpaired) {
    if (!redirecting) {
      redirecting = true
      setTimeout(() => {
        redirecting = false
      }, 800)
      setTimeout(() => {
        uni.reLaunch({ url: '/pages/pairing/index' })
      }, 50)
    }
    return false
  }

  return true
}
