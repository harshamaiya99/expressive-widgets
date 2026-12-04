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
    val views = RemoteViews(context.packageName, layoutId)
    views.setInt(
        R.id.analog_clock_root,
        "setBackgroundResource",
        widgetColors(context, widgetId).backgroundDrawable
    )
    createClockPendingIntent(context, widgetId)?.let {
        views.setOnClickPendingIntent(R.id.analog_clock_root, it)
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
