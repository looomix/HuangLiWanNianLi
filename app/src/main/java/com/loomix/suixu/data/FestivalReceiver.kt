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
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.HolidayRepo
import java.time.LocalDate

/** 每天检查明天是否为节气 / 传统节日 / 法定假日，若是则发本地提醒，并安排下一次检查 */
class FestivalReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_FESTIVAL_CHECK) return
        val prefs = Prefs(context)
        if (!prefs.remindFestival) return

        runCatching { HolidayRepo.ensureLoaded(context) }
        val tomorrow = LocalDate.now().plusDays(1)
        val lite = AlmanacEngine.lite(tomorrow)
        val names = LinkedHashSet<String>()
        lite.jieQi?.takeIf { it.isNotEmpty() }?.let { names += it }
        lite.festival?.takeIf { it.isNotEmpty() }?.let { names += it }
        HolidayRepo.get(tomorrow)?.let { if (it.isOffDay && it.name.isNotEmpty()) names += it.name }

        if (names.isNotEmpty() && (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        ) {
            ReminderScheduler.ensureChannel(context)
            val title0 = names.first()
            val contentIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("shortcut", "almanac")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val text = "明天（${tomorrow.monthValue}月${tomorrow.dayOfMonth}日）是" + names.joinToString("、") + "，记得提前安排。"
            val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_FESTIVAL)
                .setSmallIcon(R.drawable.ic_stat_suixu)
                .setContentTitle("明日 · $title0")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(99001, n)
        }
        // 安排明天同一时间的检查
        ReminderScheduler.scheduleFestivalCheck(context)
    }
}
