package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.Log
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.roundToInt

internal const val ACTION_CONFIGURE_WEATHER_WIDGET =
    "com.example.expressivewidgets.CONFIGURE_WEATHER_WIDGET"
private const val ACTION_HOURLY_PREVIOUS = "com.example.expressivewidgets.HOURLY_PREVIOUS"
private const val ACTION_HOURLY_NEXT = "com.example.expressivewidgets.HOURLY_NEXT"
private const val ACTION_HOURLY_WIDGET_NOOP = "com.example.expressivewidgets.HOURLY_WIDGET_NOOP"

internal data class WeatherLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

internal data class WeatherPlace(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val label: String get() = listOf(name, country).filter(String::isNotBlank).joinToString(", ")
}

internal data class WeatherSnapshot(
    val temperature: Int,
    val code: Int,
    val highs: List<Int>,
    val lows: List<Int>,
    val hourly: List<HourlyForecast>
)

internal data class HourlyForecast(val time: String, val temperature: Int, val code: Int)

internal data class SunUvSnapshot(val uvIndex: Double)

internal data class SunTimesSnapshot(
    val sunrise: String,
    val sunset: String,
    val sunriseEpochMillis: Long,
    val sunsetEpochMillis: Long
)

internal data class AirQualitySnapshot(
    val aqi: Int,
    val pm25: Double
)

internal data class WeatherCondition(val descriptionRes: Int, val symbol: String)

internal object OpenMeteo {
    fun searchPlaces(query: String): List<WeatherPlace> {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val json = getJson(
            "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json"
        )
        val results = json.optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).mapNotNull { index ->
            val item = results.optJSONObject(index) ?: return@mapNotNull null
            WeatherPlace(
                name = item.optString("name"),
                country = item.optString("country"),
                latitude = item.optDouble("latitude", Double.NaN),
                longitude = item.optDouble("longitude", Double.NaN)
            ).takeIf { it.name.isNotBlank() && it.latitude.isFinite() && it.longitude.isFinite() }
        }
    }

    fun fetchWeather(location: WeatherLocation, includeHourly: Boolean = false): WeatherSnapshot {
        val hourlyFields = if (includeHourly) {
            "&hourly=temperature_2m,weather_code&forecast_hours=24"
        } else {
            ""
        }
        val json = getJson(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&current=temperature_2m,weather_code" +
                hourlyFields +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&temperature_unit=celsius&timezone=auto&forecast_days=7"
        )
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val highs = daily.getJSONArray("temperature_2m_max")
        val lows = daily.getJSONArray("temperature_2m_min")
        val hourlyForecast = if (includeHourly) {
            val hourly = json.getJSONObject("hourly")
            val hourlyTimes = hourly.getJSONArray("time")
            val hourlyTemperatures = hourly.getJSONArray("temperature_2m")
            val hourlyCodes = hourly.getJSONArray("weather_code")
            (0 until minOf(24, hourlyTimes.length(), hourlyTemperatures.length(), hourlyCodes.length()))
                .map { index ->
                    HourlyForecast(
                        time = hourlyTimes.getString(index),
                        temperature = hourlyTemperatures.getDouble(index).roundToInt(),
                        code = hourlyCodes.getInt(index)
                    )
                }
        } else {
            emptyList()
        }
        return WeatherSnapshot(
            temperature = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            highs = (0 until highs.length()).map { highs.getDouble(it).roundToInt() },
            lows = (0 until lows.length()).map { lows.getDouble(it).roundToInt() },
            hourly = hourlyForecast
        )
    }

    fun fetchSunUv(location: WeatherLocation): SunUvSnapshot {
        val json = getJson(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&current=uv_index&timezone=auto"
        )
        return SunUvSnapshot(json.getJSONObject("current").getDouble("uv_index"))
    }

    fun fetchSunTimes(location: WeatherLocation): SunTimesSnapshot {
        val json = getJson(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&daily=sunrise,sunset&forecast_days=1&timezone=auto"
        )
        val daily = json.getJSONObject("daily")
        val offset = ZoneOffset.ofTotalSeconds(json.optInt("utc_offset_seconds", 0))
        val sunrise = daily.getJSONArray("sunrise").getString(0)
        val sunset = daily.getJSONArray("sunset").getString(0)
        return SunTimesSnapshot(
            sunrise = sunrise,
            sunset = sunset,
            sunriseEpochMillis = LocalDateTime.parse(sunrise).toInstant(offset).toEpochMilli(),
            sunsetEpochMillis = LocalDateTime.parse(sunset).toInstant(offset).toEpochMilli()
        )
    }

    fun fetchAirQuality(location: WeatherLocation): AirQualitySnapshot {
        val json = getJson(
            "https://air-quality-api.open-meteo.com/v1/air-quality" +
                "?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&current=us_aqi,pm2_5&timezone=auto"
        )
        val current = json.getJSONObject("current")
        return AirQualitySnapshot(
            aqi = current.getDouble("us_aqi").roundToInt(),
            pm25 = current.getDouble("pm2_5")
        )
    }

    private fun getJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Open-Meteo returned HTTP $status")
            }
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }
}

