package com.loomix.suixu.core

import java.time.LocalDate
import java.time.YearMonth

/**
 * 重复规则（纯函数，便于单元测试）：
 *  - none：不重复；
 *  - yearly：每年同一月日（2 月 29 日等不存在日期自动落到当月最后一天）；
 *  - monthly：每月同一日（大小月自动落到月末）；
 *  - weekly：每周同一星期几。
 */
object Recurrence {

    const val NONE = "none"
    const val YEARLY = "yearly"
    const val MONTHLY = "monthly"
    const val WEEKLY = "weekly"

    fun nextOccurrence(base: LocalDate, today: LocalDate, rule: String): LocalDate {
        return when (rule) {
            YEARLY -> nextYearly(base, today)
            MONTHLY -> nextMonthly(base, today)
            WEEKLY -> nextWeekly(base, today)
            else -> base
        }
    }

    fun nextYearly(base: LocalDate, today: LocalDate): LocalDate {
        fun candidate(year: Int): LocalDate {
            val safeDay = minOf(base.dayOfMonth, YearMonth.of(year, base.monthValue).lengthOfMonth())
            return LocalDate.of(year, base.monthValue, safeDay)
        }
        var c = candidate(today.year)
        if (c.isBefore(today)) c = candidate(today.year + 1)
        return c
    }

    fun nextMonthly(base: LocalDate, today: LocalDate): LocalDate {
        fun candidate(ym: YearMonth): LocalDate = ym.atDay(minOf(base.dayOfMonth, ym.lengthOfMonth()))
        var c = candidate(YearMonth.from(today))
        if (c.isBefore(today)) c = candidate(YearMonth.from(today).plusMonths(1))
        return c
    }

    fun nextWeekly(base: LocalDate, today: LocalDate): LocalDate {
        val delta = Math.floorMod(base.dayOfWeek.value - today.dayOfWeek.value, 7)
        return today.plusDays(delta.toLong())
    }
}
