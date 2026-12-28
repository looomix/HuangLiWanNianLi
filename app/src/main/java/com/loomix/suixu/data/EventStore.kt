package com.loomix.suixu.data

import android.content.Context
import com.loomix.suixu.core.AlmanacEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

/**
 * 日程 / 纪念日 / 倒数日 / 生日。
 * 用应用私有目录下的 events.json 存储（org.json 手写序列化，零额外依赖、完全离线）。
 */
data class EventItem(
    val id: Long,
    val title: String,
    val type: String,          // schedule / anniversary / countdown / birthday
    val date: String,          // yyyy-MM-dd；农历生日的参考公历日期仅用于显示年龄
    val lunar: Boolean = false,
    val lunarMonth: Int = 0,   // 农历月（1..12）
    val lunarDay: Int = 0,     // 农历日（1..30）
    val repeatYearly: Boolean = true,
    val timeHm: String = "",   // "HH:mm" 为空表示不提醒
    val remindMinutes: Int = 10,
    val note: String = ""
) {
    fun parsedDate(): LocalDate = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.now() }
}

object EventStore {

    const val TYPE_SCHEDULE = "schedule"
    const val TYPE_ANNIVERSARY = "anniversary"
    const val TYPE_COUNTDOWN = "countdown"
    const val TYPE_BIRTHDAY = "birthday"

    fun typeLabel(type: String): String = when (type) {
        TYPE_SCHEDULE -> "日程"
        TYPE_ANNIVERSARY -> "纪念日"
        TYPE_COUNTDOWN -> "倒数日"
        TYPE_BIRTHDAY -> "生日"
        else -> "日程"
    }

    private fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, "events.json")

    @Synchronized
    fun load(ctx: Context): MutableList<EventItem> {
        val f = file(ctx)
        val out = ArrayList<EventItem>()
        if (!f.exists()) return out
        try {
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += EventItem(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    type = o.optString("type", TYPE_SCHEDULE),
                    date = o.optString("date"),
                    lunar = o.optBoolean("lunar", false),
                    lunarMonth = o.optInt("lunarMonth", 0),
                    lunarDay = o.optInt("lunarDay", 0),
                    repeatYearly = o.optBoolean("repeatYearly", true),
                    timeHm = o.optString("timeHm", ""),
                    remindMinutes = o.optInt("remindMinutes", 10),
                    note = o.optString("note", "")
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    @Synchronized
    fun save(ctx: Context, list: List<EventItem>) {
        val arr = JSONArray()
        for (e in list) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("type", e.type)
                    .put("date", e.date)
                    .put("lunar", e.lunar)
                    .put("lunarMonth", e.lunarMonth)
                    .put("lunarDay", e.lunarDay)
                    .put("repeatYearly", e.repeatYearly)
                    .put("timeHm", e.timeHm)
                    .put("remindMinutes", e.remindMinutes)
                    .put("note", e.note)
            )
        }
        file(ctx).writeText(arr.toString(), Charsets.UTF_8)
    }

    fun upsert(ctx: Context, item: EventItem) {
        val list = load(ctx)
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) list[idx] = item else list.add(item)
        save(ctx, list)
    }

    fun delete(ctx: Context, id: Long) {
        val list = load(ctx)
        list.removeAll { it.id == id }
        save(ctx, list)
    }

    fun newId(): Long = System.currentTimeMillis()

    /**
     * 下一次发生的日期（含今天）：
     *  - schedule / countdown：就是 date 本身（可能已过去）；
     *  - anniversary：按年循环时取下一个周年日；
     *  - birthday：阳历或农历生日的下一次生日。
     */
    fun nextOccurrence(item: EventItem, today: LocalDate): LocalDate? {
        val base = item.parsedDate()
        return when (item.type) {
            TYPE_SCHEDULE, TYPE_COUNTDOWN -> base
            TYPE_ANNIVERSARY -> {
                if (!item.repeatYearly) base
                else nextMonthDay(base.monthValue, base.dayOfMonth, today)
            }
            TYPE_BIRTHDAY -> {
                if (item.lunar && item.lunarMonth in 1..12 && item.lunarDay in 1..30) {
                    nextLunarBirthday(item.lunarMonth, item.lunarDay, today)
                } else {
                    nextMonthDay(base.monthValue, base.dayOfMonth, today)
                }
            }
            else -> base
        }
    }

    /** 距离下一次发生还有多少天（可为负，negative 表示已过去） */
    fun daysDiff(item: EventItem, today: LocalDate): Long? {
        val next = nextOccurrence(item, today) ?: return null
        return ChronoUnit.DAYS.between(today, next)
    }

    /** 年龄 / 周年数 */
    fun yearsSince(item: EventItem, today: LocalDate): Int {
        val base = item.parsedDate()
        if (item.type != TYPE_BIRTHDAY && item.type != TYPE_ANNIVERSARY) return 0
        var years = today.year - base.year
        val md = MonthDay.of(base.monthValue, base.dayOfMonth)
        if (md.isAfter(MonthDay.of(today.monthValue, today.dayOfMonth))) years -= 1
        return years.coerceAtLeast(0)
    }

    private fun nextMonthDay(month: Int, day: Int, today: LocalDate): LocalDate {
        fun candidate(year: Int): LocalDate {
            val safeDay = minOf(day, java.time.YearMonth.of(year, month).lengthOfMonth())
            return LocalDate.of(year, month, safeDay)
        }
        var c = candidate(today.year)
        if (c.isBefore(today)) c = candidate(today.year + 1)
        return c
    }

    private fun nextLunarBirthday(lunarMonth: Int, lunarDay: Int, today: LocalDate): LocalDate {
        var year = today.year
        repeat(3) {
            val solar = runCatching {
                AlmanacEngine.lunarBirthdayToSolar(year, lunarMonth, lunarDay)
            }.getOrNull()
            if (solar != null && !solar.isBefore(today)) return solar
            year += 1
        }
        return today
    }
}
