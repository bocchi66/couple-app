import type { MoodOption } from '@/types/api'

export const DEFAULT_MOOD_OPTIONS: MoodOption[] = [
  { key: 'happy', emoji: '😊', label: '开心' },
  { key: 'sweet', emoji: '😍', label: '甜蜜' },
  { key: 'miss', emoji: '💭', label: '想你' },
  { key: 'calm', emoji: '🍵', label: '平静' },
  { key: 'excited', emoji: '✨', label: '期待' },
  { key: 'hungry', emoji: '🍰', label: '嘴馋' },
  { key: 'tired', emoji: '😴', label: '累了' },
  { key: 'sad', emoji: '😢', label: '求抱抱' },
]

export function parseCustomMoods(raw?: unknown[]): MoodOption[] {
  if (!Array.isArray(raw)) return []
  return raw
    .map((item) => {
      if (!item || typeof item !== 'object') return null
      const obj = item as Partial<MoodOption>
      const key = String(obj.key || '').trim()
      const emoji = String(obj.emoji || '💗').trim()
      const label = String(obj.label || '').trim()
      if (!key || !label) return null
      return { key, emoji, label }
    })
    .filter((item): item is MoodOption => Boolean(item))
}

export function getAllMoodOptions(customRaw?: unknown[]): MoodOption[] {
  const custom = parseCustomMoods(customRaw)
  const existingKeys = new Set(DEFAULT_MOOD_OPTIONS.map((item) => item.key))
  const extra = custom.filter((item) => !existingKeys.has(item.key))
  return [...DEFAULT_MOOD_OPTIONS, ...extra]
}

export function findMoodOption(key: string, customRaw?: unknown[]): MoodOption | undefined {
  const custom = parseCustomMoods(customRaw)
  return custom.find((item) => item.key === key) || DEFAULT_MOOD_OPTIONS.find((item) => item.key === key)
}
