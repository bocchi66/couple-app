<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  changePasswordWithCode,
  getWechatConfig,
  importBackup,
  sendEmailCode,
} from '@/api/auth'
import { uploadImage } from '@/api/upload'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import BindEmailModal from '@/components/BindEmailModal.vue'
import CustomTabBar from '@/components/CustomTabBar.vue'
import LanguagePickerModal from '@/components/LanguagePickerModal.vue'
import LegalAgreementModal from '@/components/LegalAgreementModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import { resolveAvatarUrl } from '@/utils/avatar'
import {
  exportBackupToFile,
  parseBackupFile,
  prepareZipImportPayload,
  shareLocalBackupFile,
  type ExportBackupResult,
} from '@/utils/backupZip'
import { ensurePageAccess } from '@/utils/guard'

const authStore = useAuthStore()
const remoteConfigStore = useRemoteConfigStore()
const themeStore = useThemeStore()
const { t, currentLocaleLabel, applyNavTitle } = useI18n()

const showBindEmailModal = ref(false)
const showEditProfileModal = ref(false)
const editNickname = ref('')
const editBirthday = ref('')
const editBirthdayLunar = ref(false)
const savingProfile = ref(false)
const uploadingAvatar = ref(false)
const unbinding = ref(false)
const unbindingWechat = ref(false)

const myAvatarUrl = computed(() => resolveAvatarUrl(authStore.user))
const botAvatarUrl = computed(() => resolveAvatarUrl(authStore.partner))

const showBotModal = ref(false)
const editBotNickname = ref('')
const savingBot = ref(false)
const uploadingBotAvatar = ref(false)

function handleUploadAvatar() {
  if (uploadingAvatar.value) return
  if (!authStore.isPaired) {
    uni.showToast({ title: '请先绑定伴侣后再上传头像', icon: 'none' })
    return
  }
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      const filePath = res.tempFilePaths?.[0]
      if (!filePath) return
      uploadingAvatar.value = true
      try {
        const uploaded = await uploadImage(filePath)
        await authStore.updateMyProfile({ avatar_key: uploaded.publicUrl })
        uni.showToast({ title: '头像已更新', icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : '上传头像失败'
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        uploadingAvatar.value = false
      }
    },
  })
}

// 修改密码
const showChangePwdModal = ref(false)
const pwdCode = ref('')
const newPwd = ref('')
const newPwdConfirm = ref('')
const sendingPwdCode = ref(false)
const pwdCountdown = ref(0)
const savingPwd = ref(false)
let pwdTimer: ReturnType<typeof setInterval> | null = null

// 数据备份与恢复
const showBackupModal = ref(false)
const backupJsonInput = ref('')
const exportIncludeImages = ref(false)
const backupProgressText = ref('')
const lastExportedBackup = ref<ExportBackupResult | null>(null)
const exportingBackup = ref(false)
const importingBackup = ref(false)

// 赞助二维码与隐私说明
const showSponsorModal = ref(false)
const sponsorTab = ref<'weixin' | 'alipay'>('weixin')
const showPrivacyModal = ref(false)
const showLegalModal = ref(false)
const legalDocType = ref<'terms' | 'privacy'>('privacy')
const showLangModal = ref(false)

function goLoginPage() {
  uni.navigateTo({ url: '/pages/login/index' })
}

function openLegalDoc(docType: 'terms' | 'privacy') {
  legalDocType.value = docType
  showLegalModal.value = true
}

onShow(() => {
  uni.hideTabBar({ animation: false, fail: () => {} })
  applyNavTitle('nav.profile')
  ensurePageAccess({ allowUnpaired: true })
  remoteConfigStore.fetchPublicConfig().catch(() => {})
})

onUnmounted(() => {
  if (pwdTimer) {
    clearInterval(pwdTimer)
    pwdTimer = null
  }
})

function openEditProfile() {
  editNickname.value = authStore.user?.nickname || ''
  editBirthday.value = authStore.user?.birthday || ''
  editBirthdayLunar.value = Boolean(authStore.user?.birthday_lunar)
  showEditProfileModal.value = true
}

function onEditBirthdayChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  editBirthday.value = String(detail?.value || '')
}

function onLunarSwitchChange(e: unknown) {
  const detail = (e as { detail?: { value?: boolean } })?.detail
  editBirthdayLunar.value = Boolean(detail?.value)
}

