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

        ReminderScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val type = EventStore.typeLabel(item.type)
        val whenText = if (item.timeHm.isNotBlank()) "${item.date} ${item.timeHm}" else item.date
        val text = buildString {
            append(whenText)
            if (item.note.isNotBlank()) append(" · ").append(item.note)
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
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
        nm.notify(id.toInt(), notification)

        // 循环条目：重排下一年/下一次
        if (item.type == EventStore.TYPE_BIRTHDAY ||
            (item.type == EventStore.TYPE_ANNIVERSARY && item.repeatYearly)
        ) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
