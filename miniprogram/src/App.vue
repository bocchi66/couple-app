<script setup lang="ts">
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'

onLaunch(() => {
  const themeStore = useThemeStore()
  const remoteConfigStore = useRemoteConfigStore()
  remoteConfigStore.fetchPublicConfig(true).catch(() => {})
  if (typeof uni.onThemeChange === 'function') {
    uni.onThemeChange((res) => {
      themeStore.setSystemDark(res.theme === 'dark')
    })
  }
  themeStore.applyNativeChrome()

  if (typeof uni.getUpdateManager === 'function') {
    const updateManager = uni.getUpdateManager()
    updateManager.onUpdateReady(() => {
      uni.showModal({
        title: '发现新版本',
        content: '新版本已准备好，是否立即重启应用？',
        success: (res) => {
          if (res.confirm) {
            updateManager.applyUpdate()
          }
        },
      })
    })
  }

  // 首次冷启动由具体页面 onShow 触发状态同步，避免与 appLaunch 路由冲突
})

onShow(() => {
  const themeStore = useThemeStore()
  themeStore.applyNativeChrome()

  const remoteConfigStore = useRemoteConfigStore()
  remoteConfigStore.fetchPublicConfig(true).catch(() => {})

  const authStore = useAuthStore()
  if (authStore.isLoggedIn) {
    authStore.syncCoupleStatus({ redirectOnUnbound: false }).catch(() => {})
  }
})
</script>

<style lang="scss">
@import './styles/theme.scss';
</style>