internal fun weatherCondition(code: Int): WeatherCondition = when (code) {
    0 -> WeatherCondition(R.string.weather_clear_sky, "☀")
    1 -> WeatherCondition(R.string.weather_mainly_clear, "🌤")
    2 -> WeatherCondition(R.string.weather_partly_cloudy, "⛅")
    3 -> WeatherCondition(R.string.weather_overcast, "☁")
    45, 48 -> WeatherCondition(R.string.weather_fog, "🌫")
    51, 53, 55 -> WeatherCondition(R.string.weather_drizzle, "🌦")
    56, 57 -> WeatherCondition(R.string.weather_freezing_drizzle, "🌧")
    61, 63, 65 -> WeatherCondition(R.string.weather_rain, "🌧")
    66, 67 -> WeatherCondition(R.string.weather_freezing_rain, "🌧")
    71, 73, 75, 77 -> WeatherCondition(R.string.weather_snow, "❄")
    80, 81, 82 -> WeatherCondition(R.string.weather_rain_showers, "🌦")
    85, 86 -> WeatherCondition(R.string.weather_snow_showers, "🌨")
    95, 96, 99 -> WeatherCondition(R.string.weather_thunderstorm, "⛈")
    else -> WeatherCondition(R.string.weather_unavailable, "—")
}

internal fun savePendingWeatherLocation(
    context: Context,
    provider: Class<*>,
    location: WeatherLocation
) {
    val key = "pending_weather_location_${provider.name}"
    context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE).edit()
        .putString("$key-name", location.name)
        .putString("$key-latitude", location.latitude.toString())
        .putString("$key-longitude", location.longitude.toString())
        .putLong("$key-time", System.currentTimeMillis())
        .apply()
}

internal fun getWeatherWidgetLocation(context: Context, widgetId: Int): WeatherLocation? {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val name = preferences.getString("weather_location_$widgetId", null) ?: return null
    val latitude = preferences.getString("weather_latitude_$widgetId", null)?.toDoubleOrNull()
        ?: return null
    val longitude = preferences.getString("weather_longitude_$widgetId", null)?.toDoubleOrNull()
        ?: return null
    return WeatherLocation(name, latitude, longitude)
}

internal fun getLastWeatherLocation(context: Context, forecast: Boolean): WeatherLocation? {
    return getLastWeatherLocation(context, forecast, hourly = false)
}

internal fun getLastWeatherLocation(
    context: Context,
    forecast: Boolean,
    hourly: Boolean,
    locationType: String? = null
): WeatherLocation? {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val key = when {
        locationType != null -> "last_${locationType}_location"
        hourly -> "last_hourly_location"
        forecast -> "last_forecast_location"
        else -> "last_current_location"
    }
    val name = preferences.getString("$key-name", null) ?: return null
    val latitude = preferences.getString("$key-latitude", null)?.toDoubleOrNull() ?: return null
    val longitude = preferences.getString("$key-longitude", null)?.toDoubleOrNull() ?: return null
    return WeatherLocation(name, latitude, longitude)
}

internal fun saveLastWeatherLocation(
    context: Context,
    forecast: Boolean,
    location: WeatherLocation
) {
    saveLastWeatherLocation(context, forecast, hourly = false, location)
}

internal fun saveLastWeatherLocation(
    context: Context,
    forecast: Boolean,
    hourly: Boolean,
    location: WeatherLocation,
    locationType: String? = null
) {
    val key = when {
        locationType != null -> "last_${locationType}_location"
        hourly -> "last_hourly_location"
        forecast -> "last_forecast_location"
        else -> "last_current_location"
    }
    context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE).edit()
        .putString("$key-name", location.name)
        .putString("$key-latitude", location.latitude.toString())
        .putString("$key-longitude", location.longitude.toString())
        .apply()
}

private fun applyPendingWeatherLocation(context: Context, provider: Class<*>, widgetId: Int) {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val key = "pending_weather_location_${provider.name}"
    synchronized(weatherPreferenceLock) {
        if (preferences.contains("weather_location_$widgetId")) return
        val requestedAt = preferences.getLong("$key-time", 0L)
        val isRecent = System.currentTimeMillis() - requestedAt <= 120_000L
        val name = preferences.getString("$key-name", null)
        val latitude = preferences.getString("$key-latitude", null)?.toDoubleOrNull()
        val longitude = preferences.getString("$key-longitude", null)?.toDoubleOrNull()
        val editor = preferences.edit()
        if (isRecent && name != null && latitude != null && longitude != null) {
            editor.putString("weather_location_$widgetId", name)
            editor.putString("weather_latitude_$widgetId", latitude.toString())
            editor.putString("weather_longitude_$widgetId", longitude.toString())
        }
        editor.remove("$key-name")
            .remove("$key-latitude").remove("$key-longitude").remove("$key-time")
            .apply()
    }
}

private val weatherPreferenceLock = Any()
private val weatherExecutor = Executors.newCachedThreadPool()

internal fun uvRiskLabel(uvIndex: Double): Int = when {
    uvIndex < 3.0 -> R.string.uv_risk_low
    uvIndex < 6.0 -> R.string.uv_risk_moderate
    uvIndex < 8.0 -> R.string.uv_risk_high
    uvIndex < 11.0 -> R.string.uv_risk_very_high
    else -> R.string.uv_risk_extreme
}

internal fun airQualityLabel(aqi: Int): Int = when {
    aqi <= 50 -> R.string.air_quality_good
    aqi <= 100 -> R.string.air_quality_moderate
    aqi <= 150 -> R.string.air_quality_sensitive
    aqi <= 200 -> R.string.air_quality_unhealthy
    aqi <= 300 -> R.string.air_quality_very_unhealthy
    else -> R.string.air_quality_hazardous
}

