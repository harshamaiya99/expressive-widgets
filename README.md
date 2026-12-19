# Expressive Widgets

Expressive Widgets is an Android home-screen widget gallery built with Kotlin, Jetpack Compose, and Android `RemoteViews`. Browse clock and calendar widget previews, choose a light or dark appearance for each widget, and request that the launcher pin it to the home screen.

## Features

- **Clock & Calendar**: a resizable digital clock with the next alarm when available and a compact or tall monthly calendar.
- **Calendar**: a standalone monthly calendar with the current day highlighted.
- **Date & Week**: the current date, weekday, and week number.
- **Clock**: a digital clock with date and optional AM/PM indicator.
- **Analog clocks**: standard, English numeral, and Roman numeral analog faces.
- **Weather**: current conditions, a 7-day forecast, and a 24-hour hourly forecast with paging controls.
- **Weather details**: Sun & UV, Sunrise & Sunset, and Air Quality widgets.
- **Location search**: weather widgets use locations searched through Open-Meteo.
- **Per-widget appearance**: each widget can use a Light or Dark theme independently of the app theme.
- **App settings**: app appearance, optional system dynamic colors, and per-clock 12/24-hour formatting.
- **Launcher feedback**: the app confirms pinning only after the launcher callback reports success.

The weather and auxiliary weather providers refresh data from Open-Meteo. An internet connection is required for place search and updates.

## Requirements

- Android Studio with Android Gradle Plugin **9.5.3** support.
- Android SDK platform **37** (compile SDK); the app supports Android **10 / API 29** and later.
- JDK 11-compatible source/target compilation. Use the JDK bundled with Android Studio for Gradle.
- A launcher that supports pinned widgets to add widgets directly from the app. If it does not, use the launcher's widget picker.

The Gradle wrapper is configured for Gradle 9.6.0. This checkout uses a local wrapper distribution in `gradle/wrapper/gradle-wrapper.properties`; on another machine, change the distribution URL to the Gradle 9.6.0 release or provide the same archive locally.

## Build and test

From the repository root on Windows:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

The instrumentation test task requires a connected Android device or running emulator. To install a debug build on a connected device:

```powershell
.\gradlew.bat :app:installDebug
```

Open the project in Android Studio to run it from the IDE. Debug APK output is under `app/build/outputs/apk/debug/`.

## Using the app

1. Open **Gallery** and select a widget card to view its details and larger preview.
2. Select **Light** or **Dark** under **Widget theme**.
3. For a weather widget, search for and select a city.
4. Tap **Add Widget** and accept the launcher's confirmation prompt.
5. The app shows a confirmation and returns to the home screen only when the launcher reports that the widget was pinned.
6. Change app-level appearance and time format in **Settings**. Existing widget theme choices and clock formats are per-widget and are not changed when the app theme or Settings format changes.

Some launchers do not support direct widget pinning. In that case the app explains that the widget must be added from the launcher widget picker.

## Project layout

```text
app/
  src/main/
    java/com/example/expressivewidgets/
      MainActivity.kt                 Compose gallery, details, previews, and settings
      WidgetColors.kt                 Theme palette and per-widget theme persistence
      WidgetTimeFormat.kt             Per-widget clock time-format persistence
      WidgetAddedActivity.kt          Pin-success feedback and home-screen handoff
      ClockCalendarWidgetProvider.kt  Clock/calendar RemoteViews rendering
      MiniCalendarWidgetProvider.kt   Standalone calendar widget rendering
      MiniClockWidgetProvider.kt      Digital clock widget rendering
      DateWeekWidgetProvider.kt       Date and week-number rendering
      AnalogClockWidgetProvider.kt    Shared analog widget providers and rendering
      WeatherWidgets.kt               Weather models, APIs, state, and providers
      ui/theme/                       Compose Material theme
    res/
      layout/                         Widget and calendar-cell layouts
      drawable/                       Widget surfaces, highlights, and clock artwork
      xml/                            App-widget provider metadata
```

The application namespace and ID are `com.example.expressivewidgets`. Widget providers are registered in `app/src/main/AndroidManifest.xml`; each provider's sizing, resize, preview, and update metadata is in its matching `*_widget_info.xml` resource.

## Widget implementation notes

- Compose renders the app gallery. Widget instances use Android `RemoteViews` and XML layouts so launchers can host them.
- `GalleryWidget` in `MainActivity.kt` maps each gallery entry to its preview and provider add callback. Keep those mappings in sync when adding a widget type.
- `WidgetColors.kt` provides shared Light and Dark palettes. Each widget instance's selection is stored using its app-widget ID.
- `WidgetTimeFormat.kt` keeps 12/24-hour formatting on clock widget instances instead of using the app theme as a shared clock setting.
- Android's pin callback reports successful addition through `WidgetAddedActivity`. Provider-specific pending theme and location preferences are consumed for the first new widget instance when its update broadcast arrives.
- Weather place search and API requests use `OpenMeteo` in `WeatherWidgets.kt`. Location and provider state are stored per widget ID; hourly forecast paging is maintained per widget.
- Clock/calendar and mini-calendar widgets regenerate their day cells when updated. The clock/calendar provider selects compact or tall rendering based on host-reported dimensions.
- Clock/calendar, digital clock, and analog clock widgets open the relevant clock app when tapped. Calendar widgets open a calendar app or calendar view when available. Weather and auxiliary widgets expose their own refresh and navigation actions where supported.
- Periodic provider refresh is configured in each widget metadata XML. Android may defer periodic updates to batch work.

## Development

- Keep Compose previews and their corresponding widget layouts visually consistent.
- Apply appearance through the shared palette and each widget's saved choice; do not make an app-level theme toggle restyle existing widgets.
- Keep Gallery card previews tied to the app theme, while detail previews and installed widget instances use the widget's own Light/Dark selection.
- When changing an XML-backed Compose preview, key `AndroidView` by the layout resource ID and update preview text colors from the selected widget theme.
- For weather changes, update the `RemoteViews` provider, XML layout, Compose detail preview, and provider metadata together.
- Keep provider-specific pending theme, time-format, and location preferences scoped to the provider and clear per-widget state on deletion.
- Preserve widget sizing and host behavior in the `*_widget_info.xml` resources. Test both a compact and a larger clock/calendar size when changing its layout.
- Use Android Studio or Gradle tasks for resource processing and builds. Avoid editing generated files under `build/`.
- Add focused unit or instrumentation coverage for new logic where practical. Run the narrowest relevant test task, then `:app:assembleDebug` for resource and compilation validation.

## License

No license file is currently included in this repository. Contact the repository owner before redistributing the project.
