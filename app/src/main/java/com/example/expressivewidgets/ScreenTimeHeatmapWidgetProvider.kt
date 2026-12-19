package com.example.expressivewidgets

import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.widget.RemoteViews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class ScreenTimeHeatmapWidgetProvider : AppWidgetProvider() {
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        updateWidget(context, manager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(
                ComponentName(context, ScreenTimeHeatmapWidgetProvider::class.java)
            ).forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time_heatmap)
            val colors = widgetColors(context, widgetId)
            views.setInt(
                R.id.screen_time_weekly_root,
                "setBackgroundResource",
                colors.backgroundDrawable
            )
            views.setTextColor(R.id.screen_time_weekly_title, colors.accent)
            views.setTextColor(R.id.screen_time_weekly_total, colors.secondary)

            val usage = if (hasUsageStatsAccess(context)) {
                try {
                    screenInteractiveUsageForLastSevenDays(context)
                } catch (_: SecurityException) {
                    null
                }
            } else {
                null
            }
            if (usage != null) {
                views.setTextViewText(
                    R.id.screen_time_weekly_total,
                    formatScreenTimeDuration(context, usage.sumOf { it.durationMillis })
                )
                views.setOnClickPendingIntent(R.id.screen_time_weekly_root, null)
            } else {
                views.setTextViewText(
                    R.id.screen_time_weekly_total,
                    context.getString(R.string.screen_time_permission_required)
                )
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    widgetId,
                    Intent(context, ScreenTimeAccessActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.screen_time_weekly_root, pendingIntent)
            }

            views.setImageViewBitmap(
                R.id.screen_time_weekly_grid,
                createWeeklyScreenTimeHeatmapBitmap(
                    context,
                    usage,
                    colors,
                    chartWidthDp = (
                        manager.getAppWidgetOptions(widgetId).getInt(
                            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                            250
                        ) - 16
                    ).coerceAtLeast(234).toFloat()
                )
            )
            manager.updateAppWidget(widgetId, views)
        }
    }
}

internal data class DailyScreenTime(val date: LocalDate, val durationMillis: Long)

internal fun lastSevenDays(today: LocalDate): List<LocalDate> =
    (6 downTo 0).map { today.minusDays(it.toLong()) }

internal fun screenInteractiveUsageForLastSevenDays(
    context: Context,
    now: Long = System.currentTimeMillis()
): List<DailyScreenTime> {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val dates = lastSevenDays(today)
    val startTime = dates.first().atStartOfDay(zone).toInstant().toEpochMilli()
    val manager = context.getSystemService(UsageStatsManager::class.java)
    val recordedUsage = manager.queryEventStats(
        UsageStatsManager.INTERVAL_DAILY,
        startTime,
        now
    ).orEmpty()
        .asSequence()
        .filter { it.eventType == UsageEvents.Event.SCREEN_INTERACTIVE }
        .mapNotNull { stats ->
            val date = Instant.ofEpochMilli(stats.firstTimeStamp)
                .atZone(zone)
                .toLocalDate()
            date.takeIf { it in dates }?.let { it to stats.totalTime }
        }
        .toMap()
    val todayDuration = currentScreenInteractiveDuration(context, now)

    return dates.map { date ->
        DailyScreenTime(
            date,
            if (date == today) todayDuration else recordedUsage[date] ?: 0L
        )
    }
}

internal fun screenTimeHeatmapLevel(durationMillis: Long): Int {
    val minutes = durationMillis.coerceAtLeast(0L) / 60_000
    return when {
        minutes < 30 -> 0
        minutes < 120 -> 1
        minutes < 240 -> 2
        minutes < 360 -> 3
        else -> 4
    }
}

