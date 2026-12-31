# Band Maps Bridge Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a clean, lightweight Native Android (Kotlin) app that bridges Google Maps turn-by-turn notifications to Huawei Band 11 / 11 Pro via Huawei Health, with automated `.apk` builds on GitHub Actions.

**Architecture:** A single-module Android app (`com.bandmaps.bridge`) containing: (1) a pure-Kotlin notification parser and formatter (`MapsNotificationParser`) that extracts distance, street, and turn direction into clean Unicode arrow strings, (2) a `NotificationListenerService` (`MapsNotificationListener`) that filters Google Maps updates, applies throttling/deduplication, and dispatches non-ongoing `CATEGORY_MESSAGE` notifications (`BandNotifier`) so Huawei Health forwards them to the Band 11 / 11 Pro, and (3) a clean Material 3 `MainActivity` with Maps-themed adaptive icon, permission status, enable/disable toggle, test button, interval selector, and raw debug inspector.

**Tech Stack:** Kotlin, Android Gradle Plugin 8.x, Material 3 (XML/ViewBinding for minimal APK size), JUnit 4 for pure-Kotlin parser/throttler tests, GitHub Actions (`ubuntu-latest`, JDK 17).

**Spec:** `docs/superpowers/specs/2026-12-31-band-maps-bridge-design.md`

## Global Constraints
- `minSdk = 26` (Android 8.0+), `targetSdk = 34`, `compileSdk = 34`.
- Package name: `com.bandmaps.bridge`.
- Notifications forwarded to Huawei Health MUST use `setOngoing(false)` and `NotificationCompat.CATEGORY_MESSAGE`.
- Band text MUST use standard Unicode arrows (`↑`, `↗`, `→`, `↘`, `↓`, `↙`, `←`, `↖`, `↺`) and no unsupported emojis.
- APK must build cleanly via `./gradlew assembleDebug` in GitHub Actions without local Android Studio dependencies.

## Review Focus
- **Empty or non-navigation Google Maps notifications** (e.g., "Download offline maps", "Rate this place") must be ignored by `MapsNotificationParser` so they don't spam the Band.
- **Locale differences (Indonesian & English)** in Google Maps turn instructions (e.g., "Belok kanan", "Turn right", "Putar balik", "U-turn", "Bundaran", "Roundabout") must map to the right Unicode arrow.
- **Rapid 1-meter distance updates** must be throttled by `NavigationThrottler` unless the turn instruction itself changed, preventing constant wrist vibration.
- **Duplicate notification text** arriving within the throttle window must be suppressed.
- **Missing `POST_NOTIFICATIONS` permission on Android 13+** must be gracefully checked and requested in `MainActivity` without crashing `BandNotifier`.

---

### Task 1: Project Scaffolding & GitHub Actions Workflow

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `app/build.gradle.kts`
- Create: `.github/workflows/build.yml`
- Create: `.gitignore`

