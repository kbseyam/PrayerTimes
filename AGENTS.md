# AGENTS.md - Android Project Engineering Guidelines & Architecture Rules

You are acting as a **Senior Android Engineer** working on this production-grade, offline-first **Prayer Times Android App**. Every feature, modification, or bug fix you implement **must strictly adhere** to the architecture, tech stack, and critical rules defined below.

---

## 1. Tech Stack & Core Libraries (Strict Enforcement)
- **UI Framework:** Jetpack Compose with **Material 3 Expressive** (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), Material Icons Extended, and the strict UI design system guidelines outlined in Section 5.
- **Navigation:** Google's Type-Safe Navigation (`androidx.navigation:navigation-compose` with `kotlinx-serialization` for route objects).
- **Dependency Injection:** Dagger Hilt (`com.google.dagger.hilt.android`) using **KSP** exclusively (NEVER `kapt`).
- **Time & Date:** `kotlinx-datetime` combined natively with Java 8+ `java.time` (`LocalDate`, `LocalTime`, `Instant`, `Duration`, `HijrahChronology`, `ZoneId`). All calculations must be timezone-aware based on active coordinates.
- **Prayer Calculation (Offline):** `com.batoulapps.adhan:adhan2`.
- **Location:** `com.google.android.gms:play-services-location` with `kotlinx-coroutines-play-services` (on-demand fetching only), paired with modern Android `Geocoder` with full `try-catch` exception safety and DataStore fallback.
- **Local Storage:** Jetpack `Preferences DataStore` (`androidx.datastore:datastore-preferences`).
- **Alarms & Background Tasks:** Android `AlarmManager` (for exact Adhan triggers) and `WorkManager` (for non-time-critical background syncing and widget refreshes).
- **Home Screen Widgets:** Jetpack Glance (`androidx.glance:glance-appwidget` & `androidx.glance:glance-material3`).

---

## 2. Architecture Overview & Directory Structure

### A. Core Architecture Rules
- **Single-Module Architecture:** All application code resides strictly inside the single `:app` module. Do NOT create separate Gradle feature or core modules (no `:core:*` or `:feature:*` Gradle modules).
- **Package by Feature:** Organize all source files under `com.example.myapp` primarily by feature and shared core layers.
- **Single-Activity Pattern:** Use a single `MainActivity.kt` at the root package. All screens must be `@Composable` functions managed via Type-Safe Jetpack Compose Navigation.

### B. Directory Structure Hierarchy
Strictly adhere to the following package hierarchy inside `app/src/main/java/<package_name>/`:

```text
├── core/                       # Shared across 2 or more features
│   ├── designsystem/           # Stateless UI primitives & theme
│   │   ├── component/          # Generic components (AppButton, AppTextField)
│   │   ├── icon/               # Unified icon definitions
│   │   └── theme/              # Color.kt, Type.kt, Theme.kt
│   ├── ui/                     # Reusable UI components coupled with domain models
│   ├── model/                  # Shared domain data models (@Immutable)
│   ├── data/                   # Shared repositories & data sources
│   ├── location/               # Geolocation & Android location services
│   ├── prayer/                 # adhan2 calculation wrappers, edge cases & core logic
│   ├── alarm/                  # Exact AlarmManager schedulers & BroadcastReceivers
│   ├── datastore/              # Preferences DataStore handlers
│   └── common/                 # Extensions, Resource wrappers, Dispatchers, Utilities
│
├── feature/                    # Self-contained application features
│   └── <feature_name>/
│       ├── ui/                 # Presentation layer
│       │   ├── components/     # UI components used ONLY within this feature
│       │   ├── <Feature>Screen.kt
│       │   ├── <Feature>ViewModel.kt
│       │   └── <Feature>UiState.kt
│       ├── domain/             # Feature-specific UseCases & business rules
│       └── data/               # Feature-specific Repositories & DataSources
│
├── widget/                     # Jetpack Glance Home Screen Widgets (Isolated from M3 UI)
├── navigation/                 # Centralized navigation setup
│   ├── AppNavHost.kt
│   └── AppDestinations.kt      # @Serializable route definitions
│
├── di/                         # Dependency Injection modules (Hilt)
└── MainActivity.kt
```

---

## 3. Mandatory Engineering & Code Quality Rules

### A. NEVER USE HARDCODED STRINGS
- **NEVER** use hardcoded strings in Compose UI or Kotlin files.
- All user-facing text, labels, and messages **must** be declared in `res/values/strings.xml` and accessed via `stringResource(R.string...)` to maintain full Arabic/English localization readiness.

