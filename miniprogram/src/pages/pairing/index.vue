<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import BindEmailModal from '@/components/BindEmailModal.vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { formatDateOnly } from '@/utils/date'

const authStore = useAuthStore()
const themeStore = useThemeStore()

const todayStr = formatDateOnly(new Date())
const partnerCode = ref('')
const startDate = ref('')
const inviteLoading = ref(false)
const joinLoading = ref(false)
const refreshLoading = ref(false)
const showBindEmailModal = ref(false)

const botMode = ref<'create' | 'restore'>('create')
const botNickname = ref('')
const botStartDate = ref('')
const botEmailInput = ref('')
const botLoading = ref(false)

const myInviteCode = computed(() => authStore.couple?.invite_code || '')
const myInviteExpires = computed(() => {
  const raw = authStore.couple?.invite_expires || ''
  return raw ? raw.slice(0, 16).replace('T', ' ') : ''
})

onShow(async () => {
  themeStore.applyNativeChrome()
  if (!authStore.isLoggedIn) {
    uni.reLaunch({ url: '/pages/login/index' })
    return
  }
  try {
    const res = await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })
    if (res?.paired) {
      uni.switchTab({ url: '/pages/home/index' })
    }
  } catch {
    // 忽略瞬时网络错误
  }
})

function onCodeInput(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  partnerCode.value = String(detail?.value || '').toUpperCase().slice(0, 8)
}

function onStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  startDate.value = String(detail?.value || '')
}

async function handleGenerateInvite() {
  if (inviteLoading.value) return
  inviteLoading.value = true
  try {
    await authStore.createInvite()
    uni.showToast({ title: '已生成邀请码，24 小时内有效', icon: 'none' })
  } catch (err) {
    const message = err instanceof Error ? err.message : '生成邀请码失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    inviteLoading.value = false
  }
}

function handleCopyInvite() {
  if (!myInviteCode.value) return
  uni.setClipboardData({
    data: myInviteCode.value,
    success: () => {
      uni.showToast({ title: '已复制邀请码', icon: 'success' })
    },
  })
}

async function handleRefreshStatus() {
  if (refreshLoading.value) return
  refreshLoading.value = true
  try {
    const res = await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })
    if (res?.paired) {
      uni.showToast({ title: '配对完成！', icon: 'success' })
      uni.switchTab({ url: '/pages/home/index' })
    } else {
      uni.showToast({ title: '对方还没有输入邀请码', icon: 'none' })
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : '检查状态失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    refreshLoading.value = false
  }
}

