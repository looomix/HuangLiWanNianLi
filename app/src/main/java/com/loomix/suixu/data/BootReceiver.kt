package com.loomix.suixu.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.loomix.suixu.widget.TodayWidgetProvider

/** 开机、系统日期/时间/时区变更、应用覆盖升级后：重建提醒与小组件 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                runCatching { ReminderScheduler.rescheduleAll(context) }
                runCatching { TodayWidgetProvider.updateAll(context) }
            }
        }
    }
}
