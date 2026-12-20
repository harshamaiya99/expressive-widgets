package com.example.expressivewidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.expressivewidgets.ui.theme.ExpressiveWidgetsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class Section(val titleRes: Int, val icon: Int) {
    Gallery(R.string.section_gallery, R.drawable.ic_clock),
    Settings(R.string.section_settings, R.drawable.ic_settings)
}

internal enum class GalleryWidget(val titleRes: Int) {
    ClockCalendar(R.string.widget_title_clock_calendar),
    Calendar(R.string.widget_title_calendar),
    DateWeek(R.string.widget_title_date_week),
    Clock(R.string.widget_title_clock),
    AnalogClock(R.string.widget_title_analog_clock),
    EnglishClock(R.string.widget_title_english_clock),
    RomanClock(R.string.widget_title_roman_clock),
    CurrentWeather(R.string.widget_title_current_weather),
    SevenDayForecast(R.string.widget_title_seven_day_forecast),
    HourlyForecast(R.string.widget_title_hourly_forecast),
    SunUv(R.string.widget_title_sun_uv),
    SunTimes(R.string.widget_title_sun_times),
    AirQuality(R.string.widget_title_air_quality),
    ScreenTime(R.string.widget_title_screen_time),
    ScreenTimeHeatmap(R.string.widget_title_screen_time_heatmap),
    Battery(R.string.widget_title_battery)
}

private fun widgetPreviewTimeFormatKey(widget: GalleryWidget) =
    "widget_preview_24_hour_${widget.name}"