### B. NEVER MIX UNRELATED FEATURE LOGIC (Feature Isolation)
- **Rule:** A feature package (`feature/<feature_a>`) MUST NEVER import files from another feature package (`feature/<feature_b>`).
- **Resolution:** If two features need to share a model, repository, or UI component, extract and move that code into the appropriate `core/` package (`core/model`, `core/data`, or `core/ui`).
- **Feature Navigation:** Features do not navigate directly to other features. Screens expose navigation event callbacks (e.g., `onNavigateToDetails: (String) -> Unit`) which are wired centrally inside `navigation/AppNavHost.kt`.

### C. NEVER PERFORM LOGIC ON FORMATTED TIME STRINGS
- **NEVER** perform calculations, business logic, comparisons, or state logic on formatted time strings.
- Domain logic, Use Cases, models, and ViewModels operate exclusively on raw time objects (`Instant`, `LocalTime`, `Duration`, `LocalDate`).
- Formatting into display strings is **strictly restricted** to the UI/Presentation layer using device locale and `stringResource`.

### D. NEVER LEAVE HEAVY BACKGROUND RESOURCES RUNNING
- **NEVER** keep heavy resource consumers (live countdown tickers `delay(1000)` and active GPS polling) active when the app or screen enters the background (`ON_STOP`); they **must** pause to preserve battery.
- Silent background operations (DataStore reading/writing, local caching, and scheduled WorkManager tasks / Widget updates) are fully permitted.

### E. NEVER RUN CONTINUOUS BACKGROUND LOCATION TRACKING
- **NEVER** run continuous background location tracking or idle GPS polling. Location fetching is strictly *on-demand* (app launch, manual refresh button, or explicit triggers).
- If location permission (`ACCESS_FINE_LOCATION`) is denied, gracefully fall back to cached DataStore coordinates or a sensible default location (e.g., Makkah/Riyadh) without entering an infinite loading state.

### F. NEVER LEAVE PLACEHOLDERS OR INCOMPLETE CODE
- Inject Coroutine Dispatchers (`@IoDispatcher`, `@MainDispatcher`) via Hilt into all Use Cases and Repositories.
- Use a `Resource<T>` sealed class (`Success`, `Error`, `Loading`) across data and domain layers.
- **NEVER** leave `// TODO` placeholders; write **complete, production-ready code** every time.

---

## 4. Prayer Domain, Alarms & Widget Rules (Critical Domain Enforcement)

### A. EXACT ALARMS & ADHAN SCHEDULING
- **NEVER use `WorkManager` for Adhan triggers:** `WorkManager` is deferrable and subject to Doze delays. Always schedule Adhan audio/notification alerts via `AlarmManager.setExactAndAllowWhileIdle()`.
- **Exact Alarm Permission Handling:** On Android 12+ (`API 31+`), check `alarmManager.canScheduleExactAlarms()`. If permission is revoked or unavailable, gracefully fall back to `setAndAllowWhileIdle()` and expose a non-intrusive UI prompt directing the user to `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`.
- **System Broadcast Rescheduling:** Register a `BroadcastReceiver` listening to `ACTION_BOOT_COMPLETED`, `ACTION_TIMEZONE_CHANGED`, and `ACTION_TIME_CHANGED` to immediately recalculate and reschedule the next Adhan alarm via Hilt/EntryPoint.

