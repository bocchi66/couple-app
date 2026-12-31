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
  is_milestone?: boolean
  sort_order?: number
}) {
  return http.post<AnniversaryRecord>('/api/collections/anniversaries/records', {
    ...payload,
    is_milestone: Boolean(payload.is_milestone),
    sort_order: payload.sort_order ?? 0,
  })
}

export function updateAnniversary(
  id: string,
  payload: Partial<
    Pick<
      AnniversaryRecord,
      'title' | 'date' | 'is_lunar' | 'yearly' | 'pinned' | 'is_milestone' | 'sort_order'
    >
  >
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
      sort: '-pinned,-created',
      filter: 'published = true',
    }
  )
}

export function resolveAnnouncementImageUrls(item: AnnouncementRecord): string[] {
  const result: string[] = []
  const pushUnique = (u: string) => {
    const clean = u.trim()
    if (clean && !result.includes(clean)) {
      result.push(clean)
    }
  }

  const baseUrl = getApiBaseUrl()
  if (Array.isArray(item.images)) {
    for (const fileName of item.images) {
      const name = String(fileName || '').trim()
      if (name) {
        pushUnique(`${baseUrl}/api/files/announcements/${item.id}/${name}`)
      }
    }
  }

  const singleFile = (item.image || '').trim()
  if (singleFile) {
    pushUnique(`${baseUrl}/api/files/announcements/${item.id}/${singleFile}`)
  }

  const rawUrls = (item.image_url || '').trim()
  if (rawUrls) {
    const parts = rawUrls.split(/[\r\n,，;；\s]+/)
    for (const part of parts) {
      if (/^https?:\/\//i.test(part.trim())) {
        pushUnique(part.trim())
      }
    }
  }

  return result
}

export function resolveAnnouncementImageUrl(item: AnnouncementRecord): string {
  return resolveAnnouncementImageUrls(item)[0] || ''
}
