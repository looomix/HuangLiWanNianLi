package com.loomix.suixu.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * 本地日程提醒：AlarmManager 精准闹钟 + 通知，无任何网络推送。
 */
object ReminderScheduler {

    const val CHANNEL_ID = "reminders"
    const val EXTRA_EVENT_ID = "event_id"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "日程提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "日程、纪念日与生日提醒" }
            nm.createNotificationChannel(ch)
        }
    }

    /** 为所有带时间的条目重排下一次提醒 */
    fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val prefs = Prefs(context)
        if (!prefs.remindersEnabled) return
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        for (item in EventStore.load(context)) {
            if (item.timeHm.isBlank()) continue
            val time = runCatching { LocalTime.parse(item.timeHm) }.getOrNull() ?: continue
            var occ = EventStore.nextOccurrence(item, today) ?: continue
            var trigger = LocalDateTime.of(occ, time).minusMinutes(item.remindMinutes.toLong())
            if (!trigger.isAfter(now)) {
                // 循环类条目：取下一次
                if (item.type == EventStore.TYPE_BIRTHDAY ||
                    (item.type == EventStore.TYPE_ANNIVERSARY && item.repeatYearly)
                ) {
                    occ = EventStore.nextOccurrence(item, occ.plusDays(1)) ?: continue
                    trigger = LocalDateTime.of(occ, time).minusMinutes(item.remindMinutes.toLong())
                } else {
                    continue
                }
            }
            if (trigger.isAfter(now)) {
                setAlarm(context, item.id, trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            }
        }
    }

    fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context, id, PendingIntent.FLAG_NO_CREATE)
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun setAlarm(context: Context, id: Long, triggerAtMillis: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context, id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun pendingIntent(context: Context, id: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.loomix.suixu.action.REMIND.$id"
            putExtra(EXTRA_EVENT_ID, id)
        }
        val allFlags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, id.toInt(), intent, allFlags)
    }
}
