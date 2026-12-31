import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export type ThemePresetKey =
  | 'misty_pink'
  | 'sea_salt'
  | 'sage'
  | 'milk_tea'
  | 'lilac'

export type AppearanceMode = 'system' | 'light' | 'dark'

export type HeroCardLayout = 'classic' | 'poster_stats' | 'editorial' | 'compact'

export type AppBackgroundType = 'none' | 'grid' | 'dot' | 'custom_image'

export interface AppBackgroundStyle {
  type: AppBackgroundType
  customImagePath: string
  scrimAlpha: number
}

export interface LiquidGlassStyle {
  enabled: boolean
  heroCardGlass: boolean
  blurPx: number
  surfaceOpacity: number
}

export type HomeModuleKey =
  | 'today_mood'
  | 'mood_calendar'
  | 'anniversaries'
  | 'recent_activity'

export interface HomeModuleConfig {
  key: HomeModuleKey
  label: string
  visible: boolean
}

export interface ThemePreset {
  key: ThemePresetKey
  name: string
  primary: string
  primaryDark: string
  bg: string
  surface: string
  text: string
  textMuted: string
  border: string
  pillBg: string
}

export const THEME_PRESETS: ThemePreset[] = [
  {
    key: 'misty_pink',
    name: '雾粉',
    primary: '#E8A0A8',
    primaryDark: '#B5666E',
    bg: '#FFF8F6',
    surface: '#FFFFFF',
    text: '#3D2C2E',
    textMuted: '#8C7477',
    border: '#F2E2E4',
    pillBg: 'rgba(232, 160, 168, 0.16)',
  },
  {
    key: 'sea_salt',
    name: '海盐',
    primary: '#7DA6C8',
    primaryDark: '#4A7499',
    bg: '#F5F9FC',
    surface: '#FFFFFF',
    text: '#263440',
    textMuted: '#728494',
    border: '#E1EAF2',
    pillBg: 'rgba(125, 166, 200, 0.18)',
  },
  {
    key: 'sage',
    name: '鼠尾草',
    primary: '#7B9A84',
    primaryDark: '#5B7562',
    bg: '#F7F8F5',
    surface: '#FFFFFF',
    text: '#2B352D',
    textMuted: '#7B857D',
    border: '#E3E8E2',
    pillBg: 'rgba(123, 154, 132, 0.18)',
  },
  {
    key: 'milk_tea',
    name: '奶茶',
    primary: '#C9A68B',
    primaryDark: '#997256',
    bg: '#FAF7F4',
    surface: '#FFFFFF',
    text: '#3B2F27',
    textMuted: '#8C7B6F',
    border: '#EFE5DC',
    pillBg: 'rgba(201, 166, 139, 0.18)',
  },
  {
    key: 'lilac',
    name: '丁香',
    primary: '#B69FD8',
    primaryDark: '#7C62A8',
    bg: '#FBF8FF',
    surface: '#FFFFFF',
    text: '#32293F',
    textMuted: '#827794',
    border: '#EAE2F5',
    pillBg: 'rgba(182, 159, 216, 0.18)',
  },
]

export const DEFAULT_HOME_MODULES: HomeModuleConfig[] = [
  { key: 'today_mood', label: '今日心情', visible: true },
  { key: 'mood_calendar', label: '心情日历', visible: true },
  { key: 'anniversaries', label: '纪念日', visible: true },
  { key: 'recent_activity', label: '最近动态', visible: true },
]

const THEME_STORAGE_KEY = 'er_theme_prefs'

interface StoredThemePrefs {
  preset?: ThemePresetKey
  appearance?: AppearanceMode
  heroCardLayout?: HeroCardLayout
  heroBgUrl?: string
  heroBgBlur?: boolean
  homeModules?: HomeModuleConfig[]
  appBackground?: Partial<AppBackgroundStyle>
  liquidGlass?: Partial<LiquidGlassStyle>
}

const DEFAULT_APP_BG: AppBackgroundStyle = {
  type: 'none',
  customImagePath: '',
  scrimAlpha: 0.35,
}

const DEFAULT_LIQUID_GLASS: LiquidGlassStyle = {
  enabled: false,
  heroCardGlass: false,
  blurPx: 14,
  surfaceOpacity: 0.56,
}

function loadPrefs(): StoredThemePrefs {
  try {
    const raw = uni.getStorageSync(THEME_STORAGE_KEY)
    if (!raw) return {}
    return typeof raw === 'string' ? (JSON.parse(raw) as StoredThemePrefs) : (raw as StoredThemePrefs)
  } catch {
    return {}
  }
}

function normalizeModules(raw?: HomeModuleConfig[]): HomeModuleConfig[] {
  if (!Array.isArray(raw) || raw.length === 0) {
    return DEFAULT_HOME_MODULES.map((m) => ({ ...m }))
  }
  const map = new Map<HomeModuleKey, HomeModuleConfig>()
  for (const item of raw) {
    if (item && item.key) {
      const def = DEFAULT_HOME_MODULES.find((d) => d.key === item.key)
      if (def) {
        map.set(item.key, {
          key: def.key,
          label: def.label,
          visible: item.visible !== false,
        })
      }
    }
  }
  for (const def of DEFAULT_HOME_MODULES) {
    if (!map.has(def.key)) {
      map.set(def.key, { ...def })
    }
  }
  return Array.from(map.values())
}

