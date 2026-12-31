# Testing

## Automated tests

Run unit and Robolectric tests:

```
./gradlew :app:testDebugUnitTest
```

Robolectric's Android 14 runtime jar is resolved as a Gradle dependency and copied to `app/build/robolectric-deps`; tests run in offline Robolectric mode so they do not download anything at test time.

Run instrumentation tests on a device or emulator:

```
./gradlew :app:connectedDebugAndroidTest
```

Compile instrumentation tests without a device:

```
./gradlew :app:assembleDebugAndroidTest
```

### Pure JVM tests
- `ReminderPlannerTest` — default due-time plan; multiple offsets and slot order; duplicate merge; past trigger removal; gaming 5-step sequence; gaming slots already passed; quiet-hours deferral; merged deferrals at quiet end; reminders outside quiet hours unchanged; completed tasks have no plan; offset encoding/parsing.
- `RecurrenceCalculatorTest` — one-off tasks; daily/weekly/monthly; interval; zero interval; early completion advances one cycle; missed days; month-end clamping; local time preserved across DST; labels.
- `QuietHoursTest` — disabled window; same start/end; same-day window boundaries; cross-midnight window; `endOfQuietOrSame` for post-midnight and pre-midnight triggers; format.
- `TimeFormatTest` — relative due/overdue text, durations, due summary.

### Robolectric tests (real Android classes, no device)
- `ReminderPipelineTest` — real Room in-memory database, real `ReminderScheduler` against `ShadowAlarmManager`, real `TaskActionCoordinator`:
  - add schedules configured alarms and updates widget;
  - complete cancels alarms and notifications, blocks duplicate completion, moves to history;
  - snooze replaces the plan with one alarm at the new time and prevents duplicates on repeated snooze;
  - recurring completion archives the occurrence and schedules the next pending occurrence;
  - dismiss for one-off and recurring tasks;
  - edit reschedules, delete cancels;
  - gaming mode produces the 5-step sequence and switching back restores normal offsets;
  - `rescheduleAll` (the call used after reboot/time changes) restores alarms only for pending tasks.
- `NotificationHelperTest` — reminder actions (Done, Snooze, Dismiss); stable-ID deduplication across repeated/gaming posts; gaming alert text; quiet hours suppression; missing notification permission; companion ongoing notification with Hide action; reminder sound channel selection.
- `PermissionCheckerTest` — all permissions off by default; accurate reporting when granted; repository refresh after revocation; partial permissions are not "core complete".
- `BackupCodecTest` — round-trip of all fields; sanitising invalid fields and skipping bad rows; empty backup; rejecting broken or foreign files.
- `TaskPersistenceTest` — Room file database writes, closes, reopens, and reads identical task fields and history state (simulates process restart).

### Instrumentation tests (device/emulator required)
- `TaskDaoInstrumentedTest` — Room in-memory insert, observe, atomic completion transition and snooze.
- `KokiUiSmokeTest` — Compose UI: skip onboarding if shown, open the editor from the Home dock, enter a title, save, and see the task on Home.

## What was run in the build environment

- `./gradlew :app:assembleDebug`, `./gradlew :app:assembleRelease` and `./gradlew :app:assembleDebugAndroidTest` — compiled successfully.
- `./gradlew :app:testDebugUnitTest` — all JVM and Robolectric tests ran and passed (see the build log / CI).
- No Android emulator or physical device was available in the build environment (`/dev/kvm` is absent), so instrumentation tests were compiled but **not executed**, and the UI, overlay, notifications and alarms were **not visually verified on a device**.

## Physical-device test checklist

Test on an Android 13+ device and, if possible, an Android 15 device. Mark each item after checking it on hardware.

### First launch and permissions
- [ ] Fresh install shows the four-step onboarding (Meet Koki, reminders, companion, games).
- [ ] Notification "Allow" shows the Android 13+ permission dialog; status changes to "Allowed" on return.
- [ ] Exact alarms "Allow" opens the Android special access page; status updates on return.
- [ ] Overlay "Allow" opens the display-over-other-apps page; status updates on return.
- [ ] Usage access "Allow" opens the usage access list; status updates on return.
- [ ] Skipping optional permissions still lets you finish and use the app.
- [ ] Relaunching the app does not show onboarding again.
- [ ] Revoking a permission in Android settings and returning to Koki shows the correct banner and Permission centre status.

