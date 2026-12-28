package com.loomix.suixu.core

import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarTime
import com.nlf.calendar.Solar
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 黄历 / 农历引擎的对外门面。
 *
 * 实现基于 6tail 的 lunar-java（MIT）。所有 UI 只依赖 [DayAlmanac]，以后若要换成 tyme4j，
 * 只需替换本对象的实现。
 */
object AlmanacEngine {

    private val WEEK_CN = arrayOf("日", "一", "二", "三", "四", "五", "六")

    /** 完整黄历数据；[now] 仅用于标记"当前时辰" */
    fun day(
        date: LocalDate,
        byLiChun: Boolean = false,
        now: LocalDateTime? = null
    ): DayAlmanac {
        val solar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunar
        val times = lunar.times

        val hourIdxNow = now?.takeIf { it.toLocalDate() == date }?.let { currentHourIndex(it.hour) }

        val hours = times.mapIndexed { idx, t ->
            t.toHourFortune(isCurrent = hourIdxNow == idx)
        }

        val festivals = LinkedHashSet<String>()
        festivals += solar.festivals
        festivals += lunar.festivals
        festivals += solar.otherFestivals
        festivals += lunar.otherFestivals

        return DayAlmanac(
            date = date,
            weekCn = "星期" + WEEK_CN[date.dayOfWeek.value % 7],
            lunarShort = "${lunar.monthInChinese}月${lunar.dayInChinese}",
            lunarYearCn = (if (byLiChun) lunar.yearInGanZhiByLiChun else lunar.yearInGanZhi) + "年",
            zodiac = if (byLiChun) lunar.yearShengXiaoByLiChun else lunar.yearShengXiao,
            ganZhiYear = if (byLiChun) lunar.yearInGanZhiByLiChun else lunar.yearInGanZhi,
            ganZhiMonth = lunar.monthInGanZhi,
            ganZhiDay = lunar.dayInGanZhi,
            jieQi = lunar.jieQi ?: "",
            festivals = festivals.toList(),
            yi = lunar.dayYi ?: emptyList(),
            ji = lunar.dayJi ?: emptyList(),
            chongDesc = lunar.dayChongDesc ?: "",
            chongShengXiao = lunar.dayChongShengXiao ?: "",
            sha = lunar.daySha ?: "",
            tianShen = lunar.dayTianShen ?: "",
            tianShenType = lunar.dayTianShenType ?: "",
            tianShenLuck = lunar.dayTianShenLuck ?: "",
            zhiXing = lunar.zhiXing ?: "",
            xiu = lunar.xiu ?: "",
            xiuLuck = lunar.xiuLuck ?: "",
            naYin = lunar.dayNaYin ?: "",
            pengZuGan = lunar.pengZuGan ?: "",
            pengZuZhi = lunar.pengZuZhi ?: "",
            taiShen = lunar.dayPositionTai ?: "",
            jiShen = lunar.dayJiShen ?: emptyList(),
            xiongSha = lunar.dayXiongSha ?: emptyList(),
            wuHou = lunar.wuHou ?: "",
            yueXiang = lunar.yueXiang ?: "",
            xiDesc = lunar.dayPositionXiDesc ?: "",
            fuDesc = lunar.dayPositionFuDesc ?: "",
            caiDesc = lunar.dayPositionCaiDesc ?: "",
            yangGuiDesc = lunar.dayPositionYangGuiDesc ?: "",
            yinGuiDesc = lunar.dayPositionYinGuiDesc ?: "",
            hours = hours
        )
    }

    /** 月历格子用的轻量摘要（不算时辰，42 格也不卡） */
    fun lite(date: LocalDate): DayLite {
        val solar = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunar
        val festival = (solar.festivals.firstOrNull() ?: lunar.festivals.firstOrNull())
            ?: (solar.otherFestivals.firstOrNull() ?: lunar.otherFestivals.firstOrNull())
        val jq = lunar.jieQi?.takeIf { it.isNotEmpty() }
        return DayLite(
            date = date,
            lunarDayText = lunar.dayInChinese ?: "",
            lunarMonthText = lunar.monthInChinese ?: "",
            festival = festival,
            otherFestival = lunar.otherFestivals.firstOrNull(),
            jieQi = jq
        )
    }

    /**
     * 农历生日（非闰月）换算为指定公历年的公历日期。
     * 若该农历月/日在该年不存在（如三十），自动回退到当月最后一天。
     */
    fun lunarBirthdayToSolar(year: Int, lunarMonth: Int, lunarDay: Int): LocalDate {
        require(lunarMonth in -12..-1 || lunarMonth in 1..12) { "invalid lunar month $lunarMonth" }
        val monthInfo = com.nlf.calendar.LunarYear.fromYear(year).getMonth(lunarMonth)
            ?: throw IllegalArgumentException("lunar month $lunarMonth not found in $year")
        val day = lunarDay.coerceIn(1, monthInfo.dayCount)
        val lunar = Lunar.fromYmd(year, lunarMonth, day)
        val s = lunar.solar
        return LocalDate.of(s.year, s.month, s.day)
    }

    /** 公历 -> 农历（月、日，数字；闰月按同月处理） */
    fun solarToLunar(date: LocalDate): Pair<Int, Int> {
        val l = Solar.fromYmd(date.year, date.monthValue, date.dayOfMonth).lunar
        return kotlin.math.abs(l.month) to l.day
    }

    internal fun currentHourIndex(hour: Int): Int = if (hour == 23) 12 else (hour + 1) / 2

    private fun LunarTime.toHourFortune(isCurrent: Boolean): HourFortune {
        val yiList: List<String> = yi ?: emptyList()
        val jiList: List<String> = ji ?: emptyList()
        return HourFortune(
            zhi = zhi,
            ganZhi = ganZhi,
            timeRange = "$minHm-$maxHm",
            tianShen = tianShen,
            luck = tianShenLuck,
            yi = yiList,
            ji = jiList,
            chongDesc = chongDesc ?: "",
            sha = sha ?: "",
            isCurrent = isCurrent
        )
    }
}
