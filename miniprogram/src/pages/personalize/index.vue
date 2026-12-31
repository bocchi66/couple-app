<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { uploadImage, chooseLocalImages } from '@/api/upload'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import EmojiPickerModal from '@/components/EmojiPickerModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import {
  THEME_PRESETS,
  useThemeStore,
  type AppBackgroundType,
  type AppearanceMode,
  type HeroCardLayout,
} from '@/stores/theme'
import type { MoodOption } from '@/types/api'
import { ensurePageAccess } from '@/utils/guard'
import { DEFAULT_MOOD_OPTIONS, getAllMoodOptions } from '@/utils/mood'

const authStore = useAuthStore()
const themeStore = useThemeStore()
const remoteConfigStore = useRemoteConfigStore()
const { t, applyNavTitle } = useI18n()

const showBgModal = ref(false)
const uploadingBg = ref(false)
const choosingAppBg = ref(false)

const appBgOptions = computed<Array<{ key: AppBackgroundType; label: string }>>(() => [
  { key: 'none', label: t('pers.appBgNone') },
  { key: 'grid', label: t('pers.appBgGrid') },
  { key: 'dot', label: t('pers.appBgDot') },
  { key: 'custom_image', label: t('pers.appBgCustom') },
])

const showTitleModal = ref(false)
const titleInput = ref('')
const savingTitle = ref(false)

// 自定义心情选项编辑
const showMoodEditor = ref(false)
const draftMoods = ref<MoodOption[]>([])
const editingMoodIndex = ref(-1)
const newMoodEmoji = ref('😍')
const newMoodLabel = ref('')
const showMoodEmojiPicker = ref(false)
const savingCustomMoods = ref(false)

// 自定义日记 Tag 编辑
const DEFAULT_DIARY_MOODS = ['开心', '甜蜜', '平静', '充实', '想你', '疲惫']
const DEFAULT_DIARY_WEATHERS = ['晴', '多云', '阴', '小雨', '大雨', '雪', '微风']
const showDiaryTagEditor = ref(false)
const draftDiaryMoods = ref<string[]>([])
const draftDiaryWeathers = ref<string[]>([])
const newDiaryMoodTag = ref('')
const newDiaryWeatherTag = ref('')
const savingDiaryTags = ref(false)

const appearanceOptions = computed<Array<{ key: AppearanceMode; label: string }>>(() => [
  { key: 'system', label: t('pers.modeSystem') },
  { key: 'light', label: t('pers.modeLight') },
  { key: 'dark', label: t('pers.modeDark') },
])

const heroLayoutOptions = computed<Array<{ key: HeroCardLayout; label: string }>>(() => [
  { key: 'classic', label: t('pers.heroLayoutClassic') },
  { key: 'poster_stats', label: t('pers.heroLayoutPoster') },
  { key: 'editorial', label: t('pers.heroLayoutEditorial') },
  { key: 'compact', label: t('pers.heroLayoutCompact') },
])

const bgSummary = computed(() => {
  const layoutLabel =
    heroLayoutOptions.value.find((o) => o.key === themeStore.heroCardLayout)?.label ||
    t('pers.heroLayoutClassic')
  const bgPart = !themeStore.heroBgUrl
    ? t('pers.heroBgDefault')
    : `${t('pers.heroBgCustom')} · ${themeStore.heroBgBlur ? t('pers.heroBgBlurred') : t('pers.heroBgClear')}`
  return `${layoutLabel} · ${bgPart}`
})

const currentHomeTitle = computed(() => authStore.couple?.home_title || '我们俩')

const moodSummary = computed(() => {
  const opts = getAllMoodOptions(authStore.couple?.custom_moods)
  const preview = opts
    .slice(0, 8)
    .map((m) => `${m.emoji}${m.label}`)
    .join(' ')
  return `当前 ${opts.length} 个：${preview}`
})

