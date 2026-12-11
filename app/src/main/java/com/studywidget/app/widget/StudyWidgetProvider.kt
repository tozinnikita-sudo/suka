package com.studywidget.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.studywidget.app.R
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.ui.MainActivity
import java.util.Calendar

class StudyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
        scheduleNextRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                updateAllWidgets(context)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(tickPendingIntent(context))
    }

    companion object {
        const val ACTION_WIDGET_TICK = "com.studywidget.app.ACTION_WIDGET_TICK"
        private const val ONE_HOUR_MS = 3_600_000L
        private const val TEN_HOURS_MS = 36_000_000L

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, StudyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.lvUpcomingLessons)
            scheduleNextRefresh(context)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = ScheduleRepository(context)
            val state = repo.getWidgetState()
            val views = RemoteViews(context.packageName, R.layout.widget_study)

            views.setTextViewText(R.id.tvStatusBadge, state.badge)
            views.setTextViewText(R.id.tvCurrentLesson, state.title)
            views.setTextViewText(R.id.tvLessonTime, state.timeRange)
            views.setTextViewText(R.id.tvRightHeader, state.rightHeader)

            if (state.targetTimeMillis != null) {
                val remainingMs = (state.targetTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                val base = SystemClock.elapsedRealtime() + remainingMs
                val format = when {
                    remainingMs < ONE_HOUR_MS -> "00:%s"
                    remainingMs < TEN_HOURS_MS -> "0%s"
                    else -> "%s"
                }
                views.setViewVisibility(R.id.chronometerCountdown, View.VISIBLE)
                views.setViewVisibility(R.id.tvCountdownStatic, View.GONE)
                views.setChronometerCountDown(R.id.chronometerCountdown, true)
                views.setChronometer(R.id.chronometerCountdown, base, format, true)
            } else {
                views.setChronometer(R.id.chronometerCountdown, SystemClock.elapsedRealtime(), "00:00:00", false)
                views.setViewVisibility(R.id.chronometerCountdown, View.GONE)
                views.setViewVisibility(R.id.tvCountdownStatic, View.VISIBLE)
                views.setTextViewText(R.id.tvCountdownStatic, "00:00:00")
            }

            val serviceIntent = Intent(context, LessonsWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.lvUpcomingLessons, serviceIntent)
            views.setEmptyView(R.id.lvUpcomingLessons, R.id.tvEmptyUpcoming)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.leftPanel, openAppPendingIntent)
            views.setPendingIntentTemplate(R.id.lvUpcomingLessons, openAppPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleNextRefresh(context: Context) {
            val repo = ScheduleRepository(context)
            val state = repo.getWidgetState()
            val nowMs = System.currentTimeMillis()

            val triggerAtMs = if (state.targetTimeMillis != null) {
                val remainingMs = state.targetTimeMillis - nowMs
                if (remainingMs > ONE_HOUR_MS) {
                    state.targetTimeMillis - ONE_HOUR_MS + 500L
                } else {
                    state.targetTimeMillis + 500L
                }
            } else {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 5)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = tickPendingIntent(context)

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        }

        private fun tickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, StudyWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