internal fun uvRiskColor(context: Context, uvIndex: Double): Int = context.getColor(
    when {
        uvIndex < 3.0 -> R.color.uv_low
        uvIndex < 6.0 -> R.color.uv_moderate
        uvIndex < 8.0 -> R.color.uv_high
        uvIndex < 11.0 -> R.color.uv_very_high
        else -> R.color.uv_extreme
    }
)

internal fun airQualityColor(context: Context, aqi: Int): Int = context.getColor(
    when {
        aqi <= 50 -> R.color.aqi_good
        aqi <= 100 -> R.color.aqi_moderate
        aqi <= 150 -> R.color.aqi_sensitive
        aqi <= 200 -> R.color.aqi_unhealthy
        aqi <= 300 -> R.color.aqi_very_unhealthy
        else -> R.color.aqi_hazardous
    }
)

internal fun formatSunTime(value: String): String =
    java.time.LocalDateTime.parse(value).format(
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    )

internal fun sunPathBitmap(
    progress: Float,
    isDaylight: Boolean,
    showSun: Boolean,
    colors: WidgetColors
): Bitmap {
    val width = 360
    val height = 180
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val left = 52f
    val right = width - left
    val baseline = 148f
    val peak = 22f
    val center = width / 2f

    val curve = Path().apply {
        moveTo(left, baseline)
        cubicTo(width * 0.28f, baseline, width * 0.34f, peak, center, peak)
        cubicTo(width * 0.66f, peak, width * 0.72f, baseline, right, baseline)
    }
    val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(
            190,
            Color.red(colors.foreground),
            Color.green(colors.foreground),
            Color.blue(colors.foreground)
        )
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(curve, curvePaint)

    val sunProgress = progress.coerceIn(0f, 1f)
    val daylightHeight = sin(PI * sunProgress).toFloat().coerceAtLeast(0f)
    val sunX = left + (right - left) * sunProgress
    val sunY = if (isDaylight) {
        baseline - (baseline - peak) * daylightHeight
    } else {
        baseline + 8f
    }
    if (showSun) {
        val sunriseColor = Color.rgb(255, 151, 77)
        val middayColor = Color.rgb(255, 224, 118)
        val sunsetColor = Color.rgb(255, 119, 92)
        val sunColor = if (sunProgress < 0.5f) {
            blendColors(sunriseColor, middayColor, sunProgress * 2f)
        } else {
            blendColors(middayColor, sunsetColor, (sunProgress - 0.5f) * 2f)
        }
        val intensity = if (isDaylight) 0.5f + daylightHeight * 0.5f else 0.32f
        val radius = 20f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunX,
                sunY,
                radius * 2.8f,
                intArrayOf(
                    Color.argb((intensity * 125).roundToInt(), Color.red(sunColor), Color.green(sunColor), Color.blue(sunColor)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(sunX, sunY, radius * 2.8f, glowPaint)
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                (intensity * 255).roundToInt(),
                Color.red(sunColor),
                Color.green(sunColor),
                Color.blue(sunColor)
            )
        }
        canvas.drawCircle(sunX, sunY, radius, sunPaint)
    }
    return bitmap
}

private fun blendColors(start: Int, end: Int, fraction: Float): Int {
    val amount = fraction.coerceIn(0f, 1f)
    return Color.rgb(
        (Color.red(start) + (Color.red(end) - Color.red(start)) * amount).roundToInt(),
        (Color.green(start) + (Color.green(end) - Color.green(start)) * amount).roundToInt(),
        (Color.blue(start) + (Color.blue(end) - Color.blue(start)) * amount).roundToInt()
    )
}

enum class AuxiliaryWeatherKind {
    SUN_UV,
    SUN_TIMES,
    AIR_QUALITY
}

abstract class AuxiliaryWeatherWidgetProvider : AppWidgetProvider() {
    protected abstract fun kind(): AuxiliaryWeatherKind
    protected abstract fun layoutId(): Int

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val remaining = AtomicInteger(appWidgetIds.size)
        appWidgetIds.forEach { widgetId ->
            applyPendingWidgetTheme(context, javaClass, widgetId)
            applyPendingWeatherLocation(context, javaClass, widgetId)
            renderAuxiliaryWeatherWidget(context, manager, widgetId, kind(), layoutId())
            refreshAuxiliaryWeatherWidget(context, manager, widgetId, kind(), layoutId()) {
                if (remaining.decrementAndGet() == 0) pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
            preferences.edit()
                .remove("sun_uv_index_$widgetId")
                .remove("sun_times_sunrise_$widgetId")
                .remove("sun_times_sunset_$widgetId")
                .remove("sun_times_sunrise_epoch_$widgetId")
                .remove("sun_times_sunset_epoch_$widgetId")
                .remove("air_quality_aqi_$widgetId")
                .remove("air_quality_pm25_$widgetId")
                .apply()
            clearWeatherWidget(context, widgetId)
        }
    }
}

class SunUvWidgetProvider : AuxiliaryWeatherWidgetProvider() {
    override fun kind() = AuxiliaryWeatherKind.SUN_UV
    override fun layoutId() = R.layout.widget_sun_uv
}

class AirQualityWidgetProvider : AuxiliaryWeatherWidgetProvider() {
    override fun kind() = AuxiliaryWeatherKind.AIR_QUALITY
    override fun layoutId() = R.layout.widget_air_quality
}

class SunTimesWidgetProvider : AuxiliaryWeatherWidgetProvider() {
    override fun kind() = AuxiliaryWeatherKind.SUN_TIMES
    override fun layoutId() = R.layout.widget_sun_times
}