const diaryTagSummary = computed(() => {
  const moodCount = authStore.couple?.diary_mood_tags?.length || 6
  const weatherCount = authStore.couple?.diary_weather_tags?.length || 7
  return `心情 ${moodCount} 个 · 天气 ${weatherCount} 个`
})

onShow(() => {
  applyNavTitle('nav.personalize')
  ensurePageAccess({ allowUnpaired: true })
})

function handleChooseBg() {
  if (uploadingBg.value) return
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      const filePath = res.tempFilePaths?.[0]
      if (!filePath) return
      uploadingBg.value = true
      try {
        const uploaded = await uploadImage(filePath)
        themeStore.setHeroBgUrl(uploaded.publicUrl)
        uni.showToast({ title: '背景图已更新', icon: 'success' })
      } catch {
        themeStore.setHeroBgUrl(filePath)
        uni.showToast({ title: '已应用本地背景图', icon: 'none' })
      } finally {
        uploadingBg.value = false
      }
    },
  })
}

function onBlurSwitchChange(e: unknown) {
  const detail = (e as { detail?: { value?: boolean } })?.detail
  themeStore.setHeroBgBlur(Boolean(detail?.value))
}

function onSelectAppBgType(type: AppBackgroundType) {
  if (type === 'custom_image' && !themeStore.appBackground.customImagePath) {
    handleChooseAppBgImage()
    return
  }
  themeStore.setAppBackgroundType(type)
}

