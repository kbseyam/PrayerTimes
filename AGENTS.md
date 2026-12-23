# AGENTS.md — Prayer Times (Android)

Project-specific rules and architecture decisions for this offline-first **Prayer Times** Android app (`com.kbseyam.prayertimes`). When this file defines a specific decision or guardrail, it takes precedence over any general or official skill.

## 1. Tech Stack & SDK Targets
- **Module & Activity structure:** Single-module Android app (`:app`), single-activity (`MainActivity.kt`), `PrayerTimesApplication.kt`, Kotlin + Jetpack Compose.
- **Build & Tooling:** **AGP** with built-in Kotlin (no `kotlin-android` plugin alias), **KSP** exclusively (never `kapt`), `-Xmetadata-version=2.4.0` compiler arg in `app/build.gradle.kts`, and release R8 configured via `optimization { enable = true }` + `proguardFiles("proguard-rules.pro")`.
- **SDK:** `minSdk = 31` (Android 12+), with `targetSdk` and `compileSdk` configured in `app/build.gradle.kts` (kept current for latest Material 3 Expressive and Navigation 3 UI, satisfying `edge-to-edge` 35+ and `navigation-event` 36+ requirements).
- **UI library:** **Material 3 Expressive** (`androidx.compose.material3:material3`, alpha line tracked in `gradle/libs.versions.toml`; do not downgrade to stable or add pre-API 31 fallbacks).
- **DI & Codegen:** **Hilt** with **KSP** exclusively (never `kapt`).
- **Navigation:** **Navigation 3** (`NavDisplay`, type-safe keys, Back Stack, Predictive Back).
- **Persistence:** **Room** (`core/database/`) + **Preferences DataStore** (`core/datastore/`, single instance app-wide).
- **Prayer Engine:** **`adhan2`** for offline prayer time calculations (`core/prayer/`).
- **Widgets & Alarms:** Home screen widgets via **Jetpack Glance** + **WorkManager** (`widget/`) and system-scheduled prayer alarms/notifications (`core/alarm/`).
- **Other Core Libraries:** `play-services-location`, `kotlinx-datetime`, `kotlinx-collections-immutable`, `kotlinx-serialization-json`, `androidx.compose.material3.adaptive` + `adaptive-navigation-suite`, `androidx-core-splashscreen`, `androidx-profileinstaller`, and Compose Screenshot Testing.
- **Dependency hygiene:** Always treat `gradle/libs.versions.toml` and `app/build.gradle.kts` as the single source of truth for versions and inspect them first. Never add new libraries or upgrade major/alpha versions silently — confirm via `grill-me` first, then add approved dependencies cleanly to `gradle/libs.versions.toml`.

## 2. Installed Skills & Routing Rules
Always consult the matching installed skill before planning, editing, or auditing code in its domain:

### Custom General Skills
- **`grill-me`** — Invoke **before** writing code or choosing an approach whenever a decision has multiple valid options, version/API trade-offs, ambiguity, new dependencies, or is not yet locked in this `AGENTS.md`.
  - **Do NOT re-ask** decisions already locked in this `AGENTS.md` (e.g., `minSdk = 31`, Material 3 Expressive alpha line, `KSP` only, `adhan2`, `Package-by-Feature`, direct ViewModel functions, on-demand location only, Glance + WorkManager, locale-default numerals).
  - **Ask before editing:** Pause and interview the user one concise choice set at a time, give a clear recommendation for each option, and wait for confirmation before applying changes.
  - **No silent defaults:** Never silently resolve an open choice or compatibility fork (e.g., adding dependencies, changing Gradle/SDK versions if the repo differs, or changing locked prayer/notification defaults).
- **`material3-expressive`** — Any Compose UI, theme, dynamic color, typography, shape, motion, or Material 3 Expressive component work.
- **`arabic-rtl-compose`** — Any strings, localization, RTL layout, icon mirroring, BiDi isolation, `tnum`, Hijri/Gregorian formatting, or Arabic/LTR previews.