internal fun refreshAuxiliaryWeatherWidgets(
    context: Context,
    provider: Class<out AuxiliaryWeatherWidgetProvider>,
    kind: AuxiliaryWeatherKind,
    layoutId: Int
) {
    val manager = AppWidgetManager.getInstance(context)
    manager.getAppWidgetIds(android.content.ComponentName(context, provider)).forEach { widgetId ->
        refreshAuxiliaryWeatherWidget(context, manager, widgetId, kind, layoutId, onComplete = {})
    }
}

internal fun refreshSunUvWidgets(context: Context) =
    refreshAuxiliaryWeatherWidgets(
        context,
        SunUvWidgetProvider::class.java,
        AuxiliaryWeatherKind.SUN_UV,
        R.layout.widget_sun_uv
    )

internal fun refreshAirQualityWidgets(context: Context) =
    refreshAuxiliaryWeatherWidgets(
        context,
        AirQualityWidgetProvider::class.java,
        AuxiliaryWeatherKind.AIR_QUALITY,
        R.layout.widget_air_quality
    )

internal fun refreshSunTimesWidgets(context: Context) =
    refreshAuxiliaryWeatherWidgets(
        context,
        SunTimesWidgetProvider::class.java,
        AuxiliaryWeatherKind.SUN_TIMES,
        R.layout.widget_sun_times
    )

private fun refreshAuxiliaryWeatherWidget(
    context: Context,
    manager: AppWidgetManager,
    widgetId: Int,
    kind: AuxiliaryWeatherKind,
    layoutId: Int,
    onComplete: () -> Unit
) {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val name = preferences.getString("weather_location_$widgetId", null)
    val latitude = preferences.getString("weather_latitude_$widgetId", null)?.toDoubleOrNull()
    val longitude = preferences.getString("weather_longitude_$widgetId", null)?.toDoubleOrNull()
    if (name == null || latitude == null || longitude == null) {
        renderAuxiliaryWeatherWidget(context, manager, widgetId, kind, layoutId)
        onComplete()
        return
    }
    weatherExecutor.execute {
        try {
            val location = WeatherLocation(name, latitude, longitude)
            when (kind) {
                AuxiliaryWeatherKind.SUN_UV -> {
                    val snapshot = OpenMeteo.fetchSunUv(location)
                    preferences.edit()
                        .putFloat("sun_uv_index_$widgetId", snapshot.uvIndex.toFloat())
                        .apply()
                }
                AuxiliaryWeatherKind.SUN_TIMES -> {
                    val snapshot = OpenMeteo.fetchSunTimes(location)
                    preferences.edit()
                        .putString("sun_times_sunrise_$widgetId", snapshot.sunrise)
                        .putString("sun_times_sunset_$widgetId", snapshot.sunset)
                        .putLong("sun_times_sunrise_epoch_$widgetId", snapshot.sunriseEpochMillis)
                        .putLong("sun_times_sunset_epoch_$widgetId", snapshot.sunsetEpochMillis)
                        .apply()
                }
                AuxiliaryWeatherKind.AIR_QUALITY -> {
                    val snapshot = OpenMeteo.fetchAirQuality(location)
                    preferences.edit()
                        .putInt("air_quality_aqi_$widgetId", snapshot.aqi)
                        .putFloat("air_quality_pm25_$widgetId", snapshot.pm25.toFloat())
                        .apply()
                }
            }
        } catch (error: Exception) {
            Log.w("WeatherWidgets", "Unable to refresh $kind widget $widgetId", error)
        } finally {
            renderAuxiliaryWeatherWidget(context, manager, widgetId, kind, layoutId)
            onComplete()
        }
    }
}

