<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { sendEmailCode } from '@/api/auth'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import BindEmailModal from '@/components/BindEmailModal.vue'
import LanguagePickerModal from '@/components/LanguagePickerModal.vue'
import LegalAgreementModal from '@/components/LegalAgreementModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'

const authStore = useAuthStore()
const remoteConfigStore = useRemoteConfigStore()
const themeStore = useThemeStore()
const { t, currentLocaleShortLabel, applyNavTitle } = useI18n()

const wxLoading = ref(false)
const showEmailSection = ref(false)
const isRegisterMode = ref(false)

const nickname = ref('')
const email = ref('')
const code = ref('')
const password = ref('')
const passwordConfirm = ref('')
const emailLoading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
let timer: ReturnType<typeof setInterval> | null = null

const showBindEmailModal = ref(false)
const agreed = ref(false)
const showLegalModal = ref(false)
const legalDocType = ref<'terms' | 'privacy'>('privacy')
const showLangModal = ref(false)

function openLegalDoc(docType: 'terms' | 'privacy') {
  legalDocType.value = docType
  showLegalModal.value = true
}

function ensureAgreed(onConfirm?: () => void): boolean {
  if (agreed.value) return true
  uni.showModal({
    title: t('legal.modalTitle'),
    content: t('legal.modalContentLogin'),
    confirmText: t('legal.agreeContinue'),
    cancelText: t('legal.disagree'),
    confirmColor: themeStore.activePalette.primaryDark,
    success: (res) => {
      if (!res.confirm) return
      agreed.value = true
      onConfirm?.()
    },
  })
  return false
}

function handleCancelLogin() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
  }
}

onShow(() => {
  themeStore.applyNativeChrome()
  applyNavTitle('nav.login')
  if (authStore.isLoggedIn && !showBindEmailModal.value) {
    navigateAfterAuth()
  }
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
})

function navigateAfterAuth() {
  if (authStore.isPaired) {
    uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
  } else {
    uni.reLaunch({ url: '/pages/pairing/index' })
  }
}

function startCountdown() {
  if (timer) clearInterval(timer)
  countdown.value = 60
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0 && timer) {
      clearInterval(timer)
      timer = null
    }
  }, 1000)
}

