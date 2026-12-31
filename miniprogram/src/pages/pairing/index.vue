<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShareAppMessage, onShow } from '@dcloudio/uni-app'
import AppBackgroundLayer from '@/components/AppBackgroundLayer.vue'
import BindEmailModal from '@/components/BindEmailModal.vue'
import { useI18n } from '@/composables/useI18n'
import { useAuthStore } from '@/stores/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import { useThemeStore } from '@/stores/theme'
import { formatDateOnly, formatUtcToLocalDateTime } from '@/utils/date'

const authStore = useAuthStore()
const remoteConfigStore = useRemoteConfigStore()
const themeStore = useThemeStore()
const { t, applyNavTitle } = useI18n()

const PENDING_BIND_KEY = 'er_pending_bind'

interface PendingBindInfo {
  token: string
  inviter: string
}

function loadPendingBind(): PendingBindInfo | null {
  try {
    const raw = uni.getStorageSync(PENDING_BIND_KEY)
    if (!raw) return null
    const parsed = (typeof raw === 'string' ? JSON.parse(raw) : raw) as Partial<PendingBindInfo>
    const token = String(parsed?.token || '').trim().toUpperCase()
    if (!token) return null
    return {
      token,
      inviter: String(parsed?.inviter || '').trim(),
    }
  } catch {
    return null
  }
}

function savePendingBind(info: PendingBindInfo | null) {
  pendingBind.value = info
  if (info) {
    uni.setStorageSync(PENDING_BIND_KEY, JSON.stringify(info))
  } else {
    uni.removeStorageSync(PENDING_BIND_KEY)
  }
}

const todayStr = formatDateOnly(new Date())
const pendingBind = ref<PendingBindInfo | null>(loadPendingBind())
const startDate = ref('')
const codeTab = ref<'generate' | 'join'>('generate')
const partnerCode = ref('')
const codeStartDate = ref('')
const inviteLoading = ref(false)
const sharePreparing = ref(false)
const joinLoading = ref(false)
const refreshLoading = ref(false)
const showBindEmailModal = ref(false)

const botMode = ref<'create' | 'restore'>('create')
const botNickname = ref('')
const botStartDate = ref('')
const botEmailInput = ref('')
const botLoading = ref(false)
const quickStartLoading = ref(false)

const myInviteCode = computed(() => authStore.couple?.invite_code || '')
const myInviteExpires = computed(() => {
  const raw = authStore.couple?.invite_expires || ''
  return raw ? formatUtcToLocalDateTime(raw) : ''
})

function isCodeExpired(rawExpires?: string): boolean {
  if (!rawExpires) return true
  const ts = Date.parse(rawExpires.includes('T') ? rawExpires : rawExpires.replace(' ', 'T'))
  if (Number.isNaN(ts)) return false
  return ts <= Date.now() + 60 * 1000
}

async function ensureShareTokenSilently() {
  if (sharePreparing.value) return
  const existing = authStore.couple?.invite_code
  if (existing && !isCodeExpired(authStore.couple?.invite_expires)) {
    return
  }
  sharePreparing.value = true
  try {
    await authStore.createInvite()
  } catch {
    // 忽略静默预生成失败
  } finally {
    sharePreparing.value = false
  }
}

onLoad((query) => {
  const rawToken = typeof query?.bind_token === 'string' ? decodeURIComponent(query.bind_token) : ''
  const rawInviter = typeof query?.inviter === 'string' ? decodeURIComponent(query.inviter) : ''
  const cleanToken = rawToken.trim().toUpperCase()
  if (cleanToken.length >= 4) {
    savePendingBind({ token: cleanToken, inviter: rawInviter.trim() })
  }
})

onShow(async () => {
  themeStore.applyNativeChrome()
  applyNavTitle('nav.pairing')
  if (!authStore.isLoggedIn) {
    uni.reLaunch({ url: '/pages/login/index' })
    return
  }
  try {
    const [res] = await Promise.all([
      authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false }),
      remoteConfigStore.fetchPublicConfig(),
    ])
    if (res?.paired) {
      savePendingBind(null)
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
      return
    }
    if (remoteConfigStore.showFriendPairing) {
      const stored = loadPendingBind()
      if (stored && res?.couple?.invite_code && stored.token === res.couple.invite_code) {
        savePendingBind(null)
      } else {
        pendingBind.value = stored
      }
      await ensureShareTokenSilently()
    } else {
      pendingBind.value = null
    }
  } catch {
    // 忽略瞬时网络错误
  }
})

