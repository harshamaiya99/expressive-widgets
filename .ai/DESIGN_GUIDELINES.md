# Expressive Widgets UI guidelines

## Surface and shape

- Use one visible surface for one visual grouping. Avoid putting a rounded card around another rounded card when both communicate the same thing.
- Gallery cards that contain widget previews must use the preview's exact light/dark background color so the preview background merges into the card instead of creating a second corner outline.
- Keep widget preview roots at their existing 24dp radius. If a distinct outer frame is needed, size its radius for the content inset (`outer radius >= inset + inner radius`); otherwise remove the nested surface.
- Use elevation sparingly. Add a shadow only when it materially clarifies layering; never stack shadows on a frame and preview.
- Keep controls comfortably rounded, but distinguish control, card, and widget shapes consistently rather than varying radii by eye.

## Hierarchy, color, and type

- Use Material 3 color-scheme roles for app chrome, text, and controls. Use the per-widget palette for widget previews and installed widget rendering.
- Gallery previews follow the app's selected light/dark theme. Detail previews and installed instances follow the widget instance's selected theme.
- Prefer a clear title, preview, and action hierarchy. Remove supporting copy when the setting label and current value already communicate the choice.
- Keep user-facing text in Android string resources and preserve readable contrast in both themes.

## Interaction and accessibility

- Use brief, purposeful transitions for every navigation and configuration page: use 220ms fades with 280ms horizontal slides for forward/back navigation, and shorter 180–220ms transitions for nested controls or search.
- Preserve spatial continuity by transitioning only the content that changes. Back actions and controls must animate in the reverse direction and must not use abrupt content replacement.
- New and updated pages must include press feedback, selection feedback, and smooth `AnimatedContent` transitions; do not ship a static branch swap or a hard page jump.
- Keep preview-first configuration pages: configuration details for an existing widget must show a live representative preview above theme, format, location, and other controls.
- Every preview must update immediately with its selected theme, time format, layout, and palette; gallery and detail previews must key Android XML views by layout resource and remain in visual parity with installed `RemoteViews`.
- `AnimatedContent`, `animateColorAsState`, `animateFloatAsState`, and `Modifier.animateContentSize` should use restrained easing and maintain stable layout; motion must not delay input or produce nested card/preview layout jumps.
- Dark/light changes on widget detail and installed-widget configuration pages must use a 220ms crossfade for the preview plus an animated preview-surface color transition; do not swap preview colors or XML layouts without a fade.
- Apply directional 220–280ms transitions to every app/section/settings branch change, including nested settings, search/list/detail transitions, and clock-format or theme preview changes.
- Provide visible press feedback and semantic roles, selection state, and labels for interactive controls.
- Keep touch targets at least 48dp where practical, and make the full setting row operable when it contains a switch.
- Respect system animation settings and avoid relying on color alone to communicate selection or state.

## Widget and preview parity

- Prefer the same XML layout for Compose-hosted previews and installed `RemoteViews`; when a preview must use Compose, match the installed layout's hierarchy, typography, spacing, and palette.
- Keep preview sample content representative and update preview mappings alongside provider/layout changes.
- Preserve widget-instance theme, time-format, location, click, refresh, and resize behavior when changing appearance.
- Validate both app themes and representative widget sizes on an emulator or device. A successful build alone does not establish visual parity.
