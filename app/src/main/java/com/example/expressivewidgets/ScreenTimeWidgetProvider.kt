package com.example.expressivewidgets

import android.app.Activity
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.widget.RemoteViews
import java.util.Calendar

class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { clearWidgetTheme(context, it) }
    }

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach {
            applyPendingWidgetTheme(context, javaClass, it)
            updateWidget(context, manager, it)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(
                android.content.ComponentName(context, ScreenTimeWidgetProvider::class.java)
            ).forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time)
            val colors = widgetColors(context, widgetId)
            views.setInt(
                R.id.screen_time_root,
                "setBackgroundResource",
                colors.backgroundDrawable
            )
            views.setTextColor(R.id.screen_time_title, colors.accent)
            views.setTextColor(R.id.screen_time_value, colors.foreground)
            views.setTextColor(R.id.screen_time_period, colors.secondary)

            val usage = if (hasUsageStatsAccess(context)) {
                try {
                    formatScreenTimeDuration(
                        context,
                        currentScreenInteractiveDuration(context, System.currentTimeMillis())
                    )
                } catch (_: SecurityException) {
                    null
                }
            } else {
                null
            }
            if (usage != null) {
                views.setTextViewText(R.id.screen_time_value, usage)
                views.setTextViewTextSize(
                    R.id.screen_time_value,
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    28f
                )
                views.setTextViewText(
                    R.id.screen_time_period,
                    context.getString(R.string.screen_time_today_label)
                )
                views.setOnClickPendingIntent(R.id.screen_time_root, null)
            } else {
                views.setTextViewText(
                    R.id.screen_time_value,
                    context.getString(R.string.screen_time_permission_required)
                )
                views.setTextViewTextSize(
                    R.id.screen_time_value,
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    18f
                )
                views.setTextViewText(
                    R.id.screen_time_period,
                    context.getString(R.string.screen_time_permission_action)
                )
                val intent = Intent(context, ScreenTimeAccessActivity::class.java)
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    widgetId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.screen_time_root, pendingIntent)
            }

            manager.updateAppWidget(widgetId, views)
        }
    }
}

internal data class ScreenInteractivityEvent(val timeMillis: Long, val interactive: Boolean)

internal fun screenInteractiveDurationMillis(
    events: Iterable<ScreenInteractivityEvent>,
    startTime: Long,
    endTime: Long
): Long {
    if (endTime <= startTime) return 0L

    var isInteractive = false
    var sessionStart = 0L
    var durationMillis = 0L
    events.forEach { event ->
        if (event.interactive) {
            if (!isInteractive) {
                isInteractive = true
                sessionStart = event.timeMillis
            }
        } else if (isInteractive) {
            durationMillis +=
                (event.timeMillis - maxOf(sessionStart, startTime)).coerceAtLeast(0L)
            isInteractive = false
        }
    }

    if (isInteractive) {
        durationMillis += (endTime - maxOf(sessionStart, startTime)).coerceAtLeast(0L)
    }
    return durationMillis.coerceAtMost(endTime - startTime)
}

@Suppress("DEPRECATION")
internal fun hasUsageStatsAccess(context: Context): Boolean {
    val appOps = context.getSystemService(AppOpsManager::class.java)
    return appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    ) == AppOpsManager.MODE_ALLOWED
}

internal fun currentScreenInteractiveDuration(context: Context, now: Long): Long {
    val startOfDay = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)
    val events = usageStatsManager.queryEvents(startOfDay - 24 * 60 * 60 * 1000L, now)
    val event = UsageEvents.Event()
    val transitions = mutableListOf<ScreenInteractivityEvent>()

    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        when (event.eventType) {
            UsageEvents.Event.SCREEN_INTERACTIVE ->
                transitions += ScreenInteractivityEvent(event.timeStamp, true)
            UsageEvents.Event.SCREEN_NON_INTERACTIVE,
            UsageEvents.Event.DEVICE_SHUTDOWN,
            UsageEvents.Event.DEVICE_STARTUP ->
                transitions += ScreenInteractivityEvent(event.timeStamp, false)
        }
    }

    return screenInteractiveDurationMillis(transitions, startOfDay, now)
}

internal fun formatScreenTimeDuration(context: Context, durationMillis: Long): String {
    val totalMinutes = durationMillis / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        context.getString(R.string.screen_time_hours_minutes, hours, minutes)
    } else {
        context.getString(R.string.screen_time_minutes, minutes)
    }
}

class ScreenTimeAccessActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (hasUsageStatsAccess(this)) {
            ScreenTimeWidgetProvider.updateAll(this)
            ScreenTimeHeatmapWidgetProvider.updateAll(this)
            finish()
            return
        }
        startActivityForResult(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            REQUEST_USAGE_ACCESS
        )
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_USAGE_ACCESS) {
            ScreenTimeWidgetProvider.updateAll(this)
            ScreenTimeHeatmapWidgetProvider.updateAll(this)
            finish()
        }
    }

    private companion object {
        const val REQUEST_USAGE_ACCESS = 1
    }
}
