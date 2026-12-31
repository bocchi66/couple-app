export type Locale = 'zh-CN' | 'en' | 'ja'

export const LOCALE_OPTIONS: ReadonlyArray<{
  key: Locale
  label: string
  shortLabel: string
}> = [
  { key: 'zh-CN', label: '简体中文', shortLabel: '中文' },
  { key: 'en', label: 'English', shortLabel: 'EN' },
  { key: 'ja', label: '日本語', shortLabel: '日本語' },
]