async function handleChooseAppBgImage() {
  if (choosingAppBg.value) return
  choosingAppBg.value = true
  try {
    const paths = await chooseLocalImages({ count: 1, sizeType: ['compressed'] })
    const tempPath = paths[0]
    if (!tempPath) return
    const fs = uni.getFileSystemManager()
    const prevPath = themeStore.appBackground.customImagePath
    const savedPath = await new Promise<string>((resolve) => {
      fs.saveFile({
        tempFilePath: tempPath,
        success: (res) => resolve(res.savedFilePath || tempPath),
        fail: () => resolve(tempPath),
      })
    })
    if (prevPath && prevPath !== savedPath) {
      fs.removeSavedFile({ filePath: prevPath, fail: () => {} })
    }
    themeStore.setAppBackgroundCustomImage(savedPath)
    uni.showToast({ title: t('pers.appBgApplied'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    choosingAppBg.value = false
  }
}

function onAppBgScrimChange(e: unknown) {
  const val = Number((e as { detail?: { value?: number } })?.detail?.value ?? 35)
  themeStore.setAppBackgroundScrim(val / 100)
}

function onLiquidGlassToggle(e: unknown) {
  const checked = Boolean((e as { detail?: { value?: boolean } })?.detail?.value)
  themeStore.setLiquidGlassEnabled(checked)
}

function onHeroCardGlassToggle(e: unknown) {
  const checked = Boolean((e as { detail?: { value?: boolean } })?.detail?.value)
  themeStore.setHeroCardGlass(checked)
}

function onLiquidGlassBlurChange(e: unknown) {
  const val = Number((e as { detail?: { value?: number } })?.detail?.value ?? 14)
  themeStore.setLiquidGlassBlur(val)
}

function onLiquidGlassOpacityChange(e: unknown) {
  const val = Number((e as { detail?: { value?: number } })?.detail?.value ?? 56)
  themeStore.setLiquidGlassOpacity(val / 100)
}

function openTitleModal() {
  if (!authStore.isPaired) {
    uni.showToast({ title: '请先绑定伴侣后再修改双人顶栏文字', icon: 'none' })
    return
  }
  titleInput.value = authStore.couple?.home_title || ''
  showTitleModal.value = true
}

async function handleSaveTitle() {
  if (savingTitle.value) return
  savingTitle.value = true
  try {
    await authStore.updateHomeTitle(titleInput.value.trim())
    showTitleModal.value = false
    uni.showToast({ title: '顶栏文字已更新', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingTitle.value = false
  }
}

function onModuleToggle(key: (typeof themeStore.homeModules)[number]['key'], e: unknown) {
  const detail = (e as { detail?: { value?: boolean } })?.detail
  themeStore.toggleHomeModule(key, Boolean(detail?.value))
}

function openMoodEditor() {
  if (!authStore.isPaired) {
    uni.showToast({ title: '请先绑定伴侣后再编辑双人标签', icon: 'none' })
    return
  }
  draftMoods.value = getAllMoodOptions(authStore.couple?.custom_moods).map((m) => ({ ...m }))
  editingMoodIndex.value = -1
  newMoodEmoji.value = '😍'
  newMoodLabel.value = ''
  showMoodEditor.value = true
}

function selectMoodForEdit(idx: number) {
  if (editingMoodIndex.value === idx) {
    editingMoodIndex.value = -1
    newMoodEmoji.value = '😍'
    newMoodLabel.value = ''
    return
  }
  const target = draftMoods.value[idx]
  if (!target) return
  editingMoodIndex.value = idx
  newMoodEmoji.value = target.emoji || '💗'
  newMoodLabel.value = target.label
}

function addMoodOption() {
  const label = newMoodLabel.value.trim().slice(0, 12)
  if (!label) {
    uni.showToast({ title: '请输入心情名称', icon: 'none' })
    return
  }
  if (editingMoodIndex.value >= 0 && editingMoodIndex.value < draftMoods.value.length) {
    const next = draftMoods.value.slice()
    const current = next[editingMoodIndex.value]
    next[editingMoodIndex.value] = {
      key: current.key,
      emoji: newMoodEmoji.value || current.emoji || '💗',
      label,
    }
    draftMoods.value = next
    editingMoodIndex.value = -1
    newMoodEmoji.value = '😍'
    newMoodLabel.value = ''
    return
  }
  if (draftMoods.value.length >= 8) {
    uni.showToast({ title: '最多保留 8 个心情选项，请先删除一个再添加', icon: 'none' })
    return
  }
  draftMoods.value = [
    ...draftMoods.value,
    {
      key: `custom_${Date.now()}`,
      emoji: newMoodEmoji.value || '💗',
      label,
    },
  ]
  newMoodLabel.value = ''
}

function removeMoodOption(idx: number) {
  if (draftMoods.value.length <= 1) {
    uni.showToast({ title: '至少保留 1 个心情选项', icon: 'none' })
    return
  }
  if (editingMoodIndex.value === idx) {
    editingMoodIndex.value = -1
    newMoodEmoji.value = '😍'
    newMoodLabel.value = ''
  } else if (editingMoodIndex.value > idx) {
    editingMoodIndex.value -= 1
  }
  draftMoods.value = draftMoods.value.filter((_, i) => i !== idx)
}

function resetMoodOptions() {
  editingMoodIndex.value = -1
  newMoodEmoji.value = '😍'
  newMoodLabel.value = ''
  draftMoods.value = DEFAULT_MOOD_OPTIONS.map((m) => ({ ...m }))
}

async function saveMoodOptions() {
  if (savingCustomMoods.value) return
  savingCustomMoods.value = true
  try {
    await authStore.updateCustomTags({ custom_moods: draftMoods.value })
    showMoodEditor.value = false
    uni.showToast({ title: '心情选项已同步', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingCustomMoods.value = false
  }
}

function openDiaryTagEditor() {
  if (!authStore.isPaired) {
    uni.showToast({ title: '请先绑定伴侣后再编辑双人标签', icon: 'none' })
    return
  }
  const cm = authStore.couple?.diary_mood_tags
  const cw = authStore.couple?.diary_weather_tags
  draftDiaryMoods.value = Array.isArray(cm) && cm.length > 0 ? [...cm] : [...DEFAULT_DIARY_MOODS]
  draftDiaryWeathers.value = Array.isArray(cw) && cw.length > 0 ? [...cw] : [...DEFAULT_DIARY_WEATHERS]
  newDiaryMoodTag.value = ''
  newDiaryWeatherTag.value = ''
  showDiaryTagEditor.value = true
}

function addDiaryTag(kind: 'mood' | 'weather') {
  if (kind === 'mood') {
    const val = newDiaryMoodTag.value.trim().slice(0, 12)
    if (!val) return
    if (draftDiaryMoods.value.includes(val)) {
      uni.showToast({ title: '该标签已存在', icon: 'none' })
      return
    }
    if (draftDiaryMoods.value.length >= 16) {
      uni.showToast({ title: '最多 16 个心情 Tag', icon: 'none' })
      return
    }
    draftDiaryMoods.value = [...draftDiaryMoods.value, val]
    newDiaryMoodTag.value = ''
  } else {
    const val = newDiaryWeatherTag.value.trim().slice(0, 12)
    if (!val) return
    if (draftDiaryWeathers.value.includes(val)) {
      uni.showToast({ title: '该标签已存在', icon: 'none' })
      return
    }
    if (draftDiaryWeathers.value.length >= 16) {
      uni.showToast({ title: '最多 16 个天气 Tag', icon: 'none' })
      return
    }
    draftDiaryWeathers.value = [...draftDiaryWeathers.value, val]
    newDiaryWeatherTag.value = ''
  }
}

function removeDiaryTag(kind: 'mood' | 'weather', idx: number) {
  if (kind === 'mood') {
    if (draftDiaryMoods.value.length <= 1) return
    draftDiaryMoods.value = draftDiaryMoods.value.filter((_, i) => i !== idx)
  } else {
    if (draftDiaryWeathers.value.length <= 1) return
    draftDiaryWeathers.value = draftDiaryWeathers.value.filter((_, i) => i !== idx)
  }
}

function resetDiaryTags() {
  draftDiaryMoods.value = [...DEFAULT_DIARY_MOODS]
  draftDiaryWeathers.value = [...DEFAULT_DIARY_WEATHERS]
}

async function saveDiaryTags() {
  if (savingDiaryTags.value) return
  savingDiaryTags.value = true
  try {
    await authStore.updateCustomTags({
      diary_mood_tags: draftDiaryMoods.value,
      diary_weather_tags: draftDiaryWeathers.value,
    })
    showDiaryTagEditor.value = false
    uni.showToast({ title: '日记标签已同步', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingDiaryTags.value = false
  }
}
</script>

<template>
  <view
    class="er-page personalize-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <!-- 1. 外观与视觉 -->
    <view class="group-header">
      <text class="group-title">{{ t('pers.themeTitle') }}</text>
    </view>

    <view class="er-card group-card">
      <view class="theme-block">
        <text class="row-title">{{ t('pers.modeTitle') }}</text>
        <view class="swatch-row">
          <view
            v-for="item in THEME_PRESETS"
            :key="item.key"
            class="swatch-item"
            @click="themeStore.setPreset(item.key)"
          >
            <view
              class="swatch-circle"
              :class="{ selected: themeStore.preset === item.key }"
              :style="{ backgroundColor: item.primary }"
            >
              <text v-if="themeStore.preset === item.key" class="swatch-check">✓</text>
            </view>
            <text class="swatch-name" :class="{ selected: themeStore.preset === item.key }">
              {{ item.name }}
            </text>
          </view>
        </view>

        <view class="appearance-row">
          <view
            v-for="opt in appearanceOptions"
            :key="opt.key"
            class="appearance-pill"
            :class="{ active: themeStore.appearance === opt.key }"
            @click="themeStore.setAppearance(opt.key)"
          >
            <text class="appearance-text">{{ opt.label }}</text>
          </view>
        </view>
      </view>

      <view class="divider" />

      <view class="nav-row" @click="showBgModal = true">
        <view class="nav-left">
          <text class="row-title">{{ t('pers.heroBgTitle') }}</text>
          <text class="row-sub">{{ bgSummary }}</text>
        </view>
        <text class="chevron">›</text>
      </view>

      <view class="divider" />

      <view class="nav-row" @click="openTitleModal">
        <view class="nav-left">
          <text class="row-title">{{ t('pers.homeTitleSection') }}</text>
          <text class="row-sub">{{ currentHomeTitle }}</text>
        </view>
        <text class="chevron">›</text>
      </view>

      <view class="divider" />

      <!-- 液态玻璃主题 -->
      <view class="theme-block">
        <view class="switch-row">
          <view class="nav-left">
            <text class="row-title">{{ t('pers.liquidGlassTitle') }}</text>
            <text class="row-sub">{{ t('pers.liquidGlassSub') }}</text>
          </view>
          <switch
            :checked="themeStore.liquidGlass.enabled"
            :color="themeStore.activePalette.primaryDark"
            @change="onLiquidGlassToggle"
          />
        </view>
        <view class="switch-row">
          <view class="nav-left">
            <text class="row-title">{{ t('pers.heroGlassTitle') }}</text>
            <text class="row-sub">{{ t('pers.heroGlassSub') }}</text>
          </view>
          <switch
            :checked="themeStore.liquidGlass.heroCardGlass"
            :color="themeStore.activePalette.primaryDark"
            @change="onHeroCardGlassToggle"
          />
        </view>
        <template v-if="themeStore.liquidGlass.enabled">
          <view class="slider-block">
            <view class="slider-head">
              <text class="row-sub">{{ t('pers.glassBlur') }}</text>
              <text class="row-sub">{{ Math.round(themeStore.liquidGlass.blurPx) }}px</text>
            </view>
            <slider
              :value="themeStore.liquidGlass.blurPx"
              :min="0"
              :max="30"
              :step="1"
              :activeColor="themeStore.activePalette.primaryDark"
              @change="onLiquidGlassBlurChange"
            />
          </view>
          <view class="slider-block">
            <view class="slider-head">
              <text class="row-sub">{{ t('pers.glassOpacity') }}</text>
              <text class="row-sub">{{ Math.round(themeStore.liquidGlass.surfaceOpacity * 100) }}%</text>
            </view>
            <slider
              :value="Math.round(themeStore.liquidGlass.surfaceOpacity * 100)"
              :min="20"
              :max="85"
              :step="1"
              :activeColor="themeStore.activePalette.primaryDark"
              @change="onLiquidGlassOpacityChange"
            />
          </view>
        </template>
      </view>

      <view class="divider" />

      <!-- 自定义 APP 全局背景 -->
      <view class="theme-block">
        <view class="nav-left">
          <text class="row-title">{{ t('pers.appBgTitle') }}</text>
          <text class="row-sub">{{ t('pers.appBgSub') }}</text>
        </view>
        <view class="appearance-row">
          <view
            v-for="opt in appBgOptions"
            :key="opt.key"
            class="appearance-pill"
            :class="{ active: themeStore.appBackground.type === opt.key }"
            @click="onSelectAppBgType(opt.key)"
          >
            <text class="appearance-text">{{ opt.label }}</text>
          </view>
        </view>
        <view v-if="themeStore.appBackground.type === 'custom_image'" class="app-bg-actions">
          <wd-button size="small" plain :loading="choosingAppBg" @click="handleChooseAppBgImage">
            {{ t('pers.chooseAppBgImg') }}
          </wd-button>
          <wd-button
            v-if="themeStore.appBackground.customImagePath"
            size="small"
            plain
            @click="themeStore.clearAppBackgroundCustomImage()"
          >
            {{ t('pers.clearBg') }}
          </wd-button>
        </view>
        <view v-if="themeStore.appBackground.type !== 'none'" class="slider-block">
          <view class="slider-head">
            <text class="row-sub">{{ t('pers.appBgScrim') }}</text>
            <text class="row-sub">{{ Math.round(themeStore.appBackground.scrimAlpha * 100) }}%</text>
          </view>
          <slider
            :value="Math.round(themeStore.appBackground.scrimAlpha * 100)"
            :min="0"
            :max="100"
            :step="1"
            :activeColor="themeStore.activePalette.primaryDark"
            @change="onAppBgScrimChange"
          />
        </view>
      </view>
    </view>

    <!-- 2. 首页模块显示与排序 -->
    <view class="group-header">
      <text class="group-title">{{ t('pers.modulesTitle') }}</text>
      <text class="group-action" @click="themeStore.resetHomeModules()">{{ t('pers.resetDefault') }}</text>
    </view>

    <view class="er-card group-card">
      <view class="module-row">
        <view class="module-left">
          <text class="row-title">{{ t('pers.modulesSub') }}</text>
        </view>
      </view>

      <template v-for="(mod, idx) in themeStore.homeModules" :key="mod.key">
        <view class="divider" />
        <view class="module-row">
          <text class="row-title">{{ mod.label }}</text>
          <view class="module-controls">
            <text
              class="sort-arrow"
              :class="{ disabled: idx === 0 }"
              @click="themeStore.moveHomeModule(idx, -1)"
            >
              ↑
            </text>
            <text
              class="sort-arrow"
              :class="{ disabled: idx === themeStore.homeModules.length - 1 }"
              @click="themeStore.moveHomeModule(idx, 1)"
            >
              ↓
            </text>
            <switch
              :checked="mod.visible"
              :color="themeStore.activePreset.primaryDark"
              @change="onModuleToggle(mod.key, $event)"
            />
          </view>
        </view>
      </template>
    </view>

    <!-- 3. 双人自定义标签 -->
    <view class="group-header">
      <text class="group-title">{{ t('pers.tagsTitle') }}</text>
    </view>

    <view class="er-card group-card">
      <view class="nav-row" @click="openMoodEditor">
        <view class="nav-left">
          <text class="row-title">{{ t('pers.moodOptionsTitle') }}</text>
          <text class="row-sub ellipsis">{{ moodSummary }}</text>
        </view>
        <text class="chevron">›</text>
      </view>

      <template v-if="remoteConfigStore.showDiary">
        <view class="divider" />

        <view class="nav-row" @click="openDiaryTagEditor">
          <view class="nav-left">
            <text class="row-title">{{ t('pers.diaryMoodTags') }} / {{ t('pers.diaryWeatherTags') }}</text>
            <text class="row-sub">{{ diaryTagSummary }}</text>
          </view>
          <text class="chevron">›</text>
        </view>
      </template>
    </view>

    <!-- 背景图设置弹窗 -->
    <wd-popup
      v-model="showBgModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ t('pers.heroBgTitle') }}</text>
        <view class="theme-block">
          <text class="row-sub">{{ t('pers.heroLayoutTitle') }}</text>
          <view class="appearance-row" style="flex-wrap: wrap;">
            <view
              v-for="opt in heroLayoutOptions"
              :key="opt.key"
              class="appearance-pill"
              :class="{ active: themeStore.heroCardLayout === opt.key }"
              @click="themeStore.setHeroCardLayout(opt.key)"
            >
              <text class="appearance-text">{{ opt.label }}</text>
            </view>
          </view>
        </view>
        <view class="switch-row">
          <text class="row-title">{{ t('pers.heroBgBlur') }}</text>
          <switch
            :checked="themeStore.heroBgBlur"
            :color="themeStore.activePreset.primaryDark"
            @change="onBlurSwitchChange"
          />
        </view>
        <view class="switch-row">
          <text class="row-title">{{ t('pers.heroGlassTitle') }}</text>
          <switch
            :checked="themeStore.liquidGlass.heroCardGlass"
            :color="themeStore.activePreset.primaryDark"
            @change="onHeroCardGlassToggle"
          />
        </view>
        <wd-button type="primary" block :loading="uploadingBg" @click="handleChooseBg">
          {{ t('pers.chooseBg') }}
        </wd-button>
        <wd-button
          v-if="themeStore.heroBgUrl"
          plain
          block
          @click="themeStore.clearHeroBg()"
        >
          {{ t('pers.clearBg') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 顶栏文字弹窗 -->
    <wd-popup
      v-model="showTitleModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <text class="modal-title">{{ t('pers.homeTitleSection') }}</text>
        <input
          v-model="titleInput"
          class="er-input"
          type="text"
          maxlength="20"
          :placeholder="t('pers.homeTitlePlaceholder')"
        />
        <wd-button type="primary" block :loading="savingTitle" @click="handleSaveTitle">
          {{ t('pers.saveHomeTitle') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 首页心情打卡选项编辑弹窗 -->
    <wd-popup
      v-model="showMoodEditor"
      position="bottom"
      custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 28rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <view class="modal-head-row">
          <text class="modal-title">{{ t('pers.moodOptionsTitle') }} ({{ draftMoods.length }}/8)</text>
          <text class="group-action" @click="resetMoodOptions">{{ t('pers.resetDefault') }}</text>
        </view>

        <view class="tag-chips-wrap">
          <view
            v-for="(m, idx) in draftMoods"
            :key="m.key"
            class="tag-chip-pill"
            :class="{ editing: editingMoodIndex === idx }"
            @click="selectMoodForEdit(idx)"
          >
            <text class="tag-chip-text">{{ m.emoji }} {{ m.label }}</text>
            <text class="tag-chip-del" @click.stop="removeMoodOption(idx)">×</text>
          </view>
        </view>

        <view class="add-mood-row">
          <view class="emoji-pick-mini" @click="showMoodEmojiPicker = true">
            <text class="emoji-mini-char">{{ newMoodEmoji }}</text>
          </view>
          <input
            v-model="newMoodLabel"
            class="er-input title-input"
            type="text"
            maxlength="12"
            :placeholder="t('pers.moodLabelPlaceholder')"
          />
          <wd-button size="small" plain @click="addMoodOption">
            {{ editingMoodIndex >= 0 ? t('common.save') : t('pers.addBtn') }}
          </wd-button>
        </view>

        <wd-button type="primary" block :loading="savingCustomMoods" @click="saveMoodOptions">
          {{ t('pers.saveTags') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 写日记心情与天气 Tag 编辑弹窗 -->
    <wd-popup
      v-model="showDiaryTagEditor"
      position="bottom"
      custom-style="border-top-left-radius: 36rpx; border-top-right-radius: 36rpx; padding: 28rpx 32rpx 44rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="modal-wrap" :style="themeStore.themeStyleVars">
        <view class="modal-head-row">
          <text class="modal-title">{{ t('pers.tagsTitle') }}</text>
          <text class="group-action" @click="resetDiaryTags">{{ t('pers.resetDefault') }}</text>
        </view>

        <text class="row-sub">{{ t('pers.diaryMoodTags') }} ({{ draftDiaryMoods.length }}/16)</text>
        <view class="tag-chips-wrap">
          <view v-for="(tag, idx) in draftDiaryMoods" :key="tag" class="tag-chip-pill">
            <text class="tag-chip-text">{{ tag }}</text>
            <text class="tag-chip-del" @click="removeDiaryTag('mood', idx)">×</text>
          </view>
        </view>
        <view class="title-row">
          <input v-model="newDiaryMoodTag" class="er-input title-input" type="text" maxlength="12" :placeholder="t('pers.newTagPlaceholder')" />
          <wd-button size="small" plain @click="addDiaryTag('mood')">{{ t('pers.addBtn') }}</wd-button>
        </view>

        <text class="row-sub">{{ t('pers.diaryWeatherTags') }} ({{ draftDiaryWeathers.length }}/16)</text>
        <view class="tag-chips-wrap">
          <view v-for="(tag, idx) in draftDiaryWeathers" :key="tag" class="tag-chip-pill">
            <text class="tag-chip-text">{{ tag }}</text>
            <text class="tag-chip-del" @click="removeDiaryTag('weather', idx)">×</text>
          </view>
        </view>
        <view class="title-row">
          <input v-model="newDiaryWeatherTag" class="er-input title-input" type="text" maxlength="12" :placeholder="t('pers.newTagPlaceholder')" />
          <wd-button size="small" plain @click="addDiaryTag('weather')">{{ t('pers.addBtn') }}</wd-button>
        </view>

        <wd-button type="primary" block :loading="savingDiaryTags" @click="saveDiaryTags">
          {{ t('pers.saveTags') }}
        </wd-button>
      </view>
    </wd-popup>

    <EmojiPickerModal
      v-model="showMoodEmojiPicker"
      :title="t('emoji.defaultTitle')"
      default-category="face"
      @select="(e) => { newMoodEmoji = e }"
    />
  </view>
</template>

<style lang="scss" scoped>
.personalize-page {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  padding-bottom: 60rpx;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12rpx 8rpx 0;
}

.group-title {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--er-text-muted);
}

.group-action {
  font-size: 25rpx;
  color: var(--er-primary-dark);
}

.group-card {
  display: flex;
  flex-direction: column;
  padding: 28rpx 32rpx;
}

.divider {
  height: 1rpx;
  background-color: var(--er-border);
  margin: 24rpx 0;
}

.theme-block {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
}

.row-title {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--er-text);
}

.row-sub {
  font-size: 24rpx;
  color: var(--er-text-muted);

  &.ellipsis {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.swatch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.swatch-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.swatch-circle {
  width: 72rpx;
  height: 72rpx;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 4rpx solid transparent;
  box-sizing: border-box;

  &.selected {
    border-color: var(--er-text);
  }
}

.swatch-check {
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 700;
}

.swatch-name {
  font-size: 23rpx;
  color: var(--er-text-muted);

  &.selected {
    color: var(--er-primary-dark);
    font-weight: 600;
  }
}

.appearance-row {
  display: flex;
  gap: 14rpx;
}

.appearance-pill {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  border-radius: 20rpx;
  border: 1rpx solid var(--er-border);
  background-color: var(--er-surface);

  &.active {
    background-color: var(--er-pill-bg);
    border-color: var(--er-primary);
  }
}

.appearance-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.nav-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.nav-left {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.chevron {
  font-size: 36rpx;
  color: var(--er-text-muted);
}

.module-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.module-left {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.pinned-text {
  font-size: 24rpx;
  color: var(--er-primary-dark);
}

.module-controls {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.sort-arrow {
  font-size: 30rpx;
  padding: 6rpx 10rpx;
  color: var(--er-text);

  &.disabled {
    opacity: 0.28;
  }
}

.modal-wrap {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.modal-title {
  font-size: 34rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.er-input {
  height: 82rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 28rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.modal-head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tag-chips-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.tag-chip-pill {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);

  &.editing {
    border-color: var(--er-primary-dark);
    background-color: var(--er-pill-bg);
  }
}

.tag-chip-text {
  font-size: 24rpx;
  color: var(--er-text);
}

.tag-chip-del {
  font-size: 26rpx;
  color: var(--er-text-muted);
  padding: 0 4rpx;
}

.add-mood-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.emoji-pick-mini {
  width: 82rpx;
  height: 82rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.emoji-mini-char {
  font-size: 40rpx;
}

.slider-block {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.slider-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.app-bg-actions {
  display: flex;
  align-items: center;
  gap: 16rpx;
}
</style>
