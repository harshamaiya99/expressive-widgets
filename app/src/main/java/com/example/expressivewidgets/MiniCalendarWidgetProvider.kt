package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MiniCalendarWidgetProvider : AppWidgetProvider() {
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
            val calendar = Calendar.getInstance().apply { time = now }
            val views = RemoteViews(context.packageName, R.layout.widget_mini_calendar)
            val colors = widgetColors(context, widgetId)
            views.setInt(R.id.mini_calendar_root, "setBackgroundResource", colors.backgroundDrawable)
            views.setTextColor(R.id.mini_calendar_month, colors.foreground)
            listOf(
                R.id.mini_calendar_header_sun, R.id.mini_calendar_header_mon,
                R.id.mini_calendar_header_tue, R.id.mini_calendar_header_wed,
                R.id.mini_calendar_header_thu, R.id.mini_calendar_header_fri,
                R.id.mini_calendar_header_sat
            ).forEach { views.setTextColor(it, colors.secondary) }
            views.setTextViewText(
                R.id.mini_calendar_month,
                SimpleDateFormat("dd-MM-yyyy EEE", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            )

            val firstDay = calendar.clone() as Calendar
            firstDay.set(Calendar.DAY_OF_MONTH, 1)
            val offset = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            val monthLength = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = calendar.get(Calendar.DAY_OF_MONTH)
            val weekCount = ((offset + monthLength + 6) / 7).coerceIn(4, 6)
            views.removeAllViews(R.id.mini_calendar_rows)

            for (week in 0 until weekCount) {
                val row = RemoteViews(context.packageName, R.layout.widget_mini_calendar_week)
                for (column in 0..6) {
                    val day = week * 7 + column - offset + 1
                    val cell = RemoteViews(context.packageName, R.layout.widget_mini_calendar_day)
                    if (day in 1..monthLength) {
                        cell.setTextViewText(R.id.mini_calendar_day, day.toString())
                        if (day == today) {
                            cell.setTextColor(R.id.mini_calendar_day, colors.todayForeground)
                            cell.setInt(
                                R.id.mini_calendar_day,
                                "setBackgroundResource",
                                colors.todayDrawable
                            )
                        } else {
                            cell.setTextColor(R.id.mini_calendar_day, colors.secondary)
                        }
                    } else {
                        cell.setTextViewText(R.id.mini_calendar_day, "")
                    }
                    row.addView(R.id.mini_calendar_week_row, cell)
                }
                views.addView(R.id.mini_calendar_rows, row)
            }

            createCalendarPendingIntent(context, widgetId, now)?.let { pendingIntent ->
                views.setOnClickPendingIntent(R.id.mini_calendar_root, pendingIntent)
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun createCalendarPendingIntent(
            context: Context,
            widgetId: Int,
            now: Date
        ): PendingIntent? {
            val calendarView = Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon()
                    .appendPath("time")
                    .appendPath(now.time.toString())
                    .build()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val intent = if (calendarView.resolveActivity(context.packageManager) != null) {
                calendarView
            } else {
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .takeIf { it.resolveActivity(context.packageManager) != null }
            } ?: return null

            return PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
