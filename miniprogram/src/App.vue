<script setup lang="ts">
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'

onLaunch(() => {
  const themeStore = useThemeStore()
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

  const authStore = useAuthStore()
  if (authStore.isLoggedIn) {
    authStore.syncCoupleStatus({ force: true, redirectOnUnbound: true }).catch(() => {})
  }
})

onShow(() => {
  const themeStore = useThemeStore()
  themeStore.applyNativeChrome()

  const authStore = useAuthStore()
  if (authStore.isLoggedIn) {
    authStore.syncCoupleStatus({ redirectOnUnbound: true }).catch(() => {})
  }
})
</script>

<style lang="scss">
@import './styles/theme.scss';
</style>
