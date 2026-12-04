package com.example.expressivewidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.expressivewidgets.ui.theme.ExpressiveWidgetsTheme
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Section(val title: String, val icon: Int) {
    Clock("Clock", R.drawable.ic_clock), Settings("Settings", R.drawable.ic_settings)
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
    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Clock & Calendar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        ClockCalendarPreview(
            use24Hour = use24Hour,
            alarmTime = alarmTime,
            modifier = Modifier.fillMaxWidth().aspectRatio(250f / 110f)
        )
        Button(
            onClick = onAddWidget,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("Add Clock & Calendar")
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("Calendar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        MiniCalendarPreview(
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.CenterHorizontally)
        )
        OutlinedButton(
            onClick = onAddCalendarWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(stringResource(R.string.add_mini_calendar_widget))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("Clock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        AndroidView(
            modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally),
            factory = { context ->
                android.view.LayoutInflater.from(context)
                    .inflate(R.layout.widget_mini_clock, null, false)
            },
            update = { root ->
                val now = Date()
                val clock = root.findViewById<android.widget.TextClock>(R.id.mini_clock_time)
                clock.format12Hour = if (use24Hour) "HH:mm" else "h:mm"
                clock.format24Hour = if (use24Hour) "HH:mm" else "h:mm"
                root.findViewById<android.widget.TextView>(R.id.mini_clock_am_pm).apply {
                    text = SimpleDateFormat("a", Locale.getDefault()).format(now)
                    visibility = if (use24Hour) {
                        android.view.View.GONE
                    } else {
                        android.view.View.VISIBLE
                    }
                }
                root.findViewById<android.widget.TextView>(R.id.mini_clock_date).text =
                    SimpleDateFormat("EEEE  •  dd MMM", Locale.getDefault())
                        .format(now)
                        .uppercase(Locale.getDefault())
            }
        )
        OutlinedButton(
            onClick = onAddClockWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(stringResource(R.string.add_mini_clock_widget))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("Analog Clock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        AnalogClockPreview(R.layout.widget_analog_clock)
        OutlinedButton(
            onClick = onAddAnalogClockWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(stringResource(R.string.add_analog_clock_widget))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("English Number Clock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        AnalogClockPreview(R.layout.widget_analog_clock_english)
        OutlinedButton(
            onClick = onAddEnglishAnalogClockWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(stringResource(R.string.add_analog_clock_english_widget))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Text("Roman Numeral Clock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        AnalogClockPreview(R.layout.widget_analog_clock_roman)
        OutlinedButton(
            onClick = onAddRomanAnalogClockWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(stringResource(R.string.add_analog_clock_roman_widget))
        }
    }
}

@Composable
private fun AnalogClockPreview(layoutId: Int) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.size(180.dp),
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
                    textSize = 14f
                }
                root.findViewById<android.widget.TextView>(R.id.widget_weekday).apply {
                    text = SimpleDateFormat("EEEE", Locale.getDefault())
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