async function handleWechatLogin() {
  if (!ensureAgreed(() => handleWechatLogin())) return
  if (wxLoading.value) return
  wxLoading.value = true
  try {
    const res = await authStore.loginWithWechat()
    await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })

    if (authStore.isPaired) {
      uni.showToast({ title: t('login.success'), icon: 'success' })
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
      return
    }

    if (res.is_new_user && res.is_wx_placeholder_email) {
      showBindEmailModal.value = true
      return
    }

    uni.showToast({ title: t('login.success'), icon: 'success' })
    uni.reLaunch({ url: '/pages/pairing/index' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('login.wxFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    wxLoading.value = false
  }
}

async function handleSendRegisterCode() {
  if (!ensureAgreed(() => handleSendRegisterCode())) return
  const trimmed = email.value.trim().toLowerCase()
  if (!trimmed || !trimmed.includes('@')) {
    uni.showToast({ title: t('login.invalidEmail'), icon: 'none' })
    return
  }
  if (sendingCode.value || countdown.value > 0) return

  sendingCode.value = true
  try {
    const res = await sendEmailCode('register', trimmed)
    uni.showToast({ title: res.message || t('login.codeSent'), icon: 'none' })
    startCountdown()
  } catch (err) {
    const message = err instanceof Error ? err.message : t('login.codeFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    sendingCode.value = false
  }
}

async function handleEmailSubmit() {
  if (!ensureAgreed(() => handleEmailSubmit())) return
  if (emailLoading.value) return
  const trimmedEmail = email.value.trim().toLowerCase()
  if (!trimmedEmail || !trimmedEmail.includes('@')) {
    uni.showToast({ title: t('login.invalidEmail'), icon: 'none' })
    return
  }
  if (password.value.length < 8) {
    uni.showToast({ title: t('login.pwdMin'), icon: 'none' })
    return
  }

  if (isRegisterMode.value) {
    if (!nickname.value.trim()) {
      uni.showToast({ title: t('login.needNickname'), icon: 'none' })
      return
    }
    if (!/^\d{6}$/.test(code.value.trim())) {
      uni.showToast({ title: t('login.needCode'), icon: 'none' })
      return
    }
    if (password.value !== passwordConfirm.value) {
      uni.showToast({ title: t('login.pwdMismatch'), icon: 'none' })
      return
    }
  }

  emailLoading.value = true
  try {
    if (isRegisterMode.value) {
      await authStore.registerAndLoginWithEmail({
        email: trimmedEmail,
        password: password.value,
        passwordConfirm: passwordConfirm.value,
        nickname: nickname.value.trim(),
        code: code.value.trim(),
      })
    } else {
      await authStore.loginWithEmail(trimmedEmail, password.value)
    }
    await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })
    uni.showToast({ title: isRegisterMode.value ? t('login.regSuccess') : t('login.success'), icon: 'success' })
    navigateAfterAuth()
  } catch (err) {
    const message = err instanceof Error ? err.message : t('login.emailFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    emailLoading.value = false
  }
}

function handleBindModalDone() {
  navigateAfterAuth()
}
</script>

<template>
  <view
    class="er-page login-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <view class="lang-top-row">
      <view class="lang-pill" @click="showLangModal = true">
        <text class="lang-pill-text">🌐 {{ currentLocaleShortLabel }}</text>
      </view>
    </view>

    <view class="brand-header">
      <text class="brand-title">{{ t('common.appName') }}</text>
      <text class="brand-sub">{{ t('login.subtitle') }}</text>
    </view>

    <view class="er-card login-card">
      <wd-button type="primary" block :loading="wxLoading" @click="handleWechatLogin">
        {{ t('login.wxBtn') }}
      </wd-button>

      <view class="divider-row" @click="showEmailSection = !showEmailSection">
        <text class="divider-link">
          {{ showEmailSection ? t('login.collapseEmail') : t('login.expandEmail') }}
        </text>
      </view>

      <view v-if="showEmailSection" class="email-section">
        <view class="mode-switch">
          <view
            class="switch-item"
            :class="{ active: !isRegisterMode }"
            @click="isRegisterMode = false"
          >
            {{ t('login.tabLogin') }}
          </view>
          <view
            class="switch-item"
            :class="{ active: isRegisterMode }"
            @click="isRegisterMode = true"
          >
            {{ t('login.tabRegister') }}
          </view>
        </view>

        <view class="form-col">
          <input
            v-if="isRegisterMode"
            v-model="nickname"
            class="er-input"
            type="text"
            maxlength="40"
            :placeholder="t('login.nicknamePlaceholder')"
          />

          <input
            v-model="email"
            class="er-input"
            type="text"
            :placeholder="t('login.emailPlaceholder')"
          />

          <view v-if="isRegisterMode" class="code-row">
            <input
              v-model="code"
              class="er-input code-input"
              type="number"
              maxlength="6"
              :placeholder="t('login.codePlaceholder')"
            />
            <wd-button
              size="small"
              plain
              :loading="sendingCode"
              :disabled="countdown > 0"
              @click="handleSendRegisterCode"
            >
              {{ countdown > 0 ? `${countdown}s` : t('login.getCode') }}
            </wd-button>
          </view>

          <input
            v-model="password"
            class="er-input"
            password
            :placeholder="t('login.pwdPlaceholder')"
          />

          <input
            v-if="isRegisterMode"
            v-model="passwordConfirm"
            class="er-input"
            password
            :placeholder="t('login.pwdConfirmPlaceholder')"
          />

          <wd-button plain block :loading="emailLoading" @click="handleEmailSubmit">
            {{ isRegisterMode ? t('login.submitRegister') : t('login.submitLogin') }}
          </wd-button>
        </view>
      </view>

      <view class="agree-row">
        <view class="agree-check" :class="{ checked: agreed }" @click="agreed = !agreed">
          <text v-if="agreed" class="agree-tick">✓</text>
        </view>
        <view class="agree-text-wrap">
          <text class="agree-text" @click="agreed = !agreed">{{ t('legal.agreePrefix') }}</text>
          <text class="agree-link" @click="openLegalDoc('terms')">{{ t('legal.termsTitle') }}</text>
          <text class="agree-text">{{ t('legal.agreeAnd') }}</text>
          <text class="agree-link" @click="openLegalDoc('privacy')">{{ t('legal.privacyTitle') }}</text>
        </view>
      </view>
    </view>

    <view class="cancel-login-row">
      <text class="cancel-login-btn" @click="handleCancelLogin">{{ t('login.skipBrowse') }}</text>
    </view>

    <BindEmailModal
      v-model="showBindEmailModal"
      :show-skip="true"
      @success="handleBindModalDone"
      @skip="handleBindModalDone"
    />

    <LegalAgreementModal v-model="showLegalModal" :doc-type="legalDocType" />
    <LanguagePickerModal v-model="showLangModal" @changed="applyNavTitle('nav.login')" />
  </view>
</template>

<style lang="scss" scoped>
.login-page {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 36rpx;
}

.lang-top-row {
  display: flex;
  justify-content: flex-end;
}

.lang-pill {
  padding: 10rpx 22rpx;
  border-radius: 999rpx;
  background-color: var(--er-surface);
  border: 1rpx solid var(--er-border);
}

.lang-pill-text {
  font-size: 24rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.brand-header {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 0 8rpx;
}

.brand-title {
  font-size: 56rpx;
  font-weight: 700;
  color: var(--er-primary-dark);
}

.brand-sub {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.login-card {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.divider-row {
  text-align: center;
  padding: 8rpx 0;
}

.divider-link {
  font-size: 25rpx;
  color: var(--er-primary-dark);
}

.email-section {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  padding-top: 12rpx;
  border-top: 1rpx solid var(--er-border);
}

.mode-switch {
  display: flex;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  padding: 6rpx;
  gap: 8rpx;
}

.switch-item {
  flex: 1;
  text-align: center;
  padding: 12rpx 0;
  font-size: 26rpx;
  color: var(--er-text-muted);
  border-radius: 16rpx;

  &.active {
    background-color: var(--er-surface);
    color: var(--er-primary-dark);
    font-weight: 600;
  }
}

.form-col {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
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

.code-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.code-input {
  flex: 1;
}

.agree-row {
  display: flex;
  align-items: flex-start;
  gap: 14rpx;
  padding-top: 6rpx;
}

.agree-check {
  width: 34rpx;
  height: 34rpx;
  border-radius: 10rpx;
  border: 2rpx solid var(--er-border);
  background-color: var(--er-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 4rpx;

  &.checked {
    background-color: var(--er-primary-dark);
    border-color: var(--er-primary-dark);
  }
}

.agree-tick {
  font-size: 22rpx;
  color: #ffffff;
  font-weight: 700;
  line-height: 1;
}

.agree-text-wrap {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  line-height: 1.5;
}

.agree-text {
  font-size: 23rpx;
  color: var(--er-text-muted);
}

.agree-link {
  font-size: 23rpx;
  color: var(--er-primary-dark);
  font-weight: 600;
}

.cancel-login-row {
  display: flex;
  justify-content: center;
  padding: 8rpx 0;
}

.cancel-login-btn {
  font-size: 26rpx;
  color: var(--er-text-muted);
  padding: 12rpx 28rpx;
}
</style>
