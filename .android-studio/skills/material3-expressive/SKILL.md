---
name: material3-expressive
description: Guidelines for Material 3 Expressive in Jetpack Compose. Use whenever creating, styling, or updating any Compose UI, screens, components, buttons, toolbars, loading indicators, themes, colors, typography, shapes, design systems, or animations.
---

# Material 3 Expressive Guidelines (Jetpack Compose)

Follow these rules whenever building or updating Jetpack Compose UI to ensure the app uses **Material 3 Expressive** rather than legacy Material 3 defaults.

## 1. Setup & Dependencies
- Ensure `androidx.compose.material3:material3` in `gradle/libs.versions.toml` is on a version that supports Material 3 Expressive (typically `1.4.0` or higher; verify the latest stable/alpha version if needed).
- Opt in explicitly with `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` only on the composables or files that use experimental expressive APIs.

## 2. Theme & Color
- Use `MaterialExpressiveTheme` instead of the standard `MaterialTheme` in `Theme.kt`.
- Support **Dynamic Color** on Android 12+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`) using `dynamicLightColorScheme` / `dynamicDarkColorScheme`, with clean light/dark fallback color schemes.
- Never hardcode colors (`Color(0xFF...)`) inside screens or components; always reference `MaterialTheme.colorScheme` tokens (e.g., `surfaceContainer`, `surfaceContainerHigh`, `primaryContainer`).

## 3. Motion (Physics-Based Springs)
- Configure `motionScheme = MotionScheme.expressive()` inside `MaterialExpressiveTheme`.
- Prefer `MaterialTheme.motionScheme` specs over fixed-duration `tween()` animations:
    - **Spatial motion** (bounds, position, size): `fastSpatialSpec()`, `defaultSpatialSpec()`, `slowSpatialSpec()`.
    - **Effects motion** (color, alpha, elevation): `fastEffectsSpec()`, `defaultEffectsSpec()`, `slowEffectsSpec()`.

## 4. Typography & Shapes
- Use Material 3 Expressive emphasized typography roles where hierarchy matters (e.g., hero values, headers, primary actions) while keeping body text readable.
- Use `MaterialTheme.shapes` tokens for containers and interactive elements; apply shape morphing on toggleable/selectable components when appropriate.

## 5. Expressive Components (Prefer Over Legacy Equivalents)
Use expressive components where they fit the UX naturally—do not force them where a simple component is clearer:
- **Loading:** Use `LoadingIndicator` / `ContainedLoadingIndicator` instead of `CircularProgressIndicator` for indeterminate loading states.
- **Toolbars:** Use `HorizontalFloatingToolbar` or `VerticalFloatingToolbar` for floating contextual actions.
- **Grouped Actions:** Use `SplitButtonLayout` for primary + secondary dropdown actions, and `ButtonGroup` for related toggle/action groups.
- **FABs:** Use `FloatingActionButtonMenu` when expanding a FAB into multiple actions.

## 6. Verification Checklist
- `Theme.kt` uses `MaterialExpressiveTheme` with `MotionScheme.expressive()`.
- No hardcoded colors or raw `tween()` animations where a `motionScheme` spec applies.
- Project compiles cleanly with `./gradlew assembleDebug`.
