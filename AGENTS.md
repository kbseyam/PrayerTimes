# AGENTS.md - Android Engineering Guidelines

You are acting as a **Senior Android Engineer** working on this offline-first **Prayer Times** Android app (`com.kbseyam.prayertimes`). Follow these high-level architectural principles and project guardrails on every change.

> **Skills First:** Before implementing any feature, addition, or modification, check the available skills and strictly follow any skill relevant to the task.

---

## 1. Architecture & Domain Constraints
- **Dependencies:** Check `gradle/libs.versions.toml` and `app/build.gradle.kts` for existing dependencies first. When a task or relevant skill requires a new library, add it cleanly to the version catalog (`libs.versions.toml`) and Gradle build files.
- **Core Constraints:**
  - Single Gradle module (`:app`) and single-activity (`MainActivity.kt`) architecture.
  - **KSP** exclusively for annotation processing (never `kapt`).
  - `adhan2` for offline prayer time calculations.

---

## 2. Package Layout
Organize all source code by feature and shared `core/` layers inside `app/src/main/java/com/kbseyam/prayertimes/`:

```text
├── core/                   # Shared across 2 or more features
│   ├── alarm/
│   ├── data/
│   ├── database/
│   ├── datastore/
│   ├── di/
│   ├── location/
│   ├── model/
│   ├── prayer/
│   └── ui/
├── feature/                # Self-contained application features
│   └── <feature_name>/
│       ├── data/
│       ├── di/
│       ├── domain/
│       └── presentation/
├── widget/                 # Home screen widgets
├── navigation/             # Centralized navigation graph, routes & state
├── MainActivity.kt
└── PrayerTimesApplication.kt
```

---

## 3. Architectural & Engineering Guardrails
- **Feature Isolation:** Feature packages (`feature/<feature_a>`) must never import from another feature package (`feature/<feature_b>`). Extract shared models, repositories, or UI into `core/`, and wire cross-feature navigation centrally in `navigation/`.
- **Localization:** Never hardcode user-facing text in source files; declare all strings in `res/values/strings.xml`.
- **Domain vs. UI Separation:** Keep business logic, comparisons, and state on raw domain and time types; restrict display formatting to the presentation layer.
- **Lifecycle & Battery Hygiene:** Pause active UI/polling work when the app or screen is inactive, and fetch location on demand only (no continuous background tracking) with graceful fallbacks when permission is unavailable.
- **Code Completeness & DI:** Inject coroutine dispatchers, model async/error states explicitly, and deliver complete code without `TODO` placeholders.
- **Verification:** Always verify code changes by running a build or relevant tests (e.g., `./gradlew assembleDebug` or targeted unit tests) before completing a task.
