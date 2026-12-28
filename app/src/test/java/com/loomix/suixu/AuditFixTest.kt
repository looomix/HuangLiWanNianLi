package com.loomix.suixu

import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.BaZi
import com.loomix.suixu.data.EventItem
import com.loomix.suixu.data.EventStore
import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** 针对终审发现的逻辑缺陷补充的回归测试 */
class AuditFixTest {

    @Test
    fun currentHourHighlightMatchesEveryHourOfDay() {
        val date = LocalDate.of(2026, 12, 28)
        for (h in 0..23) {
            val now = LocalDateTime.of(date, LocalTime.of(h, 30))
            val a = AlmanacEngine.day(date, byLiChun = false, now = now)
            val current = a.hours.filter { it.isCurrent }
            assertEquals("hour $h should have exactly one current shichen", 1, current.size)
            val cur = current[0]
            val hm = "%02d:30".format(h)
            assertTrue("hour $h should fall inside ${cur.timeRange}", cur.timeRange.substring(0, 5) <= hm && hm <= cur.timeRange.substring(6, 11))
            val expectedZhi = Solar.fromYmdHms(2026, 12, 28, h, 30, 0).lunar.timeZhi
            assertEquals("hour $h zhi mismatch", expectedZhi, cur.zhi)
        }
        // 关键奇数小时明确断言，防止 hour/2 回归
        assertEquals("丑", AlmanacEngine.day(date, now = LocalDateTime.of(date, LocalTime.of(1, 10))).hours.first { it.isCurrent }.zhi)
        assertEquals("巳", AlmanacEngine.day(date, now = LocalDateTime.of(date, LocalTime.of(9, 10))).hours.first { it.isCurrent }.zhi)
        assertEquals("亥", AlmanacEngine.day(date, now = LocalDateTime.of(date, LocalTime.of(21, 10))).hours.first { it.isCurrent }.zhi)
        assertEquals("23:00-23:59", AlmanacEngine.day(date, now = LocalDateTime.of(date, LocalTime.of(23, 10))).hours.first { it.isCurrent }.timeRange)
    }

    @Test
    fun nonTodayDateDoesNotHighlightCurrentHour() {
        val now = LocalDateTime.of(2026, 12, 28, 9, 30)
        val d = now.toLocalDate()
        assertTrue(AlmanacEngine.day(d.plusDays(1), now = now).hours.none { it.isCurrent })
        assertTrue(AlmanacEngine.day(d.minusDays(1), now = now).hours.none { it.isCurrent })
        assertTrue(AlmanacEngine.day(d, now = null).hours.none { it.isCurrent })
    }

    @Test
    fun lunarDay30FallsBackToLastDayOfShortMonth() {
        // 2027 年农历三月、腊月都只有 29 天
        assertEquals(LocalDate.of(2027, 5, 5), AlmanacEngine.lunarBirthdayToSolar(2027, 3, 30))
        assertEquals(LocalDate.of(2028, 1, 25), AlmanacEngine.lunarBirthdayToSolar(2027, 12, 30))
        // 大月 30 不受影响
        assertEquals(LocalDate.of(2027, 3, 7), AlmanacEngine.lunarBirthdayToSolar(2027, 1, 30))
        // 闰六月（2025 年闰六月仅 29 天）传负月份同样安全回退
        val expectedLeap29 = Solar.fromYmd(2025, 1, 1).let { Lunar.fromYmd(2025, -6, 29).solar }
        val leap30 = AlmanacEngine.lunarBirthdayToSolar(2025, -6, 30)
        assertEquals(expectedLeap29.toString(), leap30.toString())
    }

    @Test
    fun lunarBirthdayDoesNotSkipShortMonthYear() {
        val item = EventItem(
            id = 77L,
            title = "腊月三十生日",
            type = EventStore.TYPE_BIRTHDAY,
            date = "1990-01-26",
            lunar = true,
            lunarMonth = 12,
            lunarDay = 30,
            repeatRule = "YEARLY"
        )
        // 在 2027 年冬月查看：下一个农历生日应是 2027 农历腊月（2028-01-25，该月仅 29 天），不能跳到 2029 年
        val next = EventStore.nextOccurrence(item, LocalDate.of(2027, 12, 1), false)
        assertEquals(LocalDate.of(2028, 1, 25), next)
    }

    @Test
    fun baZiNaYinMatchesEightCharAroundLiChun() {
        for (d in listOf(LocalDate.of(2026, 2, 5), LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 15), LocalDate.of(2026, 12, 28))) {
            for (h in listOf(0, 1, 9, 23)) {
                val r = BaZi.calc(d, h, 30)
                val ec = Solar.fromYmdHms(d.year, d.monthValue, d.dayOfMonth, h, 30, 0).lunar.eightChar
                assertEquals(ec.year, r.yearPillar)
                assertEquals(ec.month, r.monthPillar)
                assertEquals(ec.day, r.dayPillar)
                assertEquals(ec.time, r.timePillar)
                assertEquals(ec.yearNaYin, r.naYin[0].second)
                assertEquals(ec.monthNaYin, r.naYin[1].second)
                assertEquals(ec.dayNaYin, r.naYin[2].second)
                assertEquals(ec.timeNaYin, r.naYin[3].second)
            }
        }
        val boundary = BaZi.calc(LocalDate.of(2026, 2, 5), 12, 0)
        assertEquals("天河水", boundary.naYin[0].second)
    }
}
