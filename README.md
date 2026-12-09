# Sundial

[![Release Build](https://img.shields.io/badge/Release%20Build-GitHub%20Actions-B54924?style=flat-square&logo=githubactions&logoColor=white)](.github/workflows/release.yml)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-API%2026%2B-476359?style=flat-square&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.06.00-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](gradle/libs.versions.toml)
[![Material 3 Expressive](https://img.shields.io/badge/Design-Material%203%20Expressive-C89D3C?style=flat-square)](app/src/main/java/com/studio/sundial/ui/theme/Theme.kt)
[![License: MIT](https://img.shields.io/badge/License-MIT-2F7A6D?style=flat-square)](LICENSE)

**Sundial** (`com.studio.sundial`) is an offline-first Android Pomodoro focus studio, hierarchical task organizer, dual-column time-blocking planner, botanical sunlight growth tracker, telemetry suite, and 7-widget Jetpack Glance system—crafted with **100% Material 3 Expressive** and zero legacy Material 2 dependencies.

Everything runs locally on-device with Room, DataStore, and procedural DSP audio synthesis. No accounts, no cloud tracking, and no network permissions required.

---

## Feature Matrix

| Studio Pillar | Highlights |
| :--- | :--- |
| **Pomodoro Focus Studio** | Drift-free `SystemClock.elapsedRealtime()` foreground timer (`FocusTimerService`), 60-tick radial solar dial, quick sprint chips, lock-screen Pause/Resume/Stop/+5m controls, OLED Fullscreen Flip Clock, and adaptive two-pane tablet layout. |
| **Multi-Layer Procedural Ambient Mixer** | 13 real-time DSP soundscape tracks (Rain, Pink/Brown Noise, Library, Bonfire, Ocean Surf, Forest Wind, Café Murmur, Binaural Focus, etc.) with per-track & master volume sliders—zero audio asset bloat. |
| **Strict Mode Enforcement** | Face-down phone orientation guard (`Sensor.TYPE_ACCELEROMETER`), foreground app transition detector (`UsageStatsManager`), lock-phone/exit guards, and live Android permission readiness trackers (`Permissions x/2` & `x/3`). |
| **NLP Quick-Capture & Hierarchical Tasks** | Inline two-row composer parsing `!high`/`!med`/`!low`, `#tags`, `~3` Pomodoro estimates, and natural due dates (`today`, `tomorrow`, `next monday 9am`). Folders, projects (20-color editorial palette), subtasks, recurrence rules, swipe actions, and transaction-safe batch editing. |
| **Dual-Column Time-Blocking Calendar** | Collapsible week/month header, synchronized `00:00–24:00` **Scheduled vs. Completed** dual-column timeline, long-press drag-and-drop Unscheduled Task Drawer, and RFC-5545 `.ics` export. |
| **Multi-Tab Insights & Exportable Reports** | **Statistics** (`Pomodoro` & `Task` tabs: 24-hour multi-day Gantt chart, Monthly Goal Ring Calendar, Interactive Project Donut, Daily/Weekly/Monthly/Yearly bar charts) + **Reports** (`Daily`/`Weekly`/`Monthly`/`Total` with Privacy Eye mask, 24h Circadian Strip, Lifetime Poster, and high-res `1080×1620` PNG Save/Share). |
| **Botanical Sunlight Grove & Circles** | Illustrated circadian sky-and-hill garden evolving with your focus level, floating interactive sunlight orbs with live expiration countdowns, Leaderboard, claimable Daily Sunlight Quests, 6-species Plant Almanac, and Accountability Circles (`My Groups`, `More Groups` shuffle, Search, Create). |
| **Privacy, Reliability & Data Portability** | Biometric / Device-Credential App Lock, global Stealth Mode redaction, True OLED Pitch-Black mode, 4-step OEM Battery Survival Guide, and SAF JSON Backup/Restore, CSV Telemetry, and `.ics` Schedule export. |
| **7 Jetpack Glance Home-Screen Widgets** | `QuickCaptureWidget` (4×1), `ActiveTimerWidget` (4×1), `TaskChecklistWidget` (4×3), `DailyFocusSummaryWidget` (2×2), `MonthlyBarChartWidget` (4×2), `WeeklyStackedProjectWidget` (3×2), and `TodayCircadianBreakdownWidget` (4×3). |

---

## Architecture & Unidirectional Data Flow

Sundial follows **Clean Architecture + MVVM** with **Unidirectional Data Flow (UDF)**. Every UI surface observes immutable `StateFlow` snapshots backed by reactive Room `Flow` queries and Jetpack DataStore, while user intents flow downward into ViewModels, Repositories, and the singleton `FocusTimerEngine`.

```mermaid
flowchart TB
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3 Expressive + Glance)"]
        Screens["Focus • Tasks • Calendar • Insights • Grove • Settings"]
        Widgets["7 Jetpack Glance Home-Screen Widgets"]
        VMs["Hilt ViewModels (StateFlow & User Events)"]
    end

    subgraph Domain["Domain & Background Services"]
        Engine["FocusTimerEngine (SystemClock.elapsedRealtime)"]
        Service["FocusTimerService (specialUse Foreground Service)"]
        Audio["ProceduralAmbientAudioEngine (13-Track DSP)"]
        Parser["NaturalLanguageTaskParser"]
        Export["DataPortabilityManager (JSON / CSV / ICS) & ReportPosterRenderer"]
    end

    subgraph Data["Offline-First Persistence Layer"]
        Repos["TaskRepository • SessionTelemetryRepository • ScheduleRepository • BotanicalRepository"]
        Room["SundialDatabase (Room SQLite — 12 Entities, 9 DAOs)"]
        DS["UserPreferencesRepository (Jetpack DataStore)"]
    end

    Screens --> VMs
    Widgets --> Repos
    Widgets --> Engine
    VMs --> Repos
    VMs --> Engine
    VMs --> Audio
    VMs --> Export
    Engine --> Service
    Engine --> Repos
    Repos --> Parser
    Repos --> Room
    VMs --> DS
    Engine --> DS
```

```text
[Compose UI / 7 Glance Widgets]
       │  (User Actions / ActionCallbacks)
       ▼
[Hilt ViewModels & FocusTimerEngine] ──► [FocusTimerService / StrictModeEnforcer / ProceduralAudio]
       │  (Suspend Mutations)
       ▼
[Repositories & DataPortabilityManager]
       │  (Reactive Flows ↑ / Atomic Transactions ↓)
       ▼
[Room SQLite (SundialDatabase) + Jetpack DataStore]
```

---

## 2026 Technology Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| **Language & Runtime** | Kotlin / JVM Target | `2.4.21` / `Java 21` |
| **Build Toolchain** | Android Gradle Plugin (Native Kotlin) / Gradle | `9.1.1` / `9.4.0` |
| **Android SDK** | `compileSdk` / `targetSdk` / `minSdk` | `36` / `36` / `26` (Android 8.0+) |
| **UI Toolkit** | Jetpack Compose BOM | `2026.06.00` |
| **Design System** | Material 3 Expressive (`material3` + `adaptive-navigation-suite`) | `1.5.0-alpha14` (Zero M2) |
| **Navigation** | Navigation Compose (Type-Safe `@Serializable` Routes) | `2.9.0` |
| **Dependency Injection** | Dagger Hilt + KSP | `2.59.2` / `2.3.14` |
| **Database & Preferences** | AndroidX Room + Jetpack DataStore Preferences | `2.7.1` / `1.1.4` |
| **Home-Screen Widgets** | Jetpack Glance (`glance-appwidget` + `glance-material3`) | `1.1.1` |
| **Concurrency & Serialization** | Kotlinx Coroutines / Kotlinx Serialization JSON | `1.10.1` / `1.8.1` |
| **Security** | AndroidX Biometric (`BiometricPrompt`) | `1.2.0-alpha05` |
| **Testing** | JUnit 4, Coroutines Test, Robolectric | `4.13.2` / `4.16.1` |

---

## Local Development & Building

### Prerequisites
- **JDK 21** (Eclipse Temurin recommended)
- **Android SDK 36** (`ANDROID_SDK_ROOT` / `ANDROID_HOME` configured)

### Debug Build & Unit Tests
```bash
# Assemble debug APK
./gradlew assembleDebug

# Run all JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest
```

### Local Signed Release Build
Provide your PKCS12 keystore credentials via environment variables so secrets never touch version control:

```bash
export KEYSTORE_PATH="/absolute/path/to/release-keystore.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew assembleRelease --no-daemon --stacktrace
```

---

## GitHub Actions Signed Release Setup

The hardened release workflow at [`.github/workflows/release.yml`](.github/workflows/release.yml) runs automatically on `v*` Git tags or manually via **Actions → Build & Publish Signed Release APK → Run workflow**.

### 1. Generate a PKCS12 Upload Keystore
> **Important (PKCS12 Password Rule):** Modern `keytool` creates **PKCS12** keystores where the keystore password and key password **must match**. Always set `-storepass` and `-keypass` to the same strong passphrase, and use alias `upload` when building with the default `app/build.gradle.kts` signing block.

```bash
keytool -genkeypair -v \
  -keystore release-keystore.jks \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

### 2. Encode the Keystore to Single-Line Base64
Choose the command for your operating system to avoid newline corruption:

- **Linux (GNU coreutils):**
  ```bash
  base64 -w 0 release-keystore.jks > keystore.b64.txt
  ```
- **macOS (BSD base64):**
  ```bash
  base64 -i release-keystore.jks | tr -d '\n' > keystore.b64.txt
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("release-keystore.jks")) | Set-Content -NoNewline keystore.b64.txt
  ```

### 3. Configure GitHub Repository Secrets
Navigate to **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Single-line Base64 contents of `keystore.b64.txt` |
| `KEYSTORE_PASSWORD` | Your PKCS12 keystore passphrase |
| `KEY_ALIAS` | Your key alias (e.g., `upload`) |
| `KEY_PASSWORD` | Your key passphrase (must match `KEYSTORE_PASSWORD` for PKCS12) |

*(Delete `keystore.b64.txt` immediately after pasting into GitHub Secrets. If `KEYSTORE_BASE64` is omitted, CI automatically generates an ephemeral PKCS12 keystore so tag/dispatch verification still succeeds without crashing.)*

### 4. Verify Sideloaded APK Certificates (`apksigner`)
Before installing a downloaded release APK (`Sundial-vX.Y.Z-release.apk`), verify its signature and SHA-256 certificate digest:

```bash
$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -n 1)/apksigner \
  verify --print-certs Sundial-v1.0.0-release.apk
```

Confirm that the printed `Signer #1 certificate SHA-256 digest` matches your official release key fingerprint.

---

## License

Sundial is released under the [MIT License](LICENSE).
