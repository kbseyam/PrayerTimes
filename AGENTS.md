# AGENTS.md - Android Project Engineering Guidelines & Architecture Rules

You are acting as a **Senior Android Engineer** working on this production-grade, offline-first **Prayer Times Android App**. Every feature, modification, or bug fix you implement **must strictly adhere** to the architecture, tech stack, and critical rules defined below.

---

## 1. Tech Stack & Core Libraries (Strict Enforcement)
- **UI Framework:** Jetpack Compose with **Material 3 Expressive** (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), Material Icons Extended, and the strict UI design system guidelines outlined in Section 3.
- **Navigation:** Google's Type-Safe Navigation (`androidx.navigation:navigation-compose` with `kotlinx-serialization` for route objects).
- **Dependency Injection:** Dagger Hilt (`com.google.dagger.hilt.android`) using **KSP** exclusively (NEVER `kapt`).
- **Time & Date:** `kotlinx-datetime` combined natively with Java 8+ `java.time` (`LocalDate`, `LocalTime`, `Instant`, `Duration`, `HijrahChronology`, `ZoneId`). All calculations must be timezone-aware based on active coordinates.
- **Prayer Calculation (Offline):** `com.batoulapps.adhan:adhan2`.
- **Location:** `com.google.android.gms:play-services-location` with `kotlinx-coroutines-play-services` (on-demand fetching only), paired with modern Android `Geocoder` with full `try-catch` exception safety and DataStore fallback.
- **Local Storage:** Jetpack `Preferences DataStore` (`androidx.datastore:datastore-preferences`).

---

## 2. Mandatory Architectural Rules & Code Quality

### A. NEVER USE HARDCODED STRINGS
- **NEVER** use hardcoded strings in Compose UI or Kotlin files.
- All user-facing text, labels, and messages **must** be declared in `res/values/strings.xml` and accessed via `stringResource(R.string...)` to maintain full Arabic/English localization readiness.

### B. NEVER MIX UNRELATED FEATURE LOGIC
- Organize code under clear packages (`core/model`, `core/di`, `core/datastore`, `core/location`, `core/prayer`, `feature/<name>`).
- Every feature module/package must have its own strictly independent Repositories, ViewModels, and granular Use Cases. **NEVER mix unrelated feature logic.**

### C. NEVER PERFORM LOGIC ON FORMATTED TIME STRINGS
- **NEVER** perform calculations, business logic, comparisons, or state logic on formatted time strings.
- Domain logic, Use Cases, models, and ViewModels operate exclusively on raw time objects (`Instant`, `LocalTime`, `Duration`, `LocalDate`).
- Formatting into display strings is **strictly restricted** to the UI/Presentation layer using device locale and `stringResource`.

### D. NEVER LEAVE HEAVY BACKGROUND RESOURCES RUNNING
- **NEVER** keep heavy resource consumers (live countdown tickers `delay(1000)` and active GPS polling) active when the app or screen enters the background (`ON_STOP`); they **must** pause to preserve battery.
- Silent background operations (DataStore reading/writing, local caching, and future background WorkManager tasks / Widget updates) are fully permitted.

### E. NEVER RUN CONTINUOUS BACKGROUND LOCATION TRACKING
- **NEVER** run continuous background location tracking or idle GPS polling. Location fetching is strictly *on-demand* (app launch, manual refresh button, or explicit triggers).
- If location permission (`ACCESS_FINE_LOCATION`) is denied, gracefully fall back to cached DataStore coordinates or a sensible default location (e.g., Makkah/Riyadh) without entering an infinite loading state.

### F. NEVER LEAVE PLACEHOLDERS OR INCOMPLETE CODE
- Inject Coroutine Dispatchers (`@IoDispatcher`, `@MainDispatcher`) via Hilt into all Use Cases and Repositories.
- Use a `Resource<T>` sealed class (`Success`, `Error`, `Loading`) across data and domain layers.
- **NEVER** leave `// TODO` placeholders; write **complete, production-ready code** every time.

