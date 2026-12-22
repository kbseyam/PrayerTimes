# AGENTS.md — Prayer Times (Android)

Project-specific rules and architecture decisions for this offline-first **Prayer Times** Android app (`com.kbseyam.prayertimes`). When this file defines a specific decision or guardrail, it takes precedence over any general or official skill.

## 1. Tech Stack & SDK Targets
- **Module & Activity structure:** Single-module Android app (`:app`), single-activity (`MainActivity.kt`), `PrayerTimesApplication.kt`, Kotlin + Jetpack Compose.
- **SDK:** `minSdk = 31` (Android 12+), `compileSdk = 37.2` (required for latest `material3` 1.6.0-alpha and Navigation 3 UI; also satisfies `edge-to-edge` 35+ and `navigation-event` 36+ requirements).
- **UI library:** **Material 3 Expressive** — target **`androidx.compose.material3:material3:1.6.0-alpha03`** (do not downgrade to stable `1.5.0` or add pre-API 31 fallbacks).
- **DI & Codegen:** **Hilt** with **KSP** exclusively (never `kapt`).
- **Navigation:** **Navigation 3** (`NavDisplay`, type-safe keys, Back Stack, Predictive Back).
- **Persistence:** **Room** (`core/database/`) + **Preferences DataStore** (`core/datastore/`, single instance app-wide).
- **Prayer Engine:** **`adhan2`** for offline prayer time calculations (`core/prayer/`).
- **Widgets & Alarms:** Home screen widgets (`widget/`) and system-scheduled prayer alarms/notifications (`core/alarm/`).
- **Dependency hygiene:** Always inspect `gradle/libs.versions.toml` and `app/build.gradle.kts` first. Never add new libraries or upgrade major/alpha versions silently — confirm via `grill-me` first, then add approved dependencies cleanly to `gradle/libs.versions.toml`.

## 2. Installed Skills & Routing Rules
Always consult the matching installed skill before planning, editing, or auditing code in its domain:

### Custom General Skills
- **`grill-me`** — Invoke **before** writing code or choosing an approach whenever a decision has multiple valid options, version/API trade-offs, ambiguity, new dependencies, or is listed under **Pending Decisions**.
  - **Do NOT re-ask** decisions already locked in this `AGENTS.md` (e.g., `minSdk = 31`, `compileSdk = 37.2`, `material3:1.6.0-alpha03`, `KSP` only, `adhan2`, `Package-by-Feature`, direct ViewModel functions, on-demand location only).
  - **Ask before editing:** Pause and interview the user one concise choice set at a time, give a clear recommendation for each option, and wait for confirmation before applying changes.
  - **No silent defaults:** Never silently resolve an open choice or compatibility fork (e.g., adding dependencies, changing Gradle/SDK versions if the repo differs, or picking unresolved prayer/notification defaults).
- **`material3-expressive`** — Any Compose UI, theme, dynamic color, typography, shape, motion, or Material 3 Expressive component work.
- **`arabic-rtl-compose`** — Any strings, localization, RTL layout, icon mirroring, BiDi isolation, `tnum`, Hijri/Gregorian formatting, or Arabic/LTR previews.

