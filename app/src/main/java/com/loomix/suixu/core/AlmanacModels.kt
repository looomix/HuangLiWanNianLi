package com.loomix.suixu.core

import java.time.LocalDate

/** 单个时辰的吉凶与宜忌 */
data class HourFortune(
    val zhi: String,
    val ganZhi: String,
    val timeRange: String,
    val tianShen: String,
    val luck: String, // 吉 / 凶
    val yi: List<String>,
    val ji: List<String>,
    val chongDesc: String,
    val sha: String,
    val isCurrent: Boolean = false
)

/** 某一天的黄历全量信息（由 [AlmanacEngine] 生成，UI 只依赖本模型） */
data class DayAlmanac(
    val date: LocalDate,
    val weekCn: String,
    val lunarShort: String,   // 冬月二十
    val lunarYearCn: String,  // 丙午年
    val zodiac: String,       // 马
    val ganZhiYear: String,
    val ganZhiMonth: String,
    val ganZhiDay: String,
    val jieQi: String,
    val festivals: List<String>,
    val yi: List<String>,
    val ji: List<String>,
    val chongDesc: String,
    val chongShengXiao: String,
    val sha: String,
    val tianShen: String,
    val tianShenType: String, // 黄道 / 黑道
    val tianShenLuck: String, // 吉 / 凶
    val zhiXing: String,      // 建除十二神
    val xiu: String,          // 二十八宿
    val xiuLuck: String,
    val naYin: String,
    val pengZuGan: String,
    val pengZuZhi: String,
    val taiShen: String,
    val jiShen: List<String>,
    val xiongSha: List<String>,
    val wuHou: String,
    val yueXiang: String,
    val xiDesc: String,
    val fuDesc: String,
    val caiDesc: String,
    val yangGuiDesc: String,
    val yinGuiDesc: String,
    val hours: List<HourFortune>
)

/** 月历格子的轻量信息 */
data class DayLite(
    val date: LocalDate,
    val lunarDayText: String, // 初一 / 二十
    val lunarMonthText: String,
    val festival: String?,
    val otherFestival: String?,
    val jieQi: String?
)

/** 法定节假日 / 调休标记 */
data class HolidayMark(
    val name: String,
    val isOffDay: Boolean // true=放假，false=调休上班
)