---

## 3. UI & Material 3 Expressive Design System Guidelines
*These rules apply to all Jetpack Compose UI components, screens, themes, and previews inside this module. They override general architecture rules for UI-layer concerns.*

### A. NEVER HARDCODE COLORS OR MISPAIR CONTAINERS
- **NEVER hardcode hex colors** (`Color(0xFF...)`) or use `Color.White`, `Color.Black`, or `Color.Gray` inside composables.
- Always source colors semantically from `MaterialTheme.colorScheme` and strictly pair container tokens with their matching `on*` content tokens:
    - **Page backgrounds:** `MaterialTheme.colorScheme.background` or `surface` with `onSurface` / `onSurfaceVariant` text.
    - **Elevated containers/cards:** `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest` (use tonal surface containers to establish hierarchy rather than drop shadows).
    - **Primary actions & hero accents:** `primary` with `onPrimary` content; `primaryContainer` with `onPrimaryContainer` for high-emphasis cards or FABs (**NEVER** place `primary` text directly on `primaryContainer`).
    - **Secondary/subtle containers:** `secondaryContainer` with `onSecondaryContainer`.
    - **Expressive highlights & badges:** `tertiary` / `tertiaryContainer` with matching `onTertiary*` tokens.
    - **Borders and dividers:** `outlineVariant` for decorative dividers; `outline` for interactive boundaries (e.g., `OutlinedTextField`).
    - **Disabled states:** **NEVER** apply arbitrary `.alpha(...)` modifiers to simulate disabled UI; pass `enabled = false` to M3 components or use `onSurface.copy(alpha = 0.38f)` per M3 disabled state specs.
