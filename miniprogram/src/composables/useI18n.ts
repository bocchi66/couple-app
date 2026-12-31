import { computed } from 'vue'
import { LOCALE_OPTIONS, type Locale } from '@/i18n/types'
import { useI18nStore } from '@/stores/i18n'

export function useI18n() {
  const store = useI18nStore()

  const locale = computed(() => store.locale)
  const currentLocaleLabel = computed(() => store.currentOption.label)
  const currentLocaleShortLabel = computed(() => store.currentOption.shortLabel)

  return {
    t: store.t,
    locale,
    localeOptions: LOCALE_OPTIONS,
    currentLocaleLabel,
    currentLocaleShortLabel,
    setLocale: (next: Locale) => store.setLocale(next),
    applyTabBarLocale: store.applyTabBarLocale,
    applyNavTitle: store.applyNavTitle,
  }
}
