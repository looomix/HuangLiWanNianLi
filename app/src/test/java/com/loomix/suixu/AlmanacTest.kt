package com.loomix.suixu

import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.ZhiJi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AlmanacTest {

    @Test
    fun day20261228_basicFields() {
        val a = AlmanacEngine.day(LocalDate.of(2026, 12, 28))
        assertEquals("星期一", a.weekCn)
        assertTrue(a.lunarShort.contains("冬月") && a.lunarShort.contains("二十"))
        assertEquals("丙午", a.ganZhiYear)
        assertEquals("庚子", a.ganZhiMonth)
        assertEquals("丙子", a.ganZhiDay)
        assertEquals("金匮", a.tianShen)
        assertEquals("吉", a.tianShenLuck)
        assertEquals("建", a.zhiXing)
        assertEquals("毕", a.xiu)
        assertEquals("涧下水", a.naYin)
        assertTrue(a.yi.isNotEmpty())
        assertTrue(a.ji.isNotEmpty())
        assertEquals(13, a.hours.size)
        assertEquals("子", a.hours.first().zhi)
        assertEquals("子", a.hours.last().zhi)
        assertEquals("23:00-23:59", a.hours.last().timeRange)
        assertTrue(a.xiDesc.isNotEmpty())
    }

    @Test
    fun springFestival2026() {
        val a = AlmanacEngine.day(LocalDate.of(2026, 2, 17))
        assertTrue(a.lunarShort.contains("正月初一"))
        assertTrue(a.festivals.any { it.contains("春节") })
    }

    @Test
    fun jieQi2026() {
        val a = AlmanacEngine.day(LocalDate.of(2026, 12, 7))
        assertEquals("大雪", a.jieQi)
    }

    @Test
    fun liteAndConversion() {
        val lite = AlmanacEngine.lite(LocalDate.of(2026, 12, 28))
        assertEquals("二十", lite.lunarDayText)
        val pair = AlmanacEngine.solarToLunar(LocalDate.of(2026, 12, 28))
        assertEquals(11, pair.first)
        assertEquals(20, pair.second)
        // 农历 2026 正月初一 -> 2026-02-17
        val solar = AlmanacEngine.lunarBirthdayToSolar(2026, 1, 1)
        assertEquals(LocalDate.of(2026, 2, 17), solar)
    }

    @Test
    fun zhiJiEvaluateAndSearch() {
        val marry = ZhiJi.itemByKey("marry")!!
        val a = AlmanacEngine.day(LocalDate.of(2026, 12, 28))
        val r = ZhiJi.evaluate(a, listOf(marry))
        // 命中忌则一票否决，否则返回带分数的结果
        if (r != null) {
            assertTrue(r.score != 0 || r.reasons.isNotEmpty() || r.warnings.isNotEmpty())
        }
        val list = ZhiJi.search(
            LocalDate.of(2026, 12, 28),
            LocalDate.of(2027, 1, 31),
            listOf(marry)
        )
        assertTrue(list.isNotEmpty())
        // 分数降序、日期升序
        for (i in 0 until list.size - 1) {
            assertTrue(
                list[i].score > list[i + 1].score ||
                    (list[i].score == list[i + 1].score && !list[i].almanac.date.isAfter(list[i + 1].almanac.date))
            )
        }
        // 冲生肖的日子不应出现
        val filtered = ZhiJi.search(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 31), listOf(marry), avoidZodiac = "马")
        assertTrue(filtered.none { it.almanac.chongShengXiao == "马" })
    }

    @Test
    fun glossaryHasCoreTerms() {
        assertNotNull(Glossary.explain("嫁娶"))
        assertNotNull(Glossary.explain("祭祀"))
        assertNotNull(Glossary.explain("金匮"))
        assertNotNull(Glossary.explain("建"))
        assertNotNull(Glossary.explain("角"))
        assertNotNull(Glossary.explain("胎神"))
    }
}
