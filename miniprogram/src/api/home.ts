import { getApiBaseUrl, http } from './http'
import type {
  AnnouncementRecord,
  AnniversaryRecord,
  MoodRecord,
  PocketBaseListResponse,
  RecentActivityItem,
} from '@/types/api'

export function listAnniversaries() {
  return http.get<PocketBaseListResponse<AnniversaryRecord>>(
    '/api/collections/anniversaries/records',
    {
      perPage: 100,
      sort: '-pinned,sort_order,date',
    }
  )
}

export function createAnniversary(payload: {
  couple: string
  title: string
  date: string
  is_lunar: boolean
  yearly: boolean
  pinned: boolean
  sort_order?: number
}) {
  return http.post<AnniversaryRecord>('/api/collections/anniversaries/records', {
    ...payload,
    sort_order: payload.sort_order ?? 0,
  })
}

export function updateAnniversary(
  id: string,
  payload: Partial<Pick<AnniversaryRecord, 'title' | 'date' | 'is_lunar' | 'yearly' | 'pinned' | 'sort_order'>>
) {
  return http.patch<AnniversaryRecord>(`/api/collections/anniversaries/records/${id}`, {
    ...payload,
  })
}

export function deleteAnniversary(id: string) {
  return http.delete<void>(`/api/collections/anniversaries/records/${id}`)
}

export function listMoodsByMonth(yearMonth: string) {
  return http.get<PocketBaseListResponse<MoodRecord>>(
    '/api/collections/moods/records',
    {
      perPage: 100,
      filter: `date >= '${yearMonth}-01' && date <= '${yearMonth}-31'`,
      sort: 'date',
    }
  )
}

export function createMood(payload: {
  couple: string
  user: string
  date: string
  mood: string
  note?: string
}) {
  return http.post<MoodRecord>('/api/collections/moods/records', {
    ...payload,
    note: payload.note ?? '',
  })
}

export function updateMood(
  id: string,
  payload: Partial<Pick<MoodRecord, 'mood' | 'note'>>
) {
  return http.patch<MoodRecord>(`/api/collections/moods/records/${id}`, {
    ...payload,
  })
}

export function fetchRecentActivities() {
  return http.get<{ items: RecentActivityItem[] }>('/api/activity/recent')
}

export function listAnnouncements() {
  return http.get<PocketBaseListResponse<AnnouncementRecord>>(
    '/api/collections/announcements/records',
    {
      perPage: 50,
      sort: '-created',
      filter: 'published = true',
    }
  )
}

export function resolveAnnouncementImageUrl(item: AnnouncementRecord): string {
  const url = (item.image_url || '').trim()
  if (url.startsWith('http')) return url
  const fileName = (item.image || '').trim()
  if (fileName) {
    return `${getApiBaseUrl()}/api/files/announcements/${item.id}/${fileName}`
  }
  return ''
}