private fun renderAuxiliaryWeatherWidget(
    context: Context,
    manager: AppWidgetManager,
    widgetId: Int,
    kind: AuxiliaryWeatherKind,
    layoutId: Int
) {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val colors = widgetColors(context, widgetId)
    val views = RemoteViews(context.packageName, layoutId)
    val rootId = when (kind) {
        AuxiliaryWeatherKind.SUN_UV -> R.id.sun_uv_root
        AuxiliaryWeatherKind.SUN_TIMES -> R.id.sun_times_root
        AuxiliaryWeatherKind.AIR_QUALITY -> R.id.air_quality_root
    }
    views.setInt(rootId, "setBackgroundResource", colors.backgroundDrawable)
    when (kind) {
        AuxiliaryWeatherKind.SUN_UV -> {
            views.setTextColor(R.id.sun_uv_location, colors.foreground)
            views.setTextColor(R.id.sun_uv_title, colors.accent)
            views.setTextColor(R.id.sun_uv_value, colors.foreground)
            views.setTextColor(R.id.sun_uv_risk, colors.secondary)
            views.setInt(
                R.id.sun_uv_risk,
                "setBackgroundResource",
                colors.pillDrawable
            )
            views.setTextViewText(
                R.id.sun_uv_location,
                preferences.getString("weather_location_$widgetId", null)
                    ?: context.getString(R.string.weather_choose_city)
            )
            if (preferences.contains("sun_uv_index_$widgetId")) {
                val uvIndex = preferences.getFloat("sun_uv_index_$widgetId", 0f).toDouble()
                views.setTextViewText(R.id.sun_uv_value, String.format(Locale.getDefault(), "%.1f", uvIndex))
                views.setTextViewText(R.id.sun_uv_risk, context.getString(uvRiskLabel(uvIndex)))
                views.setTextColor(R.id.sun_uv_risk, uvRiskColor(context, uvIndex))
            } else {
                views.setTextViewText(R.id.sun_uv_value, "—")
                views.setTextViewText(
                    R.id.sun_uv_risk,
                    context.getString(R.string.widget_data_unavailable)
                )
            }
        }
        AuxiliaryWeatherKind.SUN_TIMES -> {
            views.setTextColor(R.id.sun_times_location, colors.foreground)
            views.setTextColor(R.id.sun_times_header, colors.accent)
            views.setTextColor(R.id.sun_times_sunrise, colors.foreground)
            views.setTextColor(R.id.sun_times_sunset, colors.foreground)
            views.setTextViewText(
                R.id.sun_times_location,
                preferences.getString("weather_location_$widgetId", null)
                    ?: context.getString(R.string.weather_choose_city)
            )
            if (preferences.contains("sun_times_sunrise_$widgetId") &&
                preferences.contains("sun_times_sunset_$widgetId")
            ) {
                views.setTextViewText(
                    R.id.sun_times_sunrise,
                    formatSunTime(preferences.getString("sun_times_sunrise_$widgetId", "").orEmpty())
                )
                views.setTextViewText(
                    R.id.sun_times_sunset,
                    formatSunTime(preferences.getString("sun_times_sunset_$widgetId", "").orEmpty())
                )
                val sunriseEpoch = preferences.getLong("sun_times_sunrise_epoch_$widgetId", 0L)
                val sunsetEpoch = preferences.getLong("sun_times_sunset_epoch_$widgetId", 0L)
                val now = System.currentTimeMillis()
                val isDaylight = now in sunriseEpoch..sunsetEpoch
                val progress = if (sunsetEpoch > sunriseEpoch) {
                    ((now - sunriseEpoch).toFloat() / (sunsetEpoch - sunriseEpoch))
                        .coerceIn(0f, 1f)
                } else {
                    0.5f
                }
                views.setImageViewBitmap(
                    R.id.sun_times_horizon,
                    sunPathBitmap(progress, isDaylight, true, colors)
                )
            } else {
                views.setTextViewText(
                    R.id.sun_times_sunrise,
                    context.getString(R.string.widget_data_unavailable)
                )
                views.setTextViewText(
                    R.id.sun_times_sunset,
                    context.getString(R.string.widget_data_unavailable)
                )
                views.setImageViewBitmap(
                    R.id.sun_times_horizon,
                    sunPathBitmap(0.5f, false, false, colors)
                )
            }
        }
        AuxiliaryWeatherKind.AIR_QUALITY -> {
            views.setTextColor(R.id.air_quality_location, colors.foreground)
            views.setTextColor(R.id.air_quality_value, colors.foreground)
            views.setTextColor(R.id.air_quality_aqi_label, colors.accent)
            views.setTextColor(R.id.air_quality_pm25_label, colors.accent)
            views.setTextColor(R.id.air_quality_category, colors.secondary)
            views.setInt(
                R.id.air_quality_category,
                "setBackgroundResource",
                colors.pillDrawable
            )
            views.setTextColor(R.id.air_quality_pm25, colors.foreground)
            views.setTextViewText(
                R.id.air_quality_location,
                preferences.getString("weather_location_$widgetId", null)
                    ?: context.getString(R.string.weather_choose_city)
            )
            if (preferences.contains("air_quality_aqi_$widgetId")) {
                val aqi = preferences.getInt("air_quality_aqi_$widgetId", 0)
                views.setTextViewText(R.id.air_quality_value, aqi.toString())
                views.setTextViewText(
                    R.id.air_quality_category,
                    context.getString(airQualityLabel(aqi))
                )
                views.setTextColor(R.id.air_quality_category, airQualityColor(context, aqi))
                views.setTextViewText(
                    R.id.air_quality_pm25,
                    context.getString(
                        R.string.air_quality_pm25_measurement,
                        preferences.getFloat("air_quality_pm25_$widgetId", 0f)
                    )
                )
            } else {
                views.setTextViewText(R.id.air_quality_value, "—")
                views.setTextViewText(
                    R.id.air_quality_category,
                    context.getString(R.string.widget_data_unavailable)
                )
                views.setTextViewText(R.id.air_quality_pm25, "")
            }
        }
    }
    manager.updateAppWidget(widgetId, views)
}

internal fun updateAuxiliaryWeatherWidget(
    context: Context,
    widgetId: Int,
    kind: AuxiliaryWeatherKind,
    layoutId: Int
) {
    val manager = AppWidgetManager.getInstance(context)
    renderAuxiliaryWeatherWidget(context, manager, widgetId, kind, layoutId)
    refreshAuxiliaryWeatherWidget(context, manager, widgetId, kind, layoutId, onComplete = {})
}

internal fun updateSunUvWidget(context: Context, widgetId: Int) =
    updateAuxiliaryWeatherWidget(
        context, widgetId, AuxiliaryWeatherKind.SUN_UV, R.layout.widget_sun_uv
    )

internal fun updateAirQualityWidget(context: Context, widgetId: Int) =
    updateAuxiliaryWeatherWidget(
        context, widgetId, AuxiliaryWeatherKind.AIR_QUALITY, R.layout.widget_air_quality
    )

