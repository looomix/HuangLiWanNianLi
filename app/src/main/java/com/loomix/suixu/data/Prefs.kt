package com.loomix.suixu.data

import android.content.Context

/** 轻量偏好设置（SharedPreferences） */
class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("suixu_prefs", Context.MODE_PRIVATE)

    /** 周起始：1=周一（默认），7=周日 */
    var weekStart: Int
        get() = sp.getInt(KEY_WEEK_START, 1)
        set(v) = sp.edit().putInt(KEY_WEEK_START, v).apply()

    /** 干支年切点：false=正月初一（默认），true=立春 */
    var byLiChun: Boolean
        get() = sp.getBoolean(KEY_LI_CHUN, false)
        set(v) = sp.edit().putBoolean(KEY_LI_CHUN, v).apply()

    /** 主题：system / light / dark */
    var themeMode: String
        get() = sp.getString(KEY_THEME, "system") ?: "system"
        set(v) = sp.edit().putString(KEY_THEME, v).apply()

    /** 主题配色：paper（宣纸）/ celadon（青瓷）/ ink（墨韵）/ red（宫墙红） */
    var palette: String
        get() = sp.getString(KEY_PALETTE, "paper") ?: "paper"
        set(v) = sp.edit().putString(KEY_PALETTE, v).apply()

    /** 长辈模式：放大字体 + 高对比度 */
    var seniorMode: Boolean
        get() = sp.getBoolean(KEY_SENIOR, false)
        set(v) = sp.edit().putBoolean(KEY_SENIOR, v).apply()

    /** 日历格显示：festival（节日节气优先）/ lunar（农历优先）/ minimal（仅公历与休班） */
    var cellMode: String
        get() = sp.getString(KEY_CELL_MODE, "festival") ?: "festival"
        set(v) = sp.edit().putString(KEY_CELL_MODE, v).apply()

    /** 日程提醒总开关 */
    var remindersEnabled: Boolean
        get() = sp.getBoolean(KEY_REMIND, true)
        set(v) = sp.edit().putBoolean(KEY_REMIND, v).apply()

    /** 择吉时回避的生肖（空=不限） */
    var avoidZodiac: String
        get() = sp.getString(KEY_ZODIAC, "") ?: ""
        set(v) = sp.edit().putString(KEY_ZODIAC, v).apply()

    /** 我的生肖（用于黄历「今日冲你」提醒，空=未设置） */
    var myZodiac: String
        get() = sp.getString(KEY_MY_ZODIAC, "") ?: ""
        set(v) = sp.edit().putString(KEY_MY_ZODIAC, v).apply()

    /** 家人生肖（逗号分隔，多个） */
    var familyZodiacs: String
        get() = sp.getString(KEY_FAMILY_ZODIACS, "") ?: ""
        set(v) = sp.edit().putString(KEY_FAMILY_ZODIACS, v).apply()

    /** 是否在月历显示休/班角标 */
    var showHoliday: Boolean
        get() = sp.getBoolean(KEY_HOLIDAY, true)
        set(v) = sp.edit().putBoolean(KEY_HOLIDAY, v).apply()

    /** 节气 / 传统节日提前一天提醒 */
    var remindFestival: Boolean
        get() = sp.getBoolean(KEY_REMIND_FESTIVAL, false)
        set(v) = sp.edit().putBoolean(KEY_REMIND_FESTIVAL, v).apply()

    /** 农历生日在闰月年是否按闰月过（false=按平月过） */
    var leapMonthCelebrate: Boolean
        get() = sp.getBoolean(KEY_LEAP_CELEBRATE, false)
        set(v) = sp.edit().putBoolean(KEY_LEAP_CELEBRATE, v).apply()

    /** 是否已完成首次启动引导 */
    var onboarded: Boolean
        get() = sp.getBoolean(KEY_ONBOARDED, false)
        set(v) = sp.edit().putBoolean(KEY_ONBOARDED, v).apply()

    /** 黄历词典收藏的词条 */
    var glossaryFavs: Set<String>
        get() = sp.getStringSet(KEY_GLOSSARY_FAVS, emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet(KEY_GLOSSARY_FAVS, v).apply()

    /** 已看过的更新日志版本 */
    var seenVersion: String
        get() = sp.getString(KEY_SEEN_VERSION, "") ?: ""
        set(v) = sp.edit().putString(KEY_SEEN_VERSION, v).apply()

    // ------------------------- 备份用 -------------------------

    fun exportMap(): Map<String, Any> = mapOf(
        "weekStart" to weekStart,
        "byLiChun" to byLiChun,
        "themeMode" to themeMode,
        "palette" to palette,
        "seniorMode" to seniorMode,
        "cellMode" to cellMode,
        "remindersEnabled" to remindersEnabled,
        "avoidZodiac" to avoidZodiac,
        "myZodiac" to myZodiac,
        "familyZodiacs" to familyZodiacs,
        "showHoliday" to showHoliday,
        "remindFestival" to remindFestival,
        "leapMonthCelebrate" to leapMonthCelebrate,
        "glossaryFavs" to glossaryFavs.toList()
    )

    fun importMap(m: Map<String, Any?>) {
        val e = sp.edit()
        (m["weekStart"] as? Number)?.toInt()?.let { if (it == 1 || it == 7) e.putInt(KEY_WEEK_START, it) }
        (m["byLiChun"] as? Boolean)?.let { e.putBoolean(KEY_LI_CHUN, it) }
        (m["themeMode"] as? String)?.let { if (it in setOf("system", "light", "dark")) e.putString(KEY_THEME, it) }
        (m["palette"] as? String)?.let { if (it in setOf("paper", "celadon", "ink", "red")) e.putString(KEY_PALETTE, it) }
        (m["seniorMode"] as? Boolean)?.let { e.putBoolean(KEY_SENIOR, it) }
        (m["cellMode"] as? String)?.let { if (it in setOf("festival", "lunar", "minimal")) e.putString(KEY_CELL_MODE, it) }
        (m["remindersEnabled"] as? Boolean)?.let { e.putBoolean(KEY_REMIND, it) }
        (m["avoidZodiac"] as? String)?.let { e.putString(KEY_ZODIAC, it.take(4)) }
        (m["myZodiac"] as? String)?.let { e.putString(KEY_MY_ZODIAC, it.take(4)) }
        (m["familyZodiacs"] as? String)?.let { e.putString(KEY_FAMILY_ZODIACS, it.take(40)) }
        (m["showHoliday"] as? Boolean)?.let { e.putBoolean(KEY_HOLIDAY, it) }
        (m["remindFestival"] as? Boolean)?.let { e.putBoolean(KEY_REMIND_FESTIVAL, it) }
        (m["leapMonthCelebrate"] as? Boolean)?.let { e.putBoolean(KEY_LEAP_CELEBRATE, it) }
        (m["glossaryFavs"] as? List<*>)?.let { list -> e.putStringSet(KEY_GLOSSARY_FAVS, list.filterIsInstance<String>().take(300).toSet()) }
        e.apply()
    }

    companion object {
        private const val KEY_WEEK_START = "week_start"
        private const val KEY_LI_CHUN = "by_li_chun"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_PALETTE = "palette"
        private const val KEY_SENIOR = "senior_mode"
        private const val KEY_CELL_MODE = "cell_mode"
        private const val KEY_REMIND = "reminders_enabled"
        private const val KEY_ZODIAC = "avoid_zodiac"
        private const val KEY_MY_ZODIAC = "my_zodiac"
        private const val KEY_FAMILY_ZODIACS = "family_zodiacs"
        private const val KEY_HOLIDAY = "show_holiday"
        private const val KEY_REMIND_FESTIVAL = "remind_festival"
        private const val KEY_LEAP_CELEBRATE = "leap_month_celebrate"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_GLOSSARY_FAVS = "glossary_favs"
        private const val KEY_SEEN_VERSION = "seen_version"
    }
}
