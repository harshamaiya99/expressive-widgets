package com.example.expressivewidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

internal data class InstalledWidgetConfiguration(
    val widgetId: Int,
    val titleRes: Int,
    val providerName: String,
    val supportsTimeFormat: Boolean,
    val supportsLocation: Boolean,
    val galleryWidget: GalleryWidget
)

private data class WidgetProviderDefinition(
    val providerName: String,
    val titleRes: Int,
    val provider: Class<*>,
    val supportsTimeFormat: Boolean = false,
    val supportsLocation: Boolean = false,
    val galleryWidget: GalleryWidget
)

private fun widgetProviderDefinitions() = listOf(
    WidgetProviderDefinition("ClockCalendarWidgetProvider", R.string.widget_title_clock_calendar, ClockCalendarWidgetProvider::class.java, true, galleryWidget = GalleryWidget.ClockCalendar),
    WidgetProviderDefinition("MiniCalendarWidgetProvider", R.string.widget_title_calendar, MiniCalendarWidgetProvider::class.java, galleryWidget = GalleryWidget.Calendar),
    WidgetProviderDefinition("DateWeekWidgetProvider", R.string.widget_title_date_week, DateWeekWidgetProvider::class.java, galleryWidget = GalleryWidget.DateWeek),
    WidgetProviderDefinition("MiniClockWidgetProvider", R.string.widget_title_clock, MiniClockWidgetProvider::class.java, true, galleryWidget = GalleryWidget.Clock),
    WidgetProviderDefinition("AnalogClockWidgetProvider", R.string.widget_title_analog_clock, AnalogClockWidgetProvider::class.java, galleryWidget = GalleryWidget.AnalogClock),
    WidgetProviderDefinition("EnglishAnalogClockWidgetProvider", R.string.widget_title_english_clock, EnglishAnalogClockWidgetProvider::class.java, galleryWidget = GalleryWidget.EnglishClock),
    WidgetProviderDefinition("RomanAnalogClockWidgetProvider", R.string.widget_title_roman_clock, RomanAnalogClockWidgetProvider::class.java, galleryWidget = GalleryWidget.RomanClock),
    WidgetProviderDefinition("CurrentWeatherWidgetProvider", R.string.widget_title_current_weather, CurrentWeatherWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.CurrentWeather),
    WidgetProviderDefinition("SevenDayWeatherWidgetProvider", R.string.widget_title_seven_day_forecast, SevenDayWeatherWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.SevenDayForecast),
    WidgetProviderDefinition("HourlyWeatherWidgetProvider", R.string.widget_title_hourly_forecast, HourlyWeatherWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.HourlyForecast),
    WidgetProviderDefinition("SunUvWidgetProvider", R.string.widget_title_sun_uv, SunUvWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.SunUv),
    WidgetProviderDefinition("SunTimesWidgetProvider", R.string.widget_title_sun_times, SunTimesWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.SunTimes),
    WidgetProviderDefinition("AirQualityWidgetProvider", R.string.widget_title_air_quality, AirQualityWidgetProvider::class.java, supportsLocation = true, galleryWidget = GalleryWidget.AirQuality),
    WidgetProviderDefinition("ScreenTimeWidgetProvider", R.string.widget_title_screen_time, ScreenTimeWidgetProvider::class.java, galleryWidget = GalleryWidget.ScreenTime),
    WidgetProviderDefinition("ScreenTimeHeatmapWidgetProvider", R.string.widget_title_screen_time_heatmap, ScreenTimeHeatmapWidgetProvider::class.java, galleryWidget = GalleryWidget.ScreenTimeHeatmap),
    WidgetProviderDefinition("BatteryWidgetProvider", R.string.widget_title_battery, BatteryWidgetProvider::class.java, galleryWidget = GalleryWidget.Battery)
)

internal fun installedWidgetConfigurations(context: Context): List<InstalledWidgetConfiguration> {
    val manager = AppWidgetManager.getInstance(context)
    return widgetProviderDefinitions().flatMap { definition ->
        val ids = manager.getAppWidgetIds(ComponentName(context, definition.provider))
        ids.map { widgetId ->
            InstalledWidgetConfiguration(
                widgetId = widgetId,
                titleRes = definition.titleRes,
                providerName = definition.providerName,
                supportsTimeFormat = definition.supportsTimeFormat,
                supportsLocation = definition.supportsLocation,
                galleryWidget = definition.galleryWidget
            )
        }
    }.sortedWith(compareBy<InstalledWidgetConfiguration> { context.getString(it.titleRes) }.thenBy { it.widgetId })
}

internal fun refreshInstalledWidget(context: Context, configuration: InstalledWidgetConfiguration) {
    val manager = AppWidgetManager.getInstance(context)
    val widgetId = configuration.widgetId
    when (configuration.providerName) {
        "ClockCalendarWidgetProvider" -> ClockCalendarWidgetProvider.updateWidget(context, manager, widgetId)
        "MiniCalendarWidgetProvider" -> MiniCalendarWidgetProvider.updateWidget(context, manager, widgetId)
        "DateWeekWidgetProvider" -> DateWeekWidgetProvider.updateWidget(context, manager, widgetId)
        "MiniClockWidgetProvider" -> MiniClockWidgetProvider.updateWidget(context, manager, widgetId)
        "AnalogClockWidgetProvider" -> updateAnalogClockWidget(context, manager, widgetId, R.layout.widget_analog_clock)
        "EnglishAnalogClockWidgetProvider" -> updateAnalogClockWidget(context, manager, widgetId, R.layout.widget_analog_clock_english)
        "RomanAnalogClockWidgetProvider" -> updateAnalogClockWidget(context, manager, widgetId, R.layout.widget_analog_clock_roman)
        "CurrentWeatherWidgetProvider" -> updateWeatherWidget(context, widgetId, forecast = false)
        "SevenDayWeatherWidgetProvider" -> updateWeatherWidget(context, widgetId, forecast = true)
        "HourlyWeatherWidgetProvider" -> updateHourlyWeatherWidget(context, widgetId)
        "SunUvWidgetProvider" -> refreshSunUvWidgets(context)
        "SunTimesWidgetProvider" -> refreshSunTimesWidgets(context)
        "AirQualityWidgetProvider" -> refreshAirQualityWidgets(context)
        "ScreenTimeWidgetProvider" -> ScreenTimeWidgetProvider.updateWidget(context, manager, widgetId)
        "ScreenTimeHeatmapWidgetProvider" -> ScreenTimeHeatmapWidgetProvider.updateWidget(context, manager, widgetId)
        "BatteryWidgetProvider" -> BatteryWidgetProvider.updateWidget(context, manager, widgetId)
    }
}
