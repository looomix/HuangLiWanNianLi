package com.loomix.suixu.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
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
    const val EXTRA_OCC_DATE = "occ_date"
    const val MAX_REMINDERS = ReminderCalc.MAX_REMINDERS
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

    fun isNotificationGranted(context: Context): Boolean {
        return Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    /** 为所有带时间的条目重排下一次提醒，并重排节气节日提醒 */
    fun rescheduleAll(context: Context) {
        ensureChannel(context)
        val prefs = Prefs(context)
        if (!prefs.remindersEnabled) {
            cancelAllEvents(context)
            // 节气/节日提醒是独立开关，由 scheduleFestivalCheck 按 remindFestival 自行调度或取消
            scheduleFestivalCheck(context)
            return
        }
        val now = LocalDateTime.now()
        val leapCelebrate = prefs.leapMonthCelebrate
        for (item in EventStore.load(context)) {
            rescheduleItemAt(context, item, now, leapCelebrate)
        }
        scheduleFestivalCheck(context)
    }

    /** 重排单条日程（提醒触发后或测试用，避免全量扫描） */
    fun rescheduleItem(context: Context, item: EventItem) {
        rescheduleItemAt(context, item, LocalDateTime.now(), Prefs(context).leapMonthCelebrate)
    }

    private fun rescheduleItemAt(context: Context, item: EventItem, now: LocalDateTime, leapCelebrate: Boolean) {
        cancel(context, item.id)
        val triggers = ReminderCalc.computeTriggers(item, now, leapCelebrate, MAX_REMINDERS)
        for (t in triggers) {
            setAlarm(context, item.id, t.index, t.trigger, t.minutes, t.occurrence)
        }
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

    /** 用户主动删除条目时，顺带清掉它的通知 */
    fun clearNotifications(context: Context, id: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        for (idx in 0 until MAX_REMINDERS) {
            runCatching { nm.cancel(AlarmIds.notificationTag(id), idx) }
        }
    }

    private fun setAlarm(context: Context, id: Long, idx: Int, trigger: LocalDateTime, minutes: Int, occ: java.time.LocalDate) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, id, idx, minutes, PendingIntent.FLAG_UPDATE_CURRENT, occ) ?: return
        val triggerAtMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun pendingIntent(context: Context, id: Long, idx: Int, minutes: Int, flags: Int, occ: java.time.LocalDate? = null): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.loomix.suixu.action.REMIND.$id.$idx"
            putExtra(EXTRA_EVENT_ID, id)
            putExtra(EXTRA_REMIND_INDEX, idx)
            putExtra(EXTRA_REMIND_MINUTES, minutes)
            occ?.let { putExtra(EXTRA_OCC_DATE, it.toString()) }
        }
        val allFlags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, AlarmIds.requestCode(id, idx), intent, allFlags)
    }

    // ------------------------- 节气 / 节日提醒 -------------------------

    fun scheduleFestivalCheck(context: Context) {
        val prefs = Prefs(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = festivalPendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        if (!prefs.remindFestival) {
            am.cancel(pi)
            return
        }
        val now = LocalDateTime.now()
        var next = java.time.LocalDate.now().atTime(9, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canScheduleExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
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
