package com.er.forever.core.util

import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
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
    val pinned: Boolean = false,
    val sortOrder: Int = 0,
    val rawDate: String,
    val subtitle: String
)

object DateCalculator {

    fun parseLocalDateOrNull(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.length >= 10) {
            runCatching { LocalDate.parse(trimmed.take(10)) }.getOrNull()?.let { return it }
        }
        return runCatching { LocalDate.parse(trimmed) }.getOrNull()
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
        pinned: Boolean = false,
        sortOrder: Int = 0,
        today: LocalDate = LocalDate.now()
    ): CountdownItem? {
        val parsed = parseLocalDateOrNull(rawDate) ?: return null

        val nextDate: LocalDate
        val subtitle: String

        if (!isLunar) {
            nextDate = if (!yearly) {
                parsed
            } else {
                var candidate = safeSolarDate(today.year, parsed.monthValue, parsed.dayOfMonth)
                if (candidate.isBefore(today)) {
                    candidate = safeSolarDate(today.year + 1, parsed.monthValue, parsed.dayOfMonth)
                }
                candidate
            }
            subtitle = if (yearly) "每年公历 ${parsed.monthValue}月${parsed.dayOfMonth}日" else "公历 $rawDate"
        } else {
            val lunarLabel = runCatching {
                val sample = Lunar.fromYmd(parsed.year, parsed.monthValue, parsed.dayOfMonth)
                "农历${sample.monthInChinese}月${sample.dayInChinese}"
            }.getOrDefault("农历 ${parsed.monthValue}月${parsed.dayOfMonth}日")

            if (!yearly) {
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
            yearly = yearly,
            isMilestone = false,
            pinned = pinned,
            sortOrder = sortOrder,
            rawDate = rawDate,
            subtitle = subtitle
        )
    }

    /**
     * 只返回：下一个周年纪念日 + 下一个整千天（1000, 2000, 3000...）
     */
    fun upcomingMilestones(
        startDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): List<CountdownItem> {
        val elapsedYears = Period.between(startDate, today).years.coerceAtLeast(0)
        val anniversaryYear = if (elapsedYears >= 1 && startDate.plusYears(elapsedYears.toLong()) == today) {
            elapsedYears
        } else {
            elapsedYears + 1
        }
        val anniversaryDate = startDate.plusYears(anniversaryYear.toLong())
        val anniversaryDays = ChronoUnit.DAYS.between(today, anniversaryDate)
        val anniversaryItem = CountdownItem(
            id = "milestone_anniversary",
            title = "在一起 $anniversaryYear 周年",
            nextSolarDate = anniversaryDate,
            daysRemaining = anniversaryDays,
            isLunar = false,
            yearly = false,
            isMilestone = true,
            rawDate = anniversaryDate.toString(),
            subtitle = "里程碑 · $anniversaryDate"
        )

        val currentDays = daysTogether(startDate, today)
        val targetThousand = ((currentDays - 1L) / 1000L + 1L) * 1000L
        val thousandDate = startDate.plusDays(targetThousand - 1L)
        val thousandDays = ChronoUnit.DAYS.between(today, thousandDate)
        val thousandItem = CountdownItem(
            id = "milestone_thousand",
            title = "在一起第 $targetThousand 天",
            nextSolarDate = thousandDate,
            daysRemaining = thousandDays,
            isLunar = false,
            yearly = false,
            isMilestone = true,
            rawDate = thousandDate.toString(),
            subtitle = "里程碑 · $thousandDate"
        )

        return listOf(anniversaryItem, thousandItem).sortedBy { it.daysRemaining }
    }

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
