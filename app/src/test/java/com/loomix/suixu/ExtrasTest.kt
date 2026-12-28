package com.loomix.suixu

import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.BaZi
import com.loomix.suixu.core.Festivals
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.Recurrence
import com.loomix.suixu.core.WuHou
import com.nlf.calendar.LunarYear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExtrasTest {

    @Test
    fun recurrenceWeekly() {
        val base = LocalDate.of(2026, 12, 28) // 周一
        assertEquals(LocalDate.of(2026, 12, 28), Recurrence.nextWeekly(base, LocalDate.of(2026, 12, 28)))
        assertEquals(LocalDate.of(2027, 1, 4), Recurrence.nextWeekly(base, LocalDate.of(2026, 12, 29)))
        assertEquals(LocalDate.of(2027, 1, 4), Recurrence.nextWeekly(base, LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun recurrenceMonthlyClampsMonthEnd() {
        val base = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), Recurrence.nextMonthly(base, LocalDate.of(2026, 2, 1)))
        assertEquals(LocalDate.of(2026, 4, 30), Recurrence.nextMonthly(base, LocalDate.of(2026, 4, 1)))
        assertEquals(LocalDate.of(2026, 2, 28), Recurrence.nextMonthly(LocalDate.of(2026, 3, 31), LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun recurrenceYearlyLeapDay() {
        val base = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2027, 2, 28), Recurrence.nextYearly(base, LocalDate.of(2026, 3, 1)))
        assertEquals(LocalDate.of(2028, 2, 29), Recurrence.nextYearly(base, LocalDate.of(2027, 3, 1)))
        // 跨年边界
        assertEquals(LocalDate.of(2027, 1, 1), Recurrence.nextYearly(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun leapMonthDetection() {
        // 2025 年为闰六月，2026 年无闰月
        assertEquals(6, LunarYear.fromYear(2025).leapMonth)
        assertEquals(0, LunarYear.fromYear(2026).leapMonth)
    }

    @Test
    fun boundaryYears() {
        // 1900 与 2100 边界日期可正常取到黄历与农历
        val a = AlmanacEngine.day(LocalDate.of(1900, 1, 1))
        assertTrue(a.ganZhiYear.isNotEmpty())
        val b = AlmanacEngine.day(LocalDate.of(2100, 12, 31))
        assertTrue(b.ganZhiDay.isNotEmpty())
        val lite = AlmanacEngine.lite(LocalDate.of(2100, 12, 31))
        assertTrue(lite.lunarDayText.isNotEmpty())
    }

    @Test
    fun baZiBasic() {
        val r = BaZi.calc(LocalDate.of(1990, 1, 1), 12, 0)
        assertEquals(2, r.yearPillar.length)
        assertEquals(2, r.timePillar.length)
        assertTrue(r.dayMaster.isNotEmpty())
        assertTrue(r.wuXing.isNotEmpty())
        // 四柱共 8 个字，五行计数合计 8
        assertEquals(8, r.wuXing.values.sum())
        assertEquals(4, r.naYin.size)
    }

    @Test
    fun wuHouLookup() {
        assertNotNull(WuHou.explain("东风解冻"))
        assertEquals("大雪", WuHou.currentJieQi(LocalDate.of(2026, 12, 10)))
        val a = AlmanacEngine.day(LocalDate.of(2026, 12, 7))
        assertEquals("大雪", a.jieQi)
    }

    @Test
    fun festivalsUpcoming() {
        val list = Festivals.upcoming(LocalDate.of(2026, 12, 28), 400)
        assertTrue(list.isNotEmpty())
        assertTrue(list.any { it.kind == "jieqi" })
        assertTrue(list.any { it.kind == "festival" })
        // 第一个节气应为 2027 年小寒（2027-01-05）
        val firstJq = list.first { it.kind == "jieqi" }
        assertEquals("小寒", firstJq.name)
        assertEquals(LocalDate.of(2027, 1, 5), firstJq.date)
    }

    @Test
    fun glossarySearchAndFavoritesData() {
        val hits = Glossary.search("嫁娶")
        assertTrue(hits.any { it.first == "嫁娶" })
        assertTrue(Glossary.entries().size >= 150)
        assertNotNull(Glossary.explain("金匮"))
    }
}
