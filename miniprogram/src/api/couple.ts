import { http } from './http'
import type {
  CoupleInviteResponse,
  CoupleJoinResponse,
  CoupleMeResponse,
  CoupleUpdateResponse,
  MoodOption,
  UpdateBotResponse,
} from '@/types/api'

export function fetchCoupleMe() {
  return http.get<CoupleMeResponse>('/api/couple/me')
}

export function createCoupleInvite() {
  return http.post<CoupleInviteResponse>('/api/couple/invite')
}

export function joinCouple(inviteCode: string, startDate?: string) {
  const payload: Record<string, unknown> = { invite_code: inviteCode }
  if (startDate) {
    payload.start_date = startDate
  }
  return http.post<CoupleJoinResponse>('/api/couple/join', payload)
}

export function updateCoupleStartDate(startDate: string) {
  return http.post<CoupleUpdateResponse>('/api/couple/start-date', {
    start_date: startDate,
  })
}

export function updateCoupleHomeTitle(homeTitle: string) {
  return http.post<CoupleUpdateResponse>('/api/couple/home-title', {
    home_title: homeTitle,
  })
}

export function updateCoupleCustomTags(payload: {
  custom_moods?: MoodOption[]
  diary_mood_tags?: string[]
  diary_weather_tags?: string[]
}) {
  return http.post<CoupleUpdateResponse>('/api/couple/custom-tags', payload)
}

export function unbindCouple() {
  return http.post<{ ok: boolean }>('/api/couple/unbind')
}

export function pairBot(payload: {
  nickname?: string
  start_date?: string
  bot_email?: string
}) {
  return http.post<CoupleJoinResponse>('/api/couple/pair-bot', payload)
}

export function updateBotPartner(payload: {
  nickname?: string
  avatar_key?: string
}) {
  return http.post<UpdateBotResponse>('/api/couple/update-bot', payload)
}
