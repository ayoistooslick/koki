# Koki

Koki is a native Android companion and reminder app. It lives on your screen as a small floating character, remembers what you need to do, and steps in with gentle reminders when something becomes due.

Everything stays on your device: no account, no cloud, no analytics, no ads and no network permission.

## Download

- **Koki 1.2.1 APK:** https://github.com/ayoistooslick/koki/releases/download/v1.2.1/Koki-1.2.1-Android.apk
- **Checksum:** https://github.com/ayoistooslick/koki/releases/download/v1.2.1/Koki-1.2.1-Android.apk.sha256
- Release notes: [CHANGELOG.md](CHANGELOG.md)

Verify the download:

```
sha256sum -c Koki-1.2.1-Android.apk.sha256
```

Requirements: Android 8.0 (API 26) or newer. Built for Android 15 (API 35).

> Signing note: v1.1.0 was signed with a temporary debug-type key (CN=Android Debug) and its private key is not recoverable. v1.2.0 introduces a permanent release key stored in GitHub repository secrets (`KOKI_KEYSTORE_BASE64`, `KOKI_KEYSTORE_PASSWORD`, `KOKI_KEY_ALIAS`, `KOKI_KEY_PASSWORD`). Installing v1.2.0 over v1.1.0 will fail with a signature mismatch: uninstall v1.1.0 first. Keep the keystore and passwords backed up securely; losing them prevents updates under the same identity.

## Features

- **Liquid Glass interface** with layered translucent panels, animated aurora background, dark and light themes and edge-to-edge layouts.
- **First-launch permission flow** explaining Notifications, Exact alarms, Display over other apps and optional Usage access, with a live Permission centre in Settings.
- **Complete tasks:** title, notes, editable due date and time, category, recurrence with interval, multiple reminder offsets, custom offsets and per-task snooze length.
- **Reliable actions:** Done, Snooze, Dismiss, Edit and Delete from the app, task sheet, notifications, floating panel and widget. All actions use one coordinator and one Room source of truth.
- **Floating companion:** visible On/Off switch in the app, Quick Settings tile, drag with edge snapping, saved position, rotation handling, tap-for-task-panel, reminder reactions and notification fallback when overlay access is missing.
- **Gaming mode:** hides the companion and sends a five-step notification sequence (due time, +2, +5, +10, +20 minutes). Optional automatic game detection via Usage access.
- **Reminder reliability:** exact alarms when allowed with inexact fallback, quiet hours deferral, recurring tasks, reboot/timezone/clock recovery, 12-hour WorkManager reconcile and duplicate prevention.
- **Koki character:** original animated Canvas character with ten states (idle, curious, happy, alert, urgent, sleeping, thinking, sad, greeting, dragging) and adjustable animation intensity. The experimental 3D renderer remains opt-in until its model matches the original design and is device-validated.
- **Supporting features:** home-screen widget with working Done, share-to-Koki, JSON backup export/restore via the system file picker, history with statistics, quiet hours and notification sound preferences.

## Permissions

| Permission | Why | Required? |
| --- | --- | --- |
| Notifications (`POST_NOTIFICATIONS`) | Reminder alerts with Done, Snooze and Dismiss actions | Recommended |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Floating companion and task panel | Optional |
| Exact alarms (`SCHEDULE_EXACT_ALARM`) | Deliver reminders on time; falls back to inexact alarms | Optional |
| Usage access (`PACKAGE_USAGE_STATS`) | Optional automatic game detection; only checks the front app while the companion is visible | Optional |
| Boot completed (`RECEIVE_BOOT_COMPLETED`) | Restore reminders after reboot | Automatic |
| Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Keep the floating companion and its Hide notification alive while visible | Automatic |

Koki does not request internet, location, contacts, camera or microphone access.

## Build

Requirements: JDK 17, Android SDK 35 (platform and build-tools 35.0.0) and Gradle 8.10 (wrapper included).

```
./gradlew :app:assembleDebug
```

Release APK:

```
./gradlew :app:assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

## Test

Unit and Robolectric tests (no device needed):

```
./gradlew :app:testDebugUnitTest
```

Instrumentation tests (device or emulator required):

```
./gradlew :app:connectedDebugAndroidTest
```

The instrumentation tests compile with:

```
./gradlew :app:assembleDebugAndroidTest
```

See [docs/TESTING.md](docs/TESTING.md) for the automated coverage list and the manual real-device checklist.

## Project structure

- `app/` — application module (Compose UI, Room, DataStore, services, widget, backup).
- `core/character/` — modular Koki character renderer.
- `docs/` — architecture, character, testing, privacy and licence notes.
- `.github/workflows/android.yml` — CI: unit tests, debug build, instrumentation test compilation.
- `.github/workflows/release.yml` — tag-triggered release: tests, release APK build, signature and metadata verification, SHA-256 checksum, APK and checksum attached directly to the GitHub Release.

## Docs

- [Architecture](docs/ARCHITECTURE.md)
- [Character](docs/CHARACTER.md)
- [Testing and device checklist](docs/TESTING.md)
- [Privacy](docs/PRIVACY.md)
- [Licence](docs/LICENSE.md)
- [Changelog](CHANGELOG.md)
