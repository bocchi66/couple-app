import { Lunar, Solar } from 'lunar-javascript'
import type { AnniversaryRecord } from '@/types/api'

export interface ParsedDateOnly {
  year: number
  month: number
  day: number
}

export function parseDateOnly(dateStr: string): ParsedDateOnly | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(dateStr || '').trim())
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  if (!year || month < 1 || month > 12 || day < 1 || day > 31) return null
  return { year, month, day }
}

export function toLocalMidnight(parsed: ParsedDateOnly): Date {
  return new Date(parsed.year, parsed.month - 1, parsed.day, 0, 0, 0, 0)
}

export function formatDateOnly(date: Date): string {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

export function formatYearMonth(year: number, month: number): string {
  return `${year}-${String(month).padStart(2, '0')}`
}

export function calcTogetherDuration(startDateStr: string, now = new Date()) {
  const parsed = parseDateOnly(startDateStr)
  if (!parsed) {
    return {
      valid: false,
      days: 0,
      hours: '00',
      minutes: '00',
      seconds: '00',
    }
  }

  const startMidnight = toLocalMidnight(parsed).getTime()
  const diffMs = Math.max(0, now.getTime() - startMidnight)
  const days = Math.floor(diffMs / 86400000) + 1
  const remainMs = diffMs % 86400000
  const hours = String(Math.floor(remainMs / 3600000)).padStart(2, '0')
  const minutes = String(Math.floor((remainMs % 3600000) / 60000)).padStart(2, '0')
  const seconds = String(Math.floor((remainMs % 60000) / 1000)).padStart(2, '0')

  return {
    valid: true,
    days,
    hours,
    minutes,
    seconds,
  }
}

export function calcYmdTogether(startDateStr: string, now = new Date()) {
  const parsed = parseDateOnly(startDateStr)
  if (!parsed) {
    return { valid: false, years: 0, months: 0, days: 0 }
  }

  const start = new Date(parsed.year, parsed.month - 1, parsed.day)
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  if (start.getTime() > today.getTime()) {
    return { valid: true, years: 0, months: 0, days: 1 }
  }

  let years = today.getFullYear() - start.getFullYear()
  let months = today.getMonth() - start.getMonth()
  let days = today.getDate() - start.getDate()

  if (days < 0) {
    const prevMonthDays = new Date(today.getFullYear(), today.getMonth(), 0).getDate()
    days += prevMonthDays
    months -= 1
  }
  if (months < 0) {
    months += 12
    years -= 1
  }

  return { valid: true, years, months, days }
}

export interface MilestoneItem {
  id: string
  title: string
  nextSolarDateStr: string
  daysLeft: number
  isToday: boolean
  isMilestone: boolean
  subtitle: string
}

export function calcUpcomingMilestones(startDateStr: string, now = new Date()): MilestoneItem[] {
  const parsed = parseDateOnly(startDateStr)
  if (!parsed) return []

  const todayMidnight = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 0, 0, 0, 0)
  const startMidnight = new Date(parsed.year, parsed.month - 1, parsed.day, 0, 0, 0, 0)

  const ymd = calcYmdTogether(startDateStr, now)
  const isAnnivToday = ymd.years >= 1 && ymd.months === 0 && ymd.days === 0
  const nextYearNum = isAnnivToday ? ymd.years : ymd.years + 1
  const maxDayInMonth = new Date(parsed.year + nextYearNum, parsed.month, 0).getDate()
  const annivDate = new Date(
    parsed.year + nextYearNum,
    parsed.month - 1,
    Math.min(parsed.day, maxDayInMonth),
    0,
    0,
    0,
    0
  )
  const annivDaysLeft = Math.round((annivDate.getTime() - todayMidnight.getTime()) / 86400000)
  const annivDateStr = formatDateOnly(annivDate)

  const currentDays = calcTogetherDuration(startDateStr, now).days
  const targetThousand = (Math.floor(Math.max(0, currentDays - 1) / 1000) + 1) * 1000
  const thousandDate = new Date(startMidnight.getTime() + (targetThousand - 1) * 86400000)
  const thousandDaysLeft = Math.round((thousandDate.getTime() - todayMidnight.getTime()) / 86400000)
  const thousandDateStr = formatDateOnly(thousandDate)

  return [
    {
      id: 'milestone_anniversary',
      title: `在一起 ${nextYearNum} 周年`,
      nextSolarDateStr: annivDateStr,
      daysLeft: annivDaysLeft,
      isToday: annivDaysLeft === 0,
      isMilestone: true,
      subtitle: `里程碑 · ${annivDateStr}`,
    },
    {
      id: 'milestone_thousand',
      title: `在一起第 ${targetThousand} 天`,
      nextSolarDateStr: thousandDateStr,
      daysLeft: thousandDaysLeft,
      isToday: thousandDaysLeft === 0,
      isMilestone: true,
      subtitle: `里程碑 · ${thousandDateStr}`,
    },
  ].sort((a, b) => a.daysLeft - b.daysLeft)
}

function safeLunarToSolar(lunarYear: number, lunarMonth: number, lunarDay: number): ParsedDateOnly {
  let d = lunarDay
  while (d >= 28) {
    try {
      const solar = Lunar.fromYmd(lunarYear, lunarMonth, d).getSolar()
      return {
        year: solar.getYear(),
        month: solar.getMonth(),
        day: solar.getDay(),
      }
    } catch {
      d -= 1
    }
  }
  const fallback = Lunar.fromYmd(lunarYear, lunarMonth, 1).getSolar()
  return {
    year: fallback.getYear(),
    month: fallback.getMonth(),
    day: fallback.getDay(),
  }
}