internal fun updateSunTimesWidget(context: Context, widgetId: Int) =
    updateAuxiliaryWeatherWidget(
        context, widgetId, AuxiliaryWeatherKind.SUN_TIMES, R.layout.widget_sun_times
    )
abstract class WeatherWidgetProvider : AppWidgetProvider() {
    protected abstract fun layoutId(): Int
    protected abstract fun isForecast(): Boolean
    protected open fun isHourly() = false

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { clearWeatherWidget(context, it) }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val remaining = AtomicInteger(appWidgetIds.size)
        val onComplete = {
            if (remaining.decrementAndGet() == 0) pendingResult.finish()
        }
        appWidgetIds.forEach { widgetId ->
            applyPendingWidgetTheme(context, javaClass, widgetId)
            applyPendingWeatherLocation(context, javaClass, widgetId)
            renderWeatherWidget(context, manager, widgetId, layoutId(), isForecast(), isHourly())
            refreshWeatherWidget(
                context, manager, widgetId, layoutId(), isForecast(), isHourly(), onComplete
            )
        }
    }

}

class CurrentWeatherWidgetProvider : WeatherWidgetProvider() {
    override fun layoutId() = R.layout.widget_current_weather
    override fun isForecast() = false
}

class SevenDayWeatherWidgetProvider : WeatherWidgetProvider() {
    override fun layoutId() = R.layout.widget_three_day_weather
    override fun isForecast() = true
}

class HourlyWeatherWidgetProvider : WeatherWidgetProvider() {
    override fun layoutId() = R.layout.widget_hourly_weather
    override fun isForecast() = false
    override fun isHourly() = true

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_HOURLY_WIDGET_NOOP) return
        if (intent.action == ACTION_HOURLY_PREVIOUS || intent.action == ACTION_HOURLY_NEXT) {
            val widgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val preferences = context.getSharedPreferences(
                    "weather_widgets",
                    Context.MODE_PRIVATE
                )
                val items = readHourlyForecast(preferences, widgetId)
                val pageCount = maxOf(1, (items.size + HOURLY_ITEMS_PER_PAGE - 1) / HOURLY_ITEMS_PER_PAGE)
                val currentPage = preferences.getInt("weather_hourly_page_$widgetId", 0)
                val direction = if (intent.action == ACTION_HOURLY_NEXT) 1 else -1
                val nextPage = (currentPage + direction + pageCount) % pageCount
                preferences.edit().putInt("weather_hourly_page_$widgetId", nextPage).apply()
                renderWeatherWidget(
                    context,
                    AppWidgetManager.getInstance(context),
                    widgetId,
                    R.layout.widget_hourly_weather,
                    forecast = false,
                    hourly = true
                )
            }
            return
        }
        super.onReceive(context, intent)
    }
}

internal fun refreshWeatherWidgets(
    context: Context,
    provider: Class<*>,
    forecast: Boolean,
    hourly: Boolean = false
) {
    val manager = AppWidgetManager.getInstance(context)
    manager.getAppWidgetIds(android.content.ComponentName(context, provider)).forEach { widgetId ->
        refreshWeatherWidget(
            context,
            manager,
            widgetId,
            when {
                hourly -> R.layout.widget_hourly_weather
                forecast -> R.layout.widget_three_day_weather
                else -> R.layout.widget_current_weather
            },
            forecast,
            hourly,
            onComplete = {}
        )
    }
}

internal fun saveWeatherWidgetLocation(
    context: Context,
    widgetId: Int,
    location: WeatherLocation
) {
    context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE).edit()
        .putString("weather_location_$widgetId", location.name)
        .putString("weather_latitude_$widgetId", location.latitude.toString())
        .putString("weather_longitude_$widgetId", location.longitude.toString())
        .apply()
}

internal fun updateWeatherWidget(context: Context, widgetId: Int, forecast: Boolean) {
    val manager = AppWidgetManager.getInstance(context)
    val layoutId = if (forecast) R.layout.widget_three_day_weather else R.layout.widget_current_weather
    renderWeatherWidget(context, manager, widgetId, layoutId, forecast)
    refreshWeatherWidget(context, manager, widgetId, layoutId, forecast, onComplete = {})
}

internal fun updateHourlyWeatherWidget(context: Context, widgetId: Int) {
    val manager = AppWidgetManager.getInstance(context)
    val layoutId = R.layout.widget_hourly_weather
    renderWeatherWidget(context, manager, widgetId, layoutId, forecast = false, hourly = true)
    refreshWeatherWidget(
        context, manager, widgetId, layoutId, forecast = false, hourly = true, onComplete = {}
    )
}

private fun refreshWeatherWidget(
    context: Context,
    manager: AppWidgetManager,
    widgetId: Int,
    layoutId: Int,
    forecast: Boolean,
    hourly: Boolean = false,
    onComplete: () -> Unit
) {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val name = preferences.getString("weather_location_$widgetId", null)
    val latitude = preferences.getString("weather_latitude_$widgetId", null)?.toDoubleOrNull()
    val longitude = preferences.getString("weather_longitude_$widgetId", null)?.toDoubleOrNull()
    if (name == null || latitude == null || longitude == null) {
        onComplete()
        return
    }
    weatherExecutor.execute {
        try {
            val snapshot = OpenMeteo.fetchWeather(
                WeatherLocation(name, latitude, longitude),
                includeHourly = hourly
            )
            preferences.edit()
                .putInt("weather_temperature_$widgetId", snapshot.temperature)
                .putInt("weather_code_$widgetId", snapshot.code)
                .putString("weather_highs_$widgetId", snapshot.highs.joinToString(","))
                .putString("weather_lows_$widgetId", snapshot.lows.joinToString(","))
                .putString("weather_hourly_times_$widgetId", snapshot.hourly.joinToString(",") { it.time })
                .putString(
                    "weather_hourly_temperatures_$widgetId",
                    snapshot.hourly.joinToString(",") { it.temperature.toString() }
                )
                .putString(
                    "weather_hourly_codes_$widgetId",
                    snapshot.hourly.joinToString(",") { it.code.toString() }
                )
                .apply()
            renderWeatherWidget(context, manager, widgetId, layoutId, forecast, hourly)
        } catch (error: Exception) {
            Log.w("WeatherWidgets", "Unable to refresh weather for widget $widgetId", error)
            renderWeatherWidget(context, manager, widgetId, layoutId, forecast, hourly)
        } finally {
            onComplete()
        }
    }
}

