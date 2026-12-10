<div align="center">

# Podhody

Offline-first Android workout logbook built with Kotlin, Jetpack Compose & Room — a single-sheet weekly notebook with automatic week-over-week progress tracking.

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0-0D1117?style=for-the-badge&logo=kotlin&logoColor=7F52FF" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-0D1117?style=for-the-badge&logo=jetpackcompose&logoColor=4285F4" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0D1117?style=for-the-badge&logo=android&logoColor=3DDC84" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Room-SQLite%20%2B%20KSP-0D1117?style=for-the-badge&logo=sqlite&logoColor=42A5F5" alt="Room SQLite" />
  <a href="https://github.com/ShelomentsevYaroslav/podhody-android/actions/workflows/android-ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/ShelomentsevYaroslav/podhody-android/android-ci.yml?branch=main&style=for-the-badge&label=Android%20CI&labelColor=0D1117" alt="Android CI" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-0D1117?style=for-the-badge&logoColor=white" alt="MIT License" />
  </a>
</p>

**English** · [Русский](README_RU.md)

</div>

---

## Features

* **Single-sheet weekly workout blocks**: collapsible training blocks (e.g., *Chest & Triceps*, *Back*) with 7 color labels, custom ordering, and total tonnage aggregation.
* **Week-to-week continuity**: **New Week** clones the block and exercise layout from a chosen week with empty sets while keeping previous weights and reps visible as inline hints.
* **Fast set logging**:
  * Interactive set chips inside each exercise card plus an inline `+` action.
  * Smart prefill from the last logged set or matching previous-week set, `±2.5 kg` / `±1 rep` steppers, and a **Save & +1** flow with haptic feedback.
  * Native bodyweight exercise support (empty weight field for pull-ups, dips, etc.).
  * **Warm-up set** flag visually distinguishes warm-up sets and excludes them from working tonnage and progress comparisons.
* **Automatic week-over-week comparison**:
  * Matches against the nearest prior week containing working sets for the same exercise.
  * Color-coded delta badge (`▲` gain, `▼` drop, `±` mixed, `=` unchanged) across max weight and tonnage (or reps for bodyweight exercises).
  * Expandable set-by-set breakdown along with per-block and weekly summaries.
* **History & custom charts**: tapping an exercise opens all historical weeks, personal records, and a custom Compose `Canvas` chart (Max Weight / Tonnage / Reps).
* **Smart exercise autocomplete**: prioritizes the user's personal history alongside a built-in catalog of ~50 common exercises.
* **Built-in rest timer**: `60 / 90 / 120 / 180s` presets, `±15s` adjustments, `SystemClock.elapsedRealtime()` header countdown, and completion vibration.
* **Dark & Light themes**: high-contrast dark theme by default plus a paper-like light theme persisted via Jetpack DataStore.

---

## Architecture & Performance

```text
Room (SQLite) ──▶ Flow (distinctUntilChanged) ──▶ MainViewModel ──▶ StateFlow<WeekSheetUiState>
```

* **MVVM + Unidirectional Data Flow**: single reactive stream from local persistence to Compose UI.
* **Off-main-thread computation**: prior-week matching, delta calculations, and chip formatting run on `Dispatchers.Default`.
* **Zero-jank `LazyColumn` scrolling**:
  * Flat typed list items (`SheetListItem`: `BlockHeader`, `BlockEmpty`, `ExerciseRow`, `BlockFooter`) with stable `key` and `contentType`.
  * Replaced `IntrinsicSize.Min` with single-pass `Modifier.drawBehind` rendering for block borders and accent strips.
  * Isolated timer recomposition (`TimerHeaderButton`, `RestTimerBarHost`, `TimerCompletionEffect`) so timer ticks never recompose the workout list.
  * `@Immutable` UI models and lazily instantiated `DropdownMenu`s.
* **Optimized Release APK**: R8 minification and resource shrinking enabled (`isMinifyEnabled = true`, `isShrinkResources = true`), producing a ~1.5 MB release APK.

---

## Tech Stack

| Layer | Stack |
| --- | --- |
| **Language** | Kotlin 2.0 |
| **UI** | Jetpack Compose, Material 3, Edge-to-Edge, Custom `Canvas` |
| **Persistence** | Room (SQLite + KSP), Jetpack DataStore Preferences |
| **Concurrency** | Kotlin Coroutines & Flow |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |
| **CI** | GitHub Actions (unit tests + Release APK build) |

---

## Project Structure

```text
app/src/
├── main/java/com/artem/podhody/
│   ├── data/        # Room entities, DAO, database, repository, DataStore prefs
│   ├── domain/      # Progress comparison engine, formatters, exercise catalog
│   └── ui/          # Compose screens, cards, rest timer, theme, MainViewModel
└── test/java/com/artem/podhody/
    └── domain/      # Unit tests for calculator and exercise catalog
```

---

## Build & Tests

```bash
git clone https://github.com/ShelomentsevYaroslav/podhody-android.git
cd podhody-android

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build R8-minified Release APK
./gradlew :app:assembleRelease
```

Requirements: JDK 17, Android SDK 35, Min SDK 26 (Android 8.0+).

---

## License

Released under the [MIT License](LICENSE).
