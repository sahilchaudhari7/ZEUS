# ZEUS v0.1 — "Rise of the Fallen."

A private, offline-first personal tracker for Android (target: Google Pixel 8a), written in Kotlin + Jetpack Compose. All data lives on the device; there is no account, backend, analytics, advertising, or network permission.

## Features

| Screen | What it does |
| --- | --- |
| **Home** | Time-based greeting, current date, daily overview (habits, water, food, journal), six navigation cards, back navigation. |
| **Habits** | Create/edit/delete habits, daily or selected weekday schedules, completion toggle for any past day, 14-day history strip, current streak. |
| **Food** | Breakfast / Lunch / Dinner / Snacks entries with name and optional quantity; edit/delete entries; browse daily history. |
| **Water** | Configurable daily goal (250–10000 ml), quick-add buttons (150/250/350/500 ml), custom amount, progress ring, edit/delete today's entries. |
| **Journal** | Dated entries with create/edit/delete, optional mood, browse previous entries, configurable local daily reminder with optional Android notification permission and time picker, reminders can be disabled. |
| **Notes** | Custom sections with unlimited notes, separate from the journal, create/edit/delete, search by title/body, pin to top. |
| **Progress** | Monthly calendar with per-day activity dots, selected-day summary, 30-day habit completion stats and per-habit rates, 7-day water/food history, 30-day journal consistency. |

### Design
- Obsidian Black / Charcoal / Champagne Gold / Ice Blue palette, minimal luxury typography and rounded cards.
- Subtle press-scale feedback, progress indicators, clear loading / empty / error states.
- Responsive scroll layouts sized for a 1080×2400 (Pixel 8a) viewport; `minSdk 26`, `targetSdk 35`.

## Architecture

- `data/ZeusData.kt` — immutable models and `Screen` navigation targets.
- `data/ZeusLogic.kt` — pure date, schedule, streak, and statistics helpers (no Android dependencies).
- `data/ZeusJson.kt` — JSON serialization using Android's built-in `org.json`.
- `data/ZeusStore.kt` — SharedPreferences persistence; every mutation saves synchronously before updating UI state.
- `data/ZeusViewModel.kt` — single `AndroidViewModel` exposing `StateFlow<ZeusData>`, `loading`, and `error` flows plus all CRUD operations.
- `reminders/` — local inexact `AlarmManager.setAndAllowWhileIdle` scheduling, notification channel, boot rescheduling, and rescheduling after each reminder. Scheduling errors propagate to the ViewModel/UI snackbar (or `Log.e` in the receiver); alarms are only scheduled/cancelled after the enabled state and time are persisted; notification availability checks both Android 13+ `POST_NOTIFICATIONS` and app-level notification settings.
- `ui/` — `ZeusTheme`, shared components, and one composable per feature screen.
- `MainActivity.kt` — root navigation, back handling, insets, loading indicator, snackbar errors.

Permissions: `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` only. `android:allowBackup="false"`, `usesCleartextTraffic="false"`, no `INTERNET` permission.

## Building (requires Android tooling)

This repository contains **source code, wrapper scripts, and `gradle-wrapper.properties` only** — no `gradle-wrapper.jar`, Gradle distribution, or Android SDK are bundled. To build an APK on a machine with Android tooling installed:

1. Install **JDK 17** (Gradle 8.9 / AGP 8.7.3 are not compatible with JDK 25), **Gradle 8.9**, and **Android SDK Platform 35 + Build-Tools**.
2. Set `ANDROID_HOME` to your Android SDK directory and accept the SDK licenses.
3. In `zeus/`, generate the wrapper JAR once using the locally installed Gradle 8.9:
   ```
   gradle wrapper --gradle-version 8.9
   ```
   This creates `gradle/wrapper/gradle-wrapper.jar` (and refreshes `gradlew` / `gradlew.bat`) matching `gradle-wrapper.properties`. After that, builds work through the wrapper without needing a system-wide Gradle installation:
   ```
   ./gradlew assembleDebug      # macOS / Linux (Git Bash / MSYS2 on Windows)
   gradlew.bat assembleDebug    # Windows CMD / PowerShell
   ```
   If `gradle-wrapper.jar` is missing, `gradlew` / `gradlew.bat` print the above generation command instead of failing silently.
4. Build and install on a device (or Pixel 8a emulator):
   ```
   ./gradlew installDebug
   ```
5. Run JVM unit tests:
   ```
   ./gradlew testDebugUnitTest
   ```

`settings.gradle.kts` resolves AGP/Kotlin/Compose from Google Maven and Maven Central. `app/build.gradle.kts` uses AGP 8.7.3, Kotlin 2.0.21 with the Compose compiler plugin, and Compose BOM 2024.10.00.

## Verification performed locally (without Android SDK/Gradle)

- **18 / 18 JVM unit tests passed** using the bundled IntelliJ Kotlin compiler (`ZeusLogicTest` + `ZeusPersistenceTest`): schedule rules, streaks, daily/weekly totals, history, calendar grid, completion rates, reminder time normalization / next-trigger calculations, and JSON persistence round-trips / clamping / malformed input fallback.
- **All 18 main Kotlin sources compiled with zero errors** against local minimal API stubs for Android/Compose.
- **Not verified:** actual Gradle/AGP/Compose compilation, wrapper JAR generation or execution, APK packaging, on-device UI rendering, persistence across app restarts, notification delivery, and instrumented tests. These require Gradle 8.9, Android SDK Platform 35 / Build-Tools, and a device or emulator, which were not available in this environment.