async function handleSaveProfile() {
  if (savingProfile.value) return
  const nickname = editNickname.value.trim()
  if (!nickname) {
    uni.showToast({ title: '昵称不能为空', icon: 'none' })
    return
  }
  savingProfile.value = true
  try {
    await authStore.updateMyProfile({
      nickname,
      birthday: editBirthday.value,
      birthday_lunar: editBirthdayLunar.value,
    })
    showEditProfileModal.value = false
    uni.showToast({ title: '资料已更新', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '保存失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingProfile.value = false
  }
}

async function onCoupleStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  const dateStr = String(detail?.value || '').trim()
  if (!dateStr) return
  try {
    await authStore.updateStartDate(dateStr)
    uni.showToast({ title: t('profile.startUpdated'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('home.startDateFail')
    uni.showToast({ title: message, icon: 'none' })
  }
}

function confirmUnbind() {
  if (unbinding.value) return
  const botTip = authStore.isBotPartner ? t('profile.unbindBotTip') : ''
  uni.showModal({
    title: t('profile.unbindTitle'),
    content: `${t('profile.unbindContent')}${botTip}`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      unbinding.value = true
      try {
        await authStore.unbindCurrentCouple()
      } catch (err) {
        const message = err instanceof Error ? err.message : t('profile.unbindFail')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        unbinding.value = false
      }
    },
  })
}

function confirmUnbindWechat() {
  if (unbindingWechat.value) return
  uni.showModal({
    title: t('profile.unbindWxModalTitle'),
    content: t('profile.unbindWxModalContent'),
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      unbindingWechat.value = true
      try {
        await authStore.unbindWechatAccount()
        uni.showToast({ title: t('profile.unbindWxSuccess'), icon: 'success' })
        setTimeout(() => {
          authStore.logout()
        }, 600)
      } catch (err) {
        const message = err instanceof Error ? err.message : t('profile.unbindWxFail')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        unbindingWechat.value = false
      }
    },
  })
}

function openBotModal() {
  editBotNickname.value = authStore.partner?.nickname || ''
  showBotModal.value = true
}

function handleUploadBotAvatar() {
  if (uploadingBotAvatar.value) return
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      const filePath = res.tempFilePaths?.[0]
      if (!filePath) return
      uploadingBotAvatar.value = true
      try {
        const uploaded = await uploadImage(filePath)
        await authStore.updateBotProfile({ avatar_key: uploaded.publicUrl })
        uni.showToast({ title: t('profile.botAvatarUpdated'), icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : t('profile.avatarFail')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        uploadingBotAvatar.value = false
      }
    },
  })
}

function copyBotEmail() {
  const email = authStore.partner?.email
  if (!email) return
  uni.setClipboardData({
    data: email,
    success: () => {
      uni.showToast({ title: t('profile.botEmailCopied'), icon: 'none', duration: 2400 })
    },
  })
}

async function handleSaveBotProfile() {
  if (savingBot.value) return
  const nickname = editBotNickname.value.trim()
  if (!nickname) {
    uni.showToast({ title: t('profile.nickRequired'), icon: 'none' })
    return
  }
  savingBot.value = true
  try {
    await authStore.updateBotProfile({ nickname })
    showBotModal.value = false
    uni.showToast({ title: t('profile.botUpdated'), icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.saveFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingBot.value = false
  }
}

function goPairing() {
  uni.reLaunch({ url: '/pages/pairing/index' })
}

function goPersonalize() {
  uni.navigateTo({ url: '/pages/personalize/index' })
}

function goAlbum() {
  if (!authStore.isPaired) {
    uni.showToast({ title: '绑定伴侣后即可查看双人相册', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/album/index' })
}

async function handleSubscribeReminders() {
  try {
    const cfg = await getWechatConfig()
    const tmplIds = [cfg.subscribe_templates?.todo, cfg.subscribe_templates?.anniversary].filter(Boolean)
    if (tmplIds.length === 0) {
      uni.showToast({ title: '服务端尚未配置订阅模板', icon: 'none' })
      return
    }
    if (typeof uni.requestSubscribeMessage !== 'function') {
      uni.showToast({ title: '当前环境不支持微信订阅消息', icon: 'none' })
      return
    }
    uni.requestSubscribeMessage({
      tmplIds,
      success: () => {
        uni.showToast({ title: '已更新订阅提醒授权', icon: 'success' })
      },
      fail: () => {
        uni.showToast({ title: '未完成订阅授权', icon: 'none' })
      },
    })
  } catch (err) {
    const message = err instanceof Error ? err.message : '获取订阅配置失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function openChangePassword() {
  if (authStore.isWxPlaceholderEmail) {
    uni.showToast({ title: '请先绑定正式邮箱后再修改密码', icon: 'none' })
    showBindEmailModal.value = true
    return
  }
  pwdCode.value = ''
  newPwd.value = ''
  newPwdConfirm.value = ''
  showChangePwdModal.value = true
}

function startPwdCountdown() {
  if (pwdTimer) clearInterval(pwdTimer)
  pwdCountdown.value = 60
  pwdTimer = setInterval(() => {
    pwdCountdown.value -= 1
    if (pwdCountdown.value <= 0 && pwdTimer) {
      clearInterval(pwdTimer)
      pwdTimer = null
    }
  }, 1000)
}

async function handleSendPwdCode() {
  if (sendingPwdCode.value || pwdCountdown.value > 0) return
  sendingPwdCode.value = true
  try {
    const res = await sendEmailCode('change_password')
    uni.showToast({ title: res.message || '验证码已发送至邮箱', icon: 'none' })
    startPwdCountdown()
  } catch (err) {
    const message = err instanceof Error ? err.message : '发送验证码失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    sendingPwdCode.value = false
  }
}

async function handleSavePassword() {
  if (savingPwd.value) return
  if (!/^\d{6}$/.test(pwdCode.value.trim())) {
    uni.showToast({ title: '请输入 6 位邮箱验证码', icon: 'none' })
    return
  }
  if (newPwd.value.length < 8) {
    uni.showToast({ title: '新密码长度至少需要 8 位', icon: 'none' })
    return
  }
  if (newPwd.value !== newPwdConfirm.value) {
    uni.showToast({ title: '两次输入的新密码不一致', icon: 'none' })
    return
  }
  savingPwd.value = true
  try {
    const res = await changePasswordWithCode({
      code: pwdCode.value.trim(),
      new_password: newPwd.value,
      new_password_confirm: newPwdConfirm.value,
    })
    if (res.token && authStore.user) {
      authStore.setSession(res.token, authStore.user)
    }
    showChangePwdModal.value = false
    uni.showToast({ title: '密码已修改', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '修改密码失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    savingPwd.value = false
  }
}

function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

async function handleShareLastBackup() {
  const target = lastExportedBackup.value
  if (!target) return
  const res = await shareLocalBackupFile(target.filePath, target.fileName)
  if (!res.ok && !res.cancelled) {
    if (!target.isZip) {
      uni.setClipboardData({
        data: target.jsonStr,
        success: () => {
          uni.showToast({ title: t('profile.backupJsonCopied'), icon: 'success' })
        },
      })
    } else {
      uni.showModal({
        title: t('profile.backupReadyTitle'),
        content: t('profile.backupShareFail', { path: target.filePath }),
        showCancel: false,
        confirmColor: themeStore.activePalette.primaryDark,
      })
    }
  }
}

async function handleExportBackup() {
  if (exportingBackup.value || importingBackup.value) return
  exportingBackup.value = true
  lastExportedBackup.value = null
  backupProgressText.value = exportIncludeImages.value ? t('profile.backupPackaging') : ''
  try {
    const result = await exportBackupToFile({
      includeImages: exportIncludeImages.value,
      onProgress: (cur, total) => {
        backupProgressText.value = t('profile.backupPackingMedia', { cur, total })
      },
    })
    lastExportedBackup.value = result
    if (!result.isZip) {
      backupJsonInput.value = result.jsonStr
    }
    const res = await shareLocalBackupFile(result.filePath, result.fileName)
    if (!res.ok && !res.cancelled) {
      if (!result.isZip) {
        uni.setClipboardData({
          data: result.jsonStr,
          success: () => {
            uni.showToast({ title: t('profile.backupJsonCopied'), icon: 'success' })
          },
        })
      } else {
        uni.showModal({
          title: t('profile.backupZipDone', { count: result.downloadedCount }),
          content: t('profile.backupShareModalMsg', {
            name: result.fileName,
            size: formatFileSize(result.sizeBytes),
          }),
          confirmText: t('profile.backupShareBtn'),
          cancelText: t('common.close'),
          confirmColor: themeStore.activePalette.primaryDark,
          success: (modalRes) => {
            if (modalRes.confirm) {
              handleShareLastBackup()
            }
          },
        })
      }
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    exportingBackup.value = false
    backupProgressText.value = ''
  }
}

async function handleChooseBackupFile() {
  if (importingBackup.value || exportingBackup.value) return
  const wxGlobal = (
    globalThis as {
      wx?: {
        chooseMessageFile?: (opts: {
          count: number
          type: 'file'
          extension?: string[]
          success?: (res: { tempFiles?: Array<{ path?: string; name?: string }> }) => void
          fail?: (err: { errMsg?: string }) => void
        }) => void
      }
    }
  ).wx
  if (typeof wxGlobal?.chooseMessageFile !== 'function') {
    uni.showToast({ title: t('profile.backupChooseUnsupported'), icon: 'none' })
    return
  }

  wxGlobal.chooseMessageFile({
    count: 1,
    type: 'file',
    extension: ['json', 'zip'],
    success: async (res) => {
      const file = res.tempFiles?.[0]
      if (!file?.path) return
      importingBackup.value = true
      backupProgressText.value = t('profile.backupReading')
      try {
        const parsedFile = await parseBackupFile(file.path)
        let payload: Record<string, unknown>
        if (parsedFile.isZip && parsedFile.zipBytes) {
          payload = await prepareZipImportPayload(
            parsedFile.rawJson,
            parsedFile.zipBytes,
            (cur, total) => {
              backupProgressText.value = t('profile.backupUploadingMedia', { cur, total })
            }
          )
        } else {
          payload = JSON.parse(parsedFile.rawJson) as Record<string, unknown>
        }
        const resImport = await importBackup(payload)
        uni.showToast({ title: resImport.message || t('profile.backupImportSuccess'), icon: 'success' })
        showBackupModal.value = false
      } catch (err) {
        const message = err instanceof Error ? err.message : t('common.opFailed')
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        importingBackup.value = false
        backupProgressText.value = ''
      }
    },
  })
}

async function handleImportBackup() {
  if (importingBackup.value || exportingBackup.value) return
  const raw = backupJsonInput.value.trim()
  if (!raw) {
    uni.showToast({ title: t('profile.backupNeedJson'), icon: 'none' })
    return
  }
  let parsed: Record<string, unknown>
  try {
    parsed = JSON.parse(raw) as Record<string, unknown>
  } catch {
    uni.showToast({ title: t('profile.backupInvalidJson'), icon: 'none' })
    return
  }

  importingBackup.value = true
  try {
    const res = await importBackup(parsed)
    uni.showToast({ title: res.message || t('profile.backupImportSuccess'), icon: 'success' })
    showBackupModal.value = false
  } catch (err) {
    const message = err instanceof Error ? err.message : t('common.opFailed')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    importingBackup.value = false
  }
}

function copyGithubUrl() {
  uni.setClipboardData({
    data: 'https://github.com/bocchi66/couple-app',
    success: () => {
      uni.showToast({ title: '已复制 GitHub 地址', icon: 'success' })
    },
  })
}

function handleWeixinSponsorTap() {
  sponsorTab.value = 'weixin'
}

function handleAlipaySponsorTap() {
  sponsorTab.value = 'alipay'
}
</script>

<template>
  <view
    class="er-page profile-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <!-- 未登录访客视图 -->
    <template v-if="!authStore.isLoggedIn">
      <view class="er-card profile-hero-card">
        <view class="profile-avatar">
          <text class="profile-avatar-char">{{ t('common.me') }}</text>
        </view>
        <view class="profile-meta">
          <text class="profile-nickname">{{ t('profile.guestTitle') }}</text>
          <text class="profile-sub">{{ t('profile.guestSub') }}</text>
        </view>
      </view>
      <wd-button type="primary" block @click="goLoginPage">{{ t('profile.guestBtn') }}</wd-button>

      <view class="er-card group-card">
        <view class="menu-row" @click="showLangModal = true">
          <view class="menu-left">
            <text class="entry-title">{{ t('lang.title') }}</text>
            <text class="entry-sub">{{ currentLocaleLabel }}</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>
        <view class="divider" />
        <view class="menu-row" @click="openLegalDoc('terms')">
          <view class="menu-left">
            <text class="entry-title">{{ t('legal.termsTitle') }}</text>
            <text class="entry-sub">{{ t('profile.termsSub') }}</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>
        <view class="divider" />
        <view class="menu-row" @click="openLegalDoc('privacy')">
          <view class="menu-left">
            <text class="entry-title">{{ t('legal.privacyTitle') }}</text>
            <text class="entry-sub">{{ t('profile.privacySub') }}</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>
      </view>
    </template>

    <template v-else>
    <!-- 1. 个人资料卡（对齐 05-0-我的.jpg） -->
    <view class="er-card profile-hero-card">
      <view class="profile-avatar" @click="handleUploadAvatar">
        <image v-if="myAvatarUrl" class="profile-avatar-img" :src="myAvatarUrl" mode="aspectFill" />
        <text v-else class="profile-avatar-char">{{ (authStore.user?.nickname || '我').slice(0, 1) }}</text>
        <view class="avatar-cam-badge">
          <text class="avatar-cam-text">{{ uploadingAvatar ? '…' : '📷' }}</text>
        </view>
      </view>
      <view class="profile-meta">
        <text class="profile-nickname">{{ authStore.user?.nickname || t('profile.noNickname') }}</text>
        <view class="profile-email-row">
          <text class="profile-sub">
            {{ authStore.isWxPlaceholderEmail ? t('profile.wxPlaceholder') : authStore.user?.email }}
          </text>
          <text
            v-if="authStore.isWxPlaceholderEmail"
            class="bind-tag"
            @click="showBindEmailModal = true"
          >
            {{ t('profile.bindTag') }}
          </text>
        </view>
        <text class="profile-sub">
          {{ t('profile.partnerPrefix', { name: authStore.isPaired ? (authStore.partner?.nickname || t('common.ta')) : t('profile.unbound') }) }}
        </text>
      </view>
      <view class="profile-edit-btn" @click="openEditProfile">
        <text class="profile-edit-icon">✎</text>
      </view>
    </view>

    <!-- 1.5 人机伴侣资料卡（仅在绑定人机时展示） -->
    <view
      v-if="authStore.isPaired && authStore.isBotPartner"
      class="er-card bot-hero-card"
      @click="openBotModal"
    >
      <view class="bot-avatar">
        <image v-if="botAvatarUrl" class="profile-avatar-img" :src="botAvatarUrl" mode="aspectFill" />
        <text v-else class="bot-avatar-char">{{ (authStore.partner?.nickname || 'B').slice(0, 1) }}</text>
      </view>
      <view class="profile-meta">
        <view class="bot-name-row">
          <text class="bot-nickname">{{ authStore.partner?.nickname || 'Bot' }}</text>
          <text class="bot-badge">{{ t('profile.botBadge') }}</text>
        </view>
        <text class="profile-sub">{{ t('profile.botSub') }}</text>
      </view>
      <text class="profile-edit-icon">✎</text>
    </view>

    <!-- 2. 我们的相册 -->
    <view v-if="remoteConfigStore.showAlbum" class="er-card entry-card" @click="goAlbum">
      <view class="entry-left">
        <text class="entry-title">{{ t('profile.albumTitle') }}</text>
        <text class="entry-sub">{{ t('profile.albumSub') }}</text>
      </view>
      <text class="entry-arrow">›</text>
    </view>

    <!-- 3. 个性化装扮 -->
    <view class="er-card entry-card" @click="goPersonalize">
      <view class="entry-left">
        <text class="entry-title">{{ t('profile.personalizeTitle') }}</text>
        <text class="entry-sub">{{ t('profile.personalizeSub') }}</text>
      </view>
      <text class="entry-arrow">›</text>
    </view>

    <!-- 4. 伴侣关系 -->
    <view v-if="remoteConfigStore.showPartnerCard" class="er-card section-card">
      <text class="card-title">{{ t('profile.coupleSection') }}</text>

      <template v-if="authStore.isPaired">
        <view class="info-row">
          <text class="info-label">{{ t('profile.partnerNick') }}</text>
          <text class="info-value">{{ authStore.partner?.nickname || t('common.ta') }}</text>
        </view>

        <picker mode="date" :value="authStore.couple?.start_date || ''" @change="onCoupleStartDateChange">
          <view class="info-row">
            <text class="info-label">{{ t('profile.startDate') }}</text>
            <text class="info-value link">{{ authStore.couple?.start_date || t('home.clickToSet') }} ›</text>
          </view>
        </picker>

        <view class="unbind-wrap">
          <wd-button plain block :loading="unbinding" @click="confirmUnbind">
            {{ t('profile.unbindCouple') }}
          </wd-button>
        </view>
      </template>

      <template v-else>
        <text class="muted-desc">{{ t('profile.unpairedDesc') }}</text>
        <wd-button type="primary" block @click="goPairing">{{ t('profile.goPairing') }}</wd-button>
      </template>
    </view>

    <!-- 5. 系统与安全 -->
    <view class="er-card group-card">
      <view class="menu-row" @click="showLangModal = true">
        <view class="menu-left">
          <text class="entry-title">{{ t('lang.title') }}</text>
          <text class="entry-sub">{{ currentLocaleLabel }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="handleSubscribeReminders">
        <view class="menu-left">
          <text class="entry-title">{{ t('profile.subscribeTitle') }}</text>
          <text class="entry-sub">{{ t('profile.subscribeSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="openChangePassword">
        <view class="menu-left">
          <text class="entry-title">{{ t('profile.changePwdTitle') }}</text>
          <text class="entry-sub">{{ t('profile.changePwdSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="showBackupModal = true">
        <view class="menu-left">
          <text class="entry-title">{{ t('profile.backupTitle') }}</text>
          <text class="entry-sub">{{ t('profile.backupSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <template v-if="authStore.isWechatBound && !authStore.isWxPlaceholderEmail">
        <view class="divider" />
        <view class="menu-row" @click="confirmUnbindWechat">
          <view class="menu-left">
            <text class="entry-title">{{ t('profile.unbindWxTitle') }}</text>
            <text class="entry-sub">{{ t('profile.unbindWxSub') }}</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>
      </template>
    </view>

    <!-- 6. 关于我们俩 -->
    <view class="er-card group-card">
      <view class="menu-row" @click="copyGithubUrl">
        <view class="menu-left">
          <text class="entry-title">{{ t('profile.githubTitle') }}</text>
          <text class="entry-sub">{{ t('profile.githubSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <template v-if="remoteConfigStore.showSponsor">
        <view class="divider" />
        <view class="menu-row" @click="showSponsorModal = true">
          <view class="menu-left">
            <text class="entry-title">{{ t('profile.sponsorTitle') }}</text>
            <text class="entry-sub">{{ t('profile.sponsorSub') }}</text>
          </view>
          <text class="entry-arrow">›</text>
        </view>
      </template>
      <view class="divider" />
      <view class="menu-row" @click="openLegalDoc('terms')">
        <view class="menu-left">
          <text class="entry-title">{{ t('legal.termsTitle') }}</text>
          <text class="entry-sub">{{ t('profile.termsSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="openLegalDoc('privacy')">
        <view class="menu-left">
          <text class="entry-title">{{ t('profile.privacyTitle') }}</text>
          <text class="entry-sub">{{ t('profile.privacyMenuSub') }}</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
    </view>

    <view class="logout-wrap">
      <wd-button plain block @click="authStore.logout">{{ t('profile.logout') }}</wd-button>
    </view>
    </template>

    <BindEmailModal v-model="showBindEmailModal" />
    <LegalAgreementModal v-model="showLegalModal" :doc-type="legalDocType" />
    <LanguagePickerModal v-model="showLangModal" @changed="applyNavTitle('nav.profile')" />

    <!-- 编辑资料弹窗 -->
    <wd-popup
      v-model="showEditProfileModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('profile.editTitle') }}</text>
        <input v-model="editNickname" class="er-input" type="text" maxlength="40" :placeholder="t('profile.nickPlaceholder')" />
        <picker mode="date" :value="editBirthday" @change="onEditBirthdayChange">
          <view class="er-input picker-row">
            <text class="info-label">{{ t('profile.birthday') }}</text>
            <text class="info-value">{{ editBirthday || t('profile.chooseDate') }}</text>
          </view>
        </picker>
        <view class="switch-row">
          <text class="info-label">{{ t('profile.lunarBirthday') }}</text>
          <switch :checked="editBirthdayLunar" :color="themeStore.activePalette.primaryDark" @change="onLunarSwitchChange" />
        </view>
        <wd-button type="primary" block :loading="savingProfile" @click="handleSaveProfile">{{ t('profile.saveChanges') }}</wd-button>
      </view>
    </wd-popup>

    <!-- 修改密码弹窗 -->
    <wd-popup
      v-model="showChangePwdModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('profile.pwdModalTitle') }}</text>
        <text class="entry-sub">{{ t('profile.pwdSendHint', { email: authStore.user?.email || '' }) }}</text>
        <view class="code-row">
          <input v-model="pwdCode" class="er-input code-input" type="number" maxlength="6" :placeholder="t('login.codePlaceholder')" />
          <wd-button size="small" plain :loading="sendingPwdCode" :disabled="pwdCountdown > 0" @click="handleSendPwdCode">
            {{ pwdCountdown > 0 ? `${pwdCountdown}s` : t('login.getCode') }}
          </wd-button>
        </view>
        <input v-model="newPwd" class="er-input" password :placeholder="t('profile.pwdNewPlaceholder')" />
        <input v-model="newPwdConfirm" class="er-input" password :placeholder="t('profile.pwdConfirmPlaceholder')" />
        <wd-button type="primary" block :loading="savingPwd" @click="handleSavePassword">{{ t('profile.pwdConfirmBtn') }}</wd-button>
      </view>
    </wd-popup>

    <!-- 数据备份与恢复弹窗 -->
    <wd-popup
      v-model="showBackupModal"
      position="center"
      custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('profile.backupTitle') }}</text>

        <view class="backup-mode-row">
          <view
            class="backup-mode-pill"
            :class="{ active: !exportIncludeImages }"
            @click="exportIncludeImages = false"
          >
            <text class="backup-mode-text">{{ t('profile.backupModeJson') }}</text>
          </view>
          <view
            class="backup-mode-pill"
            :class="{ active: exportIncludeImages }"
            @click="exportIncludeImages = true"
          >
            <text class="backup-mode-text">{{ t('profile.backupModeZip') }}</text>
          </view>
        </view>

        <text v-if="backupProgressText" class="entry-sub">{{ backupProgressText }}</text>

        <wd-button type="primary" block :loading="exportingBackup" @click="handleExportBackup">
          {{ exportIncludeImages ? t('profile.backupExportZipBtn') : t('profile.backupExportJsonBtn') }}
        </wd-button>

        <view v-if="lastExportedBackup" class="backup-ready-card">
          <text class="backup-ready-title">{{ t('profile.backupReadyTitle') }}</text>
          <text class="backup-ready-meta">
            {{ lastExportedBackup.fileName }} · {{ formatFileSize(lastExportedBackup.sizeBytes) }}
          </text>
          <wd-button size="small" type="primary" block @click="handleShareLastBackup">
            {{ t('profile.backupShareBtn') }}
          </wd-button>
        </view>

        <wd-button plain block :loading="importingBackup" @click="handleChooseBackupFile">
          {{ t('profile.backupChooseFileBtn') }}
        </wd-button>

        <textarea
          v-model="backupJsonInput"
          class="backup-textarea"
          maxlength="-1"
          :placeholder="t('profile.backupPlaceholder')"
        />
        <wd-button plain block :loading="importingBackup" @click="handleImportBackup">
          {{ t('profile.backupImportBtn') }}
        </wd-button>
      </view>
    </wd-popup>

    <!-- 赞助二维码弹窗 -->
    <wd-popup
      v-model="showSponsorModal"
      position="center"
      custom-style="width: 620rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal center" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('profile.sponsorModalTitle') }}</text>
        <view class="sponsor-tabs">
          <view class="sponsor-tab" :class="{ active: sponsorTab === 'weixin' }" @click="handleWeixinSponsorTap">
            <text class="sponsor-tab-text">{{ t('profile.sponsorWx') }}</text>
          </view>
          <view class="sponsor-tab" :class="{ active: sponsorTab === 'alipay' }" @click="handleAlipaySponsorTap">
            <text class="sponsor-tab-text">{{ t('profile.sponsorAli') }}</text>
          </view>
        </view>
        <image
          class="qr-img"
          :src="sponsorTab === 'weixin' ? '/static/qrcode/weixin.png' : '/static/qrcode/alipay.jpg'"
          mode="aspectFit"
          show-menu-by-longpress
        />
        <text class="entry-sub">{{ t('profile.sponsorQrHint') }}</text>
      </view>
    </wd-popup>

    <!-- 隐私保护说明弹窗 -->
    <wd-popup
      v-model="showPrivacyModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('legal.privacyTitle') }}</text>
        <text class="privacy-text">{{ t('legal.privacyBody') }}</text>
        <wd-button type="primary" block @click="showPrivacyModal = false">{{ t('ann.gotIt') }}</wd-button>
      </view>
    </wd-popup>

    <!-- 修改人机伴侣资料弹窗 -->
    <wd-popup
      v-model="showBotModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">{{ t('profile.botModalTitle') }}</text>
        <view class="bot-modal-avatar-wrap">
          <view class="profile-avatar" @click="handleUploadBotAvatar">
            <image v-if="botAvatarUrl" class="profile-avatar-img" :src="botAvatarUrl" mode="aspectFill" />
            <text v-else class="profile-avatar-char">{{ (authStore.partner?.nickname || 'B').slice(0, 1) }}</text>
            <view class="avatar-cam-badge">
              <text class="avatar-cam-text">{{ uploadingBotAvatar ? '…' : '📷' }}</text>
            </view>
          </view>
          <text class="entry-sub">{{ t('profile.botAvatarHint') }}</text>
        </view>
        <input v-model="editBotNickname" class="er-input" type="text" maxlength="40" :placeholder="t('profile.botNickPlaceholder')" />
        <view v-if="authStore.partner?.email" class="bot-email-box" @click="copyBotEmail">
          <view class="bot-email-head">
            <text class="bot-email-label">{{ t('profile.botEmailLabel') }}</text>
            <text class="bot-email-copy">{{ t('common.copy') }}</text>
          </view>
          <text class="bot-email-val">{{ authStore.partner.email }}</text>
        </view>
        <wd-button type="primary" block :loading="savingBot || uploadingBotAvatar" @click="handleSaveBotProfile">
          {{ t('profile.saveChanges') }}
        </wd-button>
      </view>
    </wd-popup>
    <CustomTabBar active="profile" />
  </view>
</template>

<style lang="scss" scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
  padding-bottom: calc(148rpx + env(safe-area-inset-bottom));
}

.profile-hero-card {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 32rpx;
}

.profile-avatar {
  position: relative;
  width: 112rpx;
  height: 112rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.profile-avatar-img {
  width: 100%;
  height: 100%;
  border-radius: 999rpx;
}

.avatar-cam-badge {
  position: absolute;
  right: -4rpx;
  bottom: -4rpx;
  width: 38rpx;
  height: 38rpx;
  border-radius: 999rpx;
  background-color: var(--er-surface);
  border: 2rpx solid var(--er-border);
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-cam-text {
  font-size: 20rpx;
  line-height: 1;
}

.profile-avatar-char {
  font-size: 44rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.profile-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.profile-nickname {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--er-text);
}

.profile-email-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10rpx;
}

.profile-sub {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.profile-edit-btn {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.profile-edit-icon {
  font-size: 34rpx;
  color: var(--er-text-muted);
}

.section-card,
.group-card {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.group-card {
  gap: 0;
  padding: 24rpx 32rpx;
}

.divider {
  height: 1rpx;
  background-color: var(--er-border);
  margin: 20rpx 0;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.link-btn {
  font-size: 26rpx;
  color: var(--er-primary-dark);
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 6rpx 0;
}

.info-label {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.info-value {
  font-size: 26rpx;
  color: var(--er-text);

  &.link {
    color: var(--er-primary-dark);
  }
}

.email-val-wrap {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.bind-tag {
  font-size: 22rpx;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
}

.muted-desc {
  font-size: 25rpx;
  line-height: 1.55;
  color: var(--er-text-muted);
}

.unbind-wrap {
  margin-top: 8rpx;
}

.logout-wrap {
  margin-top: 8rpx;
}

.entry-card,
.menu-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.entry-left,
.menu-left {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.entry-title {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--er-text);
}

.entry-sub {
  font-size: 24rpx;
  color: var(--er-text-muted);
}

.entry-arrow {
  font-size: 36rpx;
  color: var(--er-text-muted);
}

.edit-modal {
  display: flex;
  flex-direction: column;
  gap: 18rpx;

  &.center {
    align-items: center;
  }
}

.er-input {
  height: 82rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 27rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.code-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.code-input {
  flex: 1;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6rpx 4rpx;
}

.backup-textarea {
  width: 100%;
  height: 220rpx;
  padding: 20rpx 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 23rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.sponsor-tabs {
  display: flex;
  gap: 14rpx;
  width: 100%;
}

.sponsor-tab {
  flex: 1;
  text-align: center;
  padding: 12rpx 0;
  border-radius: 18rpx;
  background-color: var(--er-bg);

  &.active {
    background-color: var(--er-pill-bg);

    .sponsor-tab-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.sponsor-tab-text {
  font-size: 25rpx;
  color: var(--er-text);
}

.qr-img {
  width: 380rpx;
  height: 380rpx;
  border-radius: 20rpx;
}

.privacy-text {
  font-size: 25rpx;
  line-height: 1.65;
  color: var(--er-text);
}

.bot-hero-card {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding: 26rpx 32rpx;
}

.bot-avatar {
  width: 88rpx;
  height: 88rpx;
  border-radius: 999rpx;
  background-color: var(--er-pill-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  overflow: hidden;
}

.bot-avatar-char {
  font-size: 36rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.bot-name-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.bot-nickname {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--er-text);
}

.bot-badge {
  font-size: 20rpx;
  color: var(--er-primary-dark);
  background-color: var(--er-pill-bg);
  padding: 2rpx 12rpx;
  border-radius: 999rpx;
}

.bot-modal-avatar-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.bot-email-box {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  padding: 18rpx 22rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
}

.bot-email-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
}

.bot-email-label {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.bot-email-copy {
  font-size: 22rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.bot-email-val {
  font-size: 24rpx;
  color: var(--er-text);
  word-break: break-all;
}

.backup-mode-row {
  display: flex;
  gap: 12rpx;
}

.backup-mode-pill {
  flex: 1;
  padding: 16rpx 12rpx;
  border-radius: 18rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-border);
  text-align: center;

  &.active {
    background-color: var(--er-primary-dark);
    border-color: var(--er-primary-dark);

    .backup-mode-text {
      color: #ffffff;
      font-weight: 600;
    }
  }
}

.backup-mode-text {
  font-size: 23rpx;
  color: var(--er-text);
}

.backup-ready-card {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 20rpx;
  border-radius: 20rpx;
  background-color: var(--er-bg);
  border: 1rpx solid var(--er-primary);
}

.backup-ready-title {
  font-size: 25rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.backup-ready-meta {
  font-size: 22rpx;
  color: var(--er-text-muted);
  word-break: break-all;
}
</style>
