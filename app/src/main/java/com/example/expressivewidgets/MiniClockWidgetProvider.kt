package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MiniClockWidgetProvider : AppWidgetProvider() {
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
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val now = Date()
            val use24Hour = context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
                .getBoolean("24_hour_time", DateFormat.is24HourFormat(context))
            val views = RemoteViews(context.packageName, R.layout.widget_mini_clock)
            val colors = widgetColors(context, widgetId)
            views.setInt(R.id.mini_clock_root, "setBackgroundResource", colors.backgroundDrawable)
            views.setTextColor(R.id.mini_clock_time, colors.foreground)
            views.setTextColor(R.id.mini_clock_am_pm, colors.accent)
            views.setTextColor(R.id.mini_clock_date, colors.secondary)
            views.setCharSequence(
                R.id.mini_clock_time,
                "setFormat12Hour",
                if (use24Hour) "HH:mm" else "h:mm"
            )
            views.setCharSequence(
                R.id.mini_clock_time,
                "setFormat24Hour",
                if (use24Hour) "HH:mm" else "h:mm"
            )
            views.setTextViewText(
                R.id.mini_clock_am_pm,
                SimpleDateFormat("a", Locale.getDefault()).format(now)
            )
            views.setViewVisibility(
                R.id.mini_clock_am_pm,
                if (use24Hour) android.view.View.GONE else android.view.View.VISIBLE
            )
            views.setTextViewText(
                R.id.mini_clock_date,
                SimpleDateFormat("EEEE  •  dd MMM", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            )

            createClockPendingIntent(context, widgetId)?.let {
                views.setOnClickPendingIntent(R.id.mini_clock_root, it)
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun createClockPendingIntent(context: Context, widgetId: Int): PendingIntent? {
            val intents = listOf(
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CLOCK"),
                Intent(AlarmClock.ACTION_SET_ALARM)
            )
            val intent = intents.firstOrNull {
                it.resolveActivity(context.packageManager) != null
            }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return null

            return PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