export interface AnniversaryCountdown {
  daysLeft: number
  isToday: boolean
  isPast: boolean
  nextSolarDateStr: string
  lunarLabel: string
}

export function calcAnniversaryCountdown(
  item: AnniversaryRecord,
  now = new Date()
): AnniversaryCountdown {
  const parsed = parseDateOnly(item.date)
  const todayMidnight = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 0, 0, 0, 0)

  if (!parsed) {
    return {
      daysLeft: 9999,
      isToday: false,
      isPast: false,
      nextSolarDateStr: item.date || '',
      lunarLabel: '',
    }
  }

  let targetDate: Date
  let lunarLabel = ''

  if (item.is_lunar) {
    const todayLunar = Solar.fromYmd(
      now.getFullYear(),
      now.getMonth() + 1,
      now.getDate()
    ).getLunar()
    const lunarSample = Lunar.fromYmd(parsed.year, parsed.month, Math.min(parsed.day, 29))
    lunarLabel = `农历${lunarSample.getMonthInChinese()}月${lunarSample.getDayInChinese()}`

    if (item.yearly) {
      let candidate = toLocalMidnight(
        safeLunarToSolar(todayLunar.getYear(), parsed.month, parsed.day)
      )
      if (candidate.getTime() < todayMidnight.getTime()) {
        candidate = toLocalMidnight(
          safeLunarToSolar(todayLunar.getYear() + 1, parsed.month, parsed.day)
        )
      }
      targetDate = candidate
    } else {
      targetDate = toLocalMidnight(safeLunarToSolar(parsed.year, parsed.month, parsed.day))
    }
  } else {
    if (item.yearly) {
      let candidate = new Date(now.getFullYear(), parsed.month - 1, parsed.day, 0, 0, 0, 0)
      if (candidate.getTime() < todayMidnight.getTime()) {
        candidate = new Date(now.getFullYear() + 1, parsed.month - 1, parsed.day, 0, 0, 0, 0)
      }
      targetDate = candidate
    } else {
      targetDate = toLocalMidnight(parsed)
    }
  }

  const diffDays = Math.round((targetDate.getTime() - todayMidnight.getTime()) / 86400000)

  return {
    daysLeft: diffDays,
    isToday: diffDays === 0,
    isPast: diffDays < 0,
    nextSolarDateStr: formatDateOnly(targetDate),
    lunarLabel,
  }
}

export function parseUtcDate(raw?: string): Date | null {
  const trimmed = String(raw || '').trim()
  if (!trimmed) return null
  const replaced = trimmed.includes('T') ? trimmed : trimmed.replace(' ', 'T')
  const hasOffset =
    /[zZ]$/.test(replaced) ||
    (replaced.length > 10 && (replaced.indexOf('+', 10) >= 0 || replaced.indexOf('-', 10) >= 0))
  const normalized = hasOffset ? replaced : `${replaced}Z`
  const dt = new Date(normalized)
  return Number.isNaN(dt.getTime()) ? null : dt
}

export function formatUtcToLocalDateTime(raw?: string, withSeconds = false): string {
  const trimmed = String(raw || '').trim()
  if (!trimmed) return ''
  const dt = parseUtcDate(trimmed)
  if (!dt) return trimmed.slice(0, 16).replace('T', ' ')
  const y = dt.getFullYear()
  const m = String(dt.getMonth() + 1).padStart(2, '0')
  const d = String(dt.getDate()).padStart(2, '0')
  const hh = String(dt.getHours()).padStart(2, '0')
  const mm = String(dt.getMinutes()).padStart(2, '0')
  if (!withSeconds) {
    return `${y}-${m}-${d} ${hh}:${mm}`
  }
  const ss = String(dt.getSeconds()).padStart(2, '0')
  return `${y}-${m}-${d} ${hh}:${mm}:${ss}`
}

export function formatUtcToLocalDate(raw?: string): string {
  const trimmed = String(raw || '').trim()
  if (!trimmed) return ''
  const dt = parseUtcDate(trimmed)
  if (!dt) return trimmed.slice(0, 10)
  return formatDateOnly(dt)
}

export function formatUtcToLocalTime(raw?: string): string {
  const trimmed = String(raw || '').trim()
  if (!trimmed) return ''
  const dt = parseUtcDate(trimmed)
  if (!dt) return ''
  const hh = String(dt.getHours()).padStart(2, '0')
  const mm = String(dt.getMinutes()).padStart(2, '0')
  return `${hh}:${mm}`
}

export function formatRelativeTime(isoStr: string): string {
  if (!isoStr) return ''
  const dt = parseUtcDate(isoStr)
  if (!dt) return isoStr.slice(0, 16).replace('T', ' ')
  const ms = dt.getTime()

  const diffSec = Math.floor((Date.now() - ms) / 1000)
  if (diffSec < 60) return '刚刚'
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}分钟前`
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}小时前`

  const d = new Date(ms)
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const dd = String(d.getDate()).padStart(2, '0')
  const hh = String(d.getHours()).padStart(2, '0')
  const mi = String(d.getMinutes()).padStart(2, '0')
  return `${mm}-${dd} ${hh}:${mi}`
}
