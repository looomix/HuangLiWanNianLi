package com.loomix.suixu.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import com.loomix.suixu.MainActivity
import com.loomix.suixu.R
import com.loomix.suixu.core.AlmanacEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** 桌面小组件：今日公历 + 农历 + 干支 + 宜忌 + 节气/节日 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            runCatching { updateAll(context) }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) runCatching { update(context, id, appWidgetManager) }
        runCatching { syncMidnightAlarm(context) }
    }

    override fun onEnabled(context: Context) {
        runCatching { updateAll(context) }
    }

    override fun onDisabled(context: Context) {
        runCatching { if (!hasAnyWidget(context)) cancelMidnight(context) }
    }

    companion object {
        const val ACTION_REFRESH = "com.loomix.suixu.action.WIDGET_REFRESH"

        fun hasAnyWidget(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context) ?: return false
            val ids = mgr.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java)) ?: IntArray(0)
            val bigIds = mgr.getAppWidgetIds(ComponentName(context, BigTodayWidgetProvider::class.java)) ?: IntArray(0)
            return ids.isNotEmpty() || bigIds.isNotEmpty()
        }

        fun syncMidnightAlarm(context: Context) {
            if (hasAnyWidget(context)) scheduleMidnight(context) else cancelMidnight(context)
        }

        fun cancelMidnight(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, TodayWidgetProvider::class.java).apply { action = ACTION_REFRESH }
            val pi = PendingIntent.getBroadcast(
                context, 99002, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java)) ?: IntArray(0)
            for (id in ids) runCatching { update(context, id, mgr) }
            val bigIds = mgr.getAppWidgetIds(ComponentName(context, BigTodayWidgetProvider::class.java)) ?: IntArray(0)
            for (id in bigIds) runCatching { BigTodayWidgetProvider.update(context, id, mgr) }
            syncMidnightAlarm(context)
        }

        fun isNight(context: Context): Boolean {
            val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            return mode == Configuration.UI_MODE_NIGHT_YES
        }

        /** 按系统深浅色给小组件换背景与文字颜色 */
        fun applyNightTheme(context: Context, rv: RemoteViews, rootId: Int, darkTextIds: List<Int>, mutedIds: List<Int>) {
            val night = isNight(context)
            rv.setInt(rootId, "setBackgroundResource", if (night) R.drawable.widget_bg_dark else R.drawable.widget_bg)
            val main = if (night) 0xFFEDE4D6.toInt() else 0xFF1F1B18.toInt()
            val muted = if (night) 0xFFB9AB97.toInt() else 0xFF6B5E50.toInt()
            darkTextIds.forEach { rv.setTextColor(it, main) }
            mutedIds.forEach { rv.setTextColor(it, muted) }
        }

        /** 安排下一个零点刷新，保证跨天时小组件日期准确 */
        fun scheduleMidnight(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, TodayWidgetProvider::class.java).apply { action = ACTION_REFRESH }
            val pi = PendingIntent.getBroadcast(context, 99002, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            var next = LocalDate.now().plusDays(1).atTime(0, 0, 5)
            if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
            val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }

        fun openAppIntent(context: Context, anchor: String? = null): PendingIntent {
            val shortcut = if (anchor != null) "almanac#$anchor" else "almanac"
            val intent = Intent(context, MainActivity::class.java).apply {
                action = "com.loomix.suixu.WIDGET_OPEN"
                putExtra(MainActivity.EXTRA_SHORTCUT, shortcut)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(context, 100 + (anchor?.hashCode() ?: 0), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun update(context: Context, widgetId: Int, mgr: AppWidgetManager) {
            runCatching {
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
                    add("黄历万年历")
                    a.jieQi.takeIf { it.isNotEmpty() }?.let { add(it) }
                    a.festivals.firstOrNull()?.let { add(it) }
                }.joinToString(" · ")
                rv.setTextViewText(R.id.widget_footer, footer)
                applyNightTheme(
                    context, rv, R.id.widget_root,
                    darkTextIds = listOf(R.id.widget_month_week),
                    mutedIds = listOf(R.id.widget_lunar, R.id.widget_footer)
                )
                if (isNight(context)) {
                    rv.setTextColor(R.id.widget_yi, 0xFF86C9A4.toInt())
                    rv.setTextColor(R.id.widget_ji, 0xFFE58A6E.toInt())
                    rv.setTextColor(R.id.widget_day, 0xFFE58A6E.toInt())
                } else {
                    rv.setTextColor(R.id.widget_yi, 0xFF2E6B4F.toInt())
                    rv.setTextColor(R.id.widget_ji, 0xFF9A3B2A.toInt())
                    rv.setTextColor(R.id.widget_day, 0xFFB5432A.toInt())
                }

                val openAll = openAppIntent(context)
                val openYiJi = openAppIntent(context, "yiji")
                rv.setOnClickPendingIntent(R.id.widget_root, openAll)
                rv.setOnClickPendingIntent(R.id.widget_day, openAll)
                rv.setOnClickPendingIntent(R.id.widget_yi, openYiJi)
                rv.setOnClickPendingIntent(R.id.widget_ji, openYiJi)

                mgr.updateAppWidget(widgetId, rv)
            }
        }
    }
}

