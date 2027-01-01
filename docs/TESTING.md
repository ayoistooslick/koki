# Testing

Koki is tested at three levels: pure unit tests, Robolectric tests, and real instrumentation tests on Android emulators. No test fakes a pass: instrumentation tests install and drive the real debug APK and talk to the real overlay windows.

## Unit tests

```
./gradlew :app:testDebugUnitTest
```

Covered areas:

- `CompanionGeometryTest` — safe frame with bars/cutouts, insets larger than screen, small-screen size fitting, drag clamping, Left/Right/Top snapping, tuck/restore placement and visible handle, fraction round-trip, rotation frames, legacy helpers.
- `BellPolicyTest` — on/off, gaming, Do Not Disturb, silent mode, zero volume, consolidation window, once/every policy, preference parsing, arbiter consolidation, cancellation when tasks are cleared, urgent tracking and suppression.
- `KokiStatePolicyTest` — task-derived shared state: happy when empty, idle when far, curious within a day, alert within ten minutes, angry when overdue, completed/dismissed ignored, transient interaction override and restore.
- Existing suites: reminder planner, reminder pipeline, recurrence, quiet hours, permissions, notifications, backup codec, time formatting, task persistence and `KokiStateController`.

## Instrumentation tests

These require an emulator or device. Overlay access, exact alarms and notification permission must be granted to the app before the run.

```
adb shell appops set com.koki SYSTEM_ALERT_WINDOW allow
adb shell appops set com.koki SCHEDULE_EXACT_ALARM allow
adb shell pm grant com.koki android.permission.POST_NOTIFICATIONS
./gradlew :app:connectedDebugAndroidTest
```

Test classes:

- `KokiUiSmokeTest` — skips onboarding, creates a task from the home screen, opens it, edits the title, saves, deletes with the confirmation dialog and verifies it disappears.
- `KokiCompanionInstrumentedTest` — drives the real overlay with UiAutomator:
  - companion window appears, is circular 1:1, starts upper-right on screen and not in the centre;
  - tapping opens the opaque panel and `dumpsys window` shows both overlay window titles;
  - creates, edits, deletes with confirmation, undoes and deletes a task from the panel;
  - closes the panel, performs five repeated drags and verifies Koki never vanishes and stays on screen and circular;
  - drags flush to an edge to tuck, verifies a visible handle remains and tapping restores it;
  - revokes and restores overlay access with `appops` and verifies the companion is removed and recreated;
  - starts the controller repeatedly and verifies exactly one companion window exists.
- `KokiDueStateInstrumentedTest` — inserts a real overdue task and verifies the shared controller becomes `ANGRY`, then `HAPPY` after completion; schedules a real task and verifies a system notification appears with Done and Snooze actions, then clears on completion.
- `TaskDaoInstrumentedTest` — Room insert/observe/complete/snooze against an in-memory database.

## GitHub Actions

`.github/workflows/android.yml` runs on `main` pushes, pull requests and manual dispatch:

1. Unit tests, debug APK and instrumentation test APK builds; uploads APKs and unit reports.
2. Three emulator jobs on `ubuntu-22.04` with KVM:
   - API 34, Pixel 2 profile
   - API 35, Pixel 6 profile, tall display cutout emulation enabled
   - API 35, Pixel 2 profile resized to 720×1280 at 320 dpi
   Each job installs the debug and test APKs, grants overlay, exact alarm and notification access, smoke-launches the real APK and confirms the process, then runs `connectedDebugAndroidTest`. Logcat, window dumps, activity dumps and test reports are uploaded as artifacts even on failure.

`.github/workflows/release.yml` runs unit tests, builds the signed release APK, verifies it with `apksigner` and `aapt`, writes a SHA-256 checksum, then installs the signed release APK on an API 35 emulator, launches it, skips onboarding through UI automation, confirms the home screen text, checks the process is alive and scans logcat for fatal exceptions before publishing the release.

## Manual checklist for physical devices

Automated tests use software GPU emulators; run these checks on a real phone before a store release:

- [ ] 3D Koki renders smoothly in the app and in the floating circle; no black TextureView frames.
- [ ] Rotate the device while Koki is floating and while the panel is open; Koki stays at the saved edge and below any cutout.
- [ ] Drag Koki to Left, Right and Top; tuck at each edge; tap the visible handle to restore.
- [ ] Kill the app process while Koki is floating; the service restarts (START_STICKY) or the next app open restores Koki at the saved edge.
- [ ] Tap through the panel on narrow and large displays; add, edit, complete, snooze, delete and undo tasks; check the keyboard does not cover the editor on devices with gesture navigation.
- [ ] Confirm the companion bell volume follows its own slider (not the media stream), is independent of the notification sound, and is silent in DND, silent mode and Gaming mode.
- [ ] Create an overdue task and confirm both the app character and floating Koki look angry; complete it and confirm both recover.
- [ ] Check TalkBack reading order, 48 dp targets, large font scale (200%) and reduced motion (animation scale 0).
- [ ] Test on Android 8-11 where possible (minSdk 26) in addition to Android 14/15 emulators.

## Known limits

- Emulator runs use software rendering (`swiftshader_indirect`); frame-rate and GPU driver issues on physical devices are not covered by CI.
- Audio output cannot be heard in CI; bell policy, volume logic and suppression rules are covered by unit tests, and manual listening is still required on a device.
- Release emulator verification smoke-checks install, launch, onboarding skip, home screen and crash-free logcat. The full instrumentation suite runs against the debug APK because Android requires the test APK and target APK to share a signing certificate.
- OEM-specific background restrictions (for example aggressive battery savers) vary by manufacturer and need a physical-device sanity check.
