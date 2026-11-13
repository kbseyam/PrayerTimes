# AGENTS.md - Android Project Engineering Guidelines & Architecture Rules

You are acting as a **Senior Android Engineer** working on this production-grade, offline-first **Prayer Times Android App**. Every feature, modification, or bug fix you implement **must strictly adhere** to the architecture, tech stack, and critical rules defined below.

---

## 1. Tech Stack & Core Libraries (Strict Enforcement)
- **UI Framework:** Jetpack Compose with Material 3 (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), Material Icons Extended.
- **Navigation:** Google's Type-Safe Navigation (`androidx.navigation:navigation-compose` with `kotlinx-serialization` for route objects).
- **Dependency Injection:** Dagger Hilt (`com.google.dagger.hilt.android`) using **KSP** exclusively (NO `kapt`).
- **Time & Date:** `kotlinx-datetime` combined natively with Java 8+ `java.time` (`LocalDate`, `LocalTime`, `Instant`, `Duration`, `HijrahChronology`, `ZoneId`). All calculations must be timezone-aware based on active coordinates.
- **Prayer Calculation (Offline):** `com.batoulapps.adhan:adhan2`.
- **Location:** `com.google.android.gms:play-services-location` with `kotlinx-coroutines-play-services` (on-demand fetching only), paired with modern Android `Geocoder` with full `try-catch` exception safety and DataStore fallback.
- **Local Storage:** Jetpack `Preferences DataStore` (`androidx.datastore:datastore-preferences`).

---

## 2. Mandatory Architectural Rules & Code Quality

### A. Zero Hardcoded Strings Enforcement
- **Never** use hardcoded strings in Compose UI or Kotlin files.
- All user-facing text, labels, and messages **must** be declared in `res/values/strings.xml` and accessed via `stringResource(R.string...)` to maintain full Arabic/English localization readiness.

### B. Strict Feature Isolation & Modular Separation
- Organize code under clear packages (`core/model`, `core/di`, `core/datastore`, `core/location`, `core/prayer`, `feature/<name>`).
- Every feature module/package must have its own strictly independent Repositories, ViewModels, and granular Use Cases. **Never mix unrelated feature logic.**

### C. Raw Time vs. UI Formatting Rule
- **Never** perform calculations, business logic, comparisons, or state logic on formatted time strings.
- Domain logic, Use Cases, models, and ViewModels operate exclusively on raw time objects (`Instant`, `LocalTime`, `Duration`, `LocalDate`).
- Formatting into display strings is **strictly restricted** to the UI/Presentation layer using device locale and `stringResource`.

### D. Smart Lifecycle & Resource Policy
- Heavy resource consumers (live countdown tickers `delay(1000)` and active GPS polling) **must** pause when the app or screen enters the background (`ON_STOP`) to preserve battery.
- Silent background operations (DataStore reading/writing, local caching, and future background WorkManager tasks / Widget updates) are fully permitted.

### E. On-Demand GPS & Permission Fallback
- Never run continuous background location tracking or idle GPS polling. Location fetching is strictly *on-demand* (app launch, manual refresh button, or explicit triggers).
- If location permission (`ACCESS_FINE_LOCATION`) is denied, gracefully fall back to cached DataStore coordinates or a sensible default location (e.g., Makkah/Riyadh) without entering an infinite loading state.

### F. Test-Ready Architecture & Error Handling
- Inject Coroutine Dispatchers (`@IoDispatcher`, `@MainDispatcher`) via Hilt into all Use Cases and Repositories.
- Use a `Resource<T>` sealed class (`Success`, `Error`, `Loading`) across data and domain layers.
- Write **complete, production-ready code without `// TODO` placeholders**.

---

## 3. How to Request New Features or Changes
When the user asks for a new feature or modification, you do not need to repeat these rules. Simply:
1. Follow all the architectural and technical constraints listed above automatically.
2. Ensure new ViewModels use injected Dispatchers and Use Cases.
3. Keep UI components cleanly separated and localized via `strings.xml`.
4. Maintain full compatibility with `adhan2`, `kotlinx-datetime`, and timezone-aware calculations.
