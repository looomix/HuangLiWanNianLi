package com.loomix.suixu.core

import com.nlf.calendar.Solar
import java.time.LocalDate

/** 四柱五行简盘结果（只做历法换算与五行统计，不做吉凶判断） */
data class BaZiResult(
    val yearPillar: String,
    val monthPillar: String,
    val dayPillar: String,
    val timePillar: String,
    val wuXing: Map<String, Int>,
    val dayMaster: String,
    val dayMasterElement: String,
    val naYin: List<Pair<String, String>>,
    val zodiac: String,
    val lunarText: String
)

/**
 * 四柱（八字）五行简盘：基于 lunar-java 的 EightChar 换算。
 * 说明：仅展示干支、五行个数、纳音、属相等历法信息，供传统文化参考。
 */
object BaZi {

    private val GAN_ELEMENT = mapOf(
        "甲" to "木", "乙" to "木", "丙" to "火", "丁" to "火", "戊" to "土",
        "己" to "土", "庚" to "金", "辛" to "金", "壬" to "水", "癸" to "水"
    )
    private val ZHI_ELEMENT = mapOf(
        "子" to "水", "丑" to "土", "寅" to "木", "卯" to "木", "辰" to "土", "巳" to "火",
        "午" to "火", "未" to "土", "申" to "金", "酉" to "金", "戌" to "土", "亥" to "水"
    )
    val ELEMENTS = listOf("木", "火", "土", "金", "水")

    fun calc(date: LocalDate, hour: Int, minute: Int): BaZiResult {
        val solar = Solar.fromYmdHms(date.year, date.monthValue, date.dayOfMonth, hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
        val lunar = solar.lunar
        val ec = lunar.eightChar
        val yp = ec.year
        val mp = ec.month
        val dp = ec.day
        val tp = ec.time
        val counts = LinkedHashMap<String, Int>()
        ELEMENTS.forEach { counts[it] = 0 }
        fun addPillar(p: String) {
            if (p.length >= 2) {
                GAN_ELEMENT[p.substring(0, 1)]?.let { counts[it] = (counts[it] ?: 0) + 1 }
                ZHI_ELEMENT[p.substring(1, 2)]?.let { counts[it] = (counts[it] ?: 0) + 1 }
            }
        }
        listOf(yp, mp, dp, tp).forEach { addPillar(it) }
        val dayGan = dp.take(1)
        return BaZiResult(
            yearPillar = yp,
            monthPillar = mp,
            dayPillar = dp,
            timePillar = tp,
            wuXing = counts,
            dayMaster = dayGan,
            dayMasterElement = GAN_ELEMENT[dayGan] ?: "",
            naYin = listOf(
                "年柱" to (lunar.yearNaYin ?: ""),
                "月柱" to (lunar.monthNaYin ?: ""),
                "日柱" to (lunar.dayNaYin ?: ""),
                "时柱" to (lunar.timeNaYin ?: "")
            ),
            zodiac = lunar.yearShengXiao ?: "",
            lunarText = "${lunar.monthInChinese}月${lunar.dayInChinese} ${lunar.timeZhi}时"
        )
    }
}
