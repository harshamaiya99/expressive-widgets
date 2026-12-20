# Agent instructions

## Project overview

- This is a native Android app using Kotlin, Jetpack Compose for the app UI, and XML layouts with `RemoteViews` for home-screen widgets.
- Main sources are under `app/src/main/java/com/example/expressivewidgets/`; Android resources are under `app/src/main/res/`.
- Keep changes scoped to the requested behavior. Follow existing Compose, Kotlin, resource naming, and Android widget-provider patterns.
- For UI, UX, preview, or widget-appearance work, follow `.ai/DESIGN_GUIDELINES.md`.

## Architecture

- `MainActivity.kt` owns the Gallery/Settings navigation, gallery cards, widget detail pages, Compose previews, preferences, and launcher pin requests.
- `ClockCalendarWidgetProvider.kt`, `MiniCalendarWidgetProvider.kt`, `MiniClockWidgetProvider.kt`, and `DateWeekWidgetProvider.kt` render calendar and clock widget instances.
- `AnalogClockWidgetProvider.kt` contains the shared base provider and renderer for all three analog variants.
- `WeatherWidgets.kt` contains Open-Meteo models/API calls, weather state, all weather providers, auxiliary sun/UV/air-quality providers, and refresh actions.
- `WidgetColors.kt` is the source of widget palette selection and per-widget theme persistence. A widget's Light/Dark selection is independent of the app's theme preference.
- `WidgetTimeFormat.kt` owns per-widget 12/24-hour clock preferences.
- `WidgetAddedActivity.kt` is the pin-success callback destination. The launcher controls whether the request is accepted and when the callback runs.
- Widget provider declarations and sizing rules live in `AndroidManifest.xml` and `res/xml/*_widget_info.xml`.

## Important behavior to preserve

- Keep the `GalleryWidget` preview mapping and provider callback mapping in `MainActivity.kt` aligned when introducing or removing widget types.
- Store and read appearance by widget instance ID. Do not update every existing widget when the app theme changes.
- Store clock time format by widget instance ID too; changing the format for a new widget must not update other installed widget instances.
- Keep pending time-format preferences scoped to the clock widget provider, consume them when the new instance is initialized, and clear per-instance data when a widget is deleted.
- Keep any pending theme value scoped to its widget provider, consume it when a new instance is initialized, and clear per-instance data when a widget is deleted.
- Keep weather locations scoped by widget instance ID. Consume a provider's pending location for the first new instance, preserve subsequent locations across updates, and clear weather state when a widget is deleted.
- Preserve hourly forecast paging state and custom broadcast actions in `HourlyWeatherWidgetProvider`.
- Weather updates depend on the internet; handle network failures by retaining the last rendered state and logging the provider error.
- Keep app gallery previews consistent with the selected theme and widget layouts.
- Keep Gallery card previews tied to the app theme, while widget detail previews and installed instances use the widget's own Light/Dark selection.
- When a request is limited to a widget detail preview, do not change Gallery previews or installed-widget rendering unless explicitly requested.
- For Compose `AndroidView` previews whose layout resource changes with theme, key the view by the layout resource ID so the view is recreated; ensure preview text/numeral colors also update from the selected widget theme.
- Pinned-widget success feedback must be tied to the launcher callback; requesting a pin is not itself proof that the user added it.
- If direct pinning is unsupported, preserve the explicit fallback message guiding the user to the launcher's widget picker.
- Maintain widget click actions, time-format behavior, calendar date generation, weather refresh behavior, and resize behavior unless the task specifically changes them.

## Build and validation

Use the repository's Gradle wrapper from the root directory:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

Instrumentation tests require a connected device or emulator. Prefer the smallest task that validates a change, and run `:app:assembleDebug` after Kotlin, manifest, or Android resource changes.

The wrapper currently uses a local Gradle 9.6.0 archive configured in `gradle/wrapper/gradle-wrapper.properties`; do not silently change the project's Gradle or plugin versions as part of unrelated work.

## Editing guidance

- Make precise changes and retain unrelated user edits in the worktree.
- Before visual changes, inspect the relevant screen or supplied screenshot and identify the cause (layout, shape, spacing, clipping, color, elevation, or interaction) instead of applying generic polish.
- For layered cards, evaluate surface colors, insets, corner radii, clipping, and shadows together; do not assume changing a radius alone fixes a corner artifact.
- For visual changes, inspect fresh emulator/device screenshots in light and dark themes and at relevant widget sizes when available. If unavailable, state that visual validation remains incomplete; a successful build is not visual verification.
- Do not add dependencies unless the existing APIs cannot reasonably satisfy the requirement.
- Keep strings in Android resources when they are user-facing and localizable.
- For widget rendering changes, update both the on-device `RemoteViews` implementation and the app's Compose-hosted preview where relevant.
- For weather or auxiliary weather widget changes, update the relevant provider, XML layout, metadata XML, Compose preview/detail flow, and Android manifest registration together.
- Keep network work off the main thread. Use the existing weather executor or Android-safe background pattern rather than introducing synchronous UI-network calls.
- Avoid changing Open-Meteo endpoints or response parsing without a targeted test and explicit fallback behavior.
- Do not claim runtime or device validation based solely on a successful compile.
