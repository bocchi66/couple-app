<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { sendEmailCode } from '@/api/auth'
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
  const trimmed = email.value.trim().toLowerCase()
  if (!trimmed || !trimmed.includes('@')) {
    uni.showToast({ title: '请输入有效的邮箱地址', icon: 'none' })
    return
  }
  if (sendingCode.value || countdown.value > 0) return

  sendingCode.value = true
  try {
    const res = await sendEmailCode('bind_email', trimmed)
    uni.showToast({ title: res.message || '验证码已发送', icon: 'none' })
    startCountdown()
  } catch (err) {
    const message = err instanceof Error ? err.message : '发送验证码失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    sendingCode.value = false
  }
}

async function handleSubmit() {
  if (loading.value) return
  const trimmedEmail = email.value.trim().toLowerCase()
  if (!trimmedEmail || !trimmedEmail.includes('@')) {
    uni.showToast({ title: '请输入有效的邮箱地址', icon: 'none' })
    return
  }

  if (mode.value === 'merge_existing') {
    if (authStore.isPaired) {
      uni.showToast({ title: '当前账号已绑定伴侣，请先解绑后再关联旧账号', icon: 'none' })
      return
    }
    if (!password.value) {
      uni.showToast({ title: '请输入已有账号的密码', icon: 'none' })
      return
    }
  } else {
    if (!/^\d{6}$/.test(code.value.trim())) {
      uni.showToast({ title: '请输入 6 位邮箱验证码', icon: 'none' })
      return
    }
    if (password.value.length < 8) {
      uni.showToast({ title: '密码长度至少需要 8 位', icon: 'none' })
      return
    }
    if (password.value !== passwordConfirm.value) {
      uni.showToast({ title: '两次输入的密码不一致', icon: 'none' })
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

    uni.showToast({ title: res.message || '绑定成功', icon: 'success' })
    popupVisible.value = false
    emit('success', { merged: res.merged })
  } catch (err) {
    const message = err instanceof Error ? err.message : '绑定失败，请稍后重试'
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
      <text class="modal-title">绑定或关联邮箱账号</text>
      <text class="modal-subtitle">
        关联已有 Android 邮箱可同步历史数据；新用户也可绑定正式邮箱作为备用登录方式。
      </text>

      <view class="mode-tabs">
        <view
          class="mode-tab"
          :class="{ active: mode === 'merge_existing' }"
          @click="mode = 'merge_existing'"
        >
          关联已有账号
        </view>
        <view
          class="mode-tab"
          :class="{ active: mode === 'set_email' }"
          @click="mode = 'set_email'"
        >
          绑定新邮箱
        </view>
      </view>

      <view v-if="mode === 'merge_existing' && authStore.isPaired" class="warn-box">
        <text class="warn-text">当前微信账号已绑定伴侣，如需合并已有 Android 账号，请先在「我的」中解除绑定。</text>
      </view>

      <view class="form-group">
        <input
          v-model="email"
          class="er-input"
          type="text"
          placeholder="请输入邮箱地址"
        />

        <view v-if="mode === 'set_email'" class="code-row">
          <input
            v-model="code"
            class="er-input code-input"
            type="number"
            maxlength="6"
            placeholder="6 位验证码"
          />
          <wd-button
            size="small"
            plain
            :loading="sendingCode"
            :disabled="countdown > 0"
            @click="handleSendCode"
          >
            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
          </wd-button>
        </view>

        <input
          v-model="password"
          class="er-input"
          password
          :placeholder="mode === 'merge_existing' ? '请输入该邮箱账号密码' : '设置密码（至少 8 位）'"
        />

        <input
          v-if="mode === 'set_email'"
          v-model="passwordConfirm"
          class="er-input"
          password
          placeholder="再次确认密码"
        />
      </view>

      <view class="action-col">
        <wd-button type="primary" block :loading="loading" @click="handleSubmit">
          {{ mode === 'merge_existing' ? '验证并关联已有账号' : '确认绑定邮箱' }}
        </wd-button>

        <view v-if="showSkip" class="skip-btn" @click="handleSkip">
          暂不绑定，先去配对
        </view>
      </view>
    </view>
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
</style>