onShareAppMessage(() => {
  if (!remoteConfigStore.showFriendPairing) {
    return {
      title: t('common.appName'),
      path: remoteConfigStore.defaultTabUrl,
    }
  }
  const token = myInviteCode.value
  const inviterName = authStore.user?.nickname || t('common.me')
  if (!token) {
    ensureShareTokenSilently()
    return {
      title: t('pairing.shareCardTitle', { name: inviterName }),
      path: '/pages/pairing/index',
    }
  }
  return {
    title: t('pairing.shareCardTitle', { name: inviterName }),
    path: `/pages/pairing/index?bind_token=${encodeURIComponent(token)}&inviter=${encodeURIComponent(inviterName)}`,
  }
})

function onStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  startDate.value = String(detail?.value || '')
}

function onCodeInput(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  partnerCode.value = String(detail?.value || '').toUpperCase().slice(0, 8)
}

function onCodeStartDateChange(e: unknown) {
  const detail = (e as { detail?: { value?: string } })?.detail
  codeStartDate.value = String(detail?.value || '')
}

async function handleGenerateInvite() {
  if (inviteLoading.value) return
  inviteLoading.value = true
  try {
    await authStore.createInvite()
    uni.showToast({ title: t('pairing.inviteGenToast'), icon: 'none' })
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.inviteGenFail')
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
      uni.showToast({ title: t('pairing.inviteCopied'), icon: 'success' })
    },
  })
}

