package com.example.expressivewidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.expressivewidgets.ui.theme.ExpressiveWidgetsTheme
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Section(val title: String, val icon: Int) {
    Clock("Clock", R.drawable.ic_clock), Settings("Settings", R.drawable.ic_settings)
}

private enum class GalleryWidget(val title: String, val addLabel: Int) {
    ClockCalendar("Clock & Calendar", R.string.add_clock_calendar_widget),
    Calendar("Calendar", R.string.add_mini_calendar_widget),
    Clock("Clock", R.string.add_mini_clock_widget),
    AnalogClock("Analog Clock", R.string.add_analog_clock_widget),
    EnglishClock("English Number Clock", R.string.add_analog_clock_english_widget),
    RomanClock("Roman Numeral Clock", R.string.add_analog_clock_roman_widget)
}

class MainActivity : ComponentActivity() {
    private var previewAlarmTime by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = getSharedPreferences("gallery_preferences", MODE_PRIVATE)
        setContent {
            var isDark by remember { mutableStateOf(preferences.getBoolean("dark_theme", false)) }
            var dynamicColor by remember { mutableStateOf(preferences.getBoolean("dynamic_color", true)) }
            var use24Hour by remember { mutableStateOf(preferences.getBoolean("24_hour_time", false)) }
            ExpressiveWidgetsTheme(darkTheme = isDark, dynamicColor = dynamicColor) {
                WidgetGalleryApp(
                    previewAlarmTime = previewAlarmTime,
                    onAddWidget = {
                        requestWidgetPin(ClockCalendarWidgetProvider::class.java)
                    },
                    onAddCalendarWidget = {
                        requestWidgetPin(MiniCalendarWidgetProvider::class.java)
                    },
                    onAddClockWidget = {
                        requestWidgetPin(MiniClockWidgetProvider::class.java)
                    },
                    onAddAnalogClockWidget = {
                        requestWidgetPin(AnalogClockWidgetProvider::class.java)
                    },
                    onAddEnglishAnalogClockWidget = {
                        requestWidgetPin(EnglishAnalogClockWidgetProvider::class.java)
                    },
                    onAddRomanAnalogClockWidget = {
                        requestWidgetPin(RomanAnalogClockWidgetProvider::class.java)
                    },
                    isDark = isDark,
                    onDarkChange = {
                        isDark = it
                        preferences.edit().putBoolean("dark_theme", it).apply()
                    },
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = {
                        dynamicColor = it
                        preferences.edit().putBoolean("dynamic_color", it).apply()
                    },
                    use24Hour = use24Hour,
                    onTimeFormatChange = {
                        use24Hour = it
                        preferences.edit().putBoolean("24_hour_time", it).apply()
                        updatePreviewAlarm(it)
                        val manager = AppWidgetManager.getInstance(this)
                        manager.getAppWidgetIds(ComponentName(this, ClockCalendarWidgetProvider::class.java))
                            .forEach { id -> ClockCalendarWidgetProvider.updateWidget(this, manager, id) }
                        manager.getAppWidgetIds(ComponentName(this, MiniClockWidgetProvider::class.java))
                            .forEach { id -> MiniClockWidgetProvider.updateWidget(this, manager, id) }
                    }
                )
            }
        }

    }

    override fun onResume() {
        super.onResume()
        val preferences = getSharedPreferences("gallery_preferences", MODE_PRIVATE)
        updatePreviewAlarm(preferences.getBoolean("24_hour_time", false))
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
    }

    private fun updatePreviewAlarm(use24Hour: Boolean) {
        previewAlarmTime = ClockCalendarWidgetProvider.nextAlarmTime(this, use24Hour)
    }

    private fun requestWidgetPin(provider: Class<out android.appwidget.AppWidgetProvider>) {
        val manager = AppWidgetManager.getInstance(this)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, provider), null, null)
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
    previewAlarmTime: String?,
    onAddWidget: () -> Unit,
    onAddCalendarWidget: () -> Unit,
    onAddClockWidget: () -> Unit,
    onAddAnalogClockWidget: () -> Unit,
    onAddEnglishAnalogClockWidget: () -> Unit,
    onAddRomanAnalogClockWidget: () -> Unit,
    isDark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    use24Hour: Boolean,
    onTimeFormatChange: (Boolean) -> Unit
) {
    var section by remember { mutableStateOf(Section.Clock) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Section.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = section == destination,
                        onClick = { section = destination },
                        icon = {
                            Icon(
                                painter = painterResource(destination.icon),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        label = { Text(destination.title, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        when (section) {
            Section.Clock -> ClockScreen(
                use24Hour = use24Hour,
                alarmTime = previewAlarmTime,
                onAddWidget = onAddWidget,
                onAddCalendarWidget = onAddCalendarWidget,
                onAddClockWidget = onAddClockWidget,
                onAddAnalogClockWidget = onAddAnalogClockWidget,
                onAddEnglishAnalogClockWidget = onAddEnglishAnalogClockWidget,
                onAddRomanAnalogClockWidget = onAddRomanAnalogClockWidget,
                modifier = Modifier.padding(padding)
            )
            Section.Settings -> SettingsScreen(
                isDark = isDark,
                onDarkChange = onDarkChange,
                dynamicColor = dynamicColor,
                onDynamicColorChange = onDynamicColorChange,
                use24Hour = use24Hour,
                onTimeFormatChange = onTimeFormatChange,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun ClockScreen(
    use24Hour: Boolean,
    alarmTime: String?,
    onAddWidget: () -> Unit,
    onAddCalendarWidget: () -> Unit,
    onAddClockWidget: () -> Unit,
    onAddAnalogClockWidget: () -> Unit,
    onAddEnglishAnalogClockWidget: () -> Unit,
    onAddRomanAnalogClockWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWidget by remember { mutableStateOf<GalleryWidget?>(null) }
    BackHandler(enabled = selectedWidget != null) { selectedWidget = null }

    val addSelectedWidget: (GalleryWidget) -> Unit = { widget ->
        when (widget) {
            GalleryWidget.ClockCalendar -> onAddWidget()
            GalleryWidget.Calendar -> onAddCalendarWidget()
            GalleryWidget.Clock -> onAddClockWidget()
            GalleryWidget.AnalogClock -> onAddAnalogClockWidget()
            GalleryWidget.EnglishClock -> onAddEnglishAnalogClockWidget()
            GalleryWidget.RomanClock -> onAddRomanAnalogClockWidget()
        }
    }

    val currentWidget = selectedWidget
    if (currentWidget == null) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GalleryWidget.entries.forEach { widget ->
                item {
                    WidgetGalleryCard(
                        title = widget.title,
                        onClick = { selectedWidget = widget }
                    ) {
                        WidgetPreview(widget, use24Hour, alarmTime, compact = true)
                    }
                }
            }
        }
    } else {
        WidgetDetailsScreen(
            widget = currentWidget,
            use24Hour = use24Hour,
            alarmTime = alarmTime,
            onBack = { selectedWidget = null },
            onAdd = { addSelectedWidget(currentWidget) },
            modifier = modifier
        )
    }
}

@Composable
private fun WidgetGalleryCard(
    title: String,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
        Box(
            Modifier.fillMaxWidth().height(132.dp),
            contentAlignment = Alignment.Center
        ) {
            preview()
        }
    }
}

@Composable
private fun WidgetDetailsScreen(
    widget: GalleryWidget,
    use24Hour: Boolean,
    alarmTime: String?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
            Text("‹  Gallery")
        }
        Text(
            widget.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            WidgetPreview(widget, use24Hour, alarmTime, compact = false)
        }
        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(stringResource(widget.addLabel))
        }
    }
}

@Composable
private fun WidgetPreview(
    widget: GalleryWidget,
    use24Hour: Boolean,
    alarmTime: String?,
    compact: Boolean
) {
    when (widget) {
        GalleryWidget.ClockCalendar -> ClockCalendarPreview(
            use24Hour = use24Hour,
            alarmTime = alarmTime,
            modifier = Modifier.fillMaxWidth().aspectRatio(250f / 110f)
        )
        GalleryWidget.Calendar -> MiniCalendarPreview(
            Modifier.size(if (compact) 132.dp else 220.dp)
        )
        GalleryWidget.Clock -> MiniClockPreview(use24Hour, compact)
        GalleryWidget.AnalogClock -> AnalogClockPreview(
            R.layout.widget_analog_clock,
            if (compact) 132.dp else 220.dp
        )
        GalleryWidget.EnglishClock -> AnalogClockPreview(
            R.layout.widget_analog_clock_english,
            if (compact) 132.dp else 220.dp
        )
        GalleryWidget.RomanClock -> AnalogClockPreview(
            R.layout.widget_analog_clock_roman,
            if (compact) 132.dp else 220.dp
        )
    }
}

@Composable
private fun MiniClockPreview(use24Hour: Boolean, compact: Boolean) {
    AndroidView(
        modifier = Modifier.size(if (compact) 132.dp else 220.dp),
        factory = { context ->
            android.view.LayoutInflater.from(context)
                .inflate(R.layout.widget_mini_clock, null, false)
        },
        update = { root ->
            val now = Date()
            val clock = root.findViewById<android.widget.TextClock>(R.id.mini_clock_time)
            clock.format12Hour = if (use24Hour) "HH:mm" else "h:mm"
            clock.format24Hour = if (use24Hour) "HH:mm" else "h:mm"
            if (compact) clock.textSize = 28f
            root.findViewById<android.widget.TextView>(R.id.mini_clock_am_pm).apply {
                text = SimpleDateFormat("a", Locale.getDefault()).format(now)
                if (compact) textSize = 9f
                visibility = if (use24Hour) android.view.View.GONE else android.view.View.VISIBLE
            }
            root.findViewById<android.widget.TextView>(R.id.mini_clock_date).text =
                SimpleDateFormat("EEEE  •  dd MMM", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())
            if (compact) {
                val padding = (8 * root.resources.displayMetrics.density).toInt()
                root.setPadding(padding, padding, padding, padding)
            }
        }
    )
}

@Composable
private fun AnalogClockPreview(layoutId: Int, size: androidx.compose.ui.unit.Dp = 180.dp) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.size(size),
            factory = { context ->
                android.view.LayoutInflater.from(context).inflate(layoutId, null, false)
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    isDark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    use24Hour: Boolean,
    onTimeFormatChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(24.dp),     verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 18.dp)
        ) {
            SettingToggle("Dark theme", isDark, onDarkChange)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingToggle("Dynamic color", dynamicColor, onDynamicColorChange)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingToggle("24-hour time", use24Hour, onTimeFormatChange)
        }
    }
}