### Official Android Skills (`android/skills`)
| Skill | When to Invoke | Project-Specific Guardrail |
| :--- | :--- | :--- |
| **`navigation-3`** | Routes, `NavDisplay`, `entryProvider`, back stack, transitions, Predictive Back, modal/overlay flows. | Single-module `:app` with **Hilt** (ignore Koin modular examples). Keep cross-feature routing centralized in `navigation/`. |
| **`navigation-event`** | Only if custom non-Nav3 back gestures or swipe-progress interception are explicitly needed. | **Navigation 3 is in use:** prefer Nav 3's built-in back handling instead of adding manual low-level `NavigationEventDispatcher`s. Keep `enableOnBackInvokedCallback` enabled (never set `"false"`). |
| **`adaptive`** | Orientation changes, foldables/tablets, window resizing, letterboxing prevention, state preservation. | Preserve active screen state across configuration changes. If multi-pane is ever requested, use Nav 3 `SceneStrategy` — never `ListDetailPaneScaffold` or `SupportingPaneScaffold`. |
| **`edge-to-edge`** | `MainActivity`, `enableEdgeToEdge()`, system bar icon contrast, insets for toolbars, navigation bars, and scrollable lists. | Apply insets using **one** method only (no double padding; never pad parent containers). Keep status/nav bar icon lightness aligned with the app's **selected** `System / Dark / Light` theme, not only the device theme. |
| **`jetpack-compose-performance`** | Any `@Composable`, fast-path `Canvas` (e.g., Qibla compass or prayer progress arc), live countdown ticker, animation, or list review. | Keep live countdown ticks and sensor/compass updates scoped narrowly (or inside Layout/Draw phase) so parent screens do not recompose every second/frame. |
| **`anr-audit-and-fix`** | Auditing blocking calls or diagnosing ANR traces/dumps. | Focus audits on `Room`/`DataStore` I/O, `BroadcastReceiver` execution in `core/alarm/` (use `goAsync()` / offload off main thread), widget updates (`widget/`), and location lookups — zero main-thread blocking. |
| **`android-permissions-security`** | Location (`ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`), `POST_NOTIFICATIONS`, and exact alarm (`SCHEDULE_EXACT_ALARM`) flows, denied/permanently-denied handling, manifest checks. | Follow a 3-state runtime flow (granted / denied / permanently denied) with **no infinite retry loops** and **no stale in-memory permission caching** — re-check required permissions on `ON_RESUME` and before protected actions. Provide graceful fallbacks (e.g., manual city selection) when location permission is unavailable. |
| **`android-intent-security`** | `AlarmManager` `PendingIntent`s, `BroadcastReceiver`s in `core/alarm/`, `AppWidgetProvider` in `widget/`, notification deep links, or any exported component. | Never use `LocalBroadcastManager` (use Kotlin `Flow`). Keep `android:exported="false"` on all components **except** the launcher activity, home screen widget receivers (`AppWidgetProvider`), and strictly required system-broadcast receivers (validate incoming `Intent` actions, use explicit `Intent`s and `FLAG_IMMUTABLE` on `PendingIntent`s). |
| **`r8-analyzer`** | Pre-release R8/ProGuard audits, Gradle optimization config, keep-rule bloat checks. | Audit/recommend only unless asked to edit. Check AGP version first (on AGP 9.3+, prefer `optimization { enable = true }` and `:app:analyzeReleaseR8Config`; on older AGP, ask before temporarily modifying `settings.gradle.kts`). |
| **`android-cli`** *(optional CLI tooling)* | If installed in the environment: docs lookup (`docs`), emulator/build/run workflows, APK/R8 inspection, and `android skills update --all`. | Optional for IDE-only sessions; when unavailable, fall back to official Android documentation (`developer.android.com` `.md` pages) and Gradle CLI. |

## 3. Package Structure (`Package-by-Feature`)
```text
app/src/main/java/com/kbseyam/prayertimes/
├── core/                       # Shared across 2 or more features (and widget)
│   ├── alarm/                  # Prayer alarm scheduling, BroadcastReceivers, notification triggers
│   ├── data/                   # Shared repositories & data sources
│   ├── database/               # Room database, DAOs, entities
│   ├── datastore/              # Preferences DataStore & settings models
│   ├── di/                     # App-wide Hilt modules (including CoroutineDispatcher qualifiers)
│   ├── location/               # On-demand location provider & fallback resolution
│   ├── model/                  # Shared raw domain models
│   ├── prayer/                 # adhan2 integration & pure offline prayer calculation logic
│   └── ui/
│       ├── components/         # Thin reusable wrappers isolating experimental/alpha Material 3 Expressive APIs
│       └── theme/              # MaterialExpressiveTheme, Dynamic Color, semantic tokens, typography helpers
├── feature/                    # Self-contained application features
│   └── <feature_name>/
│       ├── data/               # Feature-local data sources/repositories (only if not shared)
│       ├── di/                 # Feature-scoped Hilt bindings
│       ├── domain/             # Concrete UseCases & feature domain logic
│       └── presentation/       # Screen, ViewModel, UiState, display formatters, feature-local components
├── widget/                     # Home screen widgets (may depend on core/, never on feature/)
├── navigation/                 # Navigation 3 (centralized graph, type-safe keys, Back Stack, transitions)
├── MainActivity.kt
└── PrayerTimesApplication.kt
```

Keep feature packages under `feature/` completely decoupled—no feature may import directly from another feature (`feature/<feature_a>` must never import from `feature/<feature_b>`). Extract shared models, repositories, or UI into `core/`, and wire cross-feature routing centrally in `navigation/`.

## 4. Architecture Decisions & Engineering Guardrails (Locked)
- **MVVM without unified `Action` class:** Expose direct functions on ViewModels.
- **Interfaces at boundaries only:** Define interfaces for repositories and external/hardware/platform boundaries (e.g., location provider, alarm scheduler, clock/time source, repositories). Keep pure prayer calculators/formatters and all `UseCases` as concrete classes (no unnecessary `Impl` pairs).
- **Domain vs. UI Separation:**
  - Keep business logic, prayer comparisons, countdown math, and domain state strictly on raw domain and time types (e.g., `Instant`, `LocalDate`, `LocalTime`, `Duration`).
  - Restrict all user-facing display formatting (12h/24h strings, countdown text, localized prayer names, Hijri/Gregorian dates) to `presentation/` (and `widget/`).
