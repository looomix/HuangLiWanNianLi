package com.loomix.suixu.data

import android.content.Context
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.Recurrence
import com.nlf.calendar.Lunar
import com.nlf.calendar.LunarYear
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.ChronoUnit

/**
 * 日程 / 纪念日 / 倒数日 / 生日。
 * 用应用私有目录下的 events.json 存储（org.json 手写序列化，零额外依赖、完全离线）。
 * 写入采用临时文件 + 原子替换 + .bak 滚动备份，避免写入中途被终止导致数据清空。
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

    private val VALID_TYPES = setOf(TYPE_SCHEDULE, TYPE_ANNIVERSARY, TYPE_COUNTDOWN, TYPE_BIRTHDAY)
    private val VALID_RULES = setOf("", Recurrence.NONE, Recurrence.YEARLY, Recurrence.MONTHLY, Recurrence.WEEKLY)
    private val TIME_HM = Regex("""^([01]?\d|2[0-3]):[0-5]\d$""")

    /** 上一次 load 是否从 .bak 备份文件恢复（供界面提示用户） */
    @Volatile
    var lastLoadUsedBackup: Boolean = false
        private set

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
    private fun tmpFile(ctx: Context): File = File(ctx.applicationContext.filesDir, "events.json.tmp")
    private fun bakFile(ctx: Context): File = File(ctx.applicationContext.filesDir, "events.json.bak")

    @Synchronized
    fun load(ctx: Context): MutableList<EventItem> {
        lastLoadUsedBackup = false
        val main = readArrayFile(file(ctx))
        if (main != null) return main
        val bak = readArrayFile(bakFile(ctx))
        if (bak != null) {
            lastLoadUsedBackup = true
            return bak
        }
        return ArrayList()
    }

    /** 返回 null 表示文件不存在、损坏或不是合法 JSON 数组；空列表是合法的「没有日程」 */
    private fun readArrayFile(f: File): MutableList<EventItem>? {
        if (!f.exists() || !f.canRead() || f.length() == 0L) return null
        return runCatching {
            val text = f.readText(Charsets.UTF_8)
            val arr = JSONArray(text)
            parseArray(arr)
        }.getOrNull()
    }

    fun fromJson(text: String): MutableList<EventItem> {
        if (text.isBlank()) return ArrayList()
        val arr = runCatching { JSONArray(text) }.getOrNull() ?: return ArrayList()
        return parseArray(arr)
    }

    /** 逐条容错解析：单条损坏只跳过该条，不影响其余日程；按 id 去重 */
    private fun parseArray(arr: JSONArray): MutableList<EventItem> {
        val map = LinkedHashMap<Long, EventItem>()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            runCatching {
                val o = arr.optJSONObject(i) ?: return@runCatching
                val title = o.optString("title", "").trim()
                if (title.isEmpty()) return@runCatching
                var id = o.optLong("id", 0L)
                if (id <= 0L) id = now + i
                val rawType = o.optString("type", TYPE_SCHEDULE)
                val type = if (rawType in VALID_TYPES) rawType else TYPE_SCHEDULE
                val rawRule = o.optString("repeatRule", "")
                val repeatRule = if (rawRule in VALID_RULES) rawRule else ""
                val rawTime = o.optString("timeHm", "").trim()
                val timeHm = if (TIME_HM.matches(rawTime)) rawTime else ""
                val rawDate = o.optString("date", "")
                val date = runCatching { LocalDate.parse(rawDate).toString() }.getOrDefault(LocalDate.now().toString())
                val item = EventItem(
                    id = id,
                    title = title,
                    type = type,
                    date = date,
                    lunar = o.optBoolean("lunar", false),
                    lunarMonth = o.optInt("lunarMonth", 0).coerceIn(0, 12),
                    lunarDay = o.optInt("lunarDay", 0).coerceIn(0, 30),
                    repeatYearly = o.optBoolean("repeatYearly", true),
                    timeHm = timeHm,
                    remindMinutes = o.optInt("remindMinutes", 10).coerceIn(0, 10080),
                    note = o.optString("note", ""),
                    repeatRule = repeatRule,
                    remindList = o.optString("remindList", ""),
                    done = o.optBoolean("done", false),
                    pinned = o.optBoolean("pinned", false),
                    colorTag = o.optInt("colorTag", 0).coerceIn(0, TAG_COUNT - 1)
                )
                if (!map.containsKey(id)) map[id] = item
            }
        }
        return ArrayList(map.values)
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
        val target = file(ctx)
        val tmp = tmpFile(ctx)
        val content = toJson(list)
        tmp.writeText(content, Charsets.UTF_8)
        // 写新文件前把当前主文件备份为 .bak（仅当主文件有效时覆盖备份）
        if (target.exists() && readArrayFile(target) != null) {
            runCatching { target.copyTo(bakFile(ctx), overwrite = true) }
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: Exception) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    @Synchronized
    fun upsert(ctx: Context, item: EventItem) {
        val list = load(ctx)
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) list[idx] = item else list.add(item)
        save(ctx, list)
    }

    @Synchronized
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
            if (item.lunar && item.lunarMonth in 1..12 && item.lunarDay in 1..30) {
                return nextLunarBirthday(item.lunarMonth, item.lunarDay, today, leapMonthCelebrate)
            }
            return Recurrence.nextOccurrence(base, today, item.effectiveRule())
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

    internal fun nextLunarBirthday(lunarMonth: Int, lunarDay: Int, today: LocalDate, leapMonthCelebrate: Boolean): LocalDate {
        var year = today.year
        repeat(4) {
            val solar = runCatching {
                val leap = if (leapMonthCelebrate) LunarYear.fromYear(year).leapMonth else 0
                val m = if (leap > 0 && leap == lunarMonth) -lunarMonth else lunarMonth
                AlmanacEngine.lunarBirthdayToSolar(year, m, lunarDay)
            }.getOrNull()
            if (solar != null && !solar.isBefore(today)) return solar
            year += 1
        }
        // 理论上 4 个农历年内必有该月；极端闰月配置兜底顺延一年而非回退到今天
        return runCatching { AlmanacEngine.lunarBirthdayToSolar(year, lunarMonth, lunarDay) }.getOrDefault(today.plusYears(1))
    }
}