### Official Android Skills (`android/skills`)
| Skill | When to Invoke | Project-Specific Guardrail |
| :--- | :--- | :--- |
| **`navigation-3`** | Routes, `NavDisplay`, `entryProvider`, back stack, transitions, Predictive Back, modal/overlay flows. | Single-module `:app` with **Hilt** (ignore Koin modular examples). Keep cross-feature routing centralized in `navigation/`. |
| **`navigation-event`** | Only if custom non-Nav3 back gestures or swipe-progress interception are explicitly needed. | **Navigation 3 is in use:** prefer Nav 3's built-in back handling instead of adding manual low-level `NavigationEventDispatcher`s. Keep `enableOnBackInvokedCallback` enabled (never set `"false"`). |
| **`adaptive`** | Orientation changes, foldables/tablets, window resizing, desktop/keyboard shortcuts, letterboxing prevention, state preservation. | Preserve active screen state across configuration changes. Desktop keyboard shortcuts are wired via `onProvideKeyboardShortcuts` in `MainActivity.kt` and `DesktopAdaptiveComponents.kt`. Multi-pane layouts use Nav 3 `SceneStrategy` (`ListDetailSceneStrategy` for Saved Cities, `SupportingPaneSceneStrategy` for Settings) — never `ListDetailPaneScaffold` or `SupportingPaneScaffold`. |
| **`edge-to-edge`** | `MainActivity`, `enableEdgeToEdge()`, system bar icon contrast, insets for toolbars, navigation bars, and scrollable lists. | Apply insets using **one** method only (no double padding; never pad parent containers). Keep status/nav bar icon lightness aligned with the app's **selected** `System / Dark / Light` theme, not only the device theme. |
| **`jetpack-compose-performance`** | Any `@Composable`, fast-path `Canvas` (e.g., Qibla compass or prayer progress arc), live countdown ticker, animation, or list review. | Keep live countdown ticks and sensor/compass updates scoped narrowly (or inside Layout/Draw phase) so parent screens do not recompose every second/frame. |
| **`anr-audit-and-fix`** | Auditing blocking calls or diagnosing ANR traces/dumps. | Focus audits on `Room`/`DataStore` I/O, `BroadcastReceiver` execution in `core/alarm/` (use `goAsync()` / offload off main thread), widget updates (`widget/`), and location lookups — zero main-thread blocking. |
| **`android-permissions-security`** | Location (`ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`), `POST_NOTIFICATIONS`, and exact alarm (`SCHEDULE_EXACT_ALARM`) flows, denied/permanently-denied handling, manifest checks. | Follow a 3-state runtime flow (`GRANTED` / `DENIED` / `PERMANENTLY_DENIED` via `core/model/PermissionStatus`) with **no infinite retry loops** and **no stale in-memory permission caching** — re-check required permissions on `ON_RESUME` and before protected actions. `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` (API 33) checks are valid and required alongside `minSdk = 31` (for `POST_NOTIFICATIONS`, `LocaleManager.applicationLocales`, `Geocoder.GeocodeListener`, and `ACTION_APPLICATION_LOCALE_CHANGED`). Provide graceful fallbacks (e.g., manual city selection) when location permission is unavailable. |
| **`android-intent-security`** | `AlarmManager` `PendingIntent`s, `BroadcastReceiver`s in `core/alarm/`, `AppWidgetProvider` in `widget/`, notification deep links, or any exported component. | Never use `LocalBroadcastManager` (use Kotlin `Flow`). Keep `android:exported="false"` on all components **except** the launcher activity (`MainActivity`), home screen widget receivers (`AppWidgetProvider`), widget configuration activities (`APPWIDGET_CONFIGURE`, e.g., `PrayerTimesWidgetConfigActivity`), and strictly required system-broadcast receivers (validate incoming `Intent` actions, use explicit `Intent`s and `FLAG_IMMUTABLE` on `PendingIntent`s). |
| **`r8-analyzer`** | Pre-release R8/ProGuard audits, Gradle optimization config, keep-rule bloat checks. | Audit/recommend only unless asked to edit. Check AGP version first (on AGP 9.3+, prefer `optimization { enable = true }` and `:app:analyzeReleaseR8Config`; on older AGP, ask before temporarily modifying `settings.gradle.kts`). |
| **`android-cli`** *(optional CLI tooling)* | If installed in the environment: docs lookup (`docs`), emulator/build/run workflows, APK/R8 inspection, and `android skills update --all`. | Optional for IDE-only sessions; when unavailable, fall back to official Android documentation (`developer.android.com` `.md` pages) and Gradle CLI. |