- **State, DI & Code Completeness:**
  - Expose UI state via immutable `StateFlow<*UiState>` with explicit loading, content, and error states.
  - Always inject coroutine dispatchers via Hilt (never hardcode `Dispatchers.IO` / `Dispatchers.Default` inside repositories, alarms, or use cases).
  - Core engines (`core/prayer/`, `core/alarm/`, `core/location/`) must stay testable and cleanly decoupled from UI layers.
  - Deliver complete implementations without `TODO` placeholders.
- **Lifecycle, Battery & Location Hygiene:**
  - Pause active UI/polling work (such as 1-second countdown tickers or compass sensors) whenever the app or screen is inactive (`repeatOnLifecycle(Lifecycle.State.STARTED)` or `collectAsStateWithLifecycle()`).
  - Fetch location **on demand only** — never run continuous background location tracking. Handle missing/denied location permissions gracefully with manual fallback.
  - Configuration changes / screen rotation must not re-trigger redundant location fetches or alarm reschedules.
- **Localization:** Never hardcode user-facing text in Kotlin source files; declare all strings in `res/values/strings.xml` (and localized resource folders).
- **Permissions:** The UI layer checks/requests runtime permissions and pushes the freshly evaluated 3-state result to the `ViewModel` on launch, permission callback, and `ON_RESUME` (no stale caching, no retry loops). Keep `SecurityException` handling at the `core/location/` and `core/alarm/` boundaries as a last line of defense.
- **Verification:** Always verify code changes by running a build or relevant tests (e.g., `./gradlew assembleDebug` or targeted unit tests) before completing a task.

## 5. Material 3 Expressive (`1.6.0-alpha03`) Rules & Mapping
- **Theme (`core/ui/theme`):**
  - Use `MaterialExpressiveTheme` with `MotionScheme.expressive()` and `MaterialTheme.motionScheme` (do **not** use deprecated `LocalMotionScheme`).
  - Use `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)` directly (no `Color.kt` fallback palettes, no `SDK_INT` checks since `minSdk = 31`).
  - Use `Typography(fontFamily = ...)` so standard and `*Emphasized` styles stay aligned.
  - Keep fixed domain semantic colors (e.g., active/next prayer highlight or status tokens) centralized in `core/ui/theme`, separate from dynamic surface roles.
- **Wrapper isolation (`core/ui/components`):** Wrap alpha/experimental APIs (`ScrollField`, `LoadingIndicator`, `ContainedLoadingIndicator`, `SegmentedListItem`, `SplitButtonLayout`, `HorizontalFloatingToolbar`, etc.) with narrowly scoped `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` annotations where required.
- **Navigation transitions:** Prefer `HorizontalSharedAxisNavigationTransitions` / `FadeThroughNavigationTransitions` with `NavDisplay` and Predictive Back.
- **`1.6.0-alpha03` API guardrails:**
  - Use `SplitButtonLayout` (not renamed `SplitButton`).
  - Use `SliderState`-based `Slider` if a slider is ever used (stateless overload deprecated).
  - Use `TextFieldState`-based `TextField` / `OutlinedTextField` if a text field is ever used (value/onValueChange deprecated).
  - Prefer `Shapes.full` / `Shapes.none` and `ShapeDefaults.Full` / `ShapeDefaults.None` where appropriate.
- **Motion discipline:** Keep `MotionScheme.expressive()` and `flingBehavior` on UI chrome, buttons, navigation, and pickers. Avoid decorative spring overshoot on precision indicators (such as a Qibla needle).
- **Typography & BiDi specifics:** Apply `fontFeatureSettings = "tnum"` to prayer times and live countdown timers. Isolate formatted times (`05:14`, `01:23:45`), signed Hijri/minute offsets (`+1`, `-2`), and embedded Latin units/abbreviations (`AM/PM`, coordinates) per `arabic-rtl-compose`.

## 6. Pending Decisions (Confirm Before Implementing Affected Files)
- **Gradle / Dependency alignment:** Verify whether `gradle/libs.versions.toml` and `app/build.gradle.kts` are already on `minSdk = 31`, `compileSdk = 37.2`, `material3:1.6.0-alpha03`, and `Navigation 3` before modifying build files.
- **App locales & numeral style:** Confirm supported locales (e.g., English `values` + Arabic `values-ar`) and Western (`0-9`) vs. Eastern Arabic (`٠-٩`) digits for prayer times and countdowns.
- **Alarm & notification behavior:** Confirm exact alarm fallback policy (`SCHEDULE_EXACT_ALARM` vs. inexact alarms), Adhan audio/notification channel rules, and `BOOT_COMPLETED` / time-change rescheduling behavior.
- **Widget stack:** Confirm whether `widget/` uses Jetpack Glance (and resizable widget constraints) or RemoteViews.