async function handleJoinByCode() {
  const code = partnerCode.value.trim()
  if (code.length < 4) {
    uni.showToast({ title: t('pairing.needCode'), icon: 'none' })
    return
  }
  if (joinLoading.value) return

  joinLoading.value = true
  try {
    const res = await authStore.joinWithInvite(code, codeStartDate.value || undefined)
    savePendingBind(null)
    uni.showToast({
      title: res.restored ? t('pairing.restoredToast') : t('pairing.joinSuccess'),
      icon: 'none',
      duration: 2200,
    })
    setTimeout(() => {
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.joinFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    joinLoading.value = false
  }
}

async function handleRefreshStatus() {
  if (refreshLoading.value) return
  refreshLoading.value = true
  try {
    const res = await authStore.syncCoupleStatus({ force: true, redirectOnUnbound: false })
    if (res?.paired) {
      savePendingBind(null)
      uni.showToast({ title: t('pairing.pairedToast'), icon: 'success' })
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    } else {
      await ensureShareTokenSilently()
      uni.showToast({ title: t('pairing.notPairedYet'), icon: 'none' })
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.checkFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    refreshLoading.value = false
  }
}

async function handleAcceptPendingBind() {
  const target = pendingBind.value
  if (!target?.token || joinLoading.value) return

  joinLoading.value = true
  try {
    const res = await authStore.joinWithInvite(target.token, startDate.value || undefined)
    savePendingBind(null)
    uni.showToast({
      title: res.restored ? t('pairing.restoredToast') : t('pairing.joinSuccess'),
      icon: 'none',
      duration: 2200,
    })
    setTimeout(() => {
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.joinFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    joinLoading.value = false
  }
}

function handleDismissPendingBind() {
  savePendingBind(null)
}

function handleBrowseUnpaired() {
  authStore.enterUnpairedBrowseMode()
}

function handleBindSuccess() {
  if (authStore.isPaired) {
    uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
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
      uni.showToast({ title: t('pairing.needBotEmail'), icon: 'none' })
      return
    }
    botLoading.value = true
    try {
      const res = await authStore.pairWithBot({ bot_email: email })
      uni.showToast({
        title: res.restored ? t('pairing.botRestoredToast') : t('pairing.botRestoreOk'),
        icon: 'none',
        duration: 2200,
      })
      setTimeout(() => {
        uni.switchTab({ url: '/pages/home/index' })
      }, 500)
    } catch (err) {
      const message = err instanceof Error ? err.message : t('pairing.botRestoreFail')
      uni.showToast({ title: message, icon: 'none' })
    } finally {
      botLoading.value = false
    }
    return
  }

  const nickname = botNickname.value.trim()
  if (!nickname) {
    uni.showToast({ title: t('pairing.needBotNick'), icon: 'none' })
    return
  }
  botLoading.value = true
  try {
    await authStore.pairWithBot({
      nickname,
      start_date: botStartDate.value || undefined,
    })
    uni.showToast({ title: t('pairing.botPairOk'), icon: 'success' })
    setTimeout(() => {
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.botPairFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    botLoading.value = false
  }
}

async function handleQuickStart() {
  if (quickStartLoading.value || botLoading.value) return
  quickStartLoading.value = true
  try {
    await authStore.pairWithBot({ nickname: '小机器人' })
    uni.showToast({ title: t('pairing.quickStartOk'), icon: 'success' })
    setTimeout(() => {
      uni.switchTab({ url: remoteConfigStore.defaultTabUrl })
    }, 500)
  } catch (err) {
    const message = err instanceof Error ? err.message : t('pairing.quickStartFail')
    uni.showToast({ title: message, icon: 'none' })
  } finally {
    quickStartLoading.value = false
  }
}
</script>

<template>
  <view
    class="er-page pairing-page"
    :class="{ 'er-liquid-glass': themeStore.liquidGlass.enabled }"
    :style="themeStore.themeStyleVars"
  >
    <AppBackgroundLayer />
    <view v-if="authStore.isWxPlaceholderEmail" class="er-card tip-banner" @click="showBindEmailModal = true">
      <text class="tip-banner-text">{{ t('pairing.androidBanner') }}</text>
    </view>

    <view v-if="remoteConfigStore.showFriendPairing && pendingBind" class="er-card section-card pending-card">
      <text class="card-title">{{ t('pairing.pendingTitle') }}</text>
      <text class="card-desc">
        {{ t('pairing.pendingDesc', { name: pendingBind.inviter || t('common.ta') }) }}
      </text>

      <picker mode="date" :value="startDate" @change="onStartDateChange">
        <view class="er-input picker-row">
          <text class="picker-label">{{ t('pairing.startDateLabel') }}</text>
          <text class="picker-val">{{ startDate || t('pairing.defaultToday') }}</text>
        </view>
      </picker>

      <view class="btn-row">
        <wd-button type="primary" block :loading="joinLoading" @click="handleAcceptPendingBind">
          {{ t('pairing.pendingAcceptBtn') }}
        </wd-button>
        <wd-button plain block @click="handleDismissPendingBind">
          {{ t('pairing.pendingIgnoreBtn') }}
        </wd-button>
      </view>
    </view>

    <view v-if="remoteConfigStore.showFriendPairing" class="er-card section-card">
      <text class="card-title">{{ t('pairing.shareModeTitle') }}</text>
      <text class="card-desc">{{ t('pairing.shareModeDesc') }}</text>

      <view class="btn-row">
        <button
          class="share-primary-btn"
          open-type="share"
          :disabled="!myInviteCode && sharePreparing"
        >
          {{ !myInviteCode && sharePreparing ? t('pairing.sharePreparing') : t('pairing.shareBtn') }}
        </button>
        <wd-button plain block :loading="refreshLoading" @click="handleRefreshStatus">
          {{ t('pairing.refreshStatus') }}
        </wd-button>
      </view>
    </view>

    <view v-if="remoteConfigStore.showFriendPairing" class="er-card section-card">
      <text class="card-title">{{ t('pairing.codeModeTitle') }}</text>
      <view class="bot-tabs">
        <view
          class="bot-tab"
          :class="{ active: codeTab === 'generate' }"
          @click="codeTab = 'generate'"
        >
          <text class="bot-tab-text">{{ t('pairing.codeGenTab') }}</text>
        </view>
        <view
          class="bot-tab"
          :class="{ active: codeTab === 'join' }"
          @click="codeTab = 'join'"
        >
          <text class="bot-tab-text">{{ t('pairing.codeJoinTab') }}</text>
        </view>
      </view>

      <template v-if="codeTab === 'generate'">
        <text class="card-desc">{{ t('pairing.mode1Desc') }}</text>
        <view v-if="myInviteCode" class="invite-box" @click="handleCopyInvite">
          <text class="invite-code">{{ myInviteCode }}</text>
          <text class="invite-hint">{{ t('pairing.copyHint', { exp: myInviteExpires || t('pairing.within24h') }) }}</text>
        </view>
        <view class="btn-row">
          <wd-button type="primary" block :loading="inviteLoading" @click="handleGenerateInvite">
            {{ myInviteCode ? t('pairing.refreshInvite') : t('pairing.genInvite') }}
          </wd-button>
          <wd-button plain block :loading="refreshLoading" @click="handleRefreshStatus">
            {{ t('pairing.refreshStatus') }}
          </wd-button>
        </view>
      </template>

      <template v-else>
        <input
          class="er-input code-upper"
          :value="partnerCode"
          type="text"
          maxlength="8"
          :placeholder="t('pairing.codePlaceholder')"
          @input="onCodeInput"
        />
        <picker mode="date" :value="codeStartDate" :end="todayStr" @change="onCodeStartDateChange">
          <view class="er-input picker-row">
            <text class="picker-label">{{ t('pairing.startDateLabel') }}</text>
            <text class="picker-val">{{ codeStartDate || t('pairing.defaultToday') }}</text>
          </view>
        </picker>
        <wd-button type="primary" block :loading="joinLoading" @click="handleJoinByCode">
          {{ t('pairing.joinNow') }}
        </wd-button>
      </template>
    </view>

    <view v-if="remoteConfigStore.showSoloPairing" class="er-card section-card">
      <text class="card-title">{{
        remoteConfigStore.showFriendPairing ? t('pairing.soloModeTitle') : t('pairing.soloModeTitleStandalone')
      }}</text>
      <view class="bot-tabs">
        <view
          class="bot-tab"
          :class="{ active: botMode === 'create' }"
          @click="botMode = 'create'"
        >
          <text class="bot-tab-text">{{ t('pairing.botCreateTab') }}</text>
        </view>
        <view
          class="bot-tab"
          :class="{ active: botMode === 'restore' }"
          @click="botMode = 'restore'"
        >
          <text class="bot-tab-text">{{ t('pairing.botRestoreTab') }}</text>
        </view>
      </view>

      <template v-if="botMode === 'create'">
        <text class="card-desc">{{ t('pairing.botCreateDesc') }}</text>
        <input
          v-model="botNickname"
          class="er-input"
          type="text"
          maxlength="40"
          :placeholder="t('pairing.botNickPlaceholder')"
        />
        <picker mode="date" :value="botStartDate" :end="todayStr" @change="onBotStartDateChange">
          <view class="er-input picker-row">
            <text class="picker-label">{{ t('pairing.startDateLabel') }}</text>
            <text class="picker-val">{{ botStartDate || t('pairing.defaultToday') }}</text>
          </view>
        </picker>
        <wd-button type="primary" block :loading="botLoading" @click="handlePairBot">
          {{ t('pairing.botCreateBtn') }}
        </wd-button>
      </template>

      <template v-else>
        <text class="card-desc">{{ t('pairing.botRestoreDesc') }}</text>
        <input
          v-model="botEmailInput"
          class="er-input"
          type="text"
          maxlength="120"
          :placeholder="t('pairing.botEmailPlaceholder')"
        />
        <wd-button type="primary" block :loading="botLoading" @click="handlePairBot">
          {{ t('pairing.botRestoreBtn') }}
        </wd-button>
      </template>
    </view>

    <view v-else class="er-card section-card">
      <wd-button type="primary" block :loading="quickStartLoading" @click="handleQuickStart">
        {{ t('pairing.quickStartBtn') }}
      </wd-button>
    </view>

    <view class="footer-links">
      <text class="footer-btn" @click="handleBrowseUnpaired">{{ t('pairing.browseUnpaired') }}</text>
      <text class="footer-sep">|</text>
      <text class="footer-btn danger" @click="authStore.logout">{{ t('pairing.logout') }}</text>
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

.pending-card {
  border: 2rpx solid var(--er-primary);
}

.share-primary-btn {
  width: 100%;
  height: 84rpx;
  line-height: 84rpx;
  border-radius: 999rpx;
  background-color: var(--er-primary-dark);
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 600;
  border: none;
  padding: 0 24rpx;

  &::after {
    border: none;
  }

  &[disabled] {
    opacity: 0.6;
  }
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
