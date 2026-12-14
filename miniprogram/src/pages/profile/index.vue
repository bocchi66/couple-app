<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  changePasswordWithCode,
  exportBackup,
  getWechatConfig,
  importBackup,
  sendEmailCode,
} from '@/api/auth'
import { uploadImage } from '@/api/upload'
import BindEmailModal from '@/components/BindEmailModal.vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { resolveAvatarUrl } from '@/utils/avatar'
import { ensurePageAccess } from '@/utils/guard'

const authStore = useAuthStore()
const themeStore = useThemeStore()

const showBindEmailModal = ref(false)
const showEditProfileModal = ref(false)
const editNickname = ref('')
const editBirthday = ref('')
const editBirthdayLunar = ref(false)
const savingProfile = ref(false)
const uploadingAvatar = ref(false)
const unbinding = ref(false)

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
const exportingBackup = ref(false)
const importingBackup = ref(false)

// 赞助二维码与隐私说明
const showSponsorModal = ref(false)
const sponsorTab = ref<'weixin' | 'alipay'>('weixin')
const showPrivacyModal = ref(false)

onShow(() => {
  ensurePageAccess({ allowUnpaired: true })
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
    uni.showToast({ title: '在一起日期已更新', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '更新日期失败'
    uni.showToast({ title: message, icon: 'none' })
  }
}

function confirmUnbind() {
  if (unbinding.value) return
  const botTip = authStore.isBotPartner
    ? '\n\n提示：当前绑定的是人机伴侣，如需后续恢复绑定该人机及历史数据，请先在「我的 → 人机伴侣资料」中复制并保存好人机邮箱地址。'
    : ''
  uni.showModal({
    title: '确认解除伴侣绑定？',
    content: `解绑后会退出双人空间，但历史日记、足迹与纪念日数据会保留。原伴侣重新配对时将自动恢复全部回忆。${botTip}`,
    confirmColor: themeStore.activePalette.primaryDark,
    success: async (res) => {
      if (!res.confirm) return
      unbinding.value = true
      try {
        await authStore.unbindCurrentCouple()
      } catch (err) {
        const message = err instanceof Error ? err.message : '解除绑定失败'
        uni.showToast({ title: message, icon: 'none' })
      } finally {
        unbinding.value = false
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
        uni.showToast({ title: '人机头像已更新', icon: 'success' })
      } catch (err) {
        const message = err instanceof Error ? err.message : '上传人机头像失败'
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
      uni.showToast({ title: '已复制人机邮箱，请妥善保存用于恢复绑定', icon: 'none', duration: 2400 })
    },
  })
}

async function handleSaveBotProfile() {
  if (savingBot.value) return
  const nickname = editBotNickname.value.trim()
  if (!nickname) {
    uni.showToast({ title: '人机昵称不能为空', icon: 'none' })
    return
  }
  savingBot.value = true
  try {
    await authStore.updateBotProfile({ nickname })
    showBotModal.value = false
    uni.showToast({ title: '人机资料已更新', icon: 'success' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '更新人机资料失败'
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

async function handleExportBackup() {
  if (exportingBackup.value) return
  exportingBackup.value = true
  try {
    const data = await exportBackup()
    const jsonStr = JSON.stringify(data, null, 2)
    backupJsonInput.value = jsonStr
    uni.setClipboardData({
      data: jsonStr,
      success: () => {
        uni.showToast({ title: '备份 JSON 已复制到剪贴板', icon: 'success' })
      },
    })
  } catch (err) {
    const message = err instanceof Error ? err.message : '导出备份失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    exportingBackup.value = false
  }
}

async function handleImportBackup() {
  if (importingBackup.value) return
  const raw = backupJsonInput.value.trim()
  if (!raw) {
    uni.showToast({ title: '请先粘贴备份 JSON 内容', icon: 'none' })
    return
  }
  let parsed: Record<string, unknown>
  try {
    parsed = JSON.parse(raw) as Record<string, unknown>
  } catch {
    uni.showToast({ title: 'JSON 格式无效，请检查内容', icon: 'none' })
    return
  }

  importingBackup.value = true
  try {
    const res = await importBackup(parsed)
    uni.showToast({ title: res.message || '数据增量恢复成功', icon: 'success' })
    showBackupModal.value = false
  } catch (err) {
    const message = err instanceof Error ? err.message : '恢复失败'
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
</script>

<template>
  <view class="er-page profile-page" :style="themeStore.themeStyleVars">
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
        <text class="profile-nickname">{{ authStore.user?.nickname || '未设置昵称' }}</text>
        <view class="profile-email-row">
          <text class="profile-sub">
            {{ authStore.isWxPlaceholderEmail ? '微信快捷账号（未绑定邮箱）' : authStore.user?.email }}
          </text>
          <text
            v-if="authStore.isWxPlaceholderEmail"
            class="bind-tag"
            @click="showBindEmailModal = true"
          >
            绑定/关联
          </text>
        </view>
        <text class="profile-sub">
          伴侣：{{ authStore.isPaired ? (authStore.partner?.nickname || 'TA') : '未绑定' }}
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
        <text v-else class="bot-avatar-char">{{ (authStore.partner?.nickname || '机').slice(0, 1) }}</text>
      </view>
      <view class="profile-meta">
        <view class="bot-name-row">
          <text class="bot-nickname">{{ authStore.partner?.nickname || '小机器人' }}</text>
          <text class="bot-badge">人机伴侣</text>
        </view>
        <text class="profile-sub">点击修改头像与昵称 · 查看恢复凭据</text>
      </view>
      <text class="profile-edit-icon">✎</text>
    </view>

    <!-- 2. 我们的相册 -->
    <view class="er-card entry-card" @click="goAlbum">
      <view class="entry-left">
        <text class="entry-title">我们的相册</text>
        <text class="entry-sub">自动聚合日记与足迹里的每一张合照</text>
      </view>
      <text class="entry-arrow">›</text>
    </view>

    <!-- 3. 个性化装扮 -->
    <view class="er-card entry-card" @click="goPersonalize">
      <view class="entry-left">
        <text class="entry-title">个性化装扮</text>
        <text class="entry-sub">主题、卡片背景、首页布局与自定义标签</text>
      </view>
      <text class="entry-arrow">›</text>
    </view>

    <!-- 4. 伴侣关系 -->
    <view class="er-card section-card">
      <text class="card-title">伴侣关系</text>

      <template v-if="authStore.isPaired">
        <view class="info-row">
          <text class="info-label">伴侣昵称</text>
          <text class="info-value">{{ authStore.partner?.nickname || 'TA' }}</text>
        </view>

        <picker mode="date" :value="authStore.couple?.start_date || ''" @change="onCoupleStartDateChange">
          <view class="info-row">
            <text class="info-label">在一起日期</text>
            <text class="info-value link">{{ authStore.couple?.start_date || '点击设置' }} ›</text>
          </view>
        </picker>

        <view class="unbind-wrap">
          <wd-button plain block :loading="unbinding" @click="confirmUnbind">
            解除伴侣绑定
          </wd-button>
        </view>
      </template>

      <template v-else>
        <text class="muted-desc">当前尚未绑定伴侣，绑定后可同步双人空间并恢复历史回忆。</text>
        <wd-button type="primary" block @click="goPairing">去配对</wd-button>
      </template>
    </view>

    <!-- 5. 系统与安全 -->
    <view class="er-card group-card">
      <view class="menu-row" @click="handleSubscribeReminders">
        <view class="menu-left">
          <text class="entry-title">订阅消息提醒</text>
          <text class="entry-sub">待办事项与纪念日倒计时微信通知授权</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="openChangePassword">
        <view class="menu-left">
          <text class="entry-title">修改密码</text>
          <text class="entry-sub">通过绑定邮箱验证码安全修改</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="showBackupModal = true">
        <view class="menu-left">
          <text class="entry-title">数据备份与恢复</text>
          <text class="entry-sub">导出 JSON 备份或增量恢复历史数据</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
    </view>

    <!-- 6. 关于我们俩 -->
    <view class="er-card group-card">
      <view class="menu-row" @click="copyGithubUrl">
        <view class="menu-left">
          <text class="entry-title">开源项目地址</text>
          <text class="entry-sub">github.com/bocchi66/couple-app（点击复制）</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="showSponsorModal = true">
        <view class="menu-left">
          <text class="entry-title">支持作者（请喝奶茶）</text>
          <text class="entry-sub">微信 / 支付宝赞赏码</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
      <view class="divider" />
      <view class="menu-row" @click="showPrivacyModal = true">
        <view class="menu-left">
          <text class="entry-title">隐私与权限说明</text>
          <text class="entry-sub">了解位置、相册与微信登录信息使用方式</text>
        </view>
        <text class="entry-arrow">›</text>
      </view>
    </view>

    <view class="logout-wrap">
      <wd-button plain block @click="authStore.logout">退出登录</wd-button>
    </view>

    <BindEmailModal v-model="showBindEmailModal" />

    <!-- 编辑资料弹窗 -->
    <wd-popup
      v-model="showEditProfileModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">编辑个人资料</text>
        <input v-model="editNickname" class="er-input" type="text" maxlength="40" placeholder="请输入昵称" />
        <picker mode="date" :value="editBirthday" @change="onEditBirthdayChange">
          <view class="er-input picker-row">
            <text class="info-label">生日</text>
            <text class="info-value">{{ editBirthday || '选择日期' }}</text>
          </view>
        </picker>
        <view class="switch-row">
          <text class="info-label">按农历计算生日</text>
          <switch :checked="editBirthdayLunar" :color="themeStore.activePalette.primaryDark" @change="onLunarSwitchChange" />
        </view>
        <wd-button type="primary" block :loading="savingProfile" @click="handleSaveProfile">保存修改</wd-button>
      </view>
    </wd-popup>

    <!-- 修改密码弹窗 -->
    <wd-popup
      v-model="showChangePwdModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">修改密码</text>
        <text class="entry-sub">将向 {{ authStore.user?.email }} 发送 6 位验证码</text>
        <view class="code-row">
          <input v-model="pwdCode" class="er-input code-input" type="number" maxlength="6" placeholder="6 位验证码" />
          <wd-button size="small" plain :loading="sendingPwdCode" :disabled="pwdCountdown > 0" @click="handleSendPwdCode">
            {{ pwdCountdown > 0 ? `${pwdCountdown}s` : '获取验证码' }}
          </wd-button>
        </view>
        <input v-model="newPwd" class="er-input" password placeholder="新密码（至少 8 位）" />
        <input v-model="newPwdConfirm" class="er-input" password placeholder="确认新密码" />
        <wd-button type="primary" block :loading="savingPwd" @click="handleSavePassword">确认修改</wd-button>
      </view>
    </wd-popup>

    <!-- 数据备份与恢复弹窗 -->
    <wd-popup
      v-model="showBackupModal"
      position="center"
      custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">数据备份与恢复</text>
        <wd-button type="primary" block :loading="exportingBackup" @click="handleExportBackup">
          一键导出备份并复制 JSON
        </wd-button>
        <textarea
          v-model="backupJsonInput"
          class="backup-textarea"
          maxlength="-1"
          placeholder="如需增量恢复，请在此粘贴之前导出的 JSON 备份内容..."
        />
        <wd-button plain block :loading="importingBackup" @click="handleImportBackup">
          从 JSON 增量恢复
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
        <text class="card-title">感谢支持「我们俩」</text>
        <view class="sponsor-tabs">
          <view class="sponsor-tab" :class="{ active: sponsorTab === 'weixin' }" @click="sponsorTab = 'weixin'">
            <text class="sponsor-tab-text">微信赞赏</text>
          </view>
          <view class="sponsor-tab" :class="{ active: sponsorTab === 'alipay' }" @click="sponsorTab = 'alipay'">
            <text class="sponsor-tab-text">支付宝</text>
          </view>
        </view>
        <image
          class="qr-img"
          :src="sponsorTab === 'weixin' ? '/static/qrcode/weixin.png' : '/static/qrcode/alipay.jpg'"
          mode="aspectFit"
          show-menu-by-longpress
        />
        <text class="entry-sub">长按二维码可识别保存</text>
      </view>
    </wd-popup>

    <!-- 隐私保护说明弹窗 -->
    <wd-popup
      v-model="showPrivacyModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">隐私与权限说明</text>
        <text class="privacy-text">
          1. 微信登录信息：仅用于创建并关联你与伴侣的双人空间账号。{'\n'}
          2. 位置信息：仅在地图页面开启位置共享或主动定位时获取，用于展示双方距离与打卡足迹。{'\n'}
          3. 相册与图片：仅在你主动选择照片上传至日记、足迹或卡片背景时使用。{'\n'}
          4. 所有内容仅你与已绑定伴侣可见（私密日记仅本人可见）。
        </text>
        <wd-button type="primary" block @click="showPrivacyModal = false">我知道了</wd-button>
      </view>
    </wd-popup>

    <!-- 修改人机伴侣资料弹窗 -->
    <wd-popup
      v-model="showBotModal"
      position="center"
      custom-style="width: 640rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
    >
      <view class="edit-modal" :style="themeStore.themeStyleVars">
        <text class="card-title">修改人机伴侣资料</text>
        <view class="bot-modal-avatar-wrap">
          <view class="profile-avatar" @click="handleUploadBotAvatar">
            <image v-if="botAvatarUrl" class="profile-avatar-img" :src="botAvatarUrl" mode="aspectFill" />
            <text v-else class="profile-avatar-char">{{ (authStore.partner?.nickname || '机').slice(0, 1) }}</text>
            <view class="avatar-cam-badge">
              <text class="avatar-cam-text">{{ uploadingBotAvatar ? '…' : '📷' }}</text>
            </view>
          </view>
          <text class="entry-sub">点击头像可上传/更换人机头像</text>
        </view>
        <input v-model="editBotNickname" class="er-input" type="text" maxlength="40" placeholder="请输入人机昵称" />
        <view v-if="authStore.partner?.email" class="bot-email-box" @click="copyBotEmail">
          <view class="bot-email-head">
            <text class="bot-email-label">人机邮箱（恢复绑定凭据 · 不可修改）</text>
            <text class="bot-email-copy">点击复制</text>
          </view>
          <text class="bot-email-val">{{ authStore.partner.email }}</text>
        </view>
        <wd-button type="primary" block :loading="savingBot || uploadingBotAvatar" @click="handleSaveBotProfile">
          保存修改
        </wd-button>
      </view>
    </wd-popup>
  </view>
</template>

<style lang="scss" scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 22rpx;
  padding-bottom: 60rpx;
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
</style>
