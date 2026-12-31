# Design Spec: Band Maps Bridge (Huawei Band 11 / 11 Pro)

## Intent & Goal
Build a lightweight, clean Native Android (Kotlin) companion app that bridges active turn-by-turn navigation from **Google Maps** on the phone to **Huawei Band 11 / Band 11 Pro** via Huawei Health notification forwarding, compiled automatically into an `.apk` using **GitHub Actions**.

## Why Other Apps Often Fail on Huawei Band (and How We Solve It)
1. **Huawei Health ignores `ongoing` notifications:** Google Maps uses a persistent `FLAG_ONGOING_EVENT` notification, which Huawei Health filters out.
   - **Solution:** Our bridge posts a **standard, non-ongoing notification** (`setOngoing(false)`) using `CATEGORY_MESSAGE` so Huawei Health treats it like a regular incoming message and pushes it to Band 11 / 11 Pro.
2. **Notification updates vs. new alerts:** Updating the same notification ID silently (`setOnlyAlertOnce(true)`) is often ignored by Huawei Health.
   - **Solution:** Cancel the previous bridge notification and post with a rotating/fresh ID (or clear+repost) whenever a meaningful navigation change occurs, with smart throttling so the band doesn't buzz every second.
3. **Google Maps notification text variations:** Google Maps places distance, street name, and turn direction across `EXTRA_TITLE`, `EXTRA_TEXT`, `EXTRA_BIG_TEXT`, and `EXTRA_SUB_TEXT` depending on Android/Maps version and locale (ID/EN).
   - **Solution:** Multi-field parser supporting Indonesian & English Google Maps strings, plus a **Debug/Inspector** toggle on the phone UI to inspect raw Maps extras if needed.
4. **Background killing:** Android OEMs kill `NotificationListenerService`.
   - **Solution:** Prompt user to disable battery optimization and provide an optional lightweight Foreground Service toggle while navigation bridging is active.

## UI & Visual Design
- **Phone App UI:** Ultra-clean Material 3 single-screen layout:
  - Custom Maps-style navigation app icon (vector adaptive icon).
  - Status card (Notification Access permission + Huawei Health reminder).
  - Main On/Off switch + "Test Send to Band" button.
  - Clean preview card showing the exact formatted text & arrow as sent to the Band.
  - Collapsible/minimal settings: Throttle interval (e.g., on turn change / every 5s–15s) & Debug raw log.
- **Huawei Band 11 / 11 Pro Display:**
  - Uses the Band's native system font automatically.
  - Clean, scannable text layout with standard Unicode arrows (`↑`, `↗`, `→`, `↘`, `↓`, `↙`, `←`, `↖`, `↺`) and clear distance/street formatting without unsupported emojis.

## Non-Goals
- Rendering interactive map tiles or graphical roads on the Band 11 screen (not supported by Huawei Band 11 LiteOS/RT platform).
- Direct Bluetooth/BLE reverse-engineering bypassing Huawei Health.

## Tech Stack & Build
- **Language:** Kotlin, Android SDK 34/35 (minSdk 26 / Android 8.0+).
- **CI/CD:** GitHub Actions (`ubuntu-latest`, JDK 17, `./gradlew assembleDebug` + upload `.apk` artifact).