### Tasks
- [ ] Create a task with title, notes, due date and due time using both pickers.
- [ ] Set category, recurrence (daily/weekly/monthly with interval), multiple reminder offsets, custom offset and snooze length.
- [ ] Save, force-stop the app, reopen: the task and all fields are still there.
- [ ] Edit the due time; the old reminder is replaced.
- [ ] Tap a task to open the detail sheet; Done, Snooze, Edit, Dismiss and Delete each work.
- [ ] Snooze offers durations, updates the due time on the card, and schedules one new reminder.
- [ ] Completing a task twice quickly creates only one history entry.
- [ ] A recurring task creates the next occurrence when completed.
- [ ] Share text from another app to Koki: the editor opens with the text prefilled.

### Notifications and reminders
- [ ] A due task posts a notification with Done, Snooze and Dismiss.
- [ ] Done from the notification removes it and cancels remaining reminders.
- [ ] Snooze from the notification reschedules at the chosen task snooze length.
- [ ] Dismiss from the notification stops remaining reminders.
- [ ] Repeated gaming sequence notifications replace the same notification (no stacking).
- [ ] Quiet hours hold a reminder and deliver it when the window ends.
- [ ] Reminder sound off uses a silent channel.
- [ ] Reminder arrives after reboot.
- [ ] Changing timezone or clock does not break reminders.
- [ ] Exact alarm off shows the inexact warning and reminders still arrive (possibly late).
- [ ] Do Not Disturb respected by Android.

### Floating companion
- [ ] Home top-bar companion pill turns On; the character appears over other apps.
- [ ] Ongoing low-importance notification shows with a working Hide action.
- [ ] Tap companion opens the floating task panel with Done and Snooze; both work and update the app.
- [ ] Drag the companion; it follows the finger and snaps to the left or right edge on release.
- [ ] Position survives hiding/showing, rotation, and app restart.
- [ ] Rotate the device while the companion is shown: it stays on screen and stays snapped.
- [ ] Revoke overlay permission while the companion is shown: it disappears and Koki reports it paused.
- [ ] With overlay permission off, a due reminder still posts a notification.
- [ ] When a reminder fires, the companion switches to alert/urgent animation for several seconds.
- [ ] Quick Settings tile shows Off/On correctly and toggles the companion; with gaming mode it shows "Gaming mode" and opens Settings.
- [ ] On Android 14/15 verify the foreground service starts without a SecurityException or missing-type crash.

### Gaming mode
- [ ] Turning Gaming mode on hides the companion and floating panel.
- [ ] Due task in Gaming mode sends notifications at due time, +2, +5, +10 and +20 minutes (check with a due time two minutes ahead).
- [ ] Tapping a gaming notification opens the task detail.
- [ ] Done/Snooze/Dismiss stops the remaining gaming notifications.
- [ ] Turning Gaming mode off restores the companion and normal reminders.
- [ ] Optional auto game detection: grant usage access, enable it, open a game whose category is Game; companion hides and returns when leaving the game.
- [ ] Manual Gaming mode works with usage access denied.

### Settings and supporting features
- [ ] Animation intensity slider changes character motion in the hero panel and overlay.
- [ ] Haptic feedback toggle affects taps.
- [ ] Reset companion position moves it back to the right edge.
- [ ] Default snooze is preselected for new tasks.
- [ ] Export backup writes a JSON file through the system picker; Restore replaces tasks and reminders work afterwards.
- [ ] Invalid backup file shows an error and does not delete tasks.
- [ ] Home-screen widget shows the next task; Done on the widget completes it and updates.
- [ ] History shows stats and completed/dismissed tasks; delete works.
- [ ] About & privacy opens and shows version 1.1.0.

### OEM and environment notes
- Battery optimisation / OEM task killers (Xiaomi, Huawei, Samsung, Oppo, Vivo) may delay alarms or kill the overlay. Test with battery optimisation unrestricted and document OEM steps if needed.
- Android 13+ notification runtime permission must be tested both granted and denied.
- Android 15 (API 35) edge-to-edge: verify content is not hidden under the status bar, navigation bar or display cutout and that keyboard resizes the editor correctly.
- Lock screen / Do Not Disturb / exact alarm permission revoke behaviour can only be fully validated on hardware.
