import { http } from './http'
import type {
  PinCategory,
  PinRecord,
  PocketBaseListResponse,
  UserLocationRecord,
} from '@/types/api'

export function createPin(payload: {
  couple: string
  author: string
  category: PinCategory
  poi_id?: string
  name: string
  address?: string
  lat: number
  lng: number
  adcode?: string
  city_code?: string
  city?: string
  rating?: number
  review?: string
  images?: string[]
  visited_at?: string
}) {
  return http.post<PinRecord>('/api/collections/pins/records', {
    ...payload,
    poi_id: payload.poi_id || '',
    address: payload.address || '',
    adcode: payload.adcode || '',
    city_code: payload.city_code || '',
    city: payload.city || '',
    rating: payload.rating ?? 5,
    review: payload.review || '',
    images: payload.images || [],
    visited_at: payload.visited_at || '',
  })
}

export function updatePin(
  id: string,
  payload: Partial<{
    category: PinCategory
    name: string
    address: string
    city: string
    rating: number
    review: string
    images: string[]
    visited_at: string
  }>
) {
  return http.patch<PinRecord>(`/api/collections/pins/records/${id}`, { ...payload })
}

export function deletePin(id: string) {
  return http.delete<void>(`/api/collections/pins/records/${id}`)
}

export function listUserLocations() {
  return http.get<PocketBaseListResponse<UserLocationRecord>>(
    '/api/collections/user_locations/records',
    { perPage: 10 }
  )
}

export function reportUserLocation(payload: {
  lat?: number
  lng?: number
  city?: string
  address?: string
  sharing: boolean
}) {
  return http.post<UserLocationRecord>('/api/location/report', payload)
}

export function calcDistanceMeters(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number
): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180
  const r = 6371000
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) *
      Math.cos(toRad(lat2)) *
      Math.sin(dLng / 2) *
      Math.sin(dLng / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return Math.round(r * c)
}

export function formatDistance(meters: number): string {
  if (meters < 1000) {
    return `${meters} m`
  }
  return `${(meters / 1000).toFixed(1)} km`
}
