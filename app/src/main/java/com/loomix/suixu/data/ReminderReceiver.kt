package com.loomix.suixu.data

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.loomix.suixu.MainActivity
import com.loomix.suixu.R
import com.loomix.suixu.core.Recurrence
import java.time.LocalDate

/** 日程提醒到点：发本地通知；循环条目顺带重排下一次 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val item = EventStore.load(context).firstOrNull { it.id == id } ?: return
        val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_REMIND_MINUTES, item.remindMinutes)
        val idx = intent.getIntExtra(ReminderScheduler.EXTRA_REMIND_INDEX, 0)
        val prefs = Prefs(context)
        if (!prefs.remindersEnabled || item.done) return

        // 循环条目先重排下一次，避免本次因无权限未发出导致后续提醒一起丢失
        val recurring = item.effectiveRule() != Recurrence.NONE || item.type == EventStore.TYPE_BIRTHDAY
        if (recurring && prefs.remindersEnabled) {
            runCatching { ReminderScheduler.rescheduleItem(context, item) }
        }

        ReminderScheduler.ensureChannel(context)
        if (!ReminderScheduler.isNotificationGranted(context)) return

        val type = EventStore.typeLabel(item.type)
        val occDate = intent.getStringExtra(ReminderScheduler.EXTRA_OCC_DATE)
            ?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess }
            ?: item.parsedDate().toString()
        val whenText = if (item.timeHm.isNotBlank()) "$occDate ${item.timeHm}" else occDate
        val advance = when {
            minutes <= 0 -> ""
            minutes % 1440 == 0 -> "还有 ${minutes / 1440} 天"
            minutes >= 60 -> "还有 ${minutes / 60} 小时"
            else -> "还有 $minutes 分钟"
        }
        val text = buildString {
            if (advance.isNotEmpty()) append(advance).append(" · ")
            append(whenText)
            if (item.note.isNotBlank()) append(" · ").append(item.note)
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            AlarmIds.requestCode(id, idx),
            Intent(context, MainActivity::class.java).apply {
                action = "com.loomix.suixu.OPEN_EVENT"
                data = Uri.parse("huangliwannianli://event/$id")
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("shortcut", "agenda")
                putExtra(ReminderScheduler.EXTRA_EVENT_ID, id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_suixu)
            .setContentTitle("$type · ${item.title}")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(AlarmIds.notificationTag(id), idx, notification)
    }
}
