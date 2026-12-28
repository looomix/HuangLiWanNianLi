package com.loomix.suixu.core

import java.time.LocalDate

/** 界面输入容错解析（纯函数，便于单元测试） */
object UiLogic {

    private val FULL_DATE = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private val MONTH_DAY = Regex("""^(\d{1,2})-(\d{1,2})$""")

    /**
     * 支持：2027-01-01、2027年1月1日、2027.1.1、2027/1/1、1月5日（默认今年）、今天/明天/后天/昨天。
     * 非法日期（如 2 月 30 日）或超出 1900–2100 年返回 null。
     */
    fun parseFlexibleDate(raw: String, today: LocalDate = LocalDate.now()): LocalDate? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        when (t) {
            "今天", "今日" -> return today
            "明天", "明日" -> return today.plusDays(1)
            "后天" -> return today.plusDays(2)
            "昨天", "昨日" -> return today.minusDays(1)
        }
        val norm = t.replace("年", "-").replace("月", "-")
            .replace("日", "").replace(".", "-").replace("/", "-")
            .replace(" ", "")
        FULL_DATE.find(norm)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            if (y !in 1900..2100) return null
            return runCatching { LocalDate.of(y, mo, d) }.getOrNull()
        }
        MONTH_DAY.find(norm)?.let { m ->
            val mo = m.groupValues[1].toIntOrNull() ?: return null
            val d = m.groupValues[2].toIntOrNull() ?: return null
            return runCatching { LocalDate.of(today.year, mo, d) }.getOrNull()
        }
        return null
    }

    /** 天数差文案（负数表示已过去，避免出现「还有 -3 天」） */
    fun daysDiffLabel(days: Long?): String? = when {
        days == null -> null
        days == 0L -> "就是今天"
        days > 0L -> "还有 $days 天"
        else -> "已过去 ${-days} 天"
    }
}