## 3. Package Structure (`Package-by-Feature`)
```text
app/src/main/java/com/kbseyam/prayertimes/
├── core/                       # Shared across 2 or more features (and widget); no upward imports
│   ├── alarm/                  # Prayer alarm scheduling, BroadcastReceivers, PrayerNotificationIntentFactory
│   ├── data/                   # Shared repositories, data sources, WidgetRefresher boundary
│   ├── database/               # Room database, DAOs, entities
│   ├── datastore/              # Preferences DataStore, settings models, cold-start UserPreferences cache
│   ├── di/                     # App-wide Hilt modules (including CoroutineDispatcher qualifiers)
│   ├── location/               # On-demand location provider & fallback resolution
│   ├── model/                  # Shared domain models (no R/Context dependencies; allows @Immutable & CountryDisplayNameCache)
│   ├── prayer/                 # adhan2 integration & pure offline prayer calculation logic
│   └── ui/
│       ├── components/         # Thin reusable wrappers (M3E APIs, permission helpers, EdgeToEdgeUtils, DesktopAdaptiveComponents, AdaptiveGrid, FormFactorPreviews)
│       ├── model/              # Android string-resource & Context display extensions for core/model types
│       ├── prayer/             # Shared prayer & Hijri/Gregorian display formatters/components
│       └── theme/              # MaterialExpressiveTheme, Dynamic Color, ExtendedColors, Shape, typography helpers
├── feature/                    # Self-contained application features
│   ├── citysearch/             # Offline city search & selection (manual / saved city)
│   ├── prayertimes/            # Today's prayer schedule & live countdown
│   ├── qibla/                  # Compass & Qibla bearing
│   ├── savedcities/            # Saved multi-city prayer schedules
│   ├── settings/               # Calculation settings, theme, Hijri offset, alarms/
│   └── widgetconfig/           # Home screen widget configuration activity & preview UI
│       ├── data/               # Feature-local data sources/repositories (only if not shared)
│       ├── di/                 # Feature-scoped Hilt bindings
│       ├── domain/             # Concrete UseCases & feature domain logic
│       └── presentation/       # Screen, ViewModel, UiState, display formatters, feature-local components
├── widget/                     # Home screen widgets (Glance + WorkManager, WidgetPreviewAnnotations; may depend on core/, never on feature/ or MainActivity)
├── navigation/                 # Navigation 3 (centralized graph, type-safe keys, Back Stack, AlarmNavigationModule)
├── MainActivity.kt
└── PrayerTimesApplication.kt   # Manual WorkManager Configuration.Provider initialization

app/src/main/assets/cities.db   # Bundled offline city database
app/src/main/baseline-prof.txt  # Startup baseline profile
app/proguard-rules.pro          # Active R8 keep-rules file (referenced by app/build.gradle.kts)
app/src/main/keepRules/rules.keep # Currently commented-out AGP keep-rules template
app/src/main/res/drawable-ldrtl/ & values-sw600dp/ # RTL drawables & tablet resource qualifiers
app/src/screenshotTest/         # Compose Screenshot Testing (form factor & adaptive previews)
app/src/screenshotTestDefaultDebug/reference/ # Golden reference screenshots
app/src/test/                   # JVM unit tests
app/src/androidTest/            # Instrumented & Compose UI tests
```

Keep feature packages under `feature/` completely decoupled—no feature may import directly from another feature (`feature/<feature_a>` must never import from `feature/<feature_b>`). General features must use `core/data/WidgetRefresher` (not `widget/PrayerTimesWidgetUpdater`); only `feature/widgetconfig` is permitted to import `widget/` preview/config helpers directly (keeping Glance state reads behind `PrayerTimesWidgetUpdater`). `core/` and `widget/` must never import upward into `feature/`, `navigation/`, or `MainActivity` — cross-layer hooks use boundary interfaces in `core/` (e.g., `core/data/WidgetRefresher`, `core/alarm/PrayerNotificationIntentFactory`) bound via Hilt in `widget/di/WidgetModule.kt` and `navigation/AlarmNavigationModule.kt`. Extract shared models, repositories, or UI into `core/`, and wire cross-feature routing centrally in `navigation/`.

