import { http } from './http'
import type {
  DiaryCommentRecord,
  DiaryReactionRecord,
  DiaryRecord,
  DiaryVisibility,
  PinRecord,
  PocketBaseListResponse,
} from '@/types/api'

export function normalizeStringArray(raw: unknown): string[] {
  if (Array.isArray(raw)) {
    return raw.map((item) => String(item || '').trim()).filter(Boolean)
  }
  if (typeof raw === 'string' && raw.trim()) {
    try {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) {
        return parsed.map((item) => String(item || '').trim()).filter(Boolean)
      }
    } catch {
      return []
    }
  }
  return []
}

export function listDiaries(page = 1, perPage = 50) {
  return http.get<PocketBaseListResponse<DiaryRecord>>(
    '/api/collections/diaries/records',
    {
      page,
      perPage,
      sort: '-pinned,-diary_date,-created',
    }
  )
}

export function getDiary(id: string) {
  return http.get<DiaryRecord>(`/api/collections/diaries/records/${id}`)
}

export function createDiary(payload: {
  couple: string
  author: string
  content: string
  mood: string
  weather: string
  images: string[]
  visibility: DiaryVisibility
  diary_date: string
  pin?: string
  pinned?: boolean
}) {
  return http.post<DiaryRecord>('/api/collections/diaries/records', {
    ...payload,
    pin: payload.pin || '',
    pinned: Boolean(payload.pinned),
  })
}

export function updateDiary(
  id: string,
  payload: Partial<{
    content: string
    mood: string
    weather: string
    images: string[]
    visibility: DiaryVisibility
    diary_date: string
    pin: string
    pinned: boolean
  }>
) {
  return http.patch<DiaryRecord>(`/api/collections/diaries/records/${id}`, {
    ...payload,
  })
}

export function deleteDiary(id: string) {
  return http.delete<void>(`/api/collections/diaries/records/${id}`)
}

export function listDiaryComments(perPage = 200) {
  return http.get<PocketBaseListResponse<DiaryCommentRecord>>(
    '/api/collections/diary_comments/records',
    {
      perPage,
      sort: 'created',
    }
  )
}

export function createDiaryComment(payload: {
  couple: string
  diary: string
  author: string
  content: string
  images?: string[]
  reply_to_name?: string
}) {
  return http.post<DiaryCommentRecord>('/api/collections/diary_comments/records', {
    ...payload,
    images: payload.images || [],
    reply_to_name: payload.reply_to_name || '',
  })
}

export function deleteDiaryComment(id: string) {
  return http.delete<void>(`/api/collections/diary_comments/records/${id}`)
}

export function listDiaryReactions(perPage = 200) {
  return http.get<PocketBaseListResponse<DiaryReactionRecord>>(
    '/api/collections/diary_reactions/records',
    {
      perPage,
      sort: 'created',
    }
  )
}

export function createDiaryReaction(payload: {
  couple: string
  diary: string
  user: string
  emoji: string
}) {
  return http.post<DiaryReactionRecord>('/api/collections/diary_reactions/records', payload)
}

export function deleteDiaryReaction(id: string) {
  return http.delete<void>(`/api/collections/diary_reactions/records/${id}`)
}

export function listPins(perPage = 200) {
  return http.get<PocketBaseListResponse<PinRecord>>(
    '/api/collections/pins/records',
    {
      perPage,
      sort: '-visited_at,-created',
    }
  )
}
