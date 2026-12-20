package com.example.expressivewidgets

import android.content.Context
import android.text.format.DateFormat
import java.util.concurrent.TimeUnit

private const val PREFERENCES_NAME = "gallery_preferences"
private const val LEGACY_TIME_FORMAT_KEY = "24_hour_time"
private val widgetTimeFormatLock = Any()

internal fun savePendingWidgetTimeFormat(
    context: Context,
    provider: Class<*>,
    use24Hour: Boolean
) {
    val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    val key = pendingWidgetTimeFormatKey(provider)
    preferences.edit()
        .putBoolean(key, use24Hour)
        .putLong("$key-time", System.currentTimeMillis())
        .apply()
}

internal fun clearPendingWidgetTimeFormat(context: Context, provider: Class<*>) {
    val key = pendingWidgetTimeFormatKey(provider)
    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(key)
        .remove("$key-time")
        .apply()
}

internal fun applyPendingWidgetTimeFormat(context: Context, provider: Class<*>, widgetId: Int) {
    synchronized(widgetTimeFormatLock) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val pendingKey = pendingWidgetTimeFormatKey(provider)
        if (!preferences.contains(pendingKey)) return

        val requestedAt = preferences.getLong("$pendingKey-time", 0L)
        val isRecent = System.currentTimeMillis() - requestedAt <= TimeUnit.MINUTES.toMillis(2)
        val editor = preferences.edit()
        if (!preferences.contains(widgetTimeFormatKey(widgetId)) && isRecent) {
            editor.putBoolean(
                widgetTimeFormatKey(widgetId),
                preferences.getBoolean(pendingKey, false)
            )
        }
        editor.remove(pendingKey).remove("$pendingKey-time").apply()
    }
}

internal fun widgetUses24Hour(context: Context, widgetId: Int): Boolean {
    val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    val key = widgetTimeFormatKey(widgetId)
    if (preferences.contains(key)) return preferences.getBoolean(key, false)

    val legacyFormat = preferences.getBoolean(
        LEGACY_TIME_FORMAT_KEY,
        DateFormat.is24HourFormat(context)
    )
    preferences.edit().putBoolean(key, legacyFormat).apply()
    return legacyFormat
}

internal fun clearWidgetTimeFormat(context: Context, widgetId: Int) {
    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(widgetTimeFormatKey(widgetId))
        .apply()
}

internal fun saveWidgetTimeFormat(context: Context, widgetId: Int, use24Hour: Boolean) {
    context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(widgetTimeFormatKey(widgetId), use24Hour)
        .apply()
}

private fun widgetTimeFormatKey(widgetId: Int) = "widget_24_hour_$widgetId"

private fun pendingWidgetTimeFormatKey(provider: Class<*>) =
    "pending_widget_24_hour_${provider.name}"
