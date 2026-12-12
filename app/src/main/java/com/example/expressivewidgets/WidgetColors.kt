package com.example.expressivewidgets

import android.content.Context
import android.graphics.Color
import java.util.concurrent.TimeUnit

internal data class WidgetColors(
    val isDarkTheme: Boolean,
    val background: Int,
    val foreground: Int,
    val secondary: Int,
    val divider: Int,
    val accent: Int,
    val todayForeground: Int,
    val backgroundDrawable: Int,
    val pillDrawable: Int,
    val todayDrawable: Int
)

private val widgetThemeLock = Any()

internal fun savePendingWidgetTheme(
    context: Context,
    provider: Class<*>,
    darkTheme: Boolean
) {
    val preferences = context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
    val key = pendingWidgetThemeKey(provider)
    preferences.edit()
        .putBoolean(key, darkTheme)
        .putLong("$key-time", System.currentTimeMillis())
        .apply()
}

internal fun clearPendingWidgetTheme(context: Context, provider: Class<*>) {
    val key = pendingWidgetThemeKey(provider)
    context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
        .edit()
        .remove(key)
        .remove("$key-time")
        .apply()
}

internal fun applyPendingWidgetTheme(context: Context, provider: Class<*>, widgetId: Int) {
    synchronized(widgetThemeLock) {
        val preferences = context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
        val key = pendingWidgetThemeKey(provider)
        if (!preferences.contains(widgetThemePreferenceKey(widgetId)) && preferences.contains(key)) {
            val requestedAt = preferences.getLong("$key-time", 0L)
            val isRecent = System.currentTimeMillis() - requestedAt <= TimeUnit.MINUTES.toMillis(2)
            val editor = preferences.edit()
            if (isRecent) {
                editor.putBoolean(
                    widgetThemePreferenceKey(widgetId),
                    preferences.getBoolean(key, false)
                )
            }
            editor.remove(key).remove("$key-time").apply()
        }
    }
}

internal fun widgetColors(context: Context, widgetId: Int): WidgetColors {
    val preferences = context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
    val useDarkTheme = preferences.getBoolean(
        widgetThemePreferenceKey(widgetId),
        false
    )
    return widgetColorsForTheme(useDarkTheme)
}

internal fun clearWidgetTheme(context: Context, widgetId: Int) {
    context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
        .edit()
        .remove(widgetThemePreferenceKey(widgetId))
        .apply()
}

internal fun saveWidgetTheme(context: Context, widgetId: Int, darkTheme: Boolean) {
    context.getSharedPreferences("gallery_preferences", Context.MODE_PRIVATE)
        .edit()
        .putBoolean(widgetThemePreferenceKey(widgetId), darkTheme)
        .apply()
}

private fun widgetThemePreferenceKey(widgetId: Int) = "widget_theme_$widgetId"

private fun pendingWidgetThemeKey(provider: Class<*>) =
    "pending_widget_theme_${provider.name}"

internal fun widgetColorsForTheme(useDarkTheme: Boolean): WidgetColors =
    if (useDarkTheme) {
        WidgetColors(
            isDarkTheme = true,
            background = Color.rgb(36, 37, 48),
            foreground = Color.rgb(247, 245, 255),
            secondary = Color.rgb(185, 183, 199),
            divider = Color.rgb(75, 76, 91),
            accent = Color.rgb(184, 167, 255),
            todayForeground = Color.rgb(35, 33, 45),
            backgroundDrawable = R.drawable.widget_background,
            pillDrawable = R.drawable.widget_pill,
            todayDrawable = R.drawable.widget_today
        )
    } else {
        WidgetColors(
            isDarkTheme = false,
            background = Color.rgb(242, 240, 248),
            foreground = Color.rgb(35, 33, 45),
            secondary = Color.rgb(91, 89, 103),
            divider = Color.rgb(190, 188, 201),
            accent = Color.rgb(103, 80, 164),
            todayForeground = Color.WHITE,
            backgroundDrawable = R.drawable.widget_background_light,
            pillDrawable = R.drawable.widget_pill_light,
            todayDrawable = R.drawable.widget_today_light
        )
}