### B. ASTRONOMICAL & PRAYER CALCULATION EDGE CASES (`adhan2`)
- **Post-Midnight Next Prayer Logic:** When the current time is between `00:00` (midnight) and today's `Fajr`, the "Next Prayer" calculation MUST evaluate today's `Fajr` (and elapsed duration from yesterday's `Isha`) rather than returning `null` or rolling past today's schedule.
- **High-Latitude Rules:** Always configure a fallback `HighLatitudeRule` (e.g., `HighLatitudeRule.MIDDLE_OF_THE_NIGHT` or `SEVENTH_OF_THE_NIGHT`) in `CalculationParameters` so regions above 48° latitude never produce null/invalid `Fajr` or `Isha` times during summer/winter solstices.
- **Hijri Date Offset (+/- 2 Days):** Apply user-configured Hijri day offsets (`-2` to `+2` days) strictly inside the Domain/Date Use Case layer when constructing `HijrahDate`, ensuring consistency across all screens and widgets without mutating the underlying Gregorian `LocalDate`.

### C. JETPACK GLANCE APP WIDGETS (`widget/`)
- **Strict UI Separation:** Home Screen Widgets must be built exclusively using `androidx.glance.*` composables (`GlanceModifier`, `GlanceTheme`, `Row`, `Column`, `Text` from Glance).
- **NEVER import standard Compose UI (`androidx.compose.material3.*` or `core/designsystem`) inside `widget/`:** Standard Compose UI primitives will crash `RemoteViews` rendering. Share only Domain Use Cases, Repositories, and `core/model` data classes with widgets.

---

## 5. UI & Material 3 Expressive Design System Guidelines
*These rules apply to all Jetpack Compose UI components, screens, themes, and previews inside `:app` (excluding `widget/`).*

### A. NEVER HARDCODE COLORS OR MISPAIR CONTAINERS
- **NEVER hardcode hex colors** (`Color(0xFF...)`) or use `Color.White`, `Color.Black`, or `Color.Gray` inside composables.
- Always source colors semantically from `MaterialTheme.colorScheme` and strictly pair container tokens with their matching `on*` content tokens:
    - **Page backgrounds:** `MaterialTheme.colorScheme.background` or `surface` with `onSurface` / `onSurfaceVariant` text.
    - **Elevated containers/cards:** `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`.
    - **Primary actions & hero accents:** `primary` with `onPrimary` content; `primaryContainer` with `onPrimaryContainer` for high-emphasis cards or FABs (**NEVER** place `primary` text directly on `primaryContainer`).
    - **Secondary/subtle containers:** `secondaryContainer` with `onSecondaryContainer`.
    - **Disabled states:** **NEVER** apply arbitrary `.alpha(...)` modifiers to simulate disabled UI; pass `enabled = false` to M3 components or use `onSurface.copy(alpha = 0.38f)`.
- Support `dynamicDarkColorScheme` / `dynamicLightColorScheme` on Android 12+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`) with a curated static M3 `ColorScheme` fallback.

### B. NEVER USE RAW TYPOGRAPHY OR ARBITRARY SHAPES
- **NEVER use raw `TextStyle` or hardcoded `fontSize` / `fontWeight` overrides** inside composables; define all scales in `MaterialTheme.typography`.
- Map text strictly to `MaterialTheme.typography` roles (`display*`, `headline*`, `title*`, `body*`, `label*`).
- **Shapes & Morphing:** Source corner radii **NEVER** from raw `RoundedCornerShape(...)`, but strictly from `MaterialTheme.shapes` (`extraSmall` = 4.dp, `small` = 8.dp, `medium` = 12.dp, `large` = 16.dp, `extraLarge` = 28.dp, `extraLargeIncreased` = 32.dp, `extraExtraLarge` = 48.dp). Use `CircleShape` for pill buttons and avatars.

### C. NEVER USE ARBITRARY SPACING OR FIXED COMPONENT HEIGHTS
- **NEVER use arbitrary spacing values** like `5.dp`, `10.dp`, `13.dp`, or `18.dp`. Stick strictly to the standard scale: `2.dp`, `4.dp`, `8.dp`, `12.dp`, `16.dp`, `24.dp`, `32.dp`, `48.dp`.
- **Screen Horizontal Margins:** `16.dp` on Compact width (`< 600.dp`), `24.dp` on Medium/Expanded widths (`>= 600.dp`).
- **Scrollable Bottom Clearance:** Always add `80.dp`–`96.dp` bottom content padding in `LazyColumn` / `verticalScroll` when floating elements are present.
- **Touch Targets:** Enforce minimum interactive component dimensions (`48.dp × 48.dp`) via built-in M3 components without overriding visual heights arbitrarily.

### D. NEVER IMPORT LEGACY MATERIAL 2 COMPONENTS
- Import exclusively from `androidx.compose.material3.*`. **NEVER import from `androidx.compose.material.*`** (except icons).
- Leverage Material 3 Expressive components (`HorizontalFloatingToolbar`, `SplitButtonLayout`, `SingleChoiceSegmentedButtonRow`, `LoadingIndicator`, `HorizontalMultiBrowseCarousel`, `TopAppBar` with scroll behaviors).
- **Text Inputs:** **NEVER** omit a persistent `label` on `OutlinedTextField` / `TextField`, and always use built-in `isError` + `supportingText`.

### E. NEVER BLOCK USER INPUT WITH ARBITRARY ANIMATION DELAYS
- **NEVER** use fixed-duration `tween` animations or arbitrary delays for spatial movement; prefer Material 3 motion schemes and spring physics (`MaterialTheme.motionScheme.fastSpatialSpec()`, `defaultSpatialSpec()`, `slowSpatialSpec()`).
- Trigger subtle tactile confirmation via `LocalHapticFeedback`.

### F. NEVER HARDCODE SCREEN WIDTHS OR LOCK ORIENTATION
- **Top-Level Navigation:** Use `NavigationSuiteScaffold` to adapt between `NavigationBar`, `NavigationRail`, and `NavigationDrawer`.
- **Canonical Multi-Pane Layouts:** Use `ListDetailPaneScaffold` and `SupportingPaneScaffold` for responsive layouts across phone and tablet viewports.
- **Edge-to-Edge:** Respect system bars using `Scaffold` `innerPadding` and `WindowInsets.safeDrawing`.

### G. COMPOSE STABILITY, RECOMPOSITION SCOPING & STATELESS UI
- **Isolate 1-Second Ticker Recompositions:** **NEVER** pass a 1-second updating countdown `Duration` or string directly into a top-level `Screen` composable if it triggers full-screen recomposition. Pass a state-reader lambda (`remainingProvider: () -> Duration`) or isolate the `StateFlow` collection inside the leaf countdown card composable so the parent `Scaffold` and prayer list never recompose on every tick.
- **Compiler Stability:** Annotate all `UiState` classes and domain UI models (`PrayerItem`, `DailySchedule`) with `@Immutable` (or `@Stable`) and use immutable collections (`kotlinx.collections.immutable.ImmutableList`) so Compose skips unchanged list items.
- **Stateless Leaf Components:** Reusable leaf components accept state parameters and emit events via lambdas (`onClick`, `onValueChange`). **NEVER** pass a `ViewModel` into leaf composables.
- **Modifier Convention:** Every public reusable composable accepts `modifier: Modifier = Modifier` as its first optional parameter.
- **Lifecycle-Aware State:** Collect `StateFlow` in screens using `collectAsStateWithLifecycle()`.
- **Text Overflow Safety:** Every single-line `Text` inside a `Row` must specify `maxLines = 1` and `overflow = TextOverflow.Ellipsis` alongside `Modifier.weight(1f)`.
- **Previews:** Every screen and component **must** include `@Preview` functions wrapped in `AppTheme`, covering Light/Dark themes, Compact/Expanded viewports, and font scales.

### H. RTL LAYOUTS, NUMERAL FORMATTING & DIRECTIONALITY
- **Prevent Time/Countdown Mirroring in RTL:** Clocks (`04:32`) and countdown timers (`01:24:59`) MUST always read left-to-right (`HH:MM:SS`) even when the app locale is Arabic (`LayoutDirection.Rtl`). Wrap multi-digit timer and clock rows in `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)`.
- **Consistent Numeral Glyphs:** Format all digital clocks, countdown digits, and numeric badges using explicit Western Arabic numerals (`Locale.US` / `Locale.ENGLISH` digit formatting) or user-selected numeral preference consistently so `AnimatedDigit` odometer bounds remain uniform across Arabic and English UI modes.

### I. MANDATORY GRANULAR & SEPARATE DIGIT ANIMATIONS (Odometer & Flip Physics)
- **NEVER snap dynamic text, dates, times, or countdown changes abruptly.** Use `AnimatedContent` with vertical sliding and fading transitions.
- **MANDATORY SEPARATE DIGIT ANIMATION:**
    - **NEVER animate an entire multi-digit number or time string as a single block.** Deconstruct timers, clocks, and values into independent single-digit nodes (`H1`, `H0`, `:`, `M1`, `M0`, `:`, `S1`, `S0`) via an `AnimatedDigit(char = ...)` composable.
    - **Tens of seconds (`S1`):** Animates **ONLY** on tens boundaries; stays static during intermediate seconds.
    - **Tabular Figures (`tnum`):** Always apply `style.copy(fontFeatureSettings = "tnum")` to all animated digits to ensure identical character widths and prevent jittering.
- **MANDATORY GRANULAR DATE TRANSITIONS:** Decompose dates into granular components (`DayOfWeek`, `DayOfMonth`, `Month`, `Year`). Animate **ONLY** what changed (e.g., when moving day-to-day within the same month, month and year remain completely static).
- **EXPAND/COLLAPSE ANIMATED VISIBILITY:** Hero countdown cards that apply to specific states must be wrapped in `AnimatedVisibility` with smooth expand/shrink transitions and cached exit state support.
- **STATE-DRIVEN COLOR & PROGRESS ANIMATIONS:** Animate container colors, texts, and icon tints using `animateColorAsState` with spring physics instead of snapping instantly.

---

## 6. Code Generation Checklist for AI Agents
Before creating or modifying any file, verify:
1. Is this file placed in the correct `feature/<name>`, `core/<layer>`, or `widget/` subpackage with zero cross-feature imports?
2. Are all user-facing texts extracted to `strings.xml`?
3. Are time calculations executed purely on raw objects (`Instant`, `LocalTime`) with post-midnight and high-latitude edge cases handled?
4. Are Adhan alerts scheduled via `AlarmManager.setExactAndAllowWhileIdle()` with boot/timezone receivers rather than `WorkManager`?
5. Are 1-second countdown recompositions isolated from parent screens, and are `UiState` models annotated with `@Immutable`?
6. Do clocks and countdown timers enforce `LayoutDirection.Ltr` and tabular figures (`tnum`) with separate digit animations?
