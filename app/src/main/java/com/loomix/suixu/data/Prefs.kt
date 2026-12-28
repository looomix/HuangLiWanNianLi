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

    /** 日程提醒总开关 */
    var remindersEnabled: Boolean
        get() = sp.getBoolean(KEY_REMIND, true)
        set(v) = sp.edit().putBoolean(KEY_REMIND, v).apply()

    /** 择吉时回避的生肖（空=不限） */
    var avoidZodiac: String
        get() = sp.getString(KEY_ZODIAC, "") ?: ""
        set(v) = sp.edit().putString(KEY_ZODIAC, v).apply()

    /** 是否在月历显示休/班角标 */
    var showHoliday: Boolean
        get() = sp.getBoolean(KEY_HOLIDAY, true)
        set(v) = sp.edit().putBoolean(KEY_HOLIDAY, v).apply()

    companion object {
        private const val KEY_WEEK_START = "week_start"
        private const val KEY_LI_CHUN = "by_li_chun"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_REMIND = "reminders_enabled"
        private const val KEY_ZODIAC = "avoid_zodiac"
        private const val KEY_HOLIDAY = "show_holiday"
    }
}