- Support `dynamicDarkColorScheme` / `dynamicLightColorScheme` on Android 12+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`) with a curated static M3 `ColorScheme` fallback.
- Use `contentColorFor(backgroundColor)` when building custom containers that accept arbitrary background colors.

### B. NEVER USE RAW TYPOGRAPHY OR ARBITRARY SHAPES
- **NEVER use raw `TextStyle` or hardcoded `fontSize` / `fontWeight` overrides** inside composables; define all scales in `MaterialTheme.typography`.
- Map text strictly to `MaterialTheme.typography` roles (preferring `*Emphasized` variants where supported for hero metrics and expressive headers):
    - **Hero / expressive display metrics:** `displayLarge`, `displayMedium`, `displaySmall`
    - **Screen & top app bar headers:** `headlineLarge`, `headlineMedium`, `headlineSmall`, or `titleLarge`
    - **Card titles / section headers:** `titleMedium` or `titleSmall`
    - **Primary body copy:** `bodyLarge` or `bodyMedium`
    - **Metadata, timestamps, captions:** `bodySmall` or `labelSmall`
    - **Buttons, badges, tabs:** `labelLarge` or `labelMedium`
- **Shapes & Morphing:**
    - Source corner radii **NEVER** from raw `RoundedCornerShape(...)`, but strictly from `MaterialTheme.shapes` (`extraSmall` = 4.dp, `small` = 8.dp, `medium` = 12.dp, `large` = 16.dp, `extraLarge` = 28.dp, `extraLargeIncreased` = 32.dp, `extraExtraLarge` = 48.dp).
    - Use `CircleShape` (`50%` / `full`) for pill buttons, badges, and standard avatars, or `MaterialShapes` polygon/organic shapes for expressive avatar frames and `LoadingIndicator`.
    - Reserve `extraLarge` (`28.dp`) for bottom sheets, dialogs, and hero cards.
    - Where supported (e.g., `ButtonGroup`, `SegmentedButton`, `ButtonDefaults.shapesFor(...)`), animate corner radius transitions smoothly between resting and pressed/selected states rather than snapping.

### C. NEVER USE ARBITRARY SPACING OR FIXED COMPONENT HEIGHTS
- **NEVER use arbitrary spacing values** like `5.dp`, `10.dp`, `13.dp`, or `18.dp` (exception: `1.dp` hairline dividers/borders and `2.dp` micro-gaps). Stick strictly to this scale:
    - `2.dp` — Micro gap (badge offset, tight icon-to-text inline indicator)
    - `4.dp` — Extra-small (tight vertical spacing between related labels, chip internal gaps)
    - `8.dp` — Small (icon-to-label gap inside buttons/rows, compact list item vertical spacing)
    - `12.dp` — Medium-small (gap between cards in dense lists, internal padding of compact containers)
    - `16.dp` — Medium / Default (standard screen horizontal margins on Compact phones, standard card internal padding, section gaps)
    - `24.dp` — Large (horizontal margins on Medium/Expanded screens, major section separation, dialog/bottom-sheet padding)
    - `32.dp` — Extra-large (hero section spacing, empty-state vertical breathing room)
    - `48.dp` — Double-XL (large top/bottom scroll clearance above floating toolbars/FABs)
- **Screen & Container Padding Rules:**
    - **Screen Horizontal Margins:** `16.dp` on Compact width (`< 600.dp`), `24.dp` on Medium/Expanded widths (`>= 600.dp`).
    - **Card Internal Padding:** `16.dp` standard (`12.dp` for dense data rows, `20.dp`–`24.dp` for hero/featured cards).
    - **Scrollable Bottom Clearance:** Always add `80.dp`–`96.dp` bottom content padding in `LazyColumn` / `verticalScroll` when a `FloatingActionButton` or `HorizontalFloatingToolbar` is present so the last item is never obscured.
- **Touch Targets & Standard Component Sizes:**
    - **Minimum Touch Target (`48.dp × 48.dp`):** Built-in M3 interactive components (`Button`, `IconButton`, `FilterChip`) enforce `48.dp` touch bounds automatically via `minimumInteractiveComponentSize()`—**NEVER** override their visual height with `defaultMinSize(minHeight = 48.dp)`. For *custom* `.clickable` / `.toggleable` elements, always preserve `Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` and separate adjacent touch targets by at least `8.dp`.
    - **Icon Sizes:**
        - `16.dp` — Inline metadata icons, small badges, trailing chip icons
        - `18.dp` — Button leading icons (`ButtonDefaults.IconSize`)
        - `20.dp` — Text field leading/trailing icons, compact list indicators
        - `24.dp` — Standard UI icons (`TopAppBar`, `NavigationBar`, `IconButton`, `ListItem` leading icon)
        - `32.dp`–`40.dp` — Feature tile icons inside `48.dp`–`56.dp` tonal containers
        - `48.dp`–`64.dp` — Empty-state or onboarding hero illustrations
    - **Avatars & Thumbnails:** `32.dp` (compact/comment), `40.dp` (standard `ListItem` avatar), `56.dp` (card thumbnail), `72.dp`–`96.dp` (profile header).
    - **Component Heights:** **NEVER** use fixed `.height(...)` modifiers on text or list containers that will clip scaled fonts; use minimum heights instead:
        - Standard `Button` / `OutlinedButton` / `FilledTonalButton`: `40.dp` default visual height (`32.dp` XS, `56.dp` M, `96.dp` L in M3 Expressive sizing tiers)
        - `FilterChip` / `InputChip`: `32.dp` visual height (`48.dp` touch bounds)
        - `OutlinedTextField` / `TextField`: `56.dp` minimum height
        - `ListItem`: `56.dp` minHeight (1-line), `72.dp` minHeight (2-line), `88.dp` minHeight (3-line)
        - `HorizontalDivider`: `1.dp` thickness with `MaterialTheme.colorScheme.outlineVariant`
- **Elevation & Borders:**
    - Rely on **tonal surface shifts** (`surfaceContainerLow` on `surface`) instead of shadow elevation (`0.dp` shadow).
    - Reserve shadow elevation (`1.dp`–`3.dp`) strictly for floating elements (`FloatingActionButton`, `HorizontalFloatingToolbar`, sticky headers) or `ElevatedCard`.
    - Outlined cards/containers use `BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)`.

### D. NEVER IMPORT LEGACY MATERIAL 2 COMPONENTS
- Import exclusively from `androidx.compose.material3.*` (and `androidx.compose.material3.adaptive.*`). **NEVER import from `androidx.compose.material.*`** (except `androidx.compose.material.icons.*`).
- Prefer **Material 3 Expressive** components for richer hierarchy and interaction:
    - **Toolbars & Actions:** Use `HorizontalFloatingToolbar` / `VerticalFloatingToolbar` for contextual floating action groups; use `SplitButtonLayout` (`FilledSplitButton`, `TonalSplitButton`, `OutlinedSplitButton`) when pairing a primary action with a dropdown menu.
    - **Button Groups & Selection:** Use `SingleChoiceSegmentedButtonRow` / `MultiChoiceSegmentedButtonRow` or `ButtonGroup` for connected toggle options.
    - **FABs:** Use `ExtendedFloatingActionButton`, `LargeFloatingActionButton`, or `FloatingActionButtonMenu` when expanding a primary action into sub-actions.
    - **Progress & Loading:** Use wavy/expressive `LinearProgressIndicator` / `CircularProgressIndicator` variants or `LoadingIndicator` (morphing shape loader) for indeterminate states.
    - **Carousels:** Use `HorizontalMultiBrowseCarousel` or `HorizontalCenteredHeroCarousel` (`androidx.compose.material3.carousel`) instead of custom `LazyRow` card carousels.
    - **Top Bars:** `TopAppBar`, `CenterAlignedTopAppBar`, `MediumTopAppBar`, `LargeTopAppBar` paired with `TopAppBarDefaults.exitUntilCollapsedScrollBehavior()` or `pinnedScrollBehavior()`. **NEVER** forget to attach `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` to the parent `Scaffold`.
    - **Text Inputs:** **NEVER** omit a persistent `label` (not solely a `placeholder`) on `OutlinedTextField` / `TextField`, and always use built-in `isError` + `supportingText` for validation messages.
    - **Sheets & Dialogs:** `ModalBottomSheet` (with `rememberModalBottomSheetState()`), `AlertDialog`, `DatePickerDialog`.
- **Icons:** Prefer `Icons.Rounded.*` consistently across the app; provide a meaningful `contentDescription` for interactive icons, or `null` for purely decorative ones.

### E. NEVER BLOCK USER INPUT WITH ARBITRARY ANIMATION DELAYS
- **NEVER** use fixed-duration `tween` animations or arbitrary `DurationBasedAnimationSpec` delays for spatial movement or scaling; **NEVER** block user input. Prefer spring physics instead.
- Use `MaterialTheme.motionScheme` tokens (`androidx.compose.material3.MotionScheme`):
    - **Spatial springs** (position, bounds, size, scale — allows subtle overshoot):
        - `MaterialTheme.motionScheme.fastSpatialSpec()` — micro-interactions, button presses, icon toggles.
        - `MaterialTheme.motionScheme.defaultSpatialSpec()` — cards expanding, sheet transitions, list item reordering.
        - `MaterialTheme.motionScheme.slowSpatialSpec()` — full-screen or large container transitions.
    - **Effects springs** (color, alpha, elevation — critically damped, `dampingRatio = Spring.DampingRatioNoBouncy`, zero overshoot):
        - `MaterialTheme.motionScheme.fastEffectsSpec()` / `defaultEffectsSpec()` / `slowEffectsSpec()`.
- If defining manual springs, stick to M3 damping/stiffness tiers (`Spring.DampingRatioLowBouncy` or `Spring.DampingRatioNoBouncy` with `Spring.StiffnessMediumLow` / `Spring.StiffnessMedium`).
- Use `Modifier.animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())` for dynamic container expansion and `Modifier.animateItem()` inside lazy lists.
- Trigger subtle tactile confirmation via `LocalHapticFeedback` (`HapticFeedbackType.TextHandleMove` on segmented/snap state changes, `HapticFeedbackType.LongPress` on drag-to-reorder or contextual menus).

### F. NEVER HARDCODE SCREEN WIDTHS OR LOCK ORIENTATION
- **NEVER hardcode screen width checks** (e.g., `LocalConfiguration.current.screenWidthDp > 600`) or lock screen orientation to portrait.
- **Top-Level Navigation:** Use `NavigationSuiteScaffold` (`androidx.compose.material3.adaptive.navigationsuite`) so navigation automatically adapts between `NavigationBar` (Compact), `NavigationRail` (Medium), and `NavigationDrawer` / expanded rail (Expanded).
- **Canonical Multi-Pane Layouts (`androidx.compose.material3.adaptive.layout`):**
    - **Master-Detail flows:** Use `ListDetailPaneScaffold` (`rememberListDetailPaneScaffoldNavigator()`) so list and detail views stack on phones (Compact) and sit side-by-side on tablets/foldables (Medium/Expanded).
    - **Primary + Context/Inspector flows:** Use `SupportingPaneScaffold` (`rememberSupportingPaneScaffoldNavigator()`).
- **Window Size & Max Widths:**
    - Read `currentWindowAdaptiveInfo().windowSizeClass` when adjusting grid column counts (`1` column on Compact, `2` on Medium, `3+` on Expanded) or horizontal screen margins (`16.dp` Compact vs `24.dp` Medium/Expanded).
    - Constrain readable prose, forms, and single-column feeds to `Modifier.widthIn(max = 840.dp)` centered on Expanded screens (`>= 840.dp`) so lines do not stretch edge-to-edge on tablets.
    - Constrain dialog/sheet content width to `560.dp` max on larger viewports.
- **Edge-to-Edge:**
    - Respect system bars by passing `Scaffold` `innerPadding` into root scrollable containers (`contentPadding = innerPadding`) or applying `WindowInsets.safeDrawing` / `WindowInsets.ime`.

### G. NEVER PASS VIEWMODELS TO LEAF COMPOSABLES
- **Stateless UI Components:** Reusable components accept state parameters and emit events via lambdas (`onValueChange`, `onClick`)—**NEVER** pass a `ViewModel` into leaf composables.
- **Modifier Convention:** Every public reusable composable accepts `modifier: Modifier = Modifier` as its first optional parameter and applies it to its root layout node.
- **Lifecycle-Aware State:** Collect `StateFlow` in screens using `collectAsStateWithLifecycle()`.
- **List Performance:** Always provide stable, unique `key` and `contentType` parameters in `LazyColumn` / `LazyRow` `items(...)` blocks.
- **Accessibility Semantics:** Specify explicit `Role` parameters (`Role.Button`, `Role.Checkbox`, `Role.Tab`, `Role.Switch`) on any custom `.clickable` or `.selectable` containers, and merge related label/value nodes with `Modifier.semantics(mergeDescendants = true) {}` so TalkBack announces cards cohesively.
- **Text Overflow Safety:** Every single-line `Text` inside a `Row` or constrained container must specify `maxLines = 1` and `overflow = TextOverflow.Ellipsis` alongside `Modifier.weight(1f)` on the flexible text child so icons/badges **NEVER** get pushed off-screen.
- **Previews:** Every screen and reusable component **must** include `@Preview` functions wrapped in `AppTheme`, covering **Light & Dark themes**, **Compact (phone) & Expanded (tablet) screen sizes**, **font scale (`fontScale = 1.5f`)**, and edge states (empty, loading, long text).

### H. NEVER SNAP TEXT OR NUMERICAL STATE CHANGES (MANDATORY GRANULAR & SEPARATE DIGIT ANIMATIONS)
- **NEVER snap dynamic text, dates, times, or countdown changes abruptly.** Every state-driven text change must animate smoothly using `AnimatedContent` with vertical sliding and fading transitions:
    - `(fadeIn(...) + slideInVertically { height -> height / 3 }) togetherWith (fadeOut(...) + slideOutVertically { height -> -height / 3 })`.

- **MANDATORY SEPARATE DIGIT ANIMATION (Odometer / Flip Physics):**
    - **NEVER animate an entire multi-digit number or time string as a single block** (e.g., sliding `"01:22:00"` as a whole unit).
    - Deconstruct countdown timers, clocks, and multi-digit values into **independent single-digit nodes** (`H1`, `H0`, `:`, `M1`, `M0`, `:`, `S1`, `S0`) via an `AnimatedDigit(char = ...)` composable:
        - **Ones of seconds (`S0`):** Animates on every single second tick ($9 \rightarrow 8 \rightarrow \dots \rightarrow 0$).
        - **Tens of seconds (`S1`):** Animates **ONLY** on tens boundaries ($50 \rightarrow 49$, etc.); must stay completely static during intermediate seconds.
        - **Minutes & Hours digits:** Animate **ONLY** when their respective place-value rolls over.
        - **Separators (`:`, `,`):** Must remain strictly static outside `AnimatedContent`.
    - **Tabular Figures (`tnum`):** Always apply `style.copy(fontFeatureSettings = "tnum")` to all animated digits to ensure identical character widths ($0$–$9$) and prevent horizontal text jittering during vertical transitions.

- **MANDATORY GRANULAR DATE TRANSITIONS (Animate ONLY What Changed):**
    - When navigating dates (e.g., day-by-day), **NEVER animate the full date string**.
    - Decompose Gregorian and Hijri dates into granular components (`DayOfWeek`, `DayOfMonth`, `Month`, `Year`, `HijriDay`, `HijriMonth`, `HijriYear`):
        - When moving from one day to the next within the same month, **ONLY** the day digits and day of week animate. Month and year must remain completely static.
        - Month animates **ONLY** when crossing month boundaries; Year animates **ONLY** on New Year transitions.
        - Respect locale-aware ordering (e.g., month-first for US English vs. day-first for Arabic and UK/European locales) with static punctuation.

- **EXPAND/COLLAPSE ANIMATED VISIBILITY FOR CONDITIONAL HERO CARDS:**
    - Hero sections or countdown cards that only apply to certain states (e.g., Next Prayer countdown only shown for *Today*) must be wrapped in `AnimatedVisibility(enter = expandVertically(...) + fadeIn(...), exit = shrinkVertically(...) + fadeOut(...))`.
    - **Exit Cache Rule:** Always remember and cache the last non-null schedule/data state so that during the exit animation ($200$–$300\text{ ms}$) the card collapses smoothly without instantly vanishing or rendering an empty box.

- **STATE-DRIVEN COLOR & PROGRESS ANIMATIONS:**
    - When list items change status (`isNext`, `isCurrent`, `isNotificationEnabled`), **NEVER jump colors instantly**; animate container colors, content text, and icon tints using `animateColorAsState` with spring physics (`Spring.StiffnessMediumLow`).
    - Animated progress bars (e.g., elapsed prayer duration) must transition smoothly via `animateFloatAsState`.
---

## 4. How to Request New Features or Changes
When asking for a new feature or modification:
1. Follow all the architectural, domain (`adhan2`, datetime calculations, location rules), and Material 3 Expressive UI constraints listed above automatically.
2. Ensure new ViewModels use injected Dispatchers and Use Cases.
3. Keep UI components cleanly separated and localized via `strings.xml`.
4. Maintain full compatibility with `adhan2`, `kotlinx-datetime`, and timezone-aware calculations.