## 4. Architecture Decisions & Engineering Guardrails (Locked)
- **MVVM without unified `Action` class:** Expose direct functions on ViewModels. One-shot UI side effects may use `Channel`-backed `*Event` sealed interfaces (e.g., `CitySearchEvent`, `WidgetConfigEvent`).
- **Interfaces at boundaries only:** Define interfaces for repositories and external/hardware/platform boundaries (e.g., location provider, alarm scheduler, clock/time source, `WidgetRefresher`, `PrayerNotificationIntentFactory`, repositories). Keep pure prayer calculators/formatters and all `UseCases` as concrete classes (no unnecessary `Impl` pairs).
- **Domain vs. UI Separation:**
  - Keep business logic, prayer comparisons, countdown math, and domain state (`core/model/`, `core/prayer/`, `core/location/`) strictly on raw domain and time types (e.g., `Instant`, `LocalDate`, `LocalTime`, `Duration`, `LocationError`). **Pragmatic exceptions:** `androidx.compose.runtime.Immutable` in `core/model/`, `Locale.getDisplayCountry` caching in `core/model/CountryDisplayNameCache.kt`, and `android.hardware.GeomagneticField` in `feature/qibla/domain/usecase/CalculateQiblaUseCase.kt`.
  - Restrict all user-facing display formatting (12h/24h strings, countdown text, localized prayer names, Hijri/Gregorian dates, `@StringRes` lookups, `Context`-based localization) to `core/ui/`, `presentation/`, and `widget/`. **Exception:** `core/alarm/` (`PrayerAlarmReceiver`, `PrayerAlarmSchedulerImpl`) may use `R` and `core/ui/model/` helpers directly as a localized platform-notification boundary.
- **State, DI & Code Completeness:**
  - Expose UI state via immutable `StateFlow<*UiState>` with explicit loading, content, and error states.
  - Always inject coroutine dispatchers via Hilt (never hardcode `Dispatchers.IO` / `Dispatchers.Default` inside repositories, alarms, widgets, or use cases).
  - Core engines (`core/prayer/`, `core/alarm/`, `core/location/`) must stay testable and cleanly decoupled from UI layers.
  - Deliver complete implementations without `TODO` placeholders.
- **Cold-start preferences cache exception:** `DataStoreManager` maintains a synchronous `SharedPreferences` mirror (`user_preferences_cache`) of `UserPreferences` strictly for zero-flash cold-start hydration (theme, initial location/schedule, widget config, and widget fallback) before the first DataStore emission. Keep Preferences DataStore as the single source of truth for all reactive streams and writes.
- **Lifecycle, Battery & Location Hygiene:**
  - Pause active UI/polling work (such as 1-second countdown tickers or compass sensors) whenever the app or screen is inactive (`repeatOnLifecycle(Lifecycle.State.STARTED)` or `collectAsStateWithLifecycle()`; Glance `provideContent` may use `collectAsState` since it has no `LifecycleOwner`).
  - Fetch location **on demand only** — never run continuous background location tracking. Handle missing/denied location permissions gracefully with manual fallback.
  - Configuration changes / screen rotation must not re-trigger redundant location fetches or alarm reschedules.
- **Localization:** Never hardcode user-facing text in Kotlin source files; declare all strings in `res/values/strings.xml` (and localized resource folders).
- **Permissions:** The UI layer checks/requests runtime permissions and pushes the freshly evaluated 3-state `PermissionStatus` (`GRANTED`, `DENIED`, `PERMANENTLY_DENIED`) to the `ViewModel` on launch, permission callback, and `ON_RESUME` (`LifecycleResumeEffect`) with no stale caching and no retry loops. Keep `SecurityException` handling at the `core/location/` and `core/alarm/` boundaries as a last line of defense.
- **Verification:** Always verify code changes by running a build or relevant tests (e.g., `./gradlew assembleDebug` or targeted unit tests) before completing a task.

