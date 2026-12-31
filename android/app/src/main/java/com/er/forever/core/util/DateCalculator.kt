package com.er.forever.core.util

import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class LiveDuration(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
)

data class CountdownItem(
    val id: String,
    val title: String,
    val nextSolarDate: LocalDate,
    val daysRemaining: Long,
    val isLunar: Boolean,
    val yearly: Boolean,
    val isMilestone: Boolean,
    val isVirtual: Boolean = false,
    val countMode: String = DateCalculator.COUNT_MODE_COUNTDOWN,
    val pinned: Boolean = false,
    val sortOrder: Int = 0,
    val rawDate: String,
    val subtitle: String
) {
    val isCountUp: Boolean get() = countMode == DateCalculator.COUNT_MODE_COUNTUP
}

object DateCalculator {
    const val COUNT_MODE_COUNTDOWN = "countdown"
    const val COUNT_MODE_COUNTUP = "countup"

    fun parseLocalDateOrNull(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.length >= 10) {
            runCatching { LocalDate.parse(trimmed.take(10)) }.getOrNull()?.let { return it }
        }
        return runCatching { LocalDate.parse(trimmed) }.getOrNull()
    }

    fun formatUtcToLocalDateTime(
        raw: String,
        pattern: String = "yyyy-MM-dd HH:mm"
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val replaced = trimmed.replace(' ', 'T')
            val hasOffset = replaced.endsWith("Z", ignoreCase = true) ||
                (replaced.length > 10 && (replaced.indexOf('+', 10) >= 0 || replaced.indexOf('-', 10) >= 0))
            val normalized = if (hasOffset) replaced else "${replaced}Z"
            val instant = OffsetDateTime.parse(normalized).toInstant()
            LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern(pattern))
        }.getOrElse {
            trimmed.take(16).replace("T", " ")
        }
    }

    fun formatUtcToLocalDate(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return formatUtcToLocalDateTime(trimmed, "yyyy-MM-dd").ifBlank { trimmed.take(10) }
    }

    fun daysTogether(startDate: LocalDate, today: LocalDate = LocalDate.now()): Long {
        if (startDate.isAfter(today)) return 1L
        return ChronoUnit.DAYS.between(startDate, today) + 1L
    }

    fun ymdTogether(startDate: LocalDate, today: LocalDate = LocalDate.now()): Triple<Int, Int, Int> {
        if (startDate.isAfter(today)) return Triple(0, 0, 1)
        val period = Period.between(startDate, today)
        return Triple(period.years, period.months, period.days)
    }

    fun liveDuration(startDate: LocalDate, now: LocalDateTime = LocalDateTime.now()): LiveDuration {
        val start = startDate.atStartOfDay()
        if (start.isAfter(now)) return LiveDuration(0, 0, 0, 0)
        val duration = Duration.between(start, now)
        val days = duration.toDays()
        val hours = duration.toHours() % 24
        val minutes = duration.toMinutes() % 60
        val seconds = duration.seconds % 60
        return LiveDuration(days, hours, minutes, seconds)
    }

    fun resolveAnniversary(
        id: String,
        title: String,
        rawDate: String,
        isLunar: Boolean,
        yearly: Boolean,
        countMode: String = COUNT_MODE_COUNTDOWN,
        isMilestone: Boolean = false,
        pinned: Boolean = false,
        sortOrder: Int = 0,
        today: LocalDate = LocalDate.now()
    ): CountdownItem? {
        val parsed = parseLocalDateOrNull(rawDate) ?: return null
        val normalizedMode = if (countMode == COUNT_MODE_COUNTUP) COUNT_MODE_COUNTUP else COUNT_MODE_COUNTDOWN
        val effectiveYearly = yearly

        val nextDate: LocalDate
        val subtitle: String

        if (!isLunar) {
            nextDate = if (!effectiveYearly) {
                parsed
            } else {
                var candidate = safeSolarDate(today.year, parsed.monthValue, parsed.dayOfMonth)
                if (candidate.isBefore(today)) {
                    candidate = safeSolarDate(today.year + 1, parsed.monthValue, parsed.dayOfMonth)
                }
                candidate
            }
            subtitle = if (effectiveYearly) "每年公历 ${parsed.monthValue}月${parsed.dayOfMonth}日" else "公历 $rawDate"
        } else {
            val lunarLabel = runCatching {
                val sample = Lunar.fromYmd(parsed.year, parsed.monthValue, parsed.dayOfMonth)
                "农历${sample.monthInChinese}月${sample.dayInChinese}"
            }.getOrDefault("农历 ${parsed.monthValue}月${parsed.dayOfMonth}日")

            if (!effectiveYearly) {
                nextDate = lunarToLocalDate(parsed.year, parsed.monthValue, parsed.dayOfMonth) ?: return null
                subtitle = "$lunarLabel · 公历 $nextDate"
            } else {
                val currentLunarYear = Solar.fromYmd(today.year, today.monthValue, today.dayOfMonth).lunar.year
                var candidate = lunarToLocalDate(currentLunarYear, parsed.monthValue, parsed.dayOfMonth)
                if (candidate == null || candidate.isBefore(today)) {
                    candidate = lunarToLocalDate(currentLunarYear + 1, parsed.monthValue, parsed.dayOfMonth)
                }
                nextDate = candidate ?: return null
                subtitle = "每年$lunarLabel · 公历 $nextDate"
            }
        }

        val diff = ChronoUnit.DAYS.between(today, nextDate)
        return CountdownItem(
            id = id,
            title = title,
            nextSolarDate = nextDate,
            daysRemaining = diff,
            isLunar = isLunar,
            yearly = effectiveYearly,
            isMilestone = isMilestone,
            isVirtual = false,
            countMode = normalizedMode,
            pinned = pinned,
            sortOrder = sortOrder,
            rawDate = rawDate,
            subtitle = subtitle
        )
    }

    /**
     * 返回所有已过去的周年/整千天里程碑，以及下一个即将到来的周年和整千天里程碑。
     */
    fun allMilestones(
        startDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): List<CountdownItem> {
        val elapsedYears = Period.between(startDate, today).years.coerceAtLeast(0)
        val nextAnniversaryYear = if (elapsedYears >= 1 && startDate.plusYears(elapsedYears.toLong()) == today) {
            elapsedYears
        } else {
            elapsedYears + 1
        }
        val anniversaryItems = (1..nextAnniversaryYear.coerceAtMost(100)).map { year ->
            val date = startDate.plusYears(year.toLong())
            val days = ChronoUnit.DAYS.between(today, date)
            CountdownItem(
                id = "milestone_anniversary_$year",
                title = "在一起 $year 周年",
                nextSolarDate = date,
                daysRemaining = days,
                isLunar = false,
                yearly = false,
                isMilestone = true,
                isVirtual = true,
                rawDate = date.toString(),
                subtitle = "公历 $date"
            )
        }

        val currentDays = daysTogether(startDate, today)
        val nextThousandIndex = ((currentDays - 1L) / 1000L + 1L).coerceAtMost(40L)
        val thousandItems = (1L..nextThousandIndex).map { idx ->
            val targetThousand = idx * 1000L
            val date = startDate.plusDays(targetThousand - 1L)
            val days = ChronoUnit.DAYS.between(today, date)
            CountdownItem(
                id = "milestone_thousand_$targetThousand",
                title = "在一起第 $targetThousand 天",
                nextSolarDate = date,
                daysRemaining = days,
                isLunar = false,
                yearly = false,
                isMilestone = true,
                isVirtual = true,
                rawDate = date.toString(),
                subtitle = "公历 $date"
            )
        }

        return (anniversaryItems + thousandItems).sortedWith(
            compareBy<CountdownItem> { it.daysRemaining < 0 }
                .thenBy { kotlin.math.abs(it.daysRemaining) }
        )
    }

    /**
     * 只返回：即将到来的周年纪念日 + 整千天里程碑（1000, 2000, 3000...）
     */
    fun upcomingMilestones(
        startDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): List<CountdownItem> = allMilestones(startDate, today).filter { it.daysRemaining >= 0 }

    fun formatLunarMonthDay(solarDate: LocalDate): String {
        return runCatching {
            val lunar = Solar.fromYmd(solarDate.year, solarDate.monthValue, solarDate.dayOfMonth).lunar
            "农历${lunar.monthInChinese}月${lunar.dayInChinese}"
        }.getOrDefault("")
    }

    private fun safeSolarDate(year: Int, month: Int, day: Int): LocalDate {
        val maxDay = LocalDate.of(year, month, 1).lengthOfMonth()
        return LocalDate.of(year, month, day.coerceAtMost(maxDay))
    }

    private fun lunarToLocalDate(lunarYear: Int, lunarMonth: Int, lunarDay: Int): LocalDate? {
        val lunar = runCatching { Lunar.fromYmd(lunarYear, lunarMonth, lunarDay) }.getOrNull()
            ?: if (lunarDay == 30) {
                runCatching { Lunar.fromYmd(lunarYear, lunarMonth, 29) }.getOrNull()
            } else {
                null
            }
            ?: return null

        val solar = lunar.solar
        return LocalDate.of(solar.year, solar.month, solar.day)
    }
}