private fun renderWeatherWidget(
    context: Context,
    manager: AppWidgetManager,
    widgetId: Int,
    layoutId: Int,
    forecast: Boolean,
    hourly: Boolean = false
) {
    val preferences = context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE)
    val location = preferences.getString("weather_location_$widgetId", null)
    val colors = widgetColors(context, widgetId)
    val views = RemoteViews(context.packageName, layoutId)
    val rootId = when {
        hourly -> R.id.hourly_weather_root
        forecast -> R.id.weather_forecast_root
        else -> R.id.weather_current_root
    }
    views.setInt(rootId, "setBackgroundResource", colors.backgroundDrawable)
    if (hourly) {
        views.setTextColor(R.id.hourly_weather_location, colors.foreground)
        views.setTextColor(R.id.hourly_weather_heading, colors.secondary)
        views.setTextViewText(
            R.id.hourly_weather_location,
            location ?: context.getString(R.string.weather_choose_city)
        )
        views.setTextViewText(
            R.id.hourly_weather_heading,
            context.getString(R.string.weather_next_24_hours)
        )
        val hourlyItems = readHourlyForecast(preferences, widgetId)
        val pageCount = maxOf(
            1,
            (hourlyItems.size + HOURLY_ITEMS_PER_PAGE - 1) / HOURLY_ITEMS_PER_PAGE
        )
        val currentPage = preferences.getInt("weather_hourly_page_$widgetId", 0)
            .coerceIn(0, pageCount - 1)
        preferences.edit().putInt("weather_hourly_page_$widgetId", currentPage).apply()
        val firstItemIndex = currentPage * HOURLY_ITEMS_PER_PAGE
        views.setViewVisibility(
            R.id.hourly_forecast_items,
            if (hourlyItems.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        )
        views.setViewVisibility(
            R.id.hourly_forecast_previous,
            if (hourlyItems.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        )
        views.setViewVisibility(
            R.id.hourly_forecast_next,
            if (hourlyItems.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
        )
        views.setViewVisibility(
            R.id.hourly_weather_empty,
            if (hourlyItems.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        )
        for (slot in 0 until HOURLY_ITEMS_PER_PAGE) {
            val itemIndex = firstItemIndex + slot
            val timeId = hourlyPageTimeIds[slot]
            val iconId = hourlyPageIconIds[slot]
            val temperatureId = hourlyPageTemperatureIds[slot]
            views.setTextColor(timeId, colors.secondary)
            views.setTextColor(iconId, colors.foreground)
            views.setTextColor(temperatureId, colors.foreground)
            val item = hourlyItems.getOrNull(itemIndex)
            if (item == null) {
                views.setTextViewText(timeId, "")
                views.setTextViewText(iconId, "")
                views.setTextViewText(temperatureId, "")
            } else {
                views.setTextViewText(
                    timeId,
                    if (itemIndex == 0) context.getString(R.string.weather_now)
                    else LocalDateTime.parse(item.time).format(
                        DateTimeFormatter.ofPattern("h a", Locale.getDefault())
                    )
                )
                views.setTextViewText(iconId, weatherCondition(item.code).symbol)
                views.setTextViewText(
                    temperatureId,
                    context.getString(R.string.weather_temperature_celsius, item.temperature)
                )
            }
        }
        views.setOnClickPendingIntent(
            R.id.hourly_forecast_previous,
            hourlyPagePendingIntent(context, widgetId, ACTION_HOURLY_PREVIOUS, widgetId * 2)
        )
        views.setOnClickPendingIntent(
            R.id.hourly_forecast_next,
            hourlyPagePendingIntent(context, widgetId, ACTION_HOURLY_NEXT, widgetId * 2 + 1)
        )
        views.setOnClickPendingIntent(
            rootId,
            hourlyPagePendingIntent(context, widgetId, ACTION_HOURLY_WIDGET_NOOP, widgetId * 2 + 2)
        )
        manager.updateAppWidget(widgetId, views)
        return
    }
    views.setTextColor(R.id.weather_location, colors.foreground)
    views.setTextColor(R.id.weather_temperature, colors.foreground)
    views.setTextColor(R.id.weather_icon, colors.foreground)
    views.setTextColor(R.id.weather_condition, colors.accent)
    views.setTextViewText(
        R.id.weather_location,
        location ?: context.getString(R.string.weather_choose_city)
    )
    val hasWeather = preferences.contains("weather_temperature_$widgetId")
    if (hasWeather) {
        val code = preferences.getInt("weather_code_$widgetId", -1)
        val condition = weatherCondition(code)
        views.setTextViewText(R.id.weather_icon, condition.symbol)
        views.setTextViewText(
            R.id.weather_temperature,
            context.getString(
                R.string.weather_temperature_celsius,
                preferences.getInt("weather_temperature_$widgetId", 0)
            )
        )
        views.setTextViewText(R.id.weather_condition, context.getString(condition.descriptionRes))
    } else {
        views.setTextViewText(R.id.weather_icon, "")
        views.setTextViewText(R.id.weather_temperature, if (location == null) "—" else "…")
        views.setTextViewText(
            R.id.weather_condition,
            if (location == null) context.getString(R.string.weather_widget_choose_city)
            else context.getString(R.string.weather_unavailable)
        )
    }

    if (forecast) {
        val highs = preferences.getString("weather_highs_$widgetId", "")
            .orEmpty().split(",").mapNotNull(String::toIntOrNull)
        val lows = preferences.getString("weather_lows_$widgetId", "")
            .orEmpty().split(",").mapNotNull(String::toIntOrNull)
        for (index in 0..6) {
            val labelId = weatherDayLabelIds[index]
            val tempId = weatherDayTemperatureIds[index]
            views.setTextColor(labelId, colors.secondary)
            views.setTextColor(tempId, colors.foreground)
            views.setTextViewText(labelId, if (index == 0) {
                context.getString(R.string.weather_today)
            } else {
                dayName(index)
            })
            if (index < highs.size && index < lows.size) {
                views.setTextViewText(
                    tempId,
                    context.getString(R.string.weather_daily_temperature, highs[index], lows[index])
                )
            } else {
                views.setTextViewText(tempId, "—")
            }
        }
    }
    val refreshIntent = Intent(context, MainActivity::class.java)
        .setAction(ACTION_CONFIGURE_WEATHER_WIDGET)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        .putExtra("forecast", forecast)
    val refreshPendingIntent = PendingIntent.getActivity(
        context,
        widgetId,
        refreshIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(rootId, refreshPendingIntent)
    manager.updateAppWidget(widgetId, views)
}

private fun hourlyPagePendingIntent(
    context: Context,
    widgetId: Int,
    action: String,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, HourlyWeatherWidgetProvider::class.java)
        .setAction(action)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private const val HOURLY_ITEMS_PER_PAGE = 6
private val hourlyPageTimeIds = intArrayOf(
    R.id.hourly_page_time_1, R.id.hourly_page_time_2,
    R.id.hourly_page_time_3, R.id.hourly_page_time_4,
    R.id.hourly_page_time_5, R.id.hourly_page_time_6
)
private val hourlyPageIconIds = intArrayOf(
    R.id.hourly_page_icon_1, R.id.hourly_page_icon_2,
    R.id.hourly_page_icon_3, R.id.hourly_page_icon_4,
    R.id.hourly_page_icon_5, R.id.hourly_page_icon_6
)
private val hourlyPageTemperatureIds = intArrayOf(
    R.id.hourly_page_temp_1, R.id.hourly_page_temp_2,
    R.id.hourly_page_temp_3, R.id.hourly_page_temp_4,
    R.id.hourly_page_temp_5, R.id.hourly_page_temp_6
)

private val weatherDayLabelIds = intArrayOf(
    R.id.weather_day_1,
    R.id.weather_day_2,
    R.id.weather_day_3,
    R.id.weather_day_4,
    R.id.weather_day_5,
    R.id.weather_day_6,
    R.id.weather_day_7
)

private val weatherDayTemperatureIds = intArrayOf(
    R.id.weather_day_temp_1,
    R.id.weather_day_temp_2,
    R.id.weather_day_temp_3,
    R.id.weather_day_temp_4,
    R.id.weather_day_temp_5,
    R.id.weather_day_temp_6,
    R.id.weather_day_temp_7
)

private fun dayName(daysFromNow: Int): String {
    val calendar = java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.DAY_OF_YEAR, daysFromNow)
    }
    return java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(calendar.time)
}

private fun readHourlyForecast(
    preferences: android.content.SharedPreferences,
    widgetId: Int
): List<HourlyForecast> {
    val times = preferences.getString("weather_hourly_times_$widgetId", "")
        .orEmpty().split(",")
    val temperatures = preferences.getString("weather_hourly_temperatures_$widgetId", "")
        .orEmpty().split(",").mapNotNull(String::toIntOrNull)
    val codes = preferences.getString("weather_hourly_codes_$widgetId", "")
        .orEmpty().split(",").mapNotNull(String::toIntOrNull)
    return (0 until minOf(24, times.size, temperatures.size, codes.size)).map { index ->
        HourlyForecast(times[index], temperatures[index], codes[index])
    }
}

private fun clearWeatherWidget(context: Context, widgetId: Int) {
    context.getSharedPreferences("weather_widgets", Context.MODE_PRIVATE).edit()
        .remove("weather_location_$widgetId")
        .remove("weather_latitude_$widgetId")
        .remove("weather_longitude_$widgetId")
        .remove("weather_temperature_$widgetId")
        .remove("weather_code_$widgetId")
        .remove("weather_highs_$widgetId")
        .remove("weather_lows_$widgetId")
        .remove("weather_hourly_times_$widgetId")
        .remove("weather_hourly_temperatures_$widgetId")
        .remove("weather_hourly_codes_$widgetId")
        .remove("weather_hourly_page_$widgetId")
        .apply()
    clearWidgetTheme(context, widgetId)
}