function isSystemDark(): boolean {
  try {
    const info = uni.getSystemInfoSync() as { theme?: string }
    return info.theme === 'dark'
  } catch {
    return false
  }
}

export const useThemeStore = defineStore('theme', () => {
  const initial = loadPrefs()
  const preset = ref<ThemePresetKey>(
    THEME_PRESETS.some((p) => p.key === initial.preset) ? initial.preset! : 'misty_pink'
  )
  const appearance = ref<AppearanceMode>(initial.appearance || 'system')
  const systemDark = ref<boolean>(isSystemDark())
  const heroCardLayout = ref<HeroCardLayout>(
    initial.heroCardLayout === 'poster_stats' ||
      initial.heroCardLayout === 'editorial' ||
      initial.heroCardLayout === 'compact'
      ? initial.heroCardLayout
      : 'classic'
  )
  const heroBgUrl = ref<string>(initial.heroBgUrl || '')
  const heroBgBlur = ref<boolean>(initial.heroBgBlur !== false)
  const homeModules = ref<HomeModuleConfig[]>(normalizeModules(initial.homeModules))
  const appBackground = ref<AppBackgroundStyle>({
    type:
      initial.appBackground?.type === 'grid' ||
      initial.appBackground?.type === 'dot' ||
      initial.appBackground?.type === 'custom_image'
        ? initial.appBackground.type
        : DEFAULT_APP_BG.type,
    customImagePath: initial.appBackground?.customImagePath || '',
    scrimAlpha:
      typeof initial.appBackground?.scrimAlpha === 'number'
        ? Math.min(1, Math.max(0, initial.appBackground.scrimAlpha))
        : DEFAULT_APP_BG.scrimAlpha,
  })
  const liquidGlass = ref<LiquidGlassStyle>({
    enabled: Boolean(initial.liquidGlass?.enabled),
    heroCardGlass: Boolean(initial.liquidGlass?.heroCardGlass),
    blurPx:
      typeof initial.liquidGlass?.blurPx === 'number'
        ? Math.min(30, Math.max(0, initial.liquidGlass.blurPx))
        : DEFAULT_LIQUID_GLASS.blurPx,
    surfaceOpacity:
      typeof initial.liquidGlass?.surfaceOpacity === 'number'
        ? Math.min(0.88, Math.max(0.18, initial.liquidGlass.surfaceOpacity))
        : DEFAULT_LIQUID_GLASS.surfaceOpacity,
  })

  const activePreset = computed(
    () => THEME_PRESETS.find((p) => p.key === preset.value) || THEME_PRESETS[0]
  )

  const isDark = computed(() => {
    if (appearance.value === 'dark') return true
    if (appearance.value === 'light') return false
    return systemDark.value
  })

  const activePalette = computed(() => {
    const p = activePreset.value
    const dark = isDark.value
    return {
      primary: p.primary,
      primaryDark: dark ? p.primary : p.primaryDark,
      bg: dark ? '#1E181A' : p.bg,
      surface: dark ? '#2B2225' : p.surface,
      text: dark ? '#F5ECEF' : p.text,
      textMuted: dark ? '#B6A4AA' : p.textMuted,
      border: dark ? '#3F3236' : p.border,
      pillBg: p.pillBg,
    }
  })

  const themeStyleVars = computed(() => {
    const c = activePalette.value
    const dark = isDark.value
    const glassAlpha = liquidGlass.value.surfaceOpacity
    const glassSurface = dark
      ? `rgba(43, 34, 37, ${glassAlpha})`
      : `rgba(255, 255, 255, ${glassAlpha})`
    const glassBorder = dark ? 'rgba(255, 255, 255, 0.22)' : 'rgba(255, 255, 255, 0.78)'
    const glassShadow = dark
      ? '0 12rpx 36rpx rgba(0, 0, 0, 0.32)'
      : '0 12rpx 36rpx rgba(31, 20, 24, 0.08)'
    return [
      `--er-primary:${c.primary}`,
      `--er-primary-dark:${c.primaryDark}`,
      `--er-bg:${c.bg}`,
      `--er-surface:${c.surface}`,
      `--er-text:${c.text}`,
      `--er-text-muted:${c.textMuted}`,
      `--er-border:${c.border}`,
      `--er-pill-bg:${c.pillBg}`,
      `--er-glass-blur:${liquidGlass.value.blurPx}px`,
      `--er-glass-surface:${glassSurface}`,
      `--er-glass-border:${glassBorder}`,
      `--er-glass-shadow:${glassShadow}`,
      `--wot-color-theme:${c.primaryDark}`,
      `--wot-button-primary-bg-color:${c.primaryDark}`,
      `--wot-button-primary-color:#ffffff`,
    ].join(';')
  })

  function applyNativeChrome() {
    const c = activePalette.value
    const dark = isDark.value

    uni.setNavigationBarColor({
      frontColor: dark ? '#ffffff' : '#000000',
      backgroundColor: c.bg,
      fail: () => {},
    })

    uni.setBackgroundColor({
      backgroundColor: c.bg,
      backgroundColorTop: c.bg,
      backgroundColorBottom: c.bg,
      fail: () => {},
    })

    uni.setTabBarStyle({
      color: c.textMuted,
      selectedColor: c.primaryDark,
      backgroundColor: c.surface,
      borderStyle: dark ? 'black' : 'white',
      fail: () => {},
    })
  }

  function persist() {
    uni.setStorageSync(
      THEME_STORAGE_KEY,
      JSON.stringify({
        preset: preset.value,
        appearance: appearance.value,
        heroCardLayout: heroCardLayout.value,
        heroBgUrl: heroBgUrl.value,
        heroBgBlur: heroBgBlur.value,
        homeModules: homeModules.value,
        appBackground: appBackground.value,
        liquidGlass: liquidGlass.value,
      })
    )
  }

  function setPreset(nextPreset: ThemePresetKey) {
    preset.value = nextPreset
    persist()
    applyNativeChrome()
  }

  function setAppearance(mode: AppearanceMode) {
    appearance.value = mode
    persist()
    applyNativeChrome()
  }

  function setSystemDark(dark: boolean) {
    systemDark.value = dark
    if (appearance.value === 'system') {
      applyNativeChrome()
    }
  }

  function setHeroCardLayout(layout: HeroCardLayout) {
    heroCardLayout.value = layout
    persist()
  }

  function setHeroBgUrl(url: string) {
    heroBgUrl.value = url
    persist()
  }

  function setHeroBgBlur(blur: boolean) {
    heroBgBlur.value = blur
    persist()
  }

  function clearHeroBg() {
    heroBgUrl.value = ''
    persist()
  }

  function moveHomeModule(index: number, delta: -1 | 1) {
    const target = index + delta
    if (target < 0 || target >= homeModules.value.length) return
    const next = homeModules.value.slice()
    const temp = next[index]
    next[index] = next[target]
    next[target] = temp
    homeModules.value = next
    persist()
  }

  function toggleHomeModule(key: HomeModuleKey, visible: boolean) {
    homeModules.value = homeModules.value.map((m) =>
      m.key === key ? { ...m, visible } : m
    )
    persist()
  }

  function resetHomeModules() {
    homeModules.value = DEFAULT_HOME_MODULES.map((m) => ({ ...m }))
    persist()
  }

  function setAppBackgroundType(type: AppBackgroundType) {
    appBackground.value = { ...appBackground.value, type }
    persist()
  }

  function setAppBackgroundCustomImage(customImagePath: string) {
    appBackground.value = {
      ...appBackground.value,
      type: 'custom_image',
      customImagePath,
    }
    persist()
  }

  function setAppBackgroundScrim(scrimAlpha: number) {
    appBackground.value = {
      ...appBackground.value,
      scrimAlpha: Math.min(1, Math.max(0, scrimAlpha)),
    }
    persist()
  }

  function clearAppBackgroundCustomImage() {
    appBackground.value = {
      ...appBackground.value,
      type: 'none',
      customImagePath: '',
    }
    persist()
  }

  function setLiquidGlassEnabled(enabled: boolean) {
    liquidGlass.value = { ...liquidGlass.value, enabled }
    persist()
  }

  function setHeroCardGlass(heroCardGlass: boolean) {
    liquidGlass.value = { ...liquidGlass.value, heroCardGlass }
    persist()
  }

  function setLiquidGlassBlur(blurPx: number) {
    liquidGlass.value = {
      ...liquidGlass.value,
      blurPx: Math.min(30, Math.max(0, blurPx)),
    }
    persist()
  }

  function setLiquidGlassOpacity(surfaceOpacity: number) {
    liquidGlass.value = {
      ...liquidGlass.value,
      surfaceOpacity: Math.min(0.88, Math.max(0.18, surfaceOpacity)),
    }
    persist()
  }

  return {
    preset,
    appearance,
    heroCardLayout,
    heroBgUrl,
    heroBgBlur,
    homeModules,
    appBackground,
    liquidGlass,
    activePreset,
    activePalette,
    isDark,
    themeStyleVars,
    applyNativeChrome,
    setPreset,
    setAppearance,
    setSystemDark,
    setHeroCardLayout,
    setHeroBgUrl,
    setHeroBgBlur,
    clearHeroBg,
    moveHomeModule,
    toggleHomeModule,
    resetHomeModules,
    setAppBackgroundType,
    setAppBackgroundCustomImage,
    setAppBackgroundScrim,
    clearAppBackgroundCustomImage,
    setLiquidGlassEnabled,
    setHeroCardGlass,
    setLiquidGlassBlur,
    setLiquidGlassOpacity,
  }
})