class MainActivity : ComponentActivity() {
    private var previewAlarmTime by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val configuredWeatherWidgetId = intent
            .takeIf { it.action == ACTION_CONFIGURE_WEATHER_WIDGET }
            ?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            ?.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
        val configuringForecast = intent.getBooleanExtra("forecast", false)
        val configuringHourly = intent.getBooleanExtra("hourly", false)
        val initialWeatherWidget = configuredWeatherWidgetId?.let {
            when {
                configuringHourly -> GalleryWidget.HourlyForecast
                configuringForecast -> GalleryWidget.SevenDayForecast
                else -> GalleryWidget.CurrentWeather
            }
        }
        val preferences = getSharedPreferences("gallery_preferences", MODE_PRIVATE)
        setContent {
            var isDark by remember { mutableStateOf(preferences.getBoolean("dark_theme", false)) }
            var widgetPreviewDarkThemes by remember {
                mutableStateOf(
                    GalleryWidget.entries.associateWith { widget ->
                        preferences.getBoolean("widget_preview_theme_${widget.name}", false)
                    }
                )
            }
            var dynamicColor by remember { mutableStateOf(preferences.getBoolean("dynamic_color", true)) }
            var defaultWeatherLocation by remember {
                mutableStateOf(getDefaultWeatherLocation(this@MainActivity))
            }
            var widgetTimeFormats by remember {
                mutableStateOf(
                    GalleryWidget.entries.associateWith { widget ->
                        preferences.getBoolean(
                            widgetPreviewTimeFormatKey(widget),
                            preferences.getBoolean("24_hour_time", false)
                        )
                    }
                )
            }
            Crossfade(
                targetState = isDark to dynamicColor,
                animationSpec = tween(durationMillis = 220),
                label = "app_theme_crossfade"
            ) { themeState ->
                ExpressiveWidgetsTheme(
                    darkTheme = themeState.first,
                    dynamicColor = themeState.second
                ) {
                    WidgetGalleryApp(
                    initialWeatherWidget = initialWeatherWidget,
                    configuredWeatherWidgetId = configuredWeatherWidgetId,
                    previewAlarmTime = previewAlarmTime,
                    onAddWidget = { darkTheme, use24Hour ->
                        requestWidgetPin(ClockCalendarWidgetProvider::class.java, darkTheme, use24Hour)
                    },
                    onAddCalendarWidget = { darkTheme ->
                        requestWidgetPin(MiniCalendarWidgetProvider::class.java, darkTheme)
                    },
                    onAddDateWeekWidget = { darkTheme ->
                        requestWidgetPin(DateWeekWidgetProvider::class.java, darkTheme)
                    },
                    onAddClockWidget = { darkTheme, use24Hour ->
                        requestWidgetPin(MiniClockWidgetProvider::class.java, darkTheme, use24Hour)
                    },
                    onAddAnalogClockWidget = { darkTheme ->
                        requestWidgetPin(AnalogClockWidgetProvider::class.java, darkTheme)
                    },
                    onAddEnglishAnalogClockWidget = { darkTheme ->
                        requestWidgetPin(EnglishAnalogClockWidgetProvider::class.java, darkTheme)
                    },
                    onAddRomanAnalogClockWidget = { darkTheme ->
                        requestWidgetPin(RomanAnalogClockWidgetProvider::class.java, darkTheme)
                    },
                    onAddScreenTimeWidget = { darkTheme ->
                        requestWidgetPin(ScreenTimeWidgetProvider::class.java, darkTheme)
                    },
                    onAddScreenTimeHeatmapWidget = { darkTheme ->
                        requestWidgetPin(ScreenTimeHeatmapWidgetProvider::class.java, darkTheme)
                    },
                    onAddBatteryWidget = { darkTheme ->
                        requestWidgetPin(BatteryWidgetProvider::class.java, darkTheme)
                    },
                    onAddCurrentWeatherWidget = { darkTheme, location ->
                        if (configuredWeatherWidgetId != null &&
                            !configuringForecast &&
                            !configuringHourly
                        ) {
                            saveWeatherWidgetLocation(this, configuredWeatherWidgetId, location)
                            saveWidgetTheme(this, configuredWeatherWidgetId, darkTheme)
                            updateWeatherWidget(this, configuredWeatherWidgetId, forecast = false)
                            finish()
                        } else {
                            savePendingWeatherLocation(
                                this, CurrentWeatherWidgetProvider::class.java, location
                            )
                            requestWidgetPin(CurrentWeatherWidgetProvider::class.java, darkTheme)
                        }
                    },
                    onAddSevenDayWeatherWidget = { darkTheme, location ->
                        if (configuredWeatherWidgetId != null &&
                            configuringForecast &&
                            !configuringHourly
                        ) {
                            saveWeatherWidgetLocation(this, configuredWeatherWidgetId, location)
                            saveWidgetTheme(this, configuredWeatherWidgetId, darkTheme)
                            updateWeatherWidget(this, configuredWeatherWidgetId, forecast = true)
                            finish()
                        } else {
                            savePendingWeatherLocation(
                                this, SevenDayWeatherWidgetProvider::class.java, location
                            )
                            requestWidgetPin(SevenDayWeatherWidgetProvider::class.java, darkTheme)
                        }
                    },
                    onAddHourlyWeatherWidget = { darkTheme, location ->
                        if (configuredWeatherWidgetId != null && configuringHourly) {
                            saveWeatherWidgetLocation(this, configuredWeatherWidgetId, location)
                            saveWidgetTheme(this, configuredWeatherWidgetId, darkTheme)
                            updateHourlyWeatherWidget(this, configuredWeatherWidgetId)
                            finish()
                        } else {
                            savePendingWeatherLocation(
                                this, HourlyWeatherWidgetProvider::class.java, location
                            )
                            requestWidgetPin(HourlyWeatherWidgetProvider::class.java, darkTheme)
                        }
                    },
                    onAddAuxiliaryWeatherWidget = { widget, darkTheme, location ->
                        val provider = when (widget) {
                            GalleryWidget.SunUv -> SunUvWidgetProvider::class.java
                            GalleryWidget.SunTimes -> SunTimesWidgetProvider::class.java
                            GalleryWidget.AirQuality -> AirQualityWidgetProvider::class.java
                            else -> error("Unsupported auxiliary weather widget: $widget")
                        }
                        savePendingWeatherLocation(this, provider, location)
                        requestWidgetPin(provider, darkTheme)
                    },
                    isDark = isDark,
                    widgetPreviewDarkThemes = widgetPreviewDarkThemes,
                    onWidgetPreviewThemeChange = { widget, darkTheme ->
                        widgetPreviewDarkThemes = widgetPreviewDarkThemes + (widget to darkTheme)
                        preferences.edit()
                            .putBoolean("widget_preview_theme_${widget.name}", darkTheme)
                            .apply()
                    },
                    onDarkChange = {
                        isDark = it
                        preferences.edit().putBoolean("dark_theme", it).apply()
                    },
                    dynamicColor = dynamicColor,
                    defaultWeatherLocation = defaultWeatherLocation,
                    onDefaultWeatherLocationChange = { location ->
                        saveDefaultWeatherLocation(this, location)
                        defaultWeatherLocation = location
                        refreshWeatherWidgets(
                            this, CurrentWeatherWidgetProvider::class.java, forecast = false
                        )
                        refreshWeatherWidgets(
                            this, SevenDayWeatherWidgetProvider::class.java, forecast = true
                        )
                        refreshWeatherWidgets(
                            this,
                            HourlyWeatherWidgetProvider::class.java,
                            forecast = false,
                            hourly = true
                        )
                        refreshSunUvWidgets(this)
                        refreshSunTimesWidgets(this)
                        refreshAirQualityWidgets(this)
                    },
                    onDynamicColorChange = {
                        dynamicColor = it
                        preferences.edit().putBoolean("dynamic_color", it).apply()
                    },
                    widgetTimeFormats = widgetTimeFormats,
                    onTimeFormatChange = { widget, use24Hour ->
                        widgetTimeFormats = widgetTimeFormats + (widget to use24Hour)
                        preferences.edit()
                            .putBoolean(widgetPreviewTimeFormatKey(widget), use24Hour)
                            .apply()
                        if (widget == GalleryWidget.ClockCalendar) {
                            updatePreviewAlarm(use24Hour)
                        }
                    }
                    )
                }
            }
        }

    }

    override fun onResume() {
        super.onResume()
        val preferences = getSharedPreferences("gallery_preferences", MODE_PRIVATE)
        updatePreviewAlarm(
            preferences.getBoolean(
                widgetPreviewTimeFormatKey(GalleryWidget.ClockCalendar),
                preferences.getBoolean("24_hour_time", false)
            )
        )
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, ClockCalendarWidgetProvider::class.java)
        manager.getAppWidgetIds(provider).forEach { widgetId ->
            ClockCalendarWidgetProvider.updateWidget(this, manager, widgetId)
        }
        val miniClockProvider = ComponentName(this, MiniClockWidgetProvider::class.java)
        manager.getAppWidgetIds(miniClockProvider).forEach { widgetId ->
            MiniClockWidgetProvider.updateWidget(this, manager, widgetId)
        }
        val analogClockProvider = ComponentName(this, AnalogClockWidgetProvider::class.java)
        manager.getAppWidgetIds(analogClockProvider).forEach { widgetId ->
            updateAnalogClockWidget(this, manager, widgetId, R.layout.widget_analog_clock)
        }
        val englishAnalogClockProvider = ComponentName(this, EnglishAnalogClockWidgetProvider::class.java)
        manager.getAppWidgetIds(englishAnalogClockProvider).forEach { widgetId ->
            updateAnalogClockWidget(this, manager, widgetId, R.layout.widget_analog_clock_english)
        }
        val romanAnalogClockProvider = ComponentName(this, RomanAnalogClockWidgetProvider::class.java)
        manager.getAppWidgetIds(romanAnalogClockProvider).forEach { widgetId ->
            updateAnalogClockWidget(this, manager, widgetId, R.layout.widget_analog_clock_roman)
        }
        refreshWeatherWidgets(this, CurrentWeatherWidgetProvider::class.java, forecast = false)
        refreshWeatherWidgets(this, SevenDayWeatherWidgetProvider::class.java, forecast = true)
        refreshWeatherWidgets(
            this, HourlyWeatherWidgetProvider::class.java, forecast = false, hourly = true
        )
        refreshSunUvWidgets(this)
        refreshSunTimesWidgets(this)
        refreshAirQualityWidgets(this)
        ScreenTimeWidgetProvider.updateAll(this)
        ScreenTimeHeatmapWidgetProvider.updateAll(this)
        BatteryWidgetProvider.updateAll(this)
    }

    private fun updatePreviewAlarm(use24Hour: Boolean) {
        previewAlarmTime = ClockCalendarWidgetProvider.nextAlarmTime(this, use24Hour)
    }

    private fun requestWidgetPin(
        provider: Class<out android.appwidget.AppWidgetProvider>,
        darkTheme: Boolean,
        use24Hour: Boolean? = null
    ) {
        val manager = AppWidgetManager.getInstance(this)
        if (manager.isRequestPinAppWidgetSupported) {
            savePendingWidgetTheme(this, provider, darkTheme)
            use24Hour?.let { savePendingWidgetTimeFormat(this, provider, it) }
            val callbackIntent = Intent(this, WidgetAddedActivity::class.java)
            val callback = PendingIntent.getActivity(
                this,
                System.currentTimeMillis().toInt(),
                callbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val requested = manager.requestPinAppWidget(
                ComponentName(this, provider),
                null,
                callback
            )
            if (!requested) {
                clearPendingWidgetTheme(this, provider)
                clearPendingWidgetTimeFormat(this, provider)
            }
        } else {
            android.widget.Toast.makeText(
                this,
                "This launcher does not support direct widget pinning. Add it from the launcher’s widget picker.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}


@Composable
private fun WidgetGalleryApp(
    initialWeatherWidget: GalleryWidget?,
    configuredWeatherWidgetId: Int?,
    previewAlarmTime: String?,
    onAddWidget: (Boolean, Boolean) -> Unit,
    onAddCalendarWidget: (Boolean) -> Unit,
    onAddDateWeekWidget: (Boolean) -> Unit,
    onAddClockWidget: (Boolean, Boolean) -> Unit,
    onAddAnalogClockWidget: (Boolean) -> Unit,
    onAddEnglishAnalogClockWidget: (Boolean) -> Unit,
    onAddRomanAnalogClockWidget: (Boolean) -> Unit,
    onAddScreenTimeWidget: (Boolean) -> Unit,
    onAddScreenTimeHeatmapWidget: (Boolean) -> Unit,
    onAddBatteryWidget: (Boolean) -> Unit,
    onAddCurrentWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddSevenDayWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddHourlyWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddAuxiliaryWeatherWidget: (GalleryWidget, Boolean, WeatherLocation?) -> Unit,
    isDark: Boolean,
    widgetPreviewDarkThemes: Map<GalleryWidget, Boolean>,
    onWidgetPreviewThemeChange: (GalleryWidget, Boolean) -> Unit,
    onDarkChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    defaultWeatherLocation: WeatherLocation?,
    onDefaultWeatherLocationChange: (WeatherLocation) -> Unit,
    widgetTimeFormats: Map<GalleryWidget, Boolean>,
    onTimeFormatChange: (GalleryWidget, Boolean) -> Unit
) {
    var section by rememberSaveable { mutableStateOf(Section.Gallery) }
    var gallerySearchActive by rememberSaveable { mutableStateOf(false) }
    val screenStateHolder = rememberSaveableStateHolder()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp
                ) {
                    Row(
                        Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Section.entries.forEach { destination ->
                            val selected = section == destination
                            val containerColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "navigation_tab_color"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "navigation_tab_content_color"
                            )
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(containerColor)
                                    .selectable(
                                        selected = selected,
                                        role = Role.Tab
                                    ) {
                                        section = destination
                                        if (destination != Section.Gallery) {
                                            gallerySearchActive = false
                                        }
                                    }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(destination.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = contentColor
                                )
                                Text(
                                    stringResource(destination.titleRes),
                                    maxLines = 1,
                                    color = contentColor,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                if (section == Section.Gallery) {
                    Spacer(Modifier.size(12.dp))
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                role = Role.Button,
                                onClick = { gallerySearchActive = !gallerySearchActive }
                            ),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 3.dp
                    ) {
                        AnimatedContent(
                            targetState = gallerySearchActive,
                            transitionSpec = {
                                fadeIn(tween(160)) + slideInHorizontally(tween(180)) { it / 5 } togetherWith
                                    fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { -it / 5 }
                            },
                            label = "search_button_icon"
                        ) { searchActive ->
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(
                                        if (searchActive) R.drawable.ic_close
                                        else R.drawable.ic_search
                                    ),
                                    contentDescription = stringResource(
                                        if (searchActive) R.string.close_widget_search
                                        else R.string.search_widgets
                                    ),
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = section,
            modifier = Modifier.padding(padding).fillMaxSize(),
            transitionSpec = {
                val movingForward = targetState == Section.Settings
                (fadeIn(tween(220)) + slideInHorizontally(tween(280)) {
                    if (movingForward) it / 12 else -it / 12
                }) togetherWith
                    (fadeOut(tween(120)) + slideOutHorizontally(tween(220)) {
                        if (movingForward) -it / 12 else it / 12
                    })
            },
            label = "main_section_transition"
        ) { currentSection ->
            when (currentSection) {
                Section.Gallery -> screenStateHolder.SaveableStateProvider(Section.Gallery.name) {
                GalleryScreen(
                    initialWidget = initialWeatherWidget,
                    configuredWeatherWidgetId = configuredWeatherWidgetId,
                    widgetTimeFormats = widgetTimeFormats,
                    alarmTime = previewAlarmTime,
                    isDark = isDark,
                    widgetPreviewDarkThemes = widgetPreviewDarkThemes,
                    onWidgetPreviewThemeChange = onWidgetPreviewThemeChange,
                    onAddWidget = onAddWidget,
                    onAddCalendarWidget = onAddCalendarWidget,
                    onAddDateWeekWidget = onAddDateWeekWidget,
                    onAddClockWidget = onAddClockWidget,
                    onAddAnalogClockWidget = onAddAnalogClockWidget,
                    onAddEnglishAnalogClockWidget = onAddEnglishAnalogClockWidget,
                    onAddRomanAnalogClockWidget = onAddRomanAnalogClockWidget,
                    onAddScreenTimeWidget = onAddScreenTimeWidget,
                    onAddScreenTimeHeatmapWidget = onAddScreenTimeHeatmapWidget,
                    onAddBatteryWidget = onAddBatteryWidget,
                    onAddCurrentWeatherWidget = onAddCurrentWeatherWidget,
                    onAddSevenDayWeatherWidget = onAddSevenDayWeatherWidget,
                    onAddHourlyWeatherWidget = onAddHourlyWeatherWidget,
                    onAddAuxiliaryWeatherWidget = onAddAuxiliaryWeatherWidget,
                    defaultWeatherLocation = defaultWeatherLocation,
                    onTimeFormatChange = onTimeFormatChange,
                    searchActive = gallerySearchActive,
                    onSearchClose = { gallerySearchActive = false },
                    modifier = Modifier.fillMaxSize()
                )
                }
                Section.Settings -> screenStateHolder.SaveableStateProvider(Section.Settings.name) {
                SettingsScreen(
                    isDark = isDark,
                    onDarkChange = onDarkChange,
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = onDynamicColorChange,
                    defaultWeatherLocation = defaultWeatherLocation,
                    onDefaultWeatherLocationChange = onDefaultWeatherLocationChange,
                    modifier = Modifier.fillMaxSize()
                )
                }
            }
        }
    }
}

@Composable
private fun GalleryScreen(
    initialWidget: GalleryWidget?,
    configuredWeatherWidgetId: Int?,
    widgetTimeFormats: Map<GalleryWidget, Boolean>,
    alarmTime: String?,
    isDark: Boolean,
    widgetPreviewDarkThemes: Map<GalleryWidget, Boolean>,
    onWidgetPreviewThemeChange: (GalleryWidget, Boolean) -> Unit,
    onAddWidget: (Boolean, Boolean) -> Unit,
    onAddCalendarWidget: (Boolean) -> Unit,
    onAddDateWeekWidget: (Boolean) -> Unit,
    onAddClockWidget: (Boolean, Boolean) -> Unit,
    onAddAnalogClockWidget: (Boolean) -> Unit,
    onAddEnglishAnalogClockWidget: (Boolean) -> Unit,
    onAddRomanAnalogClockWidget: (Boolean) -> Unit,
    onAddScreenTimeWidget: (Boolean) -> Unit,
    onAddScreenTimeHeatmapWidget: (Boolean) -> Unit,
    onAddBatteryWidget: (Boolean) -> Unit,
    onAddCurrentWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddSevenDayWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddHourlyWeatherWidget: (Boolean, WeatherLocation?) -> Unit,
    onAddAuxiliaryWeatherWidget: (GalleryWidget, Boolean, WeatherLocation?) -> Unit,
    onTimeFormatChange: (GalleryWidget, Boolean) -> Unit,
    defaultWeatherLocation: WeatherLocation?,
    searchActive: Boolean,
    onSearchClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWidgetName by rememberSaveable(initialWidget?.name) {
        mutableStateOf(initialWidget?.name)
    }
    val selectedWidget = selectedWidgetName?.let { name ->
        GalleryWidget.entries.firstOrNull { it.name == name }
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(searchActive) {
        if (searchActive) {
            selectedWidgetName = null
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        } else {
            searchQuery = ""
            keyboardController?.hide()
        }
    }
    BackHandler(enabled = searchActive || selectedWidget != null) {
        if (searchActive) onSearchClose() else selectedWidgetName = null
    }

    val addSelectedWidget: (GalleryWidget, Boolean, Boolean, WeatherLocation?) -> Unit =
        { widget, darkTheme, use24Hour, location ->
        when (widget) {
            GalleryWidget.ClockCalendar -> onAddWidget(darkTheme, use24Hour)
            GalleryWidget.Calendar -> onAddCalendarWidget(darkTheme)
            GalleryWidget.DateWeek -> onAddDateWeekWidget(darkTheme)
            GalleryWidget.Clock -> onAddClockWidget(darkTheme, use24Hour)
            GalleryWidget.AnalogClock -> onAddAnalogClockWidget(darkTheme)
            GalleryWidget.EnglishClock -> onAddEnglishAnalogClockWidget(darkTheme)
            GalleryWidget.RomanClock -> onAddRomanAnalogClockWidget(darkTheme)
            GalleryWidget.ScreenTime -> onAddScreenTimeWidget(darkTheme)
            GalleryWidget.ScreenTimeHeatmap -> onAddScreenTimeHeatmapWidget(darkTheme)
            GalleryWidget.Battery -> onAddBatteryWidget(darkTheme)
            GalleryWidget.CurrentWeather -> onAddCurrentWeatherWidget(darkTheme, location)
            GalleryWidget.SevenDayForecast -> onAddSevenDayWeatherWidget(darkTheme, location)
            GalleryWidget.HourlyForecast -> onAddHourlyWeatherWidget(darkTheme, location)
            GalleryWidget.SunUv, GalleryWidget.SunTimes, GalleryWidget.AirQuality ->
                onAddAuxiliaryWeatherWidget(widget, darkTheme, location)
        }
    }

    val currentWidget = selectedWidget
    AnimatedContent(
        targetState = currentWidget,
        modifier = modifier,
        transitionSpec = {
            val openingDetails = targetState != null
            (fadeIn(tween(220)) + slideInHorizontally(tween(280)) {
                if (openingDetails) it / 10 else -it / 10
            }) togetherWith
                (fadeOut(tween(120)) + slideOutHorizontally(tween(220)) {
                    if (openingDetails) -it / 10 else it / 10
                })
        },
        label = "gallery_detail_transition"
    ) { displayedWidget ->
        if (displayedWidget == null) {
            val matchingWidgets = GalleryWidget.entries.filter {
                context.getString(it.titleRes).contains(searchQuery.trim(), ignoreCase = true)
            }
            Column(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = searchActive,
                    modifier = Modifier.animateContentSize(),
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 8 }) togetherWith
                            (fadeOut(tween(100)) + slideOutHorizontally(tween(160)) { -it / 8 })
                    },
                    label = "gallery_search_header"
                ) { showSearch ->
                    if (showSearch) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .focusRequester(searchFocusRequester),
                            shape = RoundedCornerShape(28.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            placeholder = { Text(stringResource(R.string.search_widgets)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_search),
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_close),
                                            contentDescription = stringResource(R.string.clear_search)
                                        )
                                    }
                                }
                            },
                            singleLine = true
                        )
                    } else {
                        Row(
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.app_logo),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.gallery_title),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = matchingWidgets.isEmpty(),
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 12 }) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(160)) { -it / 12 })
                    },
                    label = "gallery_search_results"
                ) { showingEmptyState ->
                    if (showingEmptyState) {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.no_widgets_found),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.no_widgets_found_description),
                                modifier = Modifier.padding(top = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = { searchQuery = "" }) {
                                Text(stringResource(R.string.clear_search))
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            matchingWidgets.forEach { widget ->
                                item(
                                    key = widget.name,
                                    span = {
                                        if (widget == GalleryWidget.ClockCalendar) {
                                            GridItemSpan(maxLineSpan)
                                        } else {
                                            GridItemSpan(1)
                                        }
                                    }
                                ) {
                                    Box(Modifier.animateContentSize()) {
                                        WidgetGalleryCard(
                                            title = stringResource(widget.titleRes),
                                            backgroundColor = Color(
                                                widgetColorsForTheme(isDark).background
                                            ),
                                            onClick = {
                                                selectedWidgetName = widget.name
                                                if (searchActive) onSearchClose()
                                            }
                                        ) {
                                            WidgetPreview(
                                                widget,
                                                widgetTimeFormats[widget] ?: false,
                                                alarmTime,
                                                isDark,
                                                compact = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            WidgetDetailsScreen(
                widget = displayedWidget,
                use24Hour = widgetTimeFormats[displayedWidget] ?: false,
                alarmTime = alarmTime,
                isDark = widgetPreviewDarkThemes[displayedWidget] ?: false,
                onWidgetThemeChange = { darkTheme ->
                    onWidgetPreviewThemeChange(displayedWidget, darkTheme)
                },
                onTimeFormatChange = { use24Hour ->
                    onTimeFormatChange(displayedWidget, use24Hour)
                },
                onBack = { selectedWidgetName = null },
                onAdd = { darkTheme, use24Hour, location ->
                    addSelectedWidget(displayedWidget, darkTheme, use24Hour, location)
                },
                onAddWeather = { darkTheme, location ->
                    addSelectedWidget(displayedWidget, darkTheme, false, location)
                },
                defaultWeatherLocation = defaultWeatherLocation,
                isConfiguringWeatherWidget = initialWidget != null,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun WidgetGalleryCard(
    title: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "widget_card_press"
    )
    Column(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                role = Role.Button,
                onClick = onClick
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(40.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { preview() }
    }
}

@Composable
private fun WidgetDetailsScreen(
    widget: GalleryWidget,
    use24Hour: Boolean,
    alarmTime: String?,
    isDark: Boolean,
    onWidgetThemeChange: (Boolean) -> Unit,
    onTimeFormatChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onAdd: (Boolean, Boolean, WeatherLocation?) -> Unit,
    onAddWeather: (Boolean, WeatherLocation?) -> Unit,
    defaultWeatherLocation: WeatherLocation?,
    isConfiguringWeatherWidget: Boolean,
    modifier: Modifier = Modifier
) {
    var widgetDarkTheme by remember(widget) { mutableStateOf(isDark) }
    val isForecast = widget == GalleryWidget.SevenDayForecast
    val isHourly = widget == GalleryWidget.HourlyForecast
    val locationType = when (widget) {
        GalleryWidget.SunUv -> "sun_uv"
        GalleryWidget.SunTimes -> "sun_times"
        GalleryWidget.AirQuality -> "air_quality"
        else -> null
    }
    val isWeatherWidget = widget == GalleryWidget.CurrentWeather ||
        isForecast || isHourly || locationType != null
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.back)
                    )
                }
                Text(
                    stringResource(widget.titleRes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        animateColorAsState(
                            targetValue = if (widgetDarkTheme) {
                                widgetColorsForTheme(true).background.let {
                                    Color(it)
                                }
                            } else {
                                widgetColorsForTheme(false).background.let {
                                    Color(it)
                                }
                            },
                            animationSpec = tween(durationMillis = 220),
                            label = "widget_detail_preview_background"
                        ).value
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = widgetDarkTheme to use24Hour,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "widget_detail_theme_format_preview"
                ) { previewState ->
                    WidgetPreview(
                        widget,
                        previewState.second,
                        alarmTime,
                        previewState.first,
                        compact = false
                    )
                }
            }
            if (widget == GalleryWidget.ClockCalendar || widget == GalleryWidget.Clock) {
                Text(
                    stringResource(R.string.time_format),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(
                        selected = !use24Hour,
                        onClick = { onTimeFormatChange(false) },
                        label = { Text(stringResource(R.string.time_format_12_hour)) }
                    )
                    FilterChip(
                        selected = use24Hour,
                        onClick = { onTimeFormatChange(true) },
                        label = { Text(stringResource(R.string.time_format_24_hour)) }
                    )
                }
            }
            Text(
                stringResource(R.string.widget_theme),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = !widgetDarkTheme,
                    onClick = {
                        widgetDarkTheme = false
                        onWidgetThemeChange(false)
                    },
                    label = { Text(stringResource(R.string.theme_light)) }
                )
                FilterChip(
                    selected = widgetDarkTheme,
                    onClick = {
                        widgetDarkTheme = true
                        onWidgetThemeChange(true)
                    },
                    label = { Text(stringResource(R.string.theme_dark)) }
                )
            }
        }
        Button(
            enabled = !isWeatherWidget || defaultWeatherLocation != null,
            onClick = {
                if (isWeatherWidget) {
                    onAddWeather(widgetDarkTheme, null)
                } else {
                    onAdd(widgetDarkTheme, use24Hour, null)
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                stringResource(
                    if (isConfiguringWeatherWidget) R.string.weather_save_location
                    else R.string.add_widget
                )
            )
        }
    }
}

@Composable
private fun WeatherCityPicker(
    selectedLocation: WeatherLocation?,
    onLocationSelected: (WeatherLocation) -> Unit,
    showPrompt: Boolean = true
) {
    var query by remember { mutableStateOf("") }
    var places by remember { mutableStateOf<List<WeatherPlace>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val searchQuery = query.trim()
        places = emptyList()
        searchFailed = false
        hasSearched = false
        isSearching = false
        if (searchQuery.length < 2) {
            return@LaunchedEffect
        }

        delay(350)
        isSearching = true
        hasSearched = true
        try {
            places = withContext(Dispatchers.IO) { OpenMeteo.searchPlaces(searchQuery) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            searchFailed = true
        } finally {
            isSearching = false
        }
    }

    if (showPrompt) {
        Text(
            stringResource(R.string.weather_city_prompt),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        },
        label = { Text(stringResource(R.string.weather_city_search_hint)) }
    )
    if (isSearching) {
        Text(
            stringResource(R.string.weather_searching),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
    if (searchFailed) {
        Text(
            stringResource(R.string.weather_search_failed),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    } else if (hasSearched && places.isEmpty() && !isSearching) {
        Text(
            stringResource(R.string.weather_no_cities),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
    places.forEach { place ->
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(
                role = Role.Button,
                onClick = {
                    onLocationSelected(WeatherLocation(place.label, place.latitude, place.longitude))
                    places = emptyList()
                    query = ""
                    hasSearched = false
                }
            ),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(place.name, style = MaterialTheme.typography.bodyLarge)
                if (place.country.isNotBlank()) {
                    Text(
                        place.country,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
    selectedLocation?.let {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                stringResource(R.string.weather_selected_city, it.name),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun WidgetPreview(
    widget: GalleryWidget,
    use24Hour: Boolean,
    alarmTime: String?,
    isDark: Boolean,
    compact: Boolean
) {
    when (widget) {
        GalleryWidget.ClockCalendar -> ClockCalendarPreview(
            use24Hour = use24Hour,
            alarmTime = alarmTime,
            isDark = isDark,
            modifier = Modifier.fillMaxWidth().aspectRatio(250f / 110f)
        )
        GalleryWidget.Calendar -> MiniCalendarPreview(
            Modifier.size(if (compact) 132.dp else 220.dp),
            isDark
        )
        GalleryWidget.DateWeek -> DateWeekPreview(
            Modifier.size(if (compact) 132.dp else 220.dp),
            isDark
        )
        GalleryWidget.Clock -> MiniClockPreview(use24Hour, compact, isDark)
        GalleryWidget.AnalogClock -> AnalogClockPreview(
            analogClockLayout(R.layout.widget_analog_clock, isDark),
            if (compact) 132.dp else 220.dp,
            compact,
            isDark
        )
        GalleryWidget.EnglishClock -> AnalogClockPreview(
            analogClockLayout(R.layout.widget_analog_clock_english, isDark),
            if (compact) 132.dp else 220.dp,
            compact,
            isDark
        )
        GalleryWidget.RomanClock -> AnalogClockPreview(
            analogClockLayout(R.layout.widget_analog_clock_roman, isDark),
            if (compact) 132.dp else 220.dp,
            compact,
            isDark
        )
        GalleryWidget.CurrentWeather -> WeatherPreview(isDark, forecast = false, compact)
        GalleryWidget.SevenDayForecast -> WeatherPreview(isDark, forecast = true, compact)
        GalleryWidget.HourlyForecast -> HourlyWeatherPreview(isDark, compact)
        GalleryWidget.ScreenTime -> ScreenTimePreview(isDark, compact)
        GalleryWidget.ScreenTimeHeatmap -> ScreenTimeHeatmapPreview(isDark, compact)
        GalleryWidget.Battery -> BatteryPreview(isDark, compact)
        GalleryWidget.SunUv, GalleryWidget.SunTimes, GalleryWidget.AirQuality ->
            AuxiliaryWeatherPreview(widget, isDark, compact)
    }
}

@Composable
private fun ScreenTimePreview(isDark: Boolean, compact: Boolean) {
    val layoutId = R.layout.widget_screen_time
    val colors = widgetColorsForTheme(isDark)
    key(layoutId) {
        AndroidView(
            factory = { viewContext ->
                LayoutInflater.from(viewContext).inflate(layoutId, null, false)
            },
            modifier = Modifier.size(if (compact) 132.dp else 220.dp),
            update = { view ->
                view.setBackgroundResource(colors.backgroundDrawable)
                view.findViewById<TextView>(R.id.screen_time_title)
                    .setTextColor(colors.accent)
                view.findViewById<TextView>(R.id.screen_time_value).apply {
                    text = "2h 18m"
                    setTextColor(colors.foreground)
                }
                view.findViewById<TextView>(R.id.screen_time_period).apply {
                    text = view.context.getString(R.string.screen_time_today_label)
                    setTextColor(colors.secondary)
                }
            }
        )
    }
}

@Composable
private fun BatteryPreview(isDark: Boolean, compact: Boolean) {
    val layoutId = R.layout.widget_battery
    val colors = widgetColorsForTheme(isDark)
    key(layoutId) {
        AndroidView(
            factory = { viewContext ->
                LayoutInflater.from(viewContext).inflate(layoutId, null, false)
            },
            modifier = Modifier.size(if (compact) 132.dp else 220.dp),
            update = { view ->
                view.setBackgroundResource(colors.backgroundDrawable)
                view.findViewById<TextView>(R.id.battery_title)
                    .setTextColor(colors.accent)
                view.findViewById<TextView>(R.id.battery_value).apply {
                    text = "72%"
                    setTextColor(colors.foreground)
                }
                view.findViewById<android.widget.ProgressBar>(R.id.battery_progress).apply {
                    progress = 72
                }
                view.findViewById<TextView>(R.id.battery_status).apply {
                    text = view.context.getString(R.string.battery_charging)
                    setTextColor(colors.secondary)
                }
            }
        )
    }
}

@Composable
private fun ScreenTimeHeatmapPreview(isDark: Boolean, compact: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val layoutId = R.layout.widget_screen_time_heatmap
    val colors = widgetColorsForTheme(isDark)
    val today = java.time.LocalDate.now()
    val sampleUsage = lastSevenDays(today).mapIndexed { index, date ->
        DailyScreenTime(date, ((index * 71 + 53) % 540).toLong() * 60_000L)
    }
    val bitmap = createWeeklyScreenTimeHeatmapBitmap(
        context,
        sampleUsage,
        colors,
        today,
        chartWidthDp = if (compact) 116f else 234f
    )
    val sampleTotal = formatScreenTimeDuration(
        context,
        sampleUsage.sumOf { it.durationMillis }
    )
    key(layoutId) {
        AndroidView(
            factory = { viewContext ->
                LayoutInflater.from(viewContext).inflate(layoutId, null, false)
            },
            modifier = Modifier.size(
                width = if (compact) 132.dp else 250.dp,
                height = 55.dp
            ),
            update = { view ->
                view.setBackgroundResource(colors.backgroundDrawable)
                view.findViewById<TextView>(R.id.screen_time_weekly_title)
                    .setTextColor(colors.accent)
                view.findViewById<TextView>(R.id.screen_time_weekly_total).apply {
                    text = sampleTotal
                    setTextColor(colors.secondary)
                }
                view.findViewById<android.widget.ImageView>(R.id.screen_time_weekly_grid)
                    .setImageBitmap(bitmap)
            }
        )
    }
}

@Composable
private fun AuxiliaryWeatherPreview(
    widget: GalleryWidget,
    isDark: Boolean,
    compact: Boolean
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val layoutId = when (widget) {
        GalleryWidget.SunUv -> R.layout.widget_sun_uv
        GalleryWidget.SunTimes -> R.layout.widget_sun_times
        GalleryWidget.AirQuality -> R.layout.widget_air_quality
        else -> error("Unsupported auxiliary weather preview: $widget")
    }
    val colors = widgetColorsForTheme(isDark)
    key(layoutId) {
        AndroidView(
            factory = { viewContext ->
                LayoutInflater.from(viewContext).inflate(layoutId, null, false)
            },
            modifier = Modifier.size(if (compact) 132.dp else 220.dp),
            update = { view ->
                when (widget) {
                    GalleryWidget.SunUv -> {
                        view.setBackgroundResource(colors.backgroundDrawable)
                        view.findViewById<TextView>(R.id.sun_uv_location).apply {
                            text = "Helsinki"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.sun_uv_value).apply {
                            text = "5.2"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.sun_uv_title)
                            .setTextColor(colors.accent)
                        view.findViewById<TextView>(R.id.sun_uv_risk).apply {
                            text = context.getString(R.string.uv_risk_moderate)
                            setBackgroundResource(colors.pillDrawable)
                            setTextColor(uvRiskColor(context, 5.2))
                        }
                    }
                    GalleryWidget.SunTimes -> {
                        view.setBackgroundResource(colors.backgroundDrawable)
                        view.findViewById<TextView>(R.id.sun_times_location).apply {
                            text = "Bengaluru, India"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.sun_times_header)
                            .setTextColor(colors.accent)
                        view.findViewById<TextView>(R.id.sun_times_sunrise).apply {
                            text = "6:35 AM"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.sun_times_sunset).apply {
                            text = "5:57 PM"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<android.widget.ImageView>(R.id.sun_times_horizon)
                            .setImageBitmap(sunPathBitmap(0.68f, true, true, colors))
                    }
                    GalleryWidget.AirQuality -> {
                        view.setBackgroundResource(colors.backgroundDrawable)
                        view.findViewById<TextView>(R.id.air_quality_location).apply {
                            text = "Bengaluru, India"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.air_quality_aqi_label)
                            .setTextColor(colors.accent)
                        view.findViewById<TextView>(R.id.air_quality_value).apply {
                            text = "88"
                            setTextColor(colors.foreground)
                        }
                        view.findViewById<TextView>(R.id.air_quality_category).apply {
                            text = context.getString(R.string.air_quality_moderate)
                            setBackgroundResource(colors.pillDrawable)
                            setTextColor(airQualityColor(context, 88))
                        }
                        view.findViewById<TextView>(R.id.air_quality_pm25_label)
                            .setTextColor(colors.accent)
                        view.findViewById<TextView>(R.id.air_quality_pm25).apply {
                            text = context.getString(R.string.air_quality_pm25_measurement, 40.6f)
                            setTextColor(colors.foreground)
                        }
                    }
                    else -> error("Unsupported auxiliary weather preview: $widget")
                }
            }
        )
    }
}

@Composable
private fun HourlyWeatherPreview(isDark: Boolean, compact: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = widgetColorsForTheme(isDark)
    val timeIds = listOf(
        R.id.hourly_page_time_1, R.id.hourly_page_time_2,
        R.id.hourly_page_time_3, R.id.hourly_page_time_4,
        R.id.hourly_page_time_5, R.id.hourly_page_time_6
    )
    val iconIds = listOf(
        R.id.hourly_page_icon_1, R.id.hourly_page_icon_2,
        R.id.hourly_page_icon_3, R.id.hourly_page_icon_4,
        R.id.hourly_page_icon_5, R.id.hourly_page_icon_6
    )
    val temperatureIds = listOf(
        R.id.hourly_page_temp_1, R.id.hourly_page_temp_2,
        R.id.hourly_page_temp_3, R.id.hourly_page_temp_4,
        R.id.hourly_page_temp_5, R.id.hourly_page_temp_6
    )
    val sample = listOf(
        Triple(context.getString(R.string.weather_now), "☀", 23),
        Triple("11 AM", "⛅", 24),
        Triple("12 PM", "☀", 26),
        Triple("1 PM", "🌤", 27),
        Triple("2 PM", "☁", 25),
        Triple("3 PM", "🌦", 24)
    )
    AndroidView(
        modifier = Modifier.size(
            width = if (compact) 132.dp else 300.dp,
            height = if (compact) 66.dp else 110.dp
        ),
        factory = { viewContext ->
            LayoutInflater.from(viewContext).inflate(R.layout.widget_hourly_weather, null, false)
        },
        update = { root ->
            root.setBackgroundResource(colors.backgroundDrawable)
            if (compact) {
                val compactPadding =
                    (6 * root.resources.displayMetrics.density + 0.5f).toInt()
                root.setPadding(compactPadding, compactPadding, compactPadding, compactPadding)
            }
            root.findViewById<TextView>(R.id.hourly_weather_location).apply {
                text = "Helsinki"
                setTextColor(colors.foreground)
            }
            root.findViewById<TextView>(R.id.hourly_weather_heading).apply {
                text = context.getString(R.string.weather_next_24_hours)
                setTextColor(colors.secondary)
            }
            root.findViewById<TextView>(R.id.hourly_forecast_previous).apply {
                setTextColor(colors.secondary)
                visibility = if (compact) android.view.View.GONE else android.view.View.VISIBLE
            }
            root.findViewById<TextView>(R.id.hourly_forecast_next).apply {
                setTextColor(colors.secondary)
                visibility = if (compact) android.view.View.GONE else android.view.View.VISIBLE
            }
            timeIds.forEachIndexed { index, id ->
                val item = sample[index]
                root.findViewById<TextView>(id).apply {
                    text = if (compact && index >= 3) "" else item.first
                    setTextColor(colors.secondary)
                }
            }
            iconIds.forEachIndexed { index, id ->
                val item = sample[index]
                root.findViewById<TextView>(id).apply {
                    text = if (compact && index >= 3) "" else item.second
                    setTextColor(colors.foreground)
                }
            }
            temperatureIds.forEachIndexed { index, id ->
                val item = sample[index]
                root.findViewById<TextView>(id).apply {
                    text = if (compact && index >= 3) "" else {
                        context.getString(R.string.weather_temperature_celsius, item.third)
                    }
                    setTextColor(colors.foreground)
                }
            }
            val forecastItems =
                root.findViewById<android.widget.LinearLayout>(R.id.hourly_forecast_items)
            for (index in 0 until forecastItems.childCount) {
                forecastItems.getChildAt(index).visibility =
                    if (compact && index >= 3) android.view.View.GONE else android.view.View.VISIBLE
            }
        }
    )
}

@Composable
private fun WeatherPreview(isDark: Boolean, forecast: Boolean, compact: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = widgetColorsForTheme(isDark)
    val layoutId = if (forecast) {
        R.layout.widget_three_day_weather
    } else {
        R.layout.widget_current_weather
    }
    val width = when {
        compact -> 132.dp
        forecast -> 300.dp
        else -> 220.dp
    }
    val height = if (forecast && !compact) 150.dp else if (compact) 132.dp else 220.dp
    val dayLabelIds = listOf(
        R.id.weather_day_1, R.id.weather_day_2, R.id.weather_day_3,
        R.id.weather_day_4, R.id.weather_day_5, R.id.weather_day_6,
        R.id.weather_day_7
    )
    val dayTemperatureIds = listOf(
        R.id.weather_day_temp_1, R.id.weather_day_temp_2, R.id.weather_day_temp_3,
        R.id.weather_day_temp_4, R.id.weather_day_temp_5, R.id.weather_day_temp_6,
        R.id.weather_day_temp_7
    )
    val highs = listOf(20, 19, 17, 18, 20, 22, 21)
    val lows = listOf(12, 11, 10, 11, 12, 14, 13)

    key(layoutId) {
        AndroidView(
            modifier = Modifier.size(width, height),
            factory = { viewContext ->
                LayoutInflater.from(viewContext).inflate(layoutId, null, false)
            },
            update = { root ->
                root.setBackgroundResource(colors.backgroundDrawable)
                root.findViewById<TextView>(R.id.weather_location).apply {
                    text = "Helsinki"
                    setTextColor(colors.foreground)
                }
                root.findViewById<TextView>(R.id.weather_icon).apply {
                    text = "☀"
                    setTextColor(colors.foreground)
                }
                root.findViewById<TextView>(R.id.weather_temperature).apply {
                    text = context.getString(R.string.weather_temperature_celsius, 18)
                    setTextColor(colors.foreground)
                }
                root.findViewById<TextView>(R.id.weather_condition).apply {
                    text = context.getString(R.string.weather_clear_sky)
                    setTextColor(colors.accent)
                }
                if (forecast) {
                    val today = Calendar.getInstance()
                    dayLabelIds.forEachIndexed { index, id ->
                        val day = (today.clone() as Calendar).apply {
                            add(Calendar.DAY_OF_YEAR, index)
                        }
                        root.findViewById<TextView>(id).apply {
                            text = if (index == 0) {
                                context.getString(R.string.weather_today)
                            } else {
                                SimpleDateFormat("EEE", Locale.getDefault()).format(day.time)
                            }
                            setTextColor(colors.secondary)
                        }
                    }
                    dayTemperatureIds.forEachIndexed { index, id ->
                        root.findViewById<TextView>(id).apply {
                            text = context.getString(
                                R.string.weather_daily_temperature,
                                highs[index],
                                lows[index]
                            )
                            setTextColor(colors.foreground)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun DateWeekPreview(modifier: Modifier = Modifier, isDark: Boolean) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            android.view.LayoutInflater.from(context)
                .inflate(R.layout.widget_date_week, null, false)
        },
        update = { root ->
            val now = Date()
            val calendar = Calendar.getInstance().apply { time = now }
            val colors = widgetColorsForTheme(isDark)
            root.setBackgroundResource(colors.backgroundDrawable)
            root.findViewById<android.widget.TextView>(R.id.date_week_day_number).apply {
                setTextColor(colors.foreground)
                text = calendar.get(Calendar.DAY_OF_MONTH).toString()
            }
            root.findViewById<android.widget.TextView>(R.id.date_week_weekday).apply {
                setTextColor(colors.accent)
                text = SimpleDateFormat("EEE", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            }
            root.findViewById<android.widget.TextView>(R.id.date_week_month_year).apply {
                setTextColor(colors.foreground)
                text = SimpleDateFormat("MMM yyyy", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            }
            root.findViewById<android.widget.TextView>(R.id.date_week_week_number).apply {
                setBackgroundResource(colors.todayDrawable)
                setTextColor(colors.todayForeground)
                text = root.context.getString(
                    R.string.widget_week_number,
                    calendar.get(Calendar.WEEK_OF_YEAR)
                )
            }
        }
    )
}

@Composable
private fun MiniClockPreview(use24Hour: Boolean, compact: Boolean, isDark: Boolean) {
    AndroidView(
        modifier = Modifier.size(if (compact) 132.dp else 220.dp),
        factory = { context ->
            android.view.LayoutInflater.from(context)
                .inflate(R.layout.widget_mini_clock, null, false)
        },
        update = { root ->
            val now = Date()
            val colors = widgetColorsForTheme(isDark)
            root.setBackgroundResource(colors.backgroundDrawable)
            val clock = root.findViewById<android.widget.TextClock>(R.id.mini_clock_time)
            clock.setTextColor(colors.foreground)
            clock.format12Hour = if (use24Hour) "HH:mm" else "h:mm"
            clock.format24Hour = if (use24Hour) "HH:mm" else "h:mm"
            if (compact) clock.textSize = 28f
            root.findViewById<android.widget.TextView>(R.id.mini_clock_am_pm).apply {
                setTextColor(colors.accent)
                text = SimpleDateFormat("a", Locale.getDefault()).format(now)
                if (compact) textSize = 9f
                visibility = if (use24Hour) android.view.View.GONE else android.view.View.VISIBLE
            }
            root.findViewById<android.widget.TextView>(R.id.mini_clock_date).apply {
                setTextColor(colors.secondary)
                text =
                SimpleDateFormat("EEEE  •  dd MMM", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            }
            if (compact) {
                val padding = (8 * root.resources.displayMetrics.density).toInt()
                root.setPadding(padding, padding, padding, padding)
            }
        }
    )
}

@Composable
private fun AnalogClockPreview(
    layoutId: Int,
    size: androidx.compose.ui.unit.Dp = 180.dp,
    compact: Boolean,
    isDark: Boolean = true
) {
    val numeralLabels = when (layoutId) {
        R.layout.widget_analog_clock_english,
        R.layout.widget_analog_clock_english_light -> listOf(
            "12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"
        )
        R.layout.widget_analog_clock_roman,
        R.layout.widget_analog_clock_roman_light -> listOf(
            "XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"
        )
        else -> emptyList()
    }
    BoxWithConstraints(
        if (compact) Modifier.fillMaxWidth() else Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        key(layoutId) {
            AndroidView(
                modifier = Modifier.size(size),
                factory = { context ->
                    android.view.LayoutInflater.from(context).inflate(layoutId, null, false)
                },
                update = { root ->
                    if (layoutId != R.layout.widget_analog_clock &&
                        layoutId != R.layout.widget_analog_clock_light
                    ) {
                        val foreground = widgetColorsForTheme(isDark).foreground
                        listOf(
                            R.id.analog_number_1, R.id.analog_number_2, R.id.analog_number_3,
                            R.id.analog_number_4, R.id.analog_number_5, R.id.analog_number_6,
                            R.id.analog_number_7, R.id.analog_number_8, R.id.analog_number_9,
                            R.id.analog_number_10, R.id.analog_number_11, R.id.analog_number_12
                        ).forEach { id ->
                            root.findViewById<android.widget.TextView>(id).apply {
                                setTextColor(foreground)
                                if (!compact) visibility = android.view.View.GONE
                            }
                        }
                    }
                }
            )
        }
        if (!compact && numeralLabels.isNotEmpty()) {
            val colors = widgetColorsForTheme(isDark)
            val numeralRadius = maxWidth * 0.33f
            numeralLabels.forEachIndexed { index, label ->
                val angle = (index * 30 - 90) * PI / 180
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(
                            x = numeralRadius * cos(angle).toFloat(),
                            y = numeralRadius * sin(angle).toFloat()
                        )
                        .size(28.dp, 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = androidx.compose.ui.graphics.Color(colors.foreground),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (layoutId == R.layout.widget_analog_clock_roman ||
                            layoutId == R.layout.widget_analog_clock_roman_light
                        ) 11.sp else 12.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    isDark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    defaultWeatherLocation: WeatherLocation?,
    onDefaultWeatherLocationChange: (WeatherLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    var showWeatherLocationPicker by remember { mutableStateOf(false) }
    var showInstalledWidgets by remember { mutableStateOf(false) }
    var selectedInstalledWidgetId by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = showWeatherLocationPicker || showInstalledWidgets) {
        if (showWeatherLocationPicker) {
            showWeatherLocationPicker = false
        } else if (selectedInstalledWidgetId != null) {
            selectedInstalledWidgetId = null
        } else {
            showInstalledWidgets = false
        }
    }

    val settingsPage = when {
        showInstalledWidgets && selectedInstalledWidgetId != null -> 3
        showInstalledWidgets -> 2
        showWeatherLocationPicker -> 1
        else -> 0
    }
    AnimatedContent(
        targetState = settingsPage,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            val opening = targetState > initialState
            (fadeIn(tween(220)) + slideInHorizontally(tween(280)) {
                if (opening) it / 10 else -it / 10
            }) togetherWith
                (fadeOut(tween(120)) + slideOutHorizontally(tween(220)) {
                    if (opening) -it / 10 else it / 10
                })
        },
        label = "settings_page_transition"
    ) { page ->
    if (page == 2 || page == 3) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val installedWidgets = remember(showInstalledWidgets) {
            installedWidgetConfigurations(context)
        }
        val selectedConfiguration = selectedInstalledWidgetId?.let { widgetId ->
            installedWidgets.firstOrNull { it.widgetId == widgetId }
        }
        if (selectedConfiguration != null) {
            InstalledWidgetDetailScreen(
                configuration = selectedConfiguration,
                onBack = { selectedInstalledWidgetId = null },
                modifier = modifier.fillMaxSize()
            )
        } else {
            InstalledWidgetListScreen(
                configurations = installedWidgets,
                onBack = { showInstalledWidgets = false },
                onWidgetSelected = { selectedInstalledWidgetId = it.widgetId },
                modifier = modifier.fillMaxSize()
            )
        }
    } else if (page == 1) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showWeatherLocationPicker = false }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                    Text(
                        stringResource(R.string.weather_default_location_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    stringResource(R.string.weather_default_location_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                WeatherCityPicker(
                    selectedLocation = defaultWeatherLocation,
                    onLocationSelected = {
                        onDefaultWeatherLocationChange(it)
                        showWeatherLocationPicker = false
                    },
                    showPrompt = false
                )
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    stringResource(R.string.section_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 18.dp)
                ) {
                    SettingToggle(
                        title = stringResource(R.string.dark_theme_title),
                        checked = isDark,
                        onCheckedChange = onDarkChange
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingToggle(
                        title = stringResource(R.string.dynamic_color_title),
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { showInstalledWidgets = true }
                            .heightIn(min = 56.dp)
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.installed_widgets_title),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            stringResource(R.string.installed_widgets_description)
                                .substringBefore("."),
                            modifier = Modifier.widthIn(max = 120.dp).padding(start = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { showWeatherLocationPicker = true }
                            .heightIn(min = 56.dp)
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.weather_default_location_title),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            defaultWeatherLocation?.name
                                ?: stringResource(R.string.weather_location_not_set),
                            modifier = Modifier.widthIn(max = 120.dp).padding(start = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }
@Composable
private fun InstalledWidgetListScreen(
    configurations: List<InstalledWidgetConfiguration>,
    onBack: () -> Unit,
    onWidgetSelected: (InstalledWidgetConfiguration) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back)
                )
            }
            Text(
                stringResource(R.string.installed_widgets_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (configurations.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().height(180.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.installed_widgets_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 18.dp)
            ) {
                configurations.forEachIndexed { index, configuration ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { onWidgetSelected(configuration) }
                            .heightIn(min = 64.dp)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(configuration.titleRes),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(
                                    R.string.widget_instance_number,
                                    configuration.widgetId
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            ">",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (index != configurations.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledWidgetDetailScreen(
    configuration: InstalledWidgetConfiguration,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var darkTheme by remember(configuration.widgetId) {
        mutableStateOf(widgetColors(context, configuration.widgetId).isDarkTheme)
    }
    var use24Hour by remember(configuration.widgetId) {
        mutableStateOf(widgetUses24Hour(context, configuration.widgetId))
    }
    var showLocationPicker by remember { mutableStateOf(false) }
    BackHandler(enabled = showLocationPicker) { showLocationPicker = false }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (showLocationPicker) showLocationPicker = false else onBack()
            }) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back)
                )
            }
            Text(
                stringResource(configuration.titleRes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    animateColorAsState(
                        targetValue = if (darkTheme) {
                            Color(widgetColorsForTheme(true).background)
                        } else {
                            Color(widgetColorsForTheme(false).background)
                        },
                        animationSpec = tween(durationMillis = 220),
                        label = "installed_widget_preview_background"
                    ).value
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = darkTheme to use24Hour,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "installed_widget_theme_format_preview"
            ) { previewState ->
                WidgetPreview(
                    configuration.galleryWidget,
                    previewState.second,
                    null,
                    previewState.first,
                    compact = false
                )
            }
        }

        if (showLocationPicker) {
            Text(
                stringResource(R.string.installed_widget_location_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            WeatherCityPicker(
                selectedLocation = getWeatherWidgetLocation(context, configuration.widgetId)
                    ?: getDefaultWeatherLocation(context),
                onLocationSelected = { location ->
                    saveWeatherWidgetLocation(context, configuration.widgetId, location)
                    refreshInstalledWidget(context, configuration)
                    showLocationPicker = false
                },
                showPrompt = false
            )
        } else {
            Text(
                stringResource(R.string.widget_theme),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = !darkTheme,
                    onClick = {
                        darkTheme = false
                        saveWidgetTheme(context, configuration.widgetId, false)
                        refreshInstalledWidget(context, configuration)
                    },
                    label = { Text(stringResource(R.string.theme_light)) }
                )
                FilterChip(
                    selected = darkTheme,
                    onClick = {
                        darkTheme = true
                        saveWidgetTheme(context, configuration.widgetId, true)
                        refreshInstalledWidget(context, configuration)
                    },
                    label = { Text(stringResource(R.string.theme_dark)) }
                )
            }

            if (configuration.supportsTimeFormat) {
                Text(
                    stringResource(R.string.time_format),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(
                        selected = !use24Hour,
                        onClick = {
                            use24Hour = false
                            saveWidgetTimeFormat(context, configuration.widgetId, false)
                            refreshInstalledWidget(context, configuration)
                        },
                        label = { Text(stringResource(R.string.time_format_12_hour)) }
                    )
                    FilterChip(
                        selected = use24Hour,
                        onClick = {
                            use24Hour = true
                            saveWidgetTimeFormat(context, configuration.widgetId, true)
                            refreshInstalledWidget(context, configuration)
                        },
                        label = { Text(stringResource(R.string.time_format_24_hour)) }
                    )
                }
            }

            if (configuration.supportsLocation) {
                Text(
                    stringResource(R.string.installed_widget_location_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val location = getWeatherWidgetLocation(context, configuration.widgetId)
                    ?: getDefaultWeatherLocation(context)
                Button(
                    onClick = { showLocationPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(location?.name ?: stringResource(R.string.weather_location_not_set))
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun ClockCalendarPreview(
    use24Hour: Boolean = false,
    alarmTime: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
            factory = { context ->
                android.view.LayoutInflater.from(context)
                    .inflate(R.layout.widget_clock_calendar, null, false)
            },
            update = { root ->
                val context = root.context
                fun dp(value: Float) = (value * context.resources.displayMetrics.density + 0.5f).toInt()
                val now = Date()
                val calendar = Calendar.getInstance().apply { time = now }
                val colors = widgetColorsForTheme(isDark)
                root.setBackgroundResource(colors.backgroundDrawable)
                root.findViewById<android.widget.LinearLayout>(R.id.widget_alarm_group)
                    .setBackgroundResource(colors.pillDrawable)
                root.findViewById<android.widget.TextView>(R.id.widget_divider)
                    .setBackgroundColor(colors.divider)
                root.findViewById<android.widget.LinearLayout>(R.id.widget_date_divider)
                    .setBackgroundColor(colors.divider)
                root.setPadding(
                    dp(12f),
                    dp(4f),
                    dp(12f),
                    dp(4f)
                )

                val clock = root.findViewById<android.widget.TextClock>(R.id.widget_clock)
                clock.format12Hour = if (use24Hour) "HH:mm" else "h:mm"
                clock.format24Hour = if (use24Hour) "HH:mm" else "h:mm"
                clock.textSize = 40f
                clock.setTextColor(colors.foreground)
                root.findViewById<android.widget.TextView>(R.id.widget_am_pm).apply {
                    text = SimpleDateFormat("a", Locale.getDefault()).format(now)
                    setTextColor(colors.accent)
                    textSize = 13f
                    visibility = if (use24Hour) android.view.View.GONE else android.view.View.VISIBLE
                }

                root.findViewById<android.widget.TextView>(R.id.widget_date).apply {
                    text = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(now)
                    setTextColor(colors.foreground)
                    textSize = 13f
                }
                root.findViewById<android.widget.TextView>(R.id.widget_weekday).apply {
                    text = SimpleDateFormat("EEE", Locale.getDefault())
                        .format(now).uppercase(Locale.getDefault())
                    setTextColor(colors.accent)
                    textSize = 13f
                }
                root.findViewById<android.widget.TextView>(R.id.widget_alarm).apply {
                    if (alarmTime != null) text = alarmTime
                    setTextColor(colors.foreground)
                    textSize = 10f
                }
                root.findViewById<android.widget.LinearLayout>(R.id.widget_alarm_group).apply {
                    visibility = if (alarmTime == null) android.view.View.GONE else android.view.View.VISIBLE
                    setPadding(dp(10f), 0, dp(10f), 0)
                    layoutParams = layoutParams.apply { height = dp(28f) }
                }

                listOf(
                    R.id.widget_header_sun, R.id.widget_header_mon, R.id.widget_header_tue,
                    R.id.widget_header_wed, R.id.widget_header_thu, R.id.widget_header_fri,
                    R.id.widget_header_sat
                ).forEach { headerId ->
                    root.findViewById<android.widget.TextView>(headerId).apply {
                        textSize = 9f
                        setTextColor(colors.secondary)
                    }
                }

                val firstDay = calendar.clone() as Calendar
                firstDay.set(Calendar.DAY_OF_MONTH, 1)
                val offset = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
                val monthLength = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                val today = calendar.get(Calendar.DAY_OF_MONTH)
                val rows = root.findViewById<android.widget.LinearLayout>(R.id.widget_calendar_rows)
                rows.removeAllViews()
                val inflater = android.view.LayoutInflater.from(context)
                val weekCount = ((offset + monthLength + 6) / 7).coerceIn(4, 6)
                val weekHeight = dp(ClockCalendarWidgetProvider.compactWeekHeight(weekCount))
                for (week in 0 until weekCount) {
                    val row = inflater.inflate(R.layout.widget_calendar_week, rows, false) as android.widget.LinearLayout
                    row.layoutParams = row.layoutParams.apply { height = weekHeight }
                    for (column in 0 until 7) {
                        val day = week * 7 + column - offset + 1
                        val cell = inflater.inflate(R.layout.widget_calendar_day, row, false)
                        cell.layoutParams = cell.layoutParams.apply { height = weekHeight }
                        val dayText = cell.findViewById<android.widget.TextView>(R.id.widget_day)
                        dayText.layoutParams = dayText.layoutParams.apply { height = weekHeight }
                        if (day in 1..monthLength) {
                            dayText.text = day.toString()
                            if (day == today) {
                                dayText.setTextColor(colors.todayForeground)
                                dayText.setBackgroundResource(colors.todayDrawable)
                            } else {
                                dayText.setTextColor(colors.secondary)
                            }
                        }
                        row.addView(cell)
                    }
                    rows.addView(row)
                }
            }
    )
}

@Composable
private fun MiniCalendarPreview(modifier: Modifier = Modifier, isDark: Boolean) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            android.view.LayoutInflater.from(context)
                .inflate(R.layout.widget_mini_calendar, null, false)
        },
        update = { root ->
            val context = root.context
            val colors = widgetColorsForTheme(isDark)
            root.setBackgroundResource(colors.backgroundDrawable)
            val now = Date()
            val calendar = Calendar.getInstance().apply { time = now }
            root.findViewById<android.widget.TextView>(R.id.mini_calendar_month).apply {
                setTextColor(colors.foreground)
                text =
                SimpleDateFormat("dd-MM-yyyy EEE", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            }
            listOf(
                R.id.mini_calendar_header_sun, R.id.mini_calendar_header_mon,
                R.id.mini_calendar_header_tue, R.id.mini_calendar_header_wed,
                R.id.mini_calendar_header_thu, R.id.mini_calendar_header_fri,
                R.id.mini_calendar_header_sat
            ).forEach { root.findViewById<android.widget.TextView>(it).setTextColor(colors.secondary) }

            val firstDay = calendar.clone() as Calendar
            firstDay.set(Calendar.DAY_OF_MONTH, 1)
            val offset = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            val monthLength = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = calendar.get(Calendar.DAY_OF_MONTH)
            val weekCount = ((offset + monthLength + 6) / 7).coerceIn(4, 6)
            val rows = root.findViewById<android.widget.LinearLayout>(R.id.mini_calendar_rows)
            rows.removeAllViews()
            val inflater = android.view.LayoutInflater.from(context)
            for (week in 0 until weekCount) {
                val row = inflater.inflate(
                    R.layout.widget_mini_calendar_week,
                    rows,
                    false
                ) as android.widget.LinearLayout
                for (column in 0..6) {
                    val day = week * 7 + column - offset + 1
                    val cell = inflater.inflate(
                        R.layout.widget_mini_calendar_day,
                        row,
                        false
                    )
                    val dayText = cell.findViewById<android.widget.TextView>(R.id.mini_calendar_day)
                    if (day in 1..monthLength) {
                        dayText.text = day.toString()
                        if (day == today) {
                            dayText.setTextColor(colors.todayForeground)
                            dayText.setBackgroundResource(colors.todayDrawable)
                        } else {
                            dayText.setTextColor(colors.secondary)
                        }
                    }
                    row.addView(cell)
                }
                rows.addView(row)
            }
        }
    )
}
