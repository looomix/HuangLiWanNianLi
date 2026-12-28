package com.loomix.suixu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.loomix.suixu.MainActivity
import com.loomix.suixu.R
import com.loomix.suixu.core.AlmanacEngine
import java.time.LocalDate

/** 桌面小组件：今日公历 + 农历 + 干支 + 宜忌 + 节气/节日 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) update(context, id, appWidgetManager)
    }

    override fun onEnabled(context: Context) {
        updateAll(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
            for (id in ids) update(context, id, mgr)
        }

        private fun update(context: Context, widgetId: Int, mgr: AppWidgetManager) {
            val today = LocalDate.now()
            val a = AlmanacEngine.day(today)

            val rv = RemoteViews(context.packageName, R.layout.widget_today)
            rv.setTextViewText(R.id.widget_day, today.dayOfMonth.toString())
            rv.setTextViewText(R.id.widget_month_week, "${today.monthValue}月 · ${a.weekCn}")
            rv.setTextViewText(R.id.widget_lunar, "${a.lunarShort} · ${a.ganZhiYear}年")
            rv.setTextViewText(
                R.id.widget_yi,
                "宜 " + if (a.yi.isEmpty()) "诸事不宜" else a.yi.take(5).joinToString(" ")
            )
            rv.setTextViewText(
                R.id.widget_ji,
                "忌 " + if (a.ji.isEmpty()) "诸事不宜" else a.ji.take(5).joinToString(" ")
            )
            val footer = buildList {
                add("岁序")
                a.jieQi.takeIf { it.isNotEmpty() }?.let { add(it) }
                a.festivals.firstOrNull()?.let { add(it) }
            }.joinToString(" · ")
            rv.setTextViewText(R.id.widget_footer, footer)

            val click = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.widget_root, click)
            rv.setOnClickPendingIntent(R.id.widget_day, click)

            mgr.updateAppWidget(widgetId, rv)
        }
    }
}
