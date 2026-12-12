# Agent instructions

## Project overview

- This is a native Android app using Kotlin, Jetpack Compose for the app UI, and XML layouts with `RemoteViews` for home-screen widgets.
- Main sources are under `app/src/main/java/com/example/expressivewidgets/`; Android resources are under `app/src/main/res/`.
- Keep changes scoped to the requested behavior. Follow existing Compose, Kotlin, resource naming, and Android widget-provider patterns.

## Architecture

- `MainActivity.kt` owns the Gallery/Settings navigation, gallery cards, widget detail pages, Compose previews, preferences, and launcher pin requests.
- `ClockCalendarWidgetProvider.kt`, `MiniCalendarWidgetProvider.kt`, and `MiniClockWidgetProvider.kt` render their widget instances.
- `AnalogClockWidgetProvider.kt` contains the shared base provider and renderer for all three analog variants.
- `WidgetColors.kt` is the source of widget palette selection and per-widget theme persistence. A widget's Light/Dark selection is independent of the app's theme preference.
- `WidgetAddedActivity.kt` is the pin-success callback destination. The launcher controls whether the request is accepted and when the callback runs.
- Widget provider declarations and sizing rules live in `AndroidManifest.xml` and `res/xml/*_widget_info.xml`.

## Important behavior to preserve

- Keep the `GalleryWidget` preview mapping and provider callback mapping in `MainActivity.kt` aligned when introducing or removing widget types.
- Store and read appearance by widget instance ID. Do not update every existing widget when the app theme changes.
- Store clock time format by widget instance ID too; changing the format for a new widget must not update other installed widget instances.
- Keep pending time-format preferences scoped to the clock widget provider, consume them when the new instance is initialized, and clear per-instance data when a widget is deleted.
- Keep any pending theme value scoped to its widget provider, consume it when a new instance is initialized, and clear per-instance data when a widget is deleted.
- Keep app gallery previews consistent with the selected theme and widget layouts.
- Keep Gallery card previews tied to the app theme, while widget detail previews and installed instances use the widget's own Light/Dark selection.
- When a request is limited to a widget detail preview, do not change Gallery previews or installed-widget rendering unless explicitly requested.
- For Compose `AndroidView` previews whose layout resource changes with theme, key the view by the layout resource ID so the view is recreated; ensure preview text/numeral colors also update from the selected widget theme.
- Pinned-widget success feedback must be tied to the launcher callback; requesting a pin is not itself proof that the user added it.
- If direct pinning is unsupported, preserve the explicit fallback message guiding the user to the launcher's widget picker.
- Maintain widget click actions, time-format behavior, calendar date generation, and resize behavior unless the task specifically changes them.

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
- Do not add dependencies unless the existing APIs cannot reasonably satisfy the requirement.
- Keep strings in Android resources when they are user-facing and localizable.
- For widget rendering changes, update both the on-device `RemoteViews` implementation and the app's Compose-hosted preview where relevant.
- Do not claim runtime or device validation based solely on a successful compile.
