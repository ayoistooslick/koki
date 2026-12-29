# Koki

Koki is a small animated companion that helps people remember and complete everyday responsibilities.

It lives on your phone, stays quiet when not needed, and shows up when something is due.

## Build

Requirements:
- Android Studio Hedgehog or newer, or JDK 17 + Android SDK 35.
- Gradle 8.10.

Build debug APK:

```
./gradlew :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

Run unit tests:

```
./gradlew :app:testDebugUnitTest
```

## Permissions

- `SYSTEM_ALERT_WINDOW`: floating companion overlay.
- `POST_NOTIFICATIONS`: reminders (Android 13+).
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`: exact reminders.
- `RECEIVE_BOOT_COMPLETED`: restore reminders after reboot.
- `FOREGROUND_SERVICE`: floating companion.
- `PACKAGE_USAGE_STATS` (optional, opt-in): automatic game detection.

## Architecture

See `docs/ARCHITECTURE.md`.

## Character assets

Original vector concept in `app/src/main/assets/character/`. See `docs/CHARACTER.md`.

## License

Original code and artwork. See `docs/LICENSE.md`.
