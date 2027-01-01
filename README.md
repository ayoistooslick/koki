# Koki

Koki is a native Android companion and reminder app. It lives on your screen as a small floating 3D character, remembers what you need to do, and steps in with gentle reminders when something becomes due.

Everything stays on your device: no account, no cloud, no analytics, no ads and no network permission.

## Download

- **Koki 1.3.0 APK:** https://github.com/ayoistooslick/koki/releases/download/v1.3.0/Koki-1.3.0-Android.apk
- **Checksum:** https://github.com/ayoistooslick/koki/releases/download/v1.3.0/Koki-1.3.0-Android.apk.sha256
- Release notes: [CHANGELOG.md](CHANGELOG.md)

Verify the download:

```
sha256sum -c Koki-1.3.0-Android.apk.sha256
```

Requirements: Android 8.0 (API 26) or newer. Built for Android 15 (API 35).

> Signing note: v1.1.0 was signed with a temporary debug-type key (CN=Android Debug) and its private key is not recoverable. Since v1.2.0 releases use a permanent release key stored in GitHub repository secrets (`KOKI_KEYSTORE_BASE64`, `KOKI_KEYSTORE_PASSWORD`, `KOKI_KEY_ALIAS`, `KOKI_KEY_PASSWORD`). Installing over v1.1.0 fails with a signature mismatch: uninstall v1.1.0 first. Keep the keystore and passwords backed up securely; losing them prevents updates under the same identity.

## Features

- **Recognizable 3D Koki:** an original leaf-crested creature rendered in real time with Filament from a rigged glTF model. It has skeletal animation, physically based materials and twelve expressions that react to real task state. A Canvas fallback matches the design if a device cannot create the 3D renderer.
- **Shared character state:** the in-app character and the floating companion use one controller. Overdue tasks make Koki angry, tasks due within ten minutes raise an alert, approaching tasks make Koki curious, and completing a task triggers a celebration.
- **Stable floating companion:** a circular 1:1 window that starts at a saved edge (Left, Right or Top, with Top placed below the status bar and display cutout). Drag, snap, optional edge tuck with a clear visible handle and tap-to-restore. Position and size persist through rotation, display changes and process recreation.
- **Complete task panel:** tap the companion for an opaque, readable panel. View overdue and upcoming tasks, add tasks, edit title, notes and due date/time, complete, snooze, delete with confirmation and undo, and jump to the full app.
- **Independent companion bell:** a sharp bell with its own on/off switch, volume and once/every policy. Simultaneous alerts are consolidated into one ring, cancelled alerts stay silent, and silent mode, Do Not Disturb and Gaming mode suppress the bell.
- **Refined interface:** a native Android visual system built around warm paper, dark ink, forest green and quiet clay accents. Solid content surfaces, an editorial heading scale, practical sans-serif UI text, consistent spacing, dark and light palettes, reduced-motion support and 48 dp touch targets. No glass effects, blur layers or gradient-heavy controls.
- **First-launch permission flow:** explains Notifications, Exact alarms, Display over other apps and optional Usage access, with a live Permission centre in Settings.
- **Complete tasks:** title, notes, editable due date and time, category, recurrence with interval, multiple reminder offsets, custom offsets and per-task snooze length.
- **Reliable actions:** Done, Snooze, Dismiss, Edit and Delete from the app, task sheet, notifications, floating panel and widget. All actions use one coordinator and one Room source of truth.
- **Gaming mode:** hides the companion and sends a five-step notification sequence (due time, +2, +5, +10, +20 minutes). Optional automatic game detection via Usage access.
- **Reminder reliability:** exact alarms when allowed with inexact fallback, quiet hours deferral, recurring tasks, reboot/timezone/clock recovery, 12-hour WorkManager reconcile and duplicate prevention.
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

Unit and Robolectric tests (no device needed), including companion geometry, bell policy and shared character state:

```
./gradlew :app:testDebugUnitTest
```

Instrumentation tests on a device or emulator (overlay access must be allowed for the package, see [docs/TESTING.md](docs/TESTING.md)):

```
./gradlew :app:connectedDebugAndroidTest
```

The GitHub Actions workflow `.github/workflows/android.yml` runs unit tests, builds the debug and instrumentation APKs, boots API 34 and API 35 emulators (normal, display-cutout and small-screen configurations), installs the APKs and runs the instrumentation suite. `.github/workflows/release.yml` repeats unit tests, builds the signed release APK, verifies it and installs, launches and smoke-checks it on an emulator before publishing.

## Privacy

All tasks, preferences and history stay in the app's private storage. Backup export writes a JSON file only to the location you choose with the system file picker. Koki has no network permission. See [docs/PRIVACY.md](docs/PRIVACY.md).

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Character and animation](docs/CHARACTER.md)
- [Testing](docs/TESTING.md)
- [Privacy](docs/PRIVACY.md)
- [Changelog](CHANGELOG.md)


## Visual assets

Koki bundles the Manrope Variable typeface locally under the SIL Open Font License, so typography works offline. The app uses a small app-owned set of outlined vector icons instead of the full Material Icons Extended library. The companion character keeps its original silhouette and is rendered with comic ink outlines and flat colour blocks; no character art is downloaded at runtime.

See [the design system](docs/DESIGN_SYSTEM.md), [character guide](docs/CHARACTER.md) and [Manrope licence notice](app/src/main/assets/licenses/Manrope-OFL.txt).
