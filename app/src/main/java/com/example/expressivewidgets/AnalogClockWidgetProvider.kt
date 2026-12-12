package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.RemoteViews

abstract class BaseAnalogClockWidgetProvider : AppWidgetProvider() {
    protected abstract val layoutId: Int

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
            updateAnalogClockWidget(context, manager, it, layoutId)
        }
    }
}

class AnalogClockWidgetProvider : BaseAnalogClockWidgetProvider() {
    override val layoutId = R.layout.widget_analog_clock
}

class EnglishAnalogClockWidgetProvider : BaseAnalogClockWidgetProvider() {
    override val layoutId = R.layout.widget_analog_clock_english
}

class RomanAnalogClockWidgetProvider : BaseAnalogClockWidgetProvider() {
    override val layoutId = R.layout.widget_analog_clock_roman
}

internal fun updateAnalogClockWidget(
    context: Context,
    manager: AppWidgetManager,
    widgetId: Int,
    layoutId: Int
) {
    val colors = widgetColors(context, widgetId)
    val themedLayoutId = analogClockLayout(layoutId, colors.isDarkTheme)
    val views = RemoteViews(context.packageName, themedLayoutId)
    if (layoutId != R.layout.widget_analog_clock) {
        listOf(
            R.id.analog_number_1, R.id.analog_number_2, R.id.analog_number_3,
            R.id.analog_number_4, R.id.analog_number_5, R.id.analog_number_6,
            R.id.analog_number_7, R.id.analog_number_8, R.id.analog_number_9,
            R.id.analog_number_10, R.id.analog_number_11, R.id.analog_number_12
        ).forEach { views.setTextColor(it, colors.foreground) }
    }
    createClockPendingIntent(context, widgetId)?.let {
        views.setOnClickPendingIntent(R.id.analog_clock_root, it)
    }
    manager.updateAppWidget(widgetId, views)
}

internal fun analogClockLayout(layoutId: Int, isDark: Boolean): Int =
    if (isDark) {
        layoutId
    } else {
        when (layoutId) {
            R.layout.widget_analog_clock -> R.layout.widget_analog_clock_light
            R.layout.widget_analog_clock_english -> R.layout.widget_analog_clock_english_light
            R.layout.widget_analog_clock_roman -> R.layout.widget_analog_clock_roman_light
            else -> layoutId
        }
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