async function handleJoin() {
  const code = partnerCode.value.trim()
  if (code.length < 4) {
    uni.showToast({ title: '请输入对方发给你的 6 位邀请码', icon: 'none' })
    return
  }
  if (joinLoading.value) return

  joinLoading.value = true
  try {
    const res = await authStore.joinWithInvite(code, startDate.value || undefined)
    uni.showToast({
      title: res.restored ? '欢迎回来！已自动恢复历史回忆 💗' : '配对成功 💗',
      icon: 'none',
      duration: 2200,
    })
    setTimeout(() => {
      uni.switchTab({ url: '/pages/home/index' })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : '配对失败，请检查邀请码'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    joinLoading.value = false
  }
}

function handleBrowseUnpaired() {
  authStore.enterUnpairedBrowseMode()
}

function handleBindSuccess() {
  if (authStore.isPaired) {
    uni.switchTab({ url: '/pages/home/index' })
  }
}

function onBotStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  botStartDate.value = String(detail?.value || '')
}

async function handlePairBot() {
  if (botLoading.value) return
  if (botMode.value === 'restore') {
    const email = botEmailInput.value.trim()
    if (!email) {
      uni.showToast({ title: '请输入已绑定过的人机邮箱地址', icon: 'none' })
      return
    }
    botLoading.value = true
    try {
      const res = await authStore.pairWithBot({ bot_email: email })
      uni.showToast({
        title: res.restored ? '已恢复原人机与历史数据 💗' : '人机恢复成功 💗',
        icon: 'none',
        duration: 2200,
      })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/home/index' })
      }, 500)
    } catch (err) {
      const message = err instanceof Error ? err.message : '恢复人机失败'
      uni.showToast({ title: message, icon: 'none' })
    } finally {
      botLoading.value = false
    }
    return
  }

  const nickname = botNickname.value.trim()
  if (!nickname) {
    uni.showToast({ title: '请输入人机昵称', icon: 'none' })
    return
  }
  botLoading.value = true
  try {
    await authStore.pairWithBot({
      nickname,
      start_date: botStartDate.value || undefined,
    })
    uni.showToast({ title: '人机配对成功 💗', icon: 'success' })
    setTimeout(() => {
      uni.switchTab({ url: '/pages/home/index' })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : '人机配对失败'
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    botLoading.value = false
  }
}
</script>

<template>
  <view class="er-page pairing-page" :style="themeStore.themeStyleVars">
    <view v-if="authStore.isWxPlaceholderEmail" class="er-card tip-banner" @click="showBindEmailModal = true">
      <text class="tip-banner-text">已有 Android 端账号？点此关联旧账号并恢复历史空间 →</text>
    </view>

    <view class="er-card section-card">
      <text class="card-title">方式一：生成我的邀请码</text>
      <text class="card-desc">把 6 位邀请码发给 TA，对方输入后即可绑定同一空间（若曾解绑将自动恢复历史数据）。</text>

      <view v-if="myInviteCode" class="invite-box" @click="handleCopyInvite">
        <text class="invite-code">{{ myInviteCode }}</text>
        <text class="invite-hint">点击复制 · 有效期至 {{ myInviteExpires || '24 小时内' }}</text>
      </view>

      <view class="btn-row">
        <wd-button type="primary" block :loading="inviteLoading" @click="handleGenerateInvite">
          {{ myInviteCode ? '刷新邀请码' : '生成邀请码' }}
        </wd-button>
        <wd-button plain block :loading="refreshLoading" @click="handleRefreshStatus">
          刷新配对状态
        </wd-button>
      </view>
    </view>

    <view class="er-card section-card">
      <text class="card-title">方式二：输入对方的邀请码</text>
      <input
        :value="partnerCode"
        class="er-input code-upper"
        type="text"
        maxlength="8"
        placeholder="输入 6 位邀请码"
        @input="onCodeInput"
      />

      <picker mode="date" :value="startDate" @change="onStartDateChange">
        <view class="er-input picker-row">
          <text class="picker-label">在一起的日期（可选）</text>
          <text class="picker-val">{{ startDate || '默认今天' }}</text>
        </view>
      </picker>

      <wd-button type="primary" block :loading="joinLoading" @click="handleJoin">
        立即配对
      </wd-button>
    </view>

    <view class="er-card section-card">
      <text class="card-title">方式三：设置为人机伴侣（单人体验）</text>
      <view class="bot-tabs">
        <view
          class="bot-tab"
          :class="{ active: botMode === 'create' }"
          @click="botMode = 'create'"
        >
          <text class="bot-tab-text">新建人机</text>
        </view>
        <view
          class="bot-tab"
          :class="{ active: botMode === 'restore' }"
          @click="botMode = 'restore'"
        >
          <text class="bot-tab-text">邮箱恢复原人机</text>
        </view>
      </view>

      <template v-if="botMode === 'create'">
        <text class="card-desc">输入人机昵称即可自动配对进入，头像可在配对后前往「我的」页面设置。</text>
        <input
          v-model="botNickname"
          class="er-input"
          type="text"
          maxlength="40"
          placeholder="人机昵称（例如：小机器人）"
        />
        <picker mode="date" :value="botStartDate" :end="todayStr" @change="onBotStartDateChange">
          <view class="er-input picker-row">
            <text class="picker-label">在一起的日期（可选）</text>
            <text class="picker-val">{{ botStartDate || '默认今天' }}</text>
          </view>
        </picker>
        <wd-button type="primary" block :loading="botLoading" @click="handlePairBot">
          创建人机并自动配对进入
        </wd-button>
      </template>

      <template v-else>
        <text class="card-desc">输入此前绑定过并保存的人机邮箱地址，可恢复原人机与全部历史数据。</text>
        <input
          v-model="botEmailInput"
          class="er-input"
          type="text"
          maxlength="120"
          placeholder="已绑定的人机邮箱"
        />
        <wd-button type="primary" block :loading="botLoading" @click="handlePairBot">
          验证邮箱并恢复原人机
        </wd-button>
      </template>
    </view>

    <view class="footer-links">
      <text class="footer-btn" @click="handleBrowseUnpaired">暂不绑定，先去逛逛</text>
      <text class="footer-sep">|</text>
      <text class="footer-btn danger" @click="authStore.logout">退出登录</text>
    </view>

    <BindEmailModal v-model="showBindEmailModal" @success="handleBindSuccess" />
  </view>
</template>

<style lang="scss" scoped>
.pairing-page {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.tip-banner {
  background-color: rgba(232, 160, 168, 0.16);
  padding: 24rpx 28rpx;
}

.tip-banner-text {
  font-size: 25rpx;
  color: var(--er-primary-dark);
  font-weight: 500;
}

.section-card {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.card-title {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--er-primary-dark);
}

.card-desc {
  font-size: 25rpx;
  line-height: 1.55;
  color: var(--er-text-muted);
}

.invite-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  padding: 24rpx;
  border-radius: 24rpx;
  background-color: var(--er-bg);
  border: 1rpx dashed var(--er-primary);
}

.invite-code {
  font-size: 48rpx;
  font-weight: 700;
  letter-spacing: 10rpx;
  color: var(--er-primary-dark);
}

.invite-hint {
  font-size: 22rpx;
  color: var(--er-text-muted);
}

.btn-row {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.er-input {
  height: 84rpx;
  padding: 0 24rpx;
  background-color: var(--er-bg);
  border-radius: 20rpx;
  font-size: 28rpx;
  color: var(--er-text);
  border: 1rpx solid var(--er-border);
  box-sizing: border-box;
}

.code-upper {
  letter-spacing: 4rpx;
  font-weight: 600;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picker-label {
  font-size: 26rpx;
  color: var(--er-text-muted);
}

.picker-val {
  font-size: 26rpx;
  color: var(--er-text);
}

.footer-links {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24rpx;
  padding: 16rpx 0 32rpx;
}

.footer-btn {
  font-size: 26rpx;
  color: var(--er-text-muted);

  &.danger {
    color: var(--er-primary-dark);
  }
}

.footer-sep {
  font-size: 24rpx;
  color: var(--er-border);
}

.bot-tabs {
  display: flex;
  gap: 12rpx;
}

.bot-tab {
  flex: 1;
  text-align: center;
  padding: 12rpx 0;
  border-radius: 18rpx;
  background-color: var(--er-bg);

  &.active {
    background-color: var(--er-pill-bg);

    .bot-tab-text {
      color: var(--er-primary-dark);
      font-weight: 600;
    }
  }
}

.bot-tab-text {
  font-size: 25rpx;
  color: var(--er-text);
}
</style>
