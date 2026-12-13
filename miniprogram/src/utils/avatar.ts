import { getApiBaseUrl } from '@/api/http'

export interface AvatarUserLike {
  id?: string
  avatar?: string
  avatar_key?: string
}

export function resolveAvatarUrl(user?: AvatarUserLike | null): string {
  if (!user) return ''
  const key = String(user.avatar_key || '').trim()
  if (key.startsWith('http://') || key.startsWith('https://')) {
    return key
  }
  const avatar = String(user.avatar || '').trim()
  const id = String(user.id || '').trim()
  if (avatar && id) {
    return `${getApiBaseUrl()}/api/files/users/${id}/${avatar}`
  }
  return ''
}