## 5. Material 3 Expressive Rules & Mapping
- **Theme (`core/ui/theme`):**
  - Use `MaterialExpressiveTheme` with `MotionScheme.expressive()` and `MaterialTheme.motionScheme` (do **not** use deprecated `LocalMotionScheme`).
  - Use `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)` directly (no fallback palettes, no `SDK_INT` checks since `minSdk = 31`; `core/ui/theme/Color.kt` holds only fixed semantic `ExtendedColors` tokens).
  - Use `Typography(fontFamily = FontFamily.Default)` so standard and `*Emphasized` styles stay aligned (with `TextStyle.withTabularFigures()` for tabular numerals).
  - Keep fixed domain semantic colors (e.g., active/next prayer highlight or status tokens) centralized in `core/ui/theme`, separate from dynamic surface roles.
- **Wrapper isolation (`core/ui/components`):** Wrap alpha/experimental APIs (`ScrollField`, `LoadingIndicator`, `ContainedLoadingIndicator`, `SegmentedListItem`, `SplitButtonLayout`, `HorizontalFloatingToolbar`, etc.) with narrowly scoped `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` annotations where required.
- **Navigation transitions:** Use custom `MaterialTheme.motionScheme`-driven `resolveNavigationTransition` / `horizontalSlideTransform` (or `HorizontalSharedAxisNavigationTransitions` / `FadeThroughNavigationTransitions`) with `NavDisplay` and Predictive Back.
- **Material 3 Expressive API guardrails:**
  - Use `SplitButtonLayout` (not renamed `SplitButton`).
  - Use `SliderState`-based `Slider` if a slider is ever used (stateless overload deprecated).
  - Use `TextFieldState`-based `TextField` / `OutlinedTextField` (value/onValueChange deprecated).
  - Prefer `Shapes.full` / `Shapes.none` and `ShapeDefaults.Full` / `ShapeDefaults.None` where appropriate.
- **Motion discipline:** Keep `MotionScheme.expressive()` and `flingBehavior` on UI chrome, buttons, navigation, and pickers. Avoid decorative spring overshoot on precision indicators (such as a Qibla needle).
- **Typography & BiDi specifics:** Apply `fontFeatureSettings = "tnum"` (via `TextStyle.withTabularFigures()`) to prayer times, signed offsets, and live countdown timers. Use `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)` for composable numeric/timer rows, and wrap inline formatted times (`05:14`, `01:23:45`), relative-time numbers, signed Hijri/minute offsets (`+1`, `-2`), and embedded Latin units/abbreviations (`AM/PM`, coordinates) with Unicode LTR isolates (`\u2066...\u2069`) per `arabic-rtl-compose`.

## 6. Locked Product & Platform Decisions
- **Gradle / Dependency alignment:** Locked on AGP with built-in Kotlin, `minSdk = 31`, Material 3 Expressive alpha line, Navigation 3, and release `optimization { enable = true }`; exact versions live exclusively in `gradle/libs.versions.toml` and `app/build.gradle.kts`.
- **App locales & numeral style:** Supported locales are English (`values/`) and Arabic (`values-ar/`). Formatted dates, prayer times, and countdowns use locale-default numerals (`DecimalStyle.of(locale)` / `NumberFormat.getInstance(locale)`).
- **Alarm & notification behavior:** Use `setExactAndAllowWhileIdle` when exact alarms are allowed with automatic fallback to inexact `setAndAllowWhileIdle` otherwise (and on `SecurityException`). Post prayer alerts to a single notification channel (`prayer_adhan_channel`) using the system default notification sound. Reschedule on boot, time/timezone change, locale change, package replacement, and exact-alarm permission state changes via `PrayerBootAndChangeReceiver`.
- **Widget stack:** Home screen widgets use **Jetpack Glance** (`SizeMode.Exact`) with horizontal/vertical resizing (`prayer_times_widget_info.xml`), dynamic system color aliases in `res/values/colors.xml` (`widget_light_*` / `widget_dark_*` mapped to `@android:color/system_*` for Glance `ColorProviders`, except the 8 `*_error*` tokens which use static hex colors since API 31 lacks `system_error_*`), **WorkManager** (`WidgetUpdateWorker`, with default `WorkManagerInitializer` disabled in `AndroidManifest.xml` and custom `Configuration.Provider` in `PrayerTimesApplication.kt`, delaying initial `syncScheduleWithWidgetPresence` by 3s and refreshing widgets on night-mode configuration changes) for periodic and prayer-transition refreshes, and an exported `APPWIDGET_CONFIGURE` activity (`PrayerTimesWidgetConfigActivity`).