/** 4x2 大号「今日黄历」组件：农历、宜忌、吉神方位与吉时 */
class BigTodayWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == TodayWidgetProvider.ACTION_REFRESH) {
            runCatching { TodayWidgetProvider.updateAll(context) }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) runCatching { update(context, id, appWidgetManager) }
        runCatching { TodayWidgetProvider.syncMidnightAlarm(context) }
    }

    override fun onDisabled(context: Context) {
        runCatching { if (!TodayWidgetProvider.hasAnyWidget(context)) TodayWidgetProvider.cancelMidnight(context) }
    }

    companion object {
        fun update(context: Context, widgetId: Int, mgr: AppWidgetManager) {
            runCatching {
                val today = LocalDate.now()
                val a = AlmanacEngine.day(today, now = LocalDateTime.now())
                val rv = RemoteViews(context.packageName, R.layout.widget_today_big)
                rv.setTextViewText(R.id.widget_big_day, today.dayOfMonth.toString())
                rv.setTextViewText(R.id.widget_big_month_week, "${today.monthValue}月 · ${a.weekCn}")
                rv.setTextViewText(R.id.widget_big_lunar, "${a.lunarShort} · ${a.ganZhiYear}年")
                val badge = when {
                    a.tianShenLuck == "吉" && a.zhiXing !in setOf("破", "闭") -> "吉日"
                    a.tianShenLuck != "吉" || a.zhiXing in setOf("破", "闭") -> "平慎"
                    else -> "平日"
                }
                rv.setTextViewText(R.id.widget_big_badge, badge)
                rv.setInt(R.id.widget_big_badge, "setBackgroundColor", if (badge == "吉日") 0xFFB5432A.toInt() else 0xFF8B7F70.toInt())
                rv.setTextViewText(R.id.widget_big_yi, "宜 " + if (a.yi.isEmpty()) "诸事不宜" else a.yi.take(6).joinToString(" "))
                rv.setTextViewText(R.id.widget_big_ji, "忌 " + if (a.ji.isEmpty()) "百无禁忌" else a.ji.take(6).joinToString(" "))
                val goodHours = a.hours.filter { it.luck == "吉" }.map { it.zhi + "时" }.take(3)
                val dir = buildString {
                    if (a.xiDesc.isNotEmpty()) append("喜神 ").append(a.xiDesc).append(" · ")
                    if (a.caiDesc.isNotEmpty()) append("财神 ").append(a.caiDesc)
                    if (goodHours.isNotEmpty()) append(" · 吉时 ").append(goodHours.joinToString(" "))
                }.trim().trimEnd('·').trim()
                rv.setTextViewText(R.id.widget_big_dir, dir.ifEmpty { "暂无方位信息" })
                val footer = buildList {
                    add("黄历万年历")
                    a.jieQi.takeIf { it.isNotEmpty() }?.let { add(it) }
                    a.festivals.firstOrNull()?.let { add(it) }
                }.joinToString(" · ")
                rv.setTextViewText(R.id.widget_big_footer, footer)
                TodayWidgetProvider.applyNightTheme(
                    context, rv, R.id.widget_big_root,
                    darkTextIds = listOf(R.id.widget_big_month_week),
                    mutedIds = listOf(R.id.widget_big_lunar, R.id.widget_big_dir, R.id.widget_big_footer)
                )
                if (TodayWidgetProvider.isNight(context)) {
                    rv.setTextColor(R.id.widget_big_yi, 0xFF86C9A4.toInt())
                    rv.setTextColor(R.id.widget_big_ji, 0xFFE58A6E.toInt())
                    rv.setTextColor(R.id.widget_big_day, 0xFFE58A6E.toInt())
                } else {
                    rv.setTextColor(R.id.widget_big_yi, 0xFF2E6B4F.toInt())
                    rv.setTextColor(R.id.widget_big_ji, 0xFF9A3B2A.toInt())
                    rv.setTextColor(R.id.widget_big_day, 0xFFB5432A.toInt())
                }
                rv.setOnClickPendingIntent(R.id.widget_big_root, TodayWidgetProvider.openAppIntent(context))
                rv.setOnClickPendingIntent(R.id.widget_big_yi, TodayWidgetProvider.openAppIntent(context, "yiji"))
                rv.setOnClickPendingIntent(R.id.widget_big_ji, TodayWidgetProvider.openAppIntent(context, "yiji"))
                rv.setOnClickPendingIntent(R.id.widget_big_dir, TodayWidgetProvider.openAppIntent(context, "hours"))
                mgr.updateAppWidget(widgetId, rv)
            }
        }
    }
}
