<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { sendEmailCode } from '@/api/auth'
import LegalAgreementModal from '@/components/LegalAgreementModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    showSkip?: boolean
  }>(),
  {
    showSkip: false,
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'success', payload: { merged: boolean }): void
  (e: 'skip'): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()
const { t } = useI18n()

const popupVisible = computed({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val),
})

const mode = ref<'merge_existing' | 'set_email'>('merge_existing')
const email = ref('')
const password = ref('')
const passwordConfirm = ref('')
const code = ref('')
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
let timer: ReturnType<typeof setInterval> | null = null
const agreed = ref(false)
const showLegalModal = ref(false)
const legalDocType = ref<'terms' | 'privacy'>('privacy')

function openLegalDoc(docType: 'terms' | 'privacy') {
  legalDocType.value = docType
  showLegalModal.value = true
}

function ensureAgreed(onConfirm?: () => void): boolean {
  if (agreed.value) return true
  uni.showModal({
    title: t('legal.modalTitle'),
    content: t('legal.modalContentBind'),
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

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
})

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

async function handleSendCode() {
  if (!ensureAgreed(() => handleSendCode())) return
  const trimmed = email.value.trim().toLowerCase()
  if (!trimmed || !trimmed.includes('@')) {
    uni.showToast({ title: t('login.invalidEmail'), icon: 'none' })
    return
  }
  if (sendingCode.value || countdown.value > 0) return

  sendingCode.value = true
  try {
    const res = await sendEmailCode('bind_email', trimmed)
    uni.showToast({ title: res.message || t('login.codeSent'), icon: 'none' })
    startCountdown()
  } catch (err) {
    const message = err instanceof Error ? err.message : t('login.codeFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    sendingCode.value = false
  }
}

async function handleSubmit() {
  if (!ensureAgreed(() => handleSubmit())) return
  if (loading.value) return
  const trimmedEmail = email.value.trim().toLowerCase()
  if (!trimmedEmail || !trimmedEmail.includes('@')) {
    uni.showToast({ title: t('login.invalidEmail'), icon: 'none' })
    return
  }

  if (mode.value === 'merge_existing') {
    if (authStore.isPaired) {
      uni.showToast({ title: t('bind.needUnbind'), icon: 'none' })
      return
    }
    if (!password.value) {
      uni.showToast({ title: t('bind.needOldPwd'), icon: 'none' })
      return
    }
  } else {
    if (!/^\d{6}$/.test(code.value.trim())) {
      uni.showToast({ title: t('login.needCode'), icon: 'none' })
      return
    }
    if (password.value.length < 8) {
      uni.showToast({ title: t('login.pwdMin'), icon: 'none' })
      return
    }
    if (password.value !== passwordConfirm.value) {
      uni.showToast({ title: t('login.pwdMismatch'), icon: 'none' })
      return
    }
  }

  loading.value = true
  try {
    const res =
      mode.value === 'merge_existing'
        ? await authStore.bindExistingEmail(trimmedEmail, password.value)
        : await authStore.bindNewEmail({
            email: trimmedEmail,
            password: password.value,
            passwordConfirm: passwordConfirm.value,
            code: code.value.trim(),
          })

    uni.showToast({ title: res.message || t('bind.success'), icon: 'success' })
    popupVisible.value = false
    emit('success', { merged: res.merged })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('bind.fail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    loading.value = false
  }
}

function handleSkip() {
  popupVisible.value = false
  emit('skip')
}
</script>

<template>
  <wd-popup
    v-model="popupVisible"
    position="center"
    :close-on-click-modal="!showSkip"
    custom-style="width: 650rpx; border-radius: 32rpx; padding: 36rpx; background: var(--er-surface); box-sizing: border-box;"
  >
    <view class="modal-wrap" :style="themeStore.themeStyleVars">
      <text class="modal-title">{{ t('bind.title') }}</text>
      <text class="modal-subtitle">{{ t('bind.subtitle') }}</text>

      <view class="mode-tabs">
        <view
          class="mode-tab"
          :class="{ active: mode === 'merge_existing' }"
          @click="mode = 'merge_existing'"
        >
          {{ t('bind.tabMerge') }}
        </view>
        <view
          class="mode-tab"
          :class="{ active: mode === 'set_email' }"
          @click="mode = 'set_email'"
        >
          {{ t('bind.tabSet') }}
        </view>
      </view>

      <view v-if="mode === 'merge_existing' && authStore.isPaired" class="warn-box">
        <text class="warn-text">{{ t('bind.pairedWarn') }}</text>
      </view>

      <view class="form-group">
        <input
          v-model="email"
          class="er-input"
          type="text"
          :placeholder="t('bind.emailPlaceholder')"
        />

        <view v-if="mode === 'set_email'" class="code-row">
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
            @click="handleSendCode"
          >
            {{ countdown > 0 ? `${countdown}s` : t('login.getCode') }}
          </wd-button>
        </view>

        <input
          v-model="password"
          class="er-input"
          password
          :placeholder="mode === 'merge_existing' ? t('bind.mergePwdPlaceholder') : t('bind.setPwdPlaceholder')"
        />

        <input
          v-if="mode === 'set_email'"
          v-model="passwordConfirm"
          class="er-input"
          password
          :placeholder="t('bind.pwdConfirmPlaceholder')"
        />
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

      <view class="action-col">
        <wd-button type="primary" block :loading="loading" @click="handleSubmit">
          {{ mode === 'merge_existing' ? t('bind.submitMerge') : t('bind.submitSet') }}
        </wd-button>

        <view class="skip-btn" @click="handleSkip">
          {{ showSkip ? t('bind.skipPairing') : t('common.cancel') }}
        </view>
      </view>
    </view>

    <LegalAgreementModal v-model="showLegalModal" :doc-type="legalDocType" />
  </wd-popup>
</template>

<style lang="scss" scoped>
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

.modal-subtitle {
  font-size: 24rpx;
  line-height: 1.5;
  color: var(--er-text-muted);
}

.mode-tabs {
  display: flex;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  padding: 6rpx;
  gap: 8rpx;
}

.mode-tab {
  flex: 1;
  text-align: center;
  padding: 14rpx 0;
  font-size: 26rpx;
  color: var(--er-text-muted);
  border-radius: 16rpx;

  &.active {
    background-color: var(--er-surface);
    color: var(--er-primary-dark);
    font-weight: 600;
  }
}

.warn-box {
  background-color: rgba(232, 160, 168, 0.16);
  border-radius: 16rpx;
  padding: 16rpx 20rpx;
}

.warn-text {
  font-size: 23rpx;
  line-height: 1.45;
  color: var(--er-primary-dark);
}

.form-group {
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

.action-col {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 8rpx;
}

.skip-btn {
  text-align: center;
  font-size: 26rpx;
  color: var(--er-text-muted);
  padding: 12rpx 0;
}

.agree-row {
  display: flex;
  align-items: flex-start;
  gap: 14rpx;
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
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.agree-link {
  font-size: 22rpx;
  color: var(--er-primary-dark);
  font-weight: 600;
}
</style>
