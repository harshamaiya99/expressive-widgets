package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.provider.Settings
import android.widget.RemoteViews

internal data class BatteryStatus(
    val percentage: Int,
    val isCharging: Boolean,
    val statusLabel: String
)

internal fun batteryStatus(intent: Intent, isChargingLabel: String, batteryLabel: String): BatteryStatus {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val percentage = if (level >= 0) {
        (level * 100 / scale).coerceIn(0, 100)
    } else {
        0
    }
    val chargeStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = chargeStatus == BatteryManager.BATTERY_STATUS_CHARGING ||
        chargeStatus == BatteryManager.BATTERY_STATUS_FULL
    val statusLabel = if (isCharging) isChargingLabel else batteryLabel
    return BatteryStatus(percentage, isCharging, statusLabel)
}

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
            updateAll(context)
        }
    }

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
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val colors = widgetColors(context, widgetId)
            val batteryIntent = context.registerReceiver(
                null,
                android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val status = batteryIntent?.let {
                batteryStatus(
                    it,
                    context.getString(R.string.battery_charging),
                    context.getString(R.string.battery_status)
                )
            } ?: BatteryStatus(0, false, context.getString(R.string.battery_status))

            views.setInt(R.id.battery_root, "setBackgroundResource", colors.backgroundDrawable)
            views.setTextColor(R.id.battery_title, colors.accent)
            views.setTextColor(R.id.battery_value, colors.foreground)
            views.setTextColor(R.id.battery_status, colors.secondary)
            views.setTextViewText(R.id.battery_value, "${status.percentage}%")
            views.setTextViewText(R.id.battery_status, status.statusLabel)
            views.setProgressBar(R.id.battery_progress, 100, status.percentage, false)

            val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            val pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.battery_root, pendingIntent)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
