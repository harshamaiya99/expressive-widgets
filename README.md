# Expressive Widgets

Expressive Widgets is an Android home-screen widget gallery built with Kotlin, Jetpack Compose, and Android `RemoteViews`. Browse clock and calendar widget previews, choose a light or dark appearance for each widget, and request that the launcher pin it to the home screen.

## Features

- **Clock & Calendar** — digital clock, next alarm (when available), and a compact monthly calendar. The widget can be resized.
- **Calendar** — a standalone monthly calendar with today highlighted.
- **Clock** — a digital clock with date and optional AM/PM indicator.
- **Analog Clock** — a standard analog face.
- **English Number Clock** — an analog face labeled with Arabic numerals.
- **Roman Numeral Clock** — an analog face labeled with Roman numerals.
- **Per-widget theme selection** — select Light or Dark on a widget's details page before adding it. A widget keeps that choice independently of the app theme.
- **Gallery settings** — app appearance (including optional system dynamic colors) and 12/24-hour time format.
- **Launcher feedback** — after the launcher confirms a pin request, the app displays a confirmation and opens the home screen.

The light/dark choice changes the widget surface and supported text, accent, divider, and calendar-highlight colors. The analog clock face artwork itself is currently fixed to its dark palette.

## Requirements

- Android Studio with Android Gradle Plugin **9.5.3** support.
- Android SDK platform **37** (compile SDK); the app supports Android **10 / API 29** and later.
- JDK 11-compatible source/target compilation. Use the JDK bundled with Android Studio for Gradle.
- A launcher that supports pinned widgets to add widgets directly from the app. If it does not, use the launcher's widget picker.

The Gradle wrapper in this checkout points to a local Gradle 9.6.0 archive at `C:/Users/maiya/Downloads/gradle-9.6.0-bin.zip`. On another machine, either provide the archive at that location or change `gradle/wrapper/gradle-wrapper.properties` to use the Gradle 9.6.0 distribution URL.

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
3. Tap **Add Widget** and accept the launcher's confirmation prompt.
4. The app shows a confirmation and returns to the home screen when the launcher reports that the widget was pinned.
5. Change app-level appearance and time format in **Settings**. Existing widget theme choices are per-widget and are not changed when the app theme changes.

Some launchers do not support direct widget pinning. In that case the app explains that the widget must be added from the launcher widget picker.

## Project layout

```text
app/
  src/main/
    java/com/example/expressivewidgets/
      MainActivity.kt                 Compose gallery, details, previews, and settings
      WidgetColors.kt                 Theme palette and per-widget theme persistence
      WidgetAddedActivity.kt          Pin-success feedback and home-screen handoff
      ClockCalendarWidgetProvider.kt  Clock/calendar RemoteViews rendering
      MiniCalendarWidgetProvider.kt   Standalone calendar widget rendering
      MiniClockWidgetProvider.kt      Digital clock widget rendering
      AnalogClockWidgetProvider.kt    Shared analog widget providers and rendering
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
- `WidgetColors.kt` provides shared Light and Dark palettes. Each widget instance's selection is stored in the `gallery_preferences` shared preferences using its app-widget ID.
- Android's pin request callback reports successful addition through `WidgetAddedActivity`. Pin requests do not reliably carry arbitrary per-instance theme extras; the selected theme is queued briefly and assigned to that provider's first new widget instance when its update broadcast arrives.
- Clock/calendar and mini-calendar widgets regenerate their day cells when updated. The clock/calendar provider selects compact or tall rendering based on host-reported dimensions.
- Clock/calendar, digital clock, and analog clock widgets open the relevant clock app when tapped. Calendar widgets open a calendar app or calendar view when available.
- Periodic provider refresh is configured in each widget metadata XML. Android may defer periodic updates to batch work.

## Development

- Keep Compose previews and their corresponding widget layouts visually consistent.
- Apply theme changes through the shared palette and the widget's own saved choice; do not make an app-level theme toggle restyle existing widgets.
- Preserve widget sizing and host behavior in the `*_widget_info.xml` resources. Test both a compact and a larger clock/calendar size when changing its layout.
- Use Android Studio or Gradle tasks for resource processing and builds. Avoid editing generated files under `build/`.
- Add focused unit or instrumentation coverage for new logic where practical. Run the narrowest relevant test task, then `:app:assembleDebug` for resource and compilation validation.

## License

No license file is currently included in this repository. Contact the repository owner before redistributing the project.
