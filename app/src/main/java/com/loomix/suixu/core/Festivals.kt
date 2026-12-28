package com.loomix.suixu.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 下一个节气 / 节日 / 法定假日的倒计时条目 */
data class FestivalCountdown(
    val name: String,
    val date: LocalDate,
    val days: Long,
    val kind: String // jieqi / festival / holiday
)

/**
 * 节气、传统节日与法定假日的倒计时（纯离线，按天扫描 + 结果缓存）。
 * 从 [from]（含当天）起向后查找 [limitDays] 天。
 */
object Festivals {

    private var cacheKey: String = ""
    private var cache: List<FestivalCountdown> = emptyList()

    @Synchronized
    fun upcoming(from: LocalDate, limitDays: Int = 400): List<FestivalCountdown> {
        val key = "$from-$limitDays-${HolidayRepo.yearRange()}"
        if (key == cacheKey && cache.isNotEmpty()) return cache
        val out = ArrayList<FestivalCountdown>()
        var d = from
        var holidayPrevName: String? = null
        for (i in 0..limitDays) {
            val lite = AlmanacEngine.lite(d)
            val days = ChronoUnit.DAYS.between(from, d)
            if (!lite.jieQi.isNullOrEmpty()) {
                out += FestivalCountdown(lite.jieQi, d, days, "jieqi")
            }
            val fest = lite.festival
            if (!fest.isNullOrEmpty()) {
                out += FestivalCountdown(fest, d, days, "festival")
            }
            val h = HolidayRepo.get(d)
            if (h != null && h.isOffDay && h.name.isNotEmpty() && h.name != holidayPrevName) {
                out += FestivalCountdown(h.name, d, days, "holiday")
            }
            holidayPrevName = if (h != null && h.isOffDay) h.name else null
            d = d.plusDays(1)
        }
        cacheKey = key
        cache = out
        return out
    }

    fun nextJieQi(from: LocalDate): FestivalCountdown? = upcoming(from).firstOrNull { it.kind == "jieqi" }
    fun nextFestival(from: LocalDate): FestivalCountdown? = upcoming(from).firstOrNull { it.kind != "jieqi" }
}
