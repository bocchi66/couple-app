import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import en from '@/i18n/en'
import ja from '@/i18n/ja'
import { LOCALE_OPTIONS, type Locale } from '@/i18n/types'
import zhCN from '@/i18n/zh-CN'

const LOCALE_STORAGE_KEY = 'er_locale'

const MESSAGES: Record<Locale, Record<string, string>> = {
  'zh-CN': zhCN,
  en,
  ja,
}

function detectInitialLocale(): Locale {
  try {
    const saved = String(uni.getStorageSync(LOCALE_STORAGE_KEY) || '').trim()
    if (saved === 'zh-CN' || saved === 'en' || saved === 'ja') {
      return saved
    }
  } catch {
    // ignore
  }
  try {
    const sys = uni.getSystemInfoSync()
    const lang = String(sys.language || '').trim()
    if (/^en/i.test(lang)) return 'en'
    if (/^ja/i.test(lang)) return 'ja'
  } catch {
    // ignore
  }
  return 'zh-CN'
}

export const useI18nStore = defineStore('i18n', () => {
  const locale = ref<Locale>(detectInitialLocale())

  const currentOption = computed(
    () => LOCALE_OPTIONS.find((item) => item.key === locale.value) || LOCALE_OPTIONS[0]
  )

  function t(key: string, params?: Record<string, string | number>): string {
    const dict = MESSAGES[locale.value] || MESSAGES['zh-CN']
    let text = dict[key] ?? MESSAGES['zh-CN'][key] ?? key
    if (params) {
      for (const [k, v] of Object.entries(params)) {
        text = text.replace(new RegExp(`\\{${k}\\}`, 'g'), String(v))
      }
    }
    return text
  }

  function applyTabBarLocale() {
    // 使用 CustomTabBar 响应式渲染多语言标签，无需调用原生 uni.setTabBarItem
  }

  function applyNavTitle(key: string) {
    try {
      uni.setNavigationBarTitle({
        title: t(key),
        fail: () => {},
      })
    } catch {
      // Ignore
    }
  }

  function setLocale(next: Locale) {
    locale.value = next
    try {
      uni.setStorageSync(LOCALE_STORAGE_KEY, next)
    } catch {
      // ignore
    }
    applyTabBarLocale()
  }

  return {
    locale,
    currentOption,
    t,
    setLocale,
    applyTabBarLocale,
    applyNavTitle,
  }
})