**Interfaces:**
- Produces: Gradle Android project (`com.bandmaps.bridge`) with `junit:junit:4.13.2` test dependency and GitHub Actions CI running `./gradlew test assembleDebug` and uploading `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 1: Create root Gradle files and wrapper properties**
  Configure `settings.gradle.kts`, root `build.gradle.kts` (AGP `8.5.2`, Kotlin `1.9.24`), `gradle.properties` (AndroidX, non-transitive R), and `gradle/wrapper/gradle-wrapper.properties` (`gradle-8.7-bin.zip`).

- [ ] **Step 2: Create `app/build.gradle.kts`**
  Configure `com.bandmaps.bridge`, `compileSdk = 34`, `minSdk = 26`, `targetSdk = 34`, `viewBinding = true`, dependencies (`androidx.core:core-ktx`, `androidx.appcompat:appcompat`, `com.google.android.material:material`, `junit:junit:4.13.2`).

- [ ] **Step 3: Create `.github/workflows/build.yml` and `.gitignore`**
  Workflow runs on `push` and `workflow_dispatch`, uses `actions/checkout@v4`, `actions/setup-java@v4` (temurin 17), `gradle/actions/setup-gradle@v4`, runs `gradle test assembleDebug`, and uploads `app-debug.apk` with `actions/upload-artifact@v4`.

- [ ] **Step 4: Commit scaffolding**

---

### Task 2: `MapsNotificationParser` & `NavigationThrottler` (Pure Kotlin + Unit Tests)

**Files:**
- Create: `app/src/main/java/com/bandmaps/bridge/MapsNotificationParser.kt`
- Create: `app/src/main/java/com/bandmaps/bridge/NavigationThrottler.kt`
- Test: `app/src/test/java/com/bandmaps/bridge/MapsNotificationParserTest.kt`
- Test: `app/src/test/java/com/bandmaps/bridge/NavigationThrottlerTest.kt`

**Interfaces:**
- Produces:
  - `data class ParsedNav(val arrow: String, val distance: String, val instruction: String, val formattedTitle: String, val formattedBody: String)`
  - `object MapsNotificationParser { fun parse(title: String?, text: String?, bigText: String?, subText: String?): ParsedNav? }`
  - `class NavigationThrottler(private var minIntervalMs: Long = 5000L) { fun shouldSend(nav: ParsedNav, nowMs: Long): Boolean; fun setIntervalMs(ms: Long); fun reset() }`

- [ ] **Step 1: Write failing unit tests in `MapsNotificationParserTest.kt` and `NavigationThrottlerTest.kt`**
  Cover: Indonesian & English turn instructions, distance extraction (`200 m`, `1.2 km`), non-navigation Google Maps notifications returning `null`, rapid distance updates throttled within `minIntervalMs`, and immediate send when turn arrow/instruction changes.

- [ ] **Step 2: Implement `MapsNotificationParser` in `MapsNotificationParser.kt`**
  Extract distance, direction keyword -> Unicode arrow (`↑`, `↗`, `→`, `↘`, `↓`, `↙`, `←`, `↖`, `↺`), filter out non-navigation prompts, and format `formattedTitle` (e.g., `"→ 200 m"`) and `formattedBody` (clean street/turn text).

- [ ] **Step 3: Implement `NavigationThrottler` in `NavigationThrottler.kt`**
  Track `lastSentNav` and `lastSentTimeMs`; suppress identical payloads, allow immediate send if arrow or main street instruction changes, otherwise enforce `minIntervalMs`.

- [ ] **Step 4: Commit parser, throttler, and unit tests**

---

### Task 3: Android Services (`BandNotifier`, `MapsNotificationListener`, `BridgePrefs`)

**Files:**
- Create: `app/src/main/java/com/bandmaps/bridge/BridgePrefs.kt`
- Create: `app/src/main/java/com/bandmaps/bridge/BandNotifier.kt`
- Create: `app/src/main/java/com/bandmaps/bridge/MapsNotificationListener.kt`
- Create: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `MapsNotificationParser.parse(...)`, `NavigationThrottler.shouldSend(...)`.
- Produces:
  - `object BridgePrefs` (SharedPreferences wrapper for `isEnabled`, `throttleSeconds`, `lastPreview`, `lastRawLog`, `onStateChanged` broadcast/listener)
  - `object BandNotifier { fun ensureChannel(context: Context); fun sendToBand(context: Context, title: String, body: String): Boolean }`
  - `class MapsNotificationListener : NotificationListenerService()` listening to `com.google.android.apps.maps`.

- [ ] **Step 1: Implement `BridgePrefs.kt`**
  Store `enabled` (Boolean), `throttleSeconds` (Int, default `5`), `lastTitle`, `lastBody`, `lastRawLog` (String).

- [ ] **Step 2: Implement `BandNotifier.kt`**
  Create notification channel (`IMPORTANCE_HIGH`, vibration/alert enabled). In `sendToBand`, check `POST_NOTIFICATIONS` on API 33+, cancel previous ID, and post a **non-ongoing** (`setOngoing(false)`) notification with `CATEGORY_MESSAGE` and rotating notification ID (`1001..1010`) so Huawei Health forwards every update to Band 11 / 11 Pro.

- [ ] **Step 3: Implement `MapsNotificationListener.kt` and `AndroidManifest.xml`**
  Filter `sbn.packageName == "com.google.android.apps.maps"`, extract `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_BIG_TEXT`, `EXTRA_SUB_TEXT`, log raw extras when enabled, parse via `MapsNotificationParser`, gate with `NavigationThrottler`, and dispatch via `BandNotifier.sendToBand`. Declare `BIND_NOTIFICATION_LISTENER_SERVICE` and `POST_NOTIFICATIONS` in `AndroidManifest.xml`.

- [ ] **Step 4: Commit services and manifest**

---

### Task 4: Clean Material 3 UI, Maps Icon & Resources

**Files:**
- Create: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `app/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Create: `app/src/main/res/drawable/ic_nav_arrow.xml`
- Create: `app/src/main/res/values/colors.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values/themes.xml`
- Create: `app/src/main/res/layout/activity_main.xml`
- Create: `app/src/main/java/com/bandmaps/bridge/MainActivity.kt`

**Interfaces:**
- Consumes: `BridgePrefs`, `BandNotifier`.

- [ ] **Step 1: Create Maps-themed vector icon and Material 3 theme/colors/strings**
  Clean blue/emerald Maps-inspired adaptive icon (`ic_launcher`), `ic_nav_arrow` for notification small icon, and clean Indonesian/English strings.

- [ ] **Step 2: Create `activity_main.xml`**
  Ultra-clean single-screen Material 3 layout: header with Maps icon + app name, permission status card (Notification Access + Post Notifications), main Enable/Disable switch, "Tes Kirim ke Band 11" button, Band Preview card, interval slider/chips (`3s`, `5s`, `10s`), Huawei Health setup tip, and expandable Debug Raw Log.

- [ ] **Step 3: Implement `MainActivity.kt`**
  Check `NotificationManagerCompat.getEnabledListenerPackages`, request `POST_NOTIFICATIONS` on Android 13+, wire switch/test button/interval chips, and refresh Band Preview & Debug Log via `SharedPreferences.OnSharedPreferenceChangeListener`.

- [ ] **Step 4: Commit UI, resources, and update README with GitHub Actions APK instructions**