@Composable
private fun SettingToggle(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ClockCalendarPreview(
    use24Hour: Boolean = false,
    alarmTime: String?,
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
                val accent = android.graphics.Color.rgb(184, 167, 255)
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
                root.findViewById<android.widget.TextView>(R.id.widget_am_pm).apply {
                    text = SimpleDateFormat("a", Locale.getDefault()).format(now)
                    setTextColor(accent)
                    textSize = 13f
                    visibility = if (use24Hour) android.view.View.GONE else android.view.View.VISIBLE
                }

                root.findViewById<android.widget.TextView>(R.id.widget_date).apply {
                    text = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(now)
                    textSize = 13f
                }
                root.findViewById<android.widget.TextView>(R.id.widget_weekday).apply {
                    text = SimpleDateFormat("EEE", Locale.getDefault())
                        .format(now).uppercase(Locale.getDefault())
                    setTextColor(accent)
                    textSize = 13f
                }
                root.findViewById<android.widget.TextView>(R.id.widget_alarm).apply {
                    if (alarmTime != null) text = alarmTime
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
                    root.findViewById<android.widget.TextView>(headerId).textSize = 9f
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
                                dayText.setTextColor(android.graphics.Color.rgb(35, 33, 45))
                                dayText.setBackgroundResource(R.drawable.widget_today)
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
private fun MiniCalendarPreview(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            android.view.LayoutInflater.from(context)
                .inflate(R.layout.widget_mini_calendar, null, false)
        },
        update = { root ->
            val context = root.context
            val now = Date()
            val calendar = Calendar.getInstance().apply { time = now }
            root.findViewById<android.widget.TextView>(R.id.mini_calendar_month).text =
                SimpleDateFormat("dd-MM-yyyy EEE", Locale.getDefault())
                    .format(now)
                    .uppercase(Locale.getDefault())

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
                            dayText.setTextColor(android.graphics.Color.rgb(35, 33, 45))
                            dayText.setBackgroundResource(R.drawable.widget_today)
                        }
                    }
                    row.addView(cell)
                }
                rows.addView(row)
            }
        }
    )
}
