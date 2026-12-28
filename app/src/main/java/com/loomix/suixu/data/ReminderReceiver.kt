package com.loomix.suixu.data

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.loomix.suixu.MainActivity
import com.loomix.suixu.R

/** 日程提醒到点：发本地通知；循环条目顺带重排下一次 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val item = EventStore.load(context).firstOrNull { it.id == id } ?: return
        val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_REMIND_MINUTES, item.remindMinutes)
        val idx = intent.getIntExtra(ReminderScheduler.EXTRA_REMIND_INDEX, 0)

        ReminderScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val type = EventStore.typeLabel(item.type)
        val whenText = if (item.timeHm.isNotBlank()) "${item.parsedDate()} ${item.timeHm}" else item.parsedDate().toString()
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
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("shortcut", "agenda")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_suixu)
            .setContentTitle("$type · ${item.title}")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((id % 100000L).toInt() * 10 + idx, notification)

        // 循环条目：重排下一年/下一次
        val recurring = item.effectiveRule() != com.loomix.suixu.core.Recurrence.NONE || item.type == EventStore.TYPE_BIRTHDAY
        if (recurring) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
