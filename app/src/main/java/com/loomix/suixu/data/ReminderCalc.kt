package com.loomix.suixu.data

import com.loomix.suixu.core.Recurrence
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class ReminderTrigger(
    val index: Int,
    val minutes: Int,
    val trigger: LocalDateTime,
    val occurrence: LocalDate
)

/** 纯函数：计算一条日程接下来真正会触发的提醒点（不依赖 Android 系统类，便于单元测试） */
object ReminderCalc {

    const val MAX_REMINDERS = 6

    fun computeTriggers(
        item: EventItem,
        now: LocalDateTime,
        leapCelebrate: Boolean = false,
        maxReminders: Int = MAX_REMINDERS
    ): List<ReminderTrigger> {
        if (item.done || item.timeHm.isBlank()) return emptyList()
        val time = runCatching { LocalTime.parse(item.timeHm) }.getOrNull() ?: return emptyList()
        val rule = item.effectiveRule()
        val recurring = rule != Recurrence.NONE || item.type == EventStore.TYPE_BIRTHDAY
        val today = now.toLocalDate()
        var occ = EventStore.nextOccurrence(item, today, leapCelebrate) ?: return emptyList()

        if (LocalDateTime.of(occ, time).isBefore(now)) {
            if (!recurring) return emptyList()
            occ = EventStore.nextOccurrence(item, occ.plusDays(1), leapCelebrate) ?: return emptyList()
        }

        val out = ArrayList<ReminderTrigger>()
        val minutesList = item.remindMinutesList().take(maxReminders.coerceAtLeast(1))
        minutesList.forEachIndexed { idx, minutes ->
            var targetOcc = occ
            var trigger = LocalDateTime.of(targetOcc, time).minusMinutes(minutes.toLong())
            if (!trigger.isAfter(now) && recurring) {
                targetOcc = EventStore.nextOccurrence(item, occ.plusDays(1), leapCelebrate) ?: return@forEachIndexed
                trigger = LocalDateTime.of(targetOcc, time).minusMinutes(minutes.toLong())
            }
            if (trigger.isAfter(now)) {
                out += ReminderTrigger(idx, minutes, trigger, targetOcc)
            }
        }
        return out
    }
}
