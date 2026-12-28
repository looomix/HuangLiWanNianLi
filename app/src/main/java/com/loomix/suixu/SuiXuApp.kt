package com.loomix.suixu

import android.app.Application
import com.loomix.suixu.core.HolidayRepo
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.widget.TodayWidgetProvider
import kotlin.concurrent.thread

class SuiXuApp : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching { HolidayRepo.ensureLoaded(this) }
        runCatching { ReminderScheduler.ensureChannel(this) }
        // 重排闹钟与刷新小组件放后台线程，避免冷启动阻塞主线程
        thread(name = "suixu-init") {
            runCatching { ReminderScheduler.rescheduleAll(this) }
            runCatching { TodayWidgetProvider.updateAll(this) }
        }
    }
}
