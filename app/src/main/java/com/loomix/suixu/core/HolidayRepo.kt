package com.loomix.suixu.core

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/**
 * 中国法定节假日 / 调休数据。
 *
 * 数据文件来自 NateScarlet/holiday-cn（MIT，每日抓取国务院公告），
 * 以 holiday-<年份>.json 形式放在 assets 里，完全离线读取。
 */
object HolidayRepo {

    private val marks = HashMap<LocalDate, HolidayMark>()
    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        try {
            val files = context.assets.list("")?.filter {
                it.startsWith("holiday-") && it.endsWith(".json")
            } ?: emptyList()
            for (f in files) {
                val text = context.assets.open(f).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val days = JSONObject(text).optJSONArray("days") ?: continue
                for (i in 0 until days.length()) {
                    val o = days.getJSONObject(i)
                    val dateStr = o.optString("date")
                    val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: continue
                    marks[date] = HolidayMark(
                        name = o.optString("name"),
                        isOffDay = o.optBoolean("isOffDay", true)
                    )
                }
            }
        } catch (_: Exception) {
            // 数据缺失时只是不显示休/班角标，不影响其它功能
        }
        loaded = true
    }

    fun get(date: LocalDate): HolidayMark? {
        if (!loaded) return null
        return marks[date]
    }

    fun yearRange(): String {
        if (!loaded || marks.isEmpty()) return ""
        val years = marks.keys.map { it.year }.distinct().sorted()
        return "${years.first()}–${years.last()}"
    }
}
