package com.loomix.suixu.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.loomix.suixu.core.Recurrence
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * 本地日程提醒：AlarmManager 精准闹钟 + 通知，无任何网络推送。
 * 支持一个条目多个提前提醒点（最多 [MAX_REMINDERS] 个）。
 */
object ReminderScheduler {

    const val CHANNEL_ID = "reminders"
    const val CHANNEL_FESTIVAL = "festivals"
    const val EXTRA_EVENT_ID = "event_id"
    const val EXTRA_REMIND_MINUTES = "remind_minutes"
    const val EXTRA_REMIND_INDEX = "remind_index"
    const val MAX_REMINDERS = 6
    const val ACTION_FESTIVAL_CHECK = "com.loomix.suixu.action.FESTIVAL_CHECK"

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
        if (nm.getNotificationChannel(CHANNEL_FESTIVAL) == null) {
            val ch = NotificationChannel(
                CHANNEL_FESTIVAL,
                "节气与节日提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "节气、传统节日与法定假日提前一天提醒" }
            nm.createNotificationChannel(ch)
        }
    }

    /** 为所有带时间的条目重排下一次提醒，并重排节气节日提醒 */
    fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val prefs = Prefs(context)
        if (!prefs.remindersEnabled) {
            cancelAllEvents(context)
            cancelFestivalCheck(context)
            return
        }
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val leapCelebrate = prefs.leapMonthCelebrate
        for (item in EventStore.load(context)) {
            cancel(context, item.id)
            if (item.timeHm.isBlank() || item.done) continue
            val time = runCatching { LocalTime.parse(item.timeHm) }.getOrNull() ?: continue
            val rule = item.effectiveRule()
            val recurring = rule != Recurrence.NONE || item.type == EventStore.TYPE_BIRTHDAY
            var occ = EventStore.nextOccurrence(item, today, leapCelebrate) ?: continue
            // 所有提前量都找到未来触发时间；若首次发生已过且可循环则取下一次
            if (!occ.isBefore(today) && occ == today && LocalDateTime.of(occ, time).isBefore(now)) {
                if (recurring) {
                    occ = EventStore.nextOccurrence(item, occ.plusDays(1), leapCelebrate) ?: continue
                }
            }
            if (occ.atTime(time).isBefore(now)) {
                if (recurring) {
                    occ = EventStore.nextOccurrence(item, occ.plusDays(1), leapCelebrate) ?: continue
                } else {
                    continue
                }
            }
            val minutesList = item.remindMinutesList().take(MAX_REMINDERS)
            minutesList.forEachIndexed { idx, minutes ->
                var trigger = LocalDateTime.of(occ, time).minusMinutes(minutes.toLong())
                if (!trigger.isAfter(now)) {
                    if (!recurring) return@forEachIndexed
                    // 循环条目：该提前量本次已过，取下一轮发生
                    val nextOcc = EventStore.nextOccurrence(item, occ.plusDays(1), leapCelebrate)
                    if (nextOcc == null) return@forEachIndexed
                    trigger = LocalDateTime.of(nextOcc, time).minusMinutes(minutes.toLong())
                }
                if (trigger.isAfter(now)) {
                    setAlarm(context, item.id, idx, trigger, minutes)
                }
            }
        }
        scheduleFestivalCheck(context)
    }

    private fun cancelAllEvents(context: Context) {
        for (item in EventStore.load(context)) cancel(context, item.id)
    }

    fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        for (idx in 0 until MAX_REMINDERS) {
            val pi = pendingIntent(context, id, idx, 0, PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun requestCode(id: Long, idx: Int): Int = ((id % 100000L).toInt() * 10 + idx)

    private fun setAlarm(context: Context, id: Long, idx: Int, trigger: LocalDateTime, minutes: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, id, idx, minutes, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val triggerAtMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun pendingIntent(context: Context, id: Long, idx: Int, minutes: Int, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.loomix.suixu.action.REMIND.$id.$idx"
            putExtra(EXTRA_EVENT_ID, id)
            putExtra(EXTRA_REMIND_INDEX, idx)
            putExtra(EXTRA_REMIND_MINUTES, minutes)
        }
        val allFlags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode(id, idx), intent, allFlags)
    }

    // ------------------------- 节气 / 节日提醒 -------------------------

    /** 安排下一次「明日节气/节日」检查（每天 09:00） */
    fun scheduleFestivalCheck(context: Context) {
        val prefs = Prefs(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = festivalPendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        if (!prefs.remindFestival) {
            am.cancel(pi)
            return
        }
        val now = LocalDateTime.now()
        var next = LocalDate.now().atTime(9, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun cancelFestivalCheck(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = festivalPendingIntent(context, PendingIntent.FLAG_NO_CREATE)
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun festivalPendingIntent(context: Context, flags: Int): PendingIntent? {
        val intent = Intent(context, FestivalReceiver::class.java).apply { action = ACTION_FESTIVAL_CHECK }
        return PendingIntent.getBroadcast(context, 99001, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    // ------------------------- 系统设置跳转 -------------------------

    /** 打开本应用的通知设置（铃声、震动、免打扰等由系统管理） */
    fun openNotificationSettings(context: Context) {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /** 打开系统电池优化设置，便于用户把本应用加入「不限制/允许后台」 */
    fun openBatterySettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openExactAlarmSettings(context: Context) {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