internal fun screenTimeHeatmapPalette(colors: WidgetColors): IntArray {
    val emptyCell = blendHeatmapColor(colors.background, colors.secondary, 0.18f)
    return intArrayOf(
        emptyCell,
        blendHeatmapColor(emptyCell, colors.accent, 0.28f),
        blendHeatmapColor(emptyCell, colors.accent, 0.48f),
        blendHeatmapColor(emptyCell, colors.accent, 0.7f),
        blendHeatmapColor(emptyCell, colors.accent, 0.92f)
    )
}

private fun blendHeatmapColor(from: Int, to: Int, amount: Float): Int {
    val inverse = 1f - amount
    return android.graphics.Color.rgb(
        (android.graphics.Color.red(from) * inverse + android.graphics.Color.red(to) * amount).toInt(),
        (android.graphics.Color.green(from) * inverse + android.graphics.Color.green(to) * amount).toInt(),
        (android.graphics.Color.blue(from) * inverse + android.graphics.Color.blue(to) * amount).toInt()
    )
}

internal fun createWeeklyScreenTimeHeatmapBitmap(
    context: Context,
    dailyUsage: List<DailyScreenTime>?,
    colors: WidgetColors,
    today: LocalDate = LocalDate.now(),
    chartWidthDp: Float = 234f
): Bitmap {
    val density = context.resources.displayMetrics.density
    val width = (chartWidthDp * density).toInt().coerceAtLeast(1)
    val columnWidth = width / 7f
    val cellSize = minOf(14f * density, columnWidth * 0.68f)
    val headerHeight = 8f * density
    val labelGap = 1f * density
    val durationGap = 1f * density
    val durationHeight = 8f * density
    val height = (headerHeight + labelGap + cellSize + durationGap + durationHeight).toInt()
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.density = context.resources.displayMetrics.densityDpi
    val canvas = Canvas(bitmap)
    val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val weekdayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.secondary
        textSize = 7f * density
        textAlign = Paint.Align.CENTER
    }
    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 7f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val durationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.secondary
        textSize = 6f * density
        textAlign = Paint.Align.CENTER
    }
    val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.accent
        style = Paint.Style.STROKE
        strokeWidth = density
    }
    val palette = screenTimeHeatmapPalette(colors)
    val weekdayFormatter = DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault())
    val cornerRadius = 2.5f * density

    dailyUsage?.forEachIndexed { index, day ->
        val centerX = index * columnWidth + columnWidth / 2f
        val weekday = day.date.format(weekdayFormatter)
        canvas.drawText(
            weekday,
            centerX,
            (headerHeight - weekdayPaint.ascent() - weekdayPaint.descent()) / 2f,
            weekdayPaint
        )

        val top = headerHeight + labelGap
        val cellLeft = centerX - cellSize / 2f
        val cell = RectF(cellLeft, top, cellLeft + cellSize, top + cellSize)
        val level = screenTimeHeatmapLevel(day.durationMillis)
        cellPaint.color = palette[level]
        canvas.drawRoundRect(cell, cornerRadius, cornerRadius, cellPaint)

        datePaint.color = if (level >= 3) colors.todayForeground else colors.foreground
        val dateBaseline =
            cell.centerY() - (datePaint.ascent() + datePaint.descent()) / 2f
        canvas.drawText(day.date.dayOfMonth.toString(), centerX, dateBaseline, datePaint)

        if (day.date == today) {
            val inset = todayPaint.strokeWidth / 2f
            canvas.drawRoundRect(
                RectF(
                    cell.left + inset,
                    cell.top + inset,
                    cell.right - inset,
                    cell.bottom - inset
                ),
                cornerRadius,
                cornerRadius,
                todayPaint
            )
        }

        val minutes = day.durationMillis.coerceAtLeast(0L) / 60_000
        val durationLabel = if (minutes >= 60) {
            context.getString(R.string.screen_time_compact_hours, minutes / 60)
        } else {
            context.getString(R.string.screen_time_compact_minutes, minutes)
        }
        val durationBaseline = top + cellSize + durationGap - durationPaint.ascent()
        canvas.drawText(durationLabel, centerX, durationBaseline, durationPaint)
    }
    return bitmap
}
