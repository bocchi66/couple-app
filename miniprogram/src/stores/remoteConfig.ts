import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { http } from '@/api/http'
import type { WechatPublicConfigResponse } from '@/types/api'

const REMOTE_CONFIG_KEY = 'er_remote_config_v1'
const FETCH_COOLDOWN_MS = 10000

interface StoredRemoteConfig {
  showDiary: boolean
  diaryUnavailable: boolean
  showPartnerCard: boolean
  showFriendPairing: boolean
  showSoloPairing: boolean
  showMap: boolean
  showAlbum: boolean
  showSponsor: boolean
  showHome: boolean
  showHouse: boolean
}

function defaultStoredConfig(): StoredRemoteConfig {
  return {
    showDiary: false,
    diaryUnavailable: true,
    showPartnerCard: false,
    showFriendPairing: false,
    showSoloPairing: false,
    showMap: false,
    showAlbum: false,
    showSponsor: false,
    showHome: false,
    showHouse: false,
  }
}

function loadCachedConfig(): StoredRemoteConfig {
  try {
    const raw = uni.getStorageSync(REMOTE_CONFIG_KEY)
    if (!raw) return defaultStoredConfig()
    const parsed = (typeof raw === 'string' ? JSON.parse(raw) : raw) as Partial<StoredRemoteConfig>
    return {
      showDiary: Boolean(parsed?.showDiary),
      diaryUnavailable: parsed?.diaryUnavailable === undefined ? true : Boolean(parsed.diaryUnavailable),
      showPartnerCard: Boolean(parsed?.showPartnerCard),
      showFriendPairing: Boolean(parsed?.showFriendPairing),
      showSoloPairing: Boolean(parsed?.showSoloPairing),
      showMap: Boolean(parsed?.showMap),
      showAlbum: Boolean(parsed?.showAlbum),
      showSponsor: Boolean(parsed?.showSponsor),
      showHome: Boolean(parsed?.showHome),
      showHouse: Boolean(parsed?.showHouse),
    }
  } catch {
    return defaultStoredConfig()
  }
}

export const useRemoteConfigStore = defineStore('remoteConfig', () => {
  const initial = loadCachedConfig()
  const showDiary = ref<boolean>(initial.showDiary)
  const diaryUnavailable = ref<boolean>(initial.diaryUnavailable)
  const showPartnerCard = ref<boolean>(initial.showPartnerCard)
  const showFriendPairing = ref<boolean>(initial.showFriendPairing)
  const showSoloPairing = ref<boolean>(initial.showSoloPairing)
  const showMap = ref<boolean>(initial.showMap)
  const showAlbum = ref<boolean>(initial.showAlbum)
  const showSponsor = ref<boolean>(initial.showSponsor)
  const showHome = ref<boolean>(initial.showHome)
  const showHouse = ref<boolean>(initial.showHouse)
  const isDiaryContentBlocked = computed(() => !showDiary.value || diaryUnavailable.value)
  const defaultTabUrl = computed(() => (showHome.value ? '/pages/home/index' : '/pages/diary/index'))
  const lastFetchedAt = ref<number>(0)
  let inflight: Promise<boolean> | null = null

  function persist() {
    try {
      uni.setStorageSync(
        REMOTE_CONFIG_KEY,
        JSON.stringify({
          showDiary: showDiary.value,
          diaryUnavailable: diaryUnavailable.value,
          showPartnerCard: showPartnerCard.value,
          showFriendPairing: showFriendPairing.value,
          showSoloPairing: showSoloPairing.value,
          showMap: showMap.value,
          showAlbum: showAlbum.value,
          showSponsor: showSponsor.value,
          showHome: showHome.value,
          showHouse: showHouse.value,
        })
      )
    } catch {
      // ignore storage error
    }
  }

  async function fetchPublicConfig(force = false): Promise<boolean> {
    if (!force && lastFetchedAt.value > 0 && Date.now() - lastFetchedAt.value < FETCH_COOLDOWN_MS) {
      return showDiary.value
    }
    if (inflight) return inflight

    inflight = http
      .get<WechatPublicConfigResponse>('/api/wechat/public-config', undefined, false)
      .then((res) => {
        showDiary.value = Boolean(res?.show_diary)
        diaryUnavailable.value = Boolean(res?.diary_unavailable)
        showPartnerCard.value = Boolean(res?.show_partner_card)
        showFriendPairing.value = Boolean(res?.show_friend_pairing)
        showSoloPairing.value = Boolean(res?.show_solo_pairing)
        showMap.value = Boolean(res?.show_map)
        showAlbum.value = Boolean(res?.show_album)
        showSponsor.value = Boolean(res?.show_sponsor)
        showHome.value = Boolean(res?.show_home)
        showHouse.value = Boolean(res?.show_house)
        lastFetchedAt.value = Date.now()
        persist()
        return showDiary.value
      })
      .catch(() => showDiary.value)
      .finally(() => {
        inflight = null
      })

    return inflight
  }

  return {
    showDiary,
    diaryUnavailable,
    showPartnerCard,
    showFriendPairing,
    showSoloPairing,
    showMap,
    showAlbum,
    showSponsor,
    showHome,
    showHouse,
    isDiaryContentBlocked,
    defaultTabUrl,
    fetchPublicConfig,
  }
})
