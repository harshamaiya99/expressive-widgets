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

class DateWeekWidgetProvider : AppWidgetProvider() {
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
            val colors = widgetColors(context, widgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_date_week)
            views.setInt(R.id.date_week_root, "setBackgroundResource", colors.backgroundDrawable)
            views.setTextColor(R.id.date_week_day_number, colors.foreground)
            views.setTextColor(R.id.date_week_weekday, colors.accent)
            views.setTextColor(R.id.date_week_month_year, colors.foreground)
            views.setInt(R.id.date_week_week_number, "setBackgroundResource", colors.todayDrawable)
            views.setTextColor(R.id.date_week_week_number, colors.todayForeground)
            views.setTextViewText(R.id.date_week_day_number, calendar.get(Calendar.DAY_OF_MONTH).toString())
            views.setTextViewText(
                R.id.date_week_weekday,
                SimpleDateFormat("EEE", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
            )
            views.setTextViewText(
                R.id.date_week_month_year,
                SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
            )
            views.setTextViewText(
                R.id.date_week_week_number,
                context.getString(R.string.widget_week_number, calendar.get(Calendar.WEEK_OF_YEAR))
            )
            createCalendarPendingIntent(context, widgetId, now)?.let {
                views.setOnClickPendingIntent(R.id.date_week_root, it)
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
