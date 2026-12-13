<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { sendEmailCode } from '@/api/auth'
import BindEmailModal from '@/components/BindEmailModal.vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'

const authStore = useAuthStore()
const themeStore = useThemeStore()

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

onShow(() => {
  themeStore.applyNativeChrome()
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
    uni.switchTab({ url: '/pages/home/index' })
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
  if (wxLoading.value) return
  wxLoading.value = true
  try {
    const res = await authStore.loginWithWechat()
    await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })

    if (authStore.isPaired) {
      uni.showToast({ title: '登录成功', icon: 'success' })
      uni.switchTab({ url: '/pages/home/index' })
      return
    }

    if (res.is_new_user && res.is_wx_placeholder_email) {
      showBindEmailModal.value = true
      return
    }

    uni.showToast({ title: '登录成功', icon: 'success' })
    uni.reLaunch({ url: '/pages/pairing/index' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '微信登录失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    wxLoading.value = false
  }
}

async function handleSendRegisterCode() {
  const trimmed = email.value.trim().toLowerCase()
  if (!trimmed || !trimmed.includes('@')) {
    uni.showToast({ title: '请输入有效的邮箱地址', icon: 'none' })
    return
  }
  if (sendingCode.value || countdown.value > 0) return

  sendingCode.value = true
  try {
    const res = await sendEmailCode('register', trimmed)
    uni.showToast({ title: res.message || '验证码已发送', icon: 'none' })
    startCountdown()
  } catch (err) {
    const message = err instanceof Error ? err.message : '发送验证码失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    sendingCode.value = false
  }
}

async function handleEmailSubmit() {
  if (emailLoading.value) return
  const trimmedEmail = email.value.trim().toLowerCase()
  if (!trimmedEmail || !trimmedEmail.includes('@')) {
    uni.showToast({ title: '请输入有效的邮箱地址', icon: 'none' })
    return
  }
  if (password.value.length < 8) {
    uni.showToast({ title: '密码长度至少需要 8 位', icon: 'none' })
    return
  }

  if (isRegisterMode.value) {
    if (!nickname.value.trim()) {
      uni.showToast({ title: '请填写你的昵称', icon: 'none' })
      return
    }
    if (!/^\d{6}$/.test(code.value.trim())) {
      uni.showToast({ title: '请输入 6 位邮箱验证码', icon: 'none' })
      return
    }
    if (password.value !== passwordConfirm.value) {
      uni.showToast({ title: '两次输入的密码不一致', icon: 'none' })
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
    uni.showToast({ title: isRegisterMode.value ? '注册并登录成功' : '登录成功', icon: 'success' })
    navigateAfterAuth()
  } catch (err) {
    const message = err instanceof Error ? err.message : '邮箱登录失败'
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
  <view class="er-page login-page" :style="themeStore.themeStyleVars">
    <view class="brand-header">
      <text class="brand-title">我们俩</text>
      <text class="brand-sub">只属于两个人的私密空间 · 双端数据互通</text>
    </view>

    <view class="er-card login-card">
      <wd-button type="primary" block :loading="wxLoading" @click="handleWechatLogin">
        微信一键登录
      </wd-button>

      <view class="divider-row" @click="showEmailSection = !showEmailSection">
        <text class="divider-link">
          {{ showEmailSection ? '收起邮箱登录 / 注册 ▲' : '使用邮箱账号登录或注册 ▼' }}
        </text>
      </view>

      <view v-if="showEmailSection" class="email-section">
        <view class="mode-switch">
          <view
            class="switch-item"
            :class="{ active: !isRegisterMode }"
            @click="isRegisterMode = false"
          >
            邮箱登录
          </view>
          <view
            class="switch-item"
            :class="{ active: isRegisterMode }"
            @click="isRegisterMode = true"
          >
            注册新号
          </view>
        </view>

        <view class="form-col">
          <input
            v-if="isRegisterMode"
            v-model="nickname"
            class="er-input"
            type="text"
            maxlength="40"
            placeholder="你的昵称"
          />

          <input
            v-model="email"
            class="er-input"
            type="text"
            placeholder="邮箱地址"
          />

          <view v-if="isRegisterMode" class="code-row">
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
              @click="handleSendRegisterCode"
            >
              {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
            </wd-button>
          </view>

          <input
            v-model="password"
            class="er-input"
            password
            placeholder="密码（至少 8 位）"
          />

          <input
            v-if="isRegisterMode"
            v-model="passwordConfirm"
            class="er-input"
            password
            placeholder="确认密码"
          />

          <wd-button plain block :loading="emailLoading" @click="handleEmailSubmit">
            {{ isRegisterMode ? '注册并登录' : '邮箱登录' }}
          </wd-button>
        </view>
      </view>
    </view>

    <BindEmailModal
      v-model="showBindEmailModal"
      :show-skip="true"
      @success="handleBindModalDone"
      @skip="handleBindModalDone"
    />
  </view>
</template>

<style lang="scss" scoped>
.login-page {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 36rpx;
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
</style>
