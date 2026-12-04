package com.example.expressivewidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.view.View
import android.widget.RemoteViews
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ClockCalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            applyPendingWidgetTheme(context, javaClass, id)
            updateWidget(context, manager, id)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        updateWidget(context, manager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { clearWidgetTheme(context, it) }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val options = manager.getAppWidgetOptions(widgetId)
            val availableWidth = maxOf(
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
            )
            val availableHeight = maxOf(
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            )
            val sizeMode = when {
                availableWidth >= 300 && availableHeight >= 200 -> WidgetSizeMode.FIVE_BY_FOUR
                availableWidth >= 300 -> WidgetSizeMode.FIVE_BY_TWO
                else -> WidgetSizeMode.FOUR_BY_TWO
            }
            val tallLayout = sizeMode == WidgetSizeMode.FIVE_BY_FOUR
            val colors = widgetColors(context, widgetId)
            val use24Hour = context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
                .getBoolean("24_hour_time", DateFormat.is24HourFormat(context))
            val now = Date()
            val calendar = Calendar.getInstance().apply { time = now }
            val views = RemoteViews(context.packageName, R.layout.widget_clock_calendar)
            views.setInt(R.id.widget_root, "setBackgroundResource", colors.backgroundDrawable)
            views.setInt(R.id.widget_alarm_group, "setBackgroundResource", colors.pillDrawable)
            views.setInt(R.id.widget_divider, "setBackgroundColor", colors.divider)
            views.setInt(R.id.widget_date_divider, "setBackgroundColor", colors.divider)
            views.setTextColor(R.id.widget_clock, colors.foreground)
            views.setTextColor(R.id.widget_date, colors.foreground)
            views.setTextColor(R.id.widget_alarm, colors.foreground)
            views.setTextColor(R.id.widget_weekday, colors.accent)
            val horizontalPadding = dpToPx(context, 12f)
            val verticalPadding = dpToPx(context, if (tallLayout) 14f else 4f)
            views.setViewPadding(R.id.widget_root, horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)

            views.setTextViewText(R.id.widget_date, SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(now))
            views.setTextViewText(
                R.id.widget_weekday,
                SimpleDateFormat(if (tallLayout) "EEEE" else "EEE", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            )
            views.setImageViewResource(R.id.widget_alarm_icon, R.drawable.ic_alarm)
            val alarmTime = nextAlarmTime(context, use24Hour)
            views.setViewVisibility(
                R.id.widget_alarm_group,
                if (alarmTime != null) View.VISIBLE else View.GONE
            )
            if (alarmTime != null) views.setTextViewText(R.id.widget_alarm, alarmTime)
            views.setTextViewText(R.id.widget_am_pm, SimpleDateFormat("a", Locale.getDefault()).format(now))
            views.setCharSequence(R.id.widget_clock, "setFormat12Hour", if (use24Hour) "HH:mm" else "h:mm")
            views.setCharSequence(R.id.widget_clock, "setFormat24Hour", if (use24Hour) "HH:mm" else "h:mm")
            views.setViewVisibility(R.id.widget_am_pm, if (use24Hour) View.GONE else View.VISIBLE)
            views.setTextColor(R.id.widget_am_pm, colors.accent)
            val clockSize = if (tallLayout) 58f else 40f
            views.setTextViewTextSize(R.id.widget_clock, android.util.TypedValue.COMPLEX_UNIT_SP, clockSize)
            views.setTextViewTextSize(R.id.widget_date, android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            views.setTextViewTextSize(R.id.widget_weekday, android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            views.setTextViewTextSize(R.id.widget_am_pm, android.util.TypedValue.COMPLEX_UNIT_SP, if (tallLayout) 17f else 13f)
            views.setTextViewTextSize(R.id.widget_alarm, android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
            views.setViewPadding(R.id.widget_alarm_group, dpToPx(context, 10f), 0, dpToPx(context, 10f), 0)
            views.setViewLayoutHeight(
                R.id.widget_alarm_group,
                28f,
                android.util.TypedValue.COMPLEX_UNIT_DIP
            )
            listOf(
                R.id.widget_header_sun, R.id.widget_header_mon, R.id.widget_header_tue,
                R.id.widget_header_wed, R.id.widget_header_thu, R.id.widget_header_fri,
                R.id.widget_header_sat
            ).forEach { headerId ->
                views.setTextViewTextSize(headerId, android.util.TypedValue.COMPLEX_UNIT_SP, if (tallLayout) 13f else 9f)
                views.setTextColor(headerId, colors.secondary)
            }

            val firstDay = calendar.clone() as Calendar
            firstDay.set(Calendar.DAY_OF_MONTH, 1)
            val offset = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            val monthLength = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = calendar.get(Calendar.DAY_OF_MONTH)
            views.removeAllViews(R.id.widget_calendar_rows)
            val weekCount = ((offset + monthLength + 6) / 7).coerceIn(4, 6)
            val compactWeekHeight = compactWeekHeight(weekCount)
            for (week in 0 until weekCount) {
                val row = RemoteViews(
                    context.packageName,
                    if (tallLayout) R.layout.widget_calendar_week_tall else R.layout.widget_calendar_week
                )
                if (!tallLayout) {
                    row.setViewLayoutHeight(
                        R.id.widget_week_row,
                        compactWeekHeight,
                        android.util.TypedValue.COMPLEX_UNIT_DIP
                    )
                }
                for (column in 0 until 7) {
                    val day = week * 7 + column - offset + 1
                    val cell = RemoteViews(
                        context.packageName,
                        if (tallLayout) R.layout.widget_calendar_day_tall else R.layout.widget_calendar_day
                    )
                    if (!tallLayout) {
                        cell.setViewLayoutHeight(
                            R.id.widget_day_cell,
                            compactWeekHeight,
                            android.util.TypedValue.COMPLEX_UNIT_DIP
                        )
                        cell.setViewLayoutHeight(
                            R.id.widget_day,
                            compactWeekHeight,
                            android.util.TypedValue.COMPLEX_UNIT_DIP
                        )
                    }
                    if (day in 1..monthLength) {
                        cell.setTextViewText(R.id.widget_day, day.toString())
                        if (day == today) {
                            cell.setTextColor(R.id.widget_day, colors.todayForeground)
                            cell.setInt(R.id.widget_day, "setBackgroundResource", colors.todayDrawable)
                        } else {
                            cell.setTextColor(R.id.widget_day, colors.secondary)
                        }
                    } else {
                        cell.setTextViewText(R.id.widget_day, "")
                    }
                    row.addView(R.id.widget_week_row, cell)
                }
                views.addView(R.id.widget_calendar_rows, row)
            }
            createActivityPendingIntent(context, widgetId * 3 + 1, clockIntent(context))?.let {
                views.setOnClickPendingIntent(R.id.widget_clock_group, it)
                views.setOnClickPendingIntent(R.id.widget_alarm_group, it)
            }
            createActivityPendingIntent(context, widgetId * 3 + 2, calendarIntent(context, now))?.let {
                views.setOnClickPendingIntent(R.id.widget_calendar_group, it)
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun clockIntent(context: Context): Intent? {
            val candidates = listOf(
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CLOCK"),
                Intent(AlarmClock.ACTION_SET_ALARM)
            )
            return candidates.firstOrNull { it.resolveActivity(context.packageManager) != null }
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        private fun calendarIntent(context: Context, now: Date): Intent? {
            val calendarView = Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon()
                    .appendPath("time")
                    .appendPath(now.time.toString())
                    .build()
            }
            if (calendarView.resolveActivity(context.packageManager) != null) {
                return calendarView.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val calendarApp = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_APP_CALENDAR)
            return calendarApp.takeIf { it.resolveActivity(context.packageManager) != null }
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        private fun createActivityPendingIntent(context: Context, requestCode: Int, intent: Intent?): PendingIntent? {
            if (intent == null) return null
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun nextAlarmTime(context: Context, use24Hour: Boolean): String? {
            val alarm = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock ?: return null
            val pattern = if (use24Hour) "HH:mm" else "h:mm a"
            return SimpleDateFormat(pattern, Locale.getDefault())
                .format(Date(alarm.triggerTime))
                .replace("AM", "am")
                .replace("PM", "pm")
        }

        fun compactWeekHeight(weekCount: Int): Float = when (weekCount) {
            4 -> 14f
            5 -> 13f
            else -> 11f
        }

        private fun dpToPx(context: Context, dp: Float): Int =
            (dp * context.resources.displayMetrics.density + 0.5f).toInt()

        private enum class WidgetSizeMode {
            FOUR_BY_TWO,
            FIVE_BY_TWO,
            FIVE_BY_FOUR
        }
    }
}
