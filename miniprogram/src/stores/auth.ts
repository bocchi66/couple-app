import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from '@/api/http'
import {
  bindEmailMerge,
  bindEmailSet,
  emailLogin,
  registerWithCode,
  unbindWechat,
  updateUserProfile,
  wechatLogin,
} from '@/api/auth'
import { useRemoteConfigStore } from '@/stores/remoteConfig'
import {
  createCoupleInvite,
  fetchCoupleMe,
  joinCouple,
  pairBot,
  unbindCouple,
  updateBotPartner,
  updateCoupleCustomTags,
  updateCoupleHomeTitle,
  updateCoupleStartDate,
} from '@/api/couple'
import type {
  CoupleMeResponse,
  CoupleRecord,
  MoodOption,
  PartnerRecord,
  RegisterWithCodePayload,
  UserRecord,
} from '@/types/api'

const COUPLE_STORAGE_KEY = 'er_couple_state'
const UNPAIRED_BROWSE_KEY = 'er_unpaired_browse'

function loadStoredJson<T>(key: string): T | null {
  try {
    const raw = uni.getStorageSync(key)
    if (!raw) return null
    return typeof raw === 'string' ? (JSON.parse(raw) as T) : (raw as T)
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(String(uni.getStorageSync(TOKEN_STORAGE_KEY) || ''))
  const user = ref<UserRecord | null>(loadStoredJson<UserRecord>(USER_STORAGE_KEY))

  const storedCoupleState = loadStoredJson<CoupleMeResponse>(COUPLE_STORAGE_KEY)
  const paired = ref<boolean>(Boolean(storedCoupleState?.paired))
  const couple = ref<CoupleRecord | null>(storedCoupleState?.couple ?? null)
  const partner = ref<PartnerRecord | null>(storedCoupleState?.partner ?? null)
  const unpairedBrowseMode = ref<boolean>(uni.getStorageSync(UNPAIRED_BROWSE_KEY) === '1')
  const lastSyncAt = ref<number>(0)
  let pendingSync: Promise<CoupleMeResponse | null> | null = null

  const isLoggedIn = computed(() => Boolean(token.value && user.value?.id))
  const isPaired = computed(() => paired.value || Boolean(user.value?.couple && couple.value?.user_b))
  const isBotPartner = computed(() => Boolean(couple.value?.is_bot_partner || partner.value?.is_bot))
  const isWechatBound = computed(() => Boolean(user.value?.wx_openid_bound || user.value?.wx_openid))
  const isWxPlaceholderEmail = computed(() =>
    Boolean(user.value?.is_wx_placeholder_email || /^wx_[a-f0-9]+@wx\.local$/i.test(user.value?.email || ''))
  )

  function persistUser(nextUser: UserRecord | null) {
    user.value = nextUser
    if (nextUser) {
      uni.setStorageSync(USER_STORAGE_KEY, JSON.stringify(nextUser))
    } else {
      uni.removeStorageSync(USER_STORAGE_KEY)
    }
  }

  function persistCoupleState(next: CoupleMeResponse) {
    paired.value = next.paired
    couple.value = next.couple
    partner.value = next.partner
    uni.setStorageSync(COUPLE_STORAGE_KEY, JSON.stringify(next))
    if (user.value) {
      persistUser({
        ...user.value,
        couple: next.couple?.id || '',
      })
    }
  }

  function setUnpairedBrowseMode(enabled: boolean) {
    unpairedBrowseMode.value = enabled
    if (enabled) {
      uni.setStorageSync(UNPAIRED_BROWSE_KEY, '1')
    } else {
      uni.removeStorageSync(UNPAIRED_BROWSE_KEY)
    }
  }

  function setSession(nextToken: string, nextUser: UserRecord) {
    token.value = nextToken
    uni.setStorageSync(TOKEN_STORAGE_KEY, nextToken)
    persistUser(nextUser)
  }

  function clearSession() {
    token.value = ''
    paired.value = false
    couple.value = null
    partner.value = null
    lastSyncAt.value = 0
    uni.removeStorageSync(TOKEN_STORAGE_KEY)
    uni.removeStorageSync(COUPLE_STORAGE_KEY)
    setUnpairedBrowseMode(false)
    persistUser(null)
  }

  async function syncCoupleStatus(options?: {
    force?: boolean
    redirectOnUnbound?: boolean
  }): Promise<CoupleMeResponse | null> {
    if (!isLoggedIn.value) return null
    const force = Boolean(options?.force)
    const redirectOnUnbound = options?.redirectOnUnbound !== false

    if (!force && lastSyncAt.value > 0 && Date.now() - lastSyncAt.value < 4000) {
      return {
        paired: paired.value,
        couple: couple.value,
        partner: partner.value,
      }
    }

    if (pendingSync) return pendingSync

    const wasPaired = paired.value
    pendingSync = fetchCoupleMe()
      .then((res) => {
        lastSyncAt.value = Date.now()
        if (wasPaired && !res.paired) {
          persistCoupleState({ paired: false, couple: null, partner: null })
          setUnpairedBrowseMode(false)
          uni.showToast({
            title: '对方已解除伴侣绑定',
            icon: 'none',
            duration: 2500,
          })
          if (redirectOnUnbound) {
            uni.reLaunch({ url: '/pages/pairing/index' })
          }
          return res
        }

        persistCoupleState(res)
        if (res.paired) {
          setUnpairedBrowseMode(false)
        }
        return res
      })
      .finally(() => {
        pendingSync = null
      })

    return pendingSync
  }

  async function loginWithWechat(nickname?: string) {
    const loginRes = await new Promise<UniApp.LoginRes>((resolve, reject) => {
      uni.login({
        provider: 'weixin',
        success: resolve,
        fail: reject,
      })
    })
    if (!loginRes.code) {
      throw new Error('未获取到微信登录凭证')
    }
    const res = await wechatLogin(loginRes.code, nickname)
    setSession(res.token, res.record)
    return res
  }

  async function loginWithEmail(identity: string, password: string) {
    const res = await emailLogin(identity, password)
    setSession(res.token, res.record)
    return res
  }

  async function registerAndLoginWithEmail(payload: RegisterWithCodePayload) {
    await registerWithCode(payload)
    return loginWithEmail(payload.email, payload.password)
  }

  async function bindExistingEmail(email: string, password: string) {
    const res = await bindEmailMerge(email, password)
    setSession(res.token, res.record)
    await syncCoupleStatus({ force: true, redirectOnUnbound: false })
    return res
  }

  async function bindNewEmail(payload: {
    email: string
    password: string
    passwordConfirm: string
    code: string
  }) {
    const res = await bindEmailSet(payload)
    setSession(res.token, res.record)
    return res
  }

  async function unbindWechatAccount() {
    const res = await unbindWechat()
    if (res.record) {
      persistUser({
        ...user.value,
        ...res.record,
      })
    }
    return res
  }

  async function createInvite() {
    const res = await createCoupleInvite()
    await syncCoupleStatus({ force: true, redirectOnUnbound: false })
    return res
  }

  async function joinWithInvite(inviteCode: string, startDate?: string) {
    const res = await joinCouple(inviteCode, startDate)
    lastSyncAt.value = Date.now()
    setUnpairedBrowseMode(false)
    persistCoupleState({
      paired: res.paired,
      couple: res.couple,
      partner: res.partner,
    })
    return res
  }

  async function updateStartDate(startDate: string) {
    const res = await updateCoupleStartDate(startDate)
    if (res.couple) {
      persistCoupleState({
        paired: paired.value,
        couple: res.couple,
        partner: partner.value,
      })
    }
    return res
  }

  async function updateHomeTitle(homeTitle: string) {
    const res = await updateCoupleHomeTitle(homeTitle)
    if (res.couple) {
      persistCoupleState({
        paired: paired.value,
        couple: res.couple,
        partner: partner.value,
      })
    }
    return res
  }

  async function updateCustomTags(payload: {
    custom_moods?: MoodOption[]
    diary_mood_tags?: string[]
    diary_weather_tags?: string[]
  }) {
    const res = await updateCoupleCustomTags(payload)
    if (res.couple) {
      persistCoupleState({
        paired: paired.value,
        couple: res.couple,
        partner: partner.value,
      })
    }
    return res
  }

  async function unbindCurrentCouple() {
    await unbindCouple()
    lastSyncAt.value = Date.now()
    persistCoupleState({ paired: false, couple: null, partner: null })
    setUnpairedBrowseMode(false)
    uni.reLaunch({ url: '/pages/pairing/index' })
  }

  async function pairWithBot(payload: {
    nickname?: string
    start_date?: string
    bot_email?: string
  }) {
    const res = await pairBot(payload)
    lastSyncAt.value = Date.now()
    setUnpairedBrowseMode(false)
    persistCoupleState({
      paired: res.paired,
      couple: res.couple,
      partner: res.partner,
    })
    return res
  }

  async function updateBotProfile(payload: {
    nickname?: string
    avatar_key?: string
  }) {
    const res = await updateBotPartner(payload)
    if (res.partner) {
      persistCoupleState({
        paired: paired.value,
        couple: couple.value,
        partner: res.partner,
      })
    }
    return res
  }

  async function updateMyProfile(
    payload: Partial<Pick<UserRecord, 'nickname' | 'birthday' | 'birthday_lunar' | 'avatar_key'>>
  ) {
    if (!user.value?.id) {
      throw new Error('请先登录')
    }
    const updated = await updateUserProfile(user.value.id, payload)
    persistUser({
      ...user.value,
      ...updated,
    })
    return user.value
  }

  function enterUnpairedBrowseMode() {
    setUnpairedBrowseMode(true)
    uni.switchTab({ url: useRemoteConfigStore().defaultTabUrl })
  }

  function logout() {
    clearSession()
    uni.reLaunch({ url: '/pages/login/index' })
  }

  return {
    token,
    user,
    paired,
    couple,
    partner,
    unpairedBrowseMode,
    isLoggedIn,
    isPaired,
    isBotPartner,
    isWechatBound,
    isWxPlaceholderEmail,
    setSession,
    clearSession,
    syncCoupleStatus,
    loginWithWechat,
    loginWithEmail,
    registerAndLoginWithEmail,
    bindExistingEmail,
    bindNewEmail,
    unbindWechatAccount,
    createInvite,
    joinWithInvite,
    pairWithBot,
    updateBotProfile,
    updateStartDate,
    updateHomeTitle,
    updateCustomTags,
    unbindCurrentCouple,
    updateMyProfile,
    enterUnpairedBrowseMode,
    logout,
  }
})
