package com.loomix.suixu

import android.app.Application
import com.loomix.suixu.core.HolidayRepo
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.widget.TodayWidgetProvider

class SuiXuApp : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching { HolidayRepo.ensureLoaded(this) }
        runCatching { ReminderScheduler.ensureChannel(this) }
        runCatching { ReminderScheduler.rescheduleAll(this) }
        runCatching { TodayWidgetProvider.updateAll(this) }
    }
}
