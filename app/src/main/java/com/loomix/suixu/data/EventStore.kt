package com.loomix.suixu.data

import android.content.Context
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.Recurrence
import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarYear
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
    val note: String = "",
    val repeatRule: String = "",       // ""(兼容旧数据) | none | yearly | monthly | weekly
    val remindList: String = "",       // 多个提前量，如 "0,10,1440"（分钟），为空时用 remindMinutes
    val done: Boolean = false,
    val pinned: Boolean = false,
    val colorTag: Int = 0              // 0..4 颜色标签
) {
    fun parsedDate(): LocalDate = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.now() }

    /** 实际生效的重复规则（兼容旧数据的 repeatYearly） */
    fun effectiveRule(): String {
        if (repeatRule.isNotEmpty()) return repeatRule
        return if (repeatYearly && (type == EventStore.TYPE_ANNIVERSARY || type == EventStore.TYPE_BIRTHDAY)) {
            Recurrence.YEARLY
        } else Recurrence.NONE
    }

    /** 生效的提前提醒分钟数列表（去重、升序） */
    fun remindMinutesList(): List<Int> {
        val list = ArrayList<Int>()
        if (remindList.isNotBlank()) {
            remindList.split(",").forEach { s ->
                s.trim().toIntOrNull()?.takeIf { it >= 0 && it <= 10080 }?.let { list += it }
            }
        }
        if (list.isEmpty() && remindMinutes >= 0) list += remindMinutes
        return list.distinct().sorted()
    }
}

object EventStore {

    const val TYPE_SCHEDULE = "schedule"
    const val TYPE_ANNIVERSARY = "anniversary"
    const val TYPE_COUNTDOWN = "countdown"
    const val TYPE_BIRTHDAY = "birthday"

    const val TAG_COUNT = 5

    fun typeLabel(type: String): String = when (type) {
        TYPE_SCHEDULE -> "日程"
        TYPE_ANNIVERSARY -> "纪念日"
        TYPE_COUNTDOWN -> "倒数日"
        TYPE_BIRTHDAY -> "生日"
        else -> "日程"
    }

    fun ruleLabel(rule: String): String = when (rule) {
        Recurrence.YEARLY -> "每年"
        Recurrence.MONTHLY -> "每月"
        Recurrence.WEEKLY -> "每周"
        else -> "不重复"
    }

    private fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, "events.json")

    @Synchronized
    fun load(ctx: Context): MutableList<EventItem> {
        val f = file(ctx)
        if (!f.exists()) return ArrayList()
        return fromJson(f.readText(Charsets.UTF_8))
    }

    fun fromJson(text: String): MutableList<EventItem> {
        val out = ArrayList<EventItem>()
        try {
            val arr = JSONArray(text)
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
                    note = o.optString("note", ""),
                    repeatRule = o.optString("repeatRule", ""),
                    remindList = o.optString("remindList", ""),
                    done = o.optBoolean("done", false),
                    pinned = o.optBoolean("pinned", false),
                    colorTag = o.optInt("colorTag", 0)
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun toJson(list: List<EventItem>): String {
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
                    .put("repeatRule", e.repeatRule)
                    .put("remindList", e.remindList)
                    .put("done", e.done)
                    .put("pinned", e.pinned)
                    .put("colorTag", e.colorTag)
            )
        }
        return arr.toString()
    }

    @Synchronized
    fun save(ctx: Context, list: List<EventItem>) {
        file(ctx).writeText(toJson(list), Charsets.UTF_8)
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
     *  - schedule / countdown：按重复规则（不重复时为 date 本身，可已过去）；
     *  - anniversary：按重复规则（默认每年）；
     *  - birthday：阳历或农历生日的下一次生日（农历生日支持闰月策略）。
     */
    fun nextOccurrence(
        item: EventItem,
        today: LocalDate,
        leapMonthCelebrate: Boolean = false
    ): LocalDate? {
        val base = item.parsedDate()
        if (item.type == TYPE_BIRTHDAY) {
            val rule = item.effectiveRule()
            if (item.lunar && item.lunarMonth in 1..12 && item.lunarDay in 1..30) {
                return nextLunarBirthday(item.lunarMonth, item.lunarDay, today, leapMonthCelebrate)
            }
            return Recurrence.nextOccurrence(base, today, rule)
        }
        if (item.type == TYPE_ANNIVERSARY) {
            return Recurrence.nextOccurrence(base, today, item.effectiveRule())
        }
        return Recurrence.nextOccurrence(base, today, item.effectiveRule())
    }

    /** 距离下一次发生还有多少天（可为负，negative 表示已过去） */
    fun daysDiff(item: EventItem, today: LocalDate, leapMonthCelebrate: Boolean = false): Long? {
        val next = nextOccurrence(item, today, leapMonthCelebrate) ?: return null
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

    /**
     * 下一次农历生日对应的公历日期。
     * [leapMonthCelebrate] 为 true 时，若当年恰有与生日同月的闰月，则按闰月计算。
     */
    private fun nextLunarBirthday(lunarMonth: Int, lunarDay: Int, today: LocalDate, leapMonthCelebrate: Boolean): LocalDate {
        var year = today.year
        repeat(3) {
            val solar = runCatching {
                val leap = if (leapMonthCelebrate) runCatching { LunarYear.fromYear(year).leapMonth }.getOrDefault(0) else 0
                val m = if (leap > 0 && leap == lunarMonth) -lunarMonth else lunarMonth
                val l = Lunar.fromYmd(year, m, lunarDay)
                val s = l.solar
                LocalDate.of(s.year, s.month, s.day)
            }.getOrNull()
            if (solar != null && !solar.isBefore(today)) return solar
            year += 1
        }
        return today
    }
}
