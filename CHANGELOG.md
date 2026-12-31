# Koki 1.2.1 — Floating companion stability

Koki 1.2.1 is a corrective release focused on restoring the original character and preventing the floating companion from destabilising the app.

## What changed

- Restored the original animated Canvas Koki as the default renderer across the app and floating overlay. The experimental SceneView/Filament renderer is opt-in until its model is redesigned to match Koki and validated on real devices.
- Made the floating character window explicitly circular and fixed-size instead of relying on `WRAP_CONTENT`.
- Apply the saved edge and vertical position before the window is attached, avoiding an incorrect first-frame position.
- Added guarded touch handling and diagnostic logging around companion gestures.
- Added Android 15 emulator coverage that starts the companion and exercises tap and drag interactions, plus crash-log collection on failure.

## Signing and installation

- v1.2.1 uses the same permanent release signing identity introduced in v1.2.0. It should update an installed v1.2.0 without requiring an uninstall.
- v1.1.0 was signed with a different temporary key. Users still on v1.1.0 must uninstall that build before installing v1.2.1.

---

# Koki 1.2.0 — Real-time 3D companion

Koki 1.2.0 upgrades the companion to a real-time 3D character and stabilises the floating companion, alerting, panel, shared state and release signing.

## Direct download

- **APK:** `Koki-1.2.0-Android.apk` (attached to this release)
- **Checksum:** `Koki-1.2.0-Android.apk.sha256` (verify with `sha256sum -c Koki-1.2.0-Android.apk.sha256`)

## What changed

### Real-time 3D character
- Replaced the flat Canvas-only character in the app and overlay with a SceneView/Filament GLB character when 3D is available, keeping the Canvas renderer as a fallback.
- Added a rigged original Koki model with skeletal animation and one clip per character state.
- Shared character state between app and overlay through `KokiStateController`.

### Floating companion stability
- Compact circular 1:1 companion window with a stable touch pipeline using raw screen coordinates.
- Drag, snap, restore and rotation handling are guarded against repeated add/remove and recreation.
- Circular overlay and opaque premium task panel.

### Alerting
- Optional companion bell with volume control, once/every policy, DND/silent/gaming suppression and alert consolidation.
- Shared alert state keeps the app and overlay in sync.

### Signing
- v1.1.0 used a temporary debug-type key and its private key is not recoverable.
- v1.2.0 introduces a permanent release identity stored in GitHub secrets; future releases use it.
- Existing users must uninstall v1.1.0 before installing v1.2.0 because the signing identity changed.

## Signing and installation
- The APK is signed with the new permanent release key.
- Uninstall any CI-built 1.1.0 artifact first if Android reports a signature conflict.

---

# Koki 1.1.0 — Complete product overhaul

Koki 1.1.0 is a full rebuild of the app after physical-device testing of 1.0.0 showed missing permissions, a non-working companion, unreliable task actions and an unfinished interface.

## Direct download

- **APK:** `Koki-1.1.0-Android.apk` (attached to this release)
- **Checksum:** `Koki-1.1.0-Android.apk.sha256` (verify with `sha256sum -c Koki-1.1.0-Android.apk.sha256`)

## What changed

### New Liquid Glass interface
- New visual system with translucent layered glass panels, specular top sheen, gradient borders, soft depth shadows and an animated aurora background. Dark and light themes both supported.
- Rebuilt every screen: Home, task detail sheet, task editor, onboarding, Settings, Permission centre, History, About and the floating overlay panel.
- Edge-to-edge layout with proper status/navigation bar and display cutout insets.
- Floating glass dock, hero panel with live Koki character, sectioned task list, animated list reordering and versioned screen transitions.
- New original Koki app icon, notification icon, Quick Settings icon and home-screen widget.

### First-launch permission experience
- New multi-step onboarding introduces Koki and walks through Notifications, Exact alarms, Display over other apps and optional Usage access, with a clear reason before opening each Android settings page.
- Uses the correct Android APIs: runtime notification permission request, overlay settings intent, exact-alarm settings intent and usage-access settings intent.
- Permission state is re-checked on every return to the app. Status is never faked.
- Onboarding is shown once and can be skipped. A permanent Permission centre in Settings shows what is allowed, what is off and what is affected.
- Home shows a tappable banner when notifications, overlay access or exact alarms are revoked later.

### Complete task creation and editing
- Title, notes, editable due **date** and due **time** via working Material date and time pickers, quick date chips, category, recurrence (None/Daily/Weekly/Monthly with interval), multiple reminder offsets, custom offsets, per-task snooze length.
- Existing tasks can be edited from the detail sheet, the detail screen, or by deleting them. All fields are stored in Room.
- Database version 2 includes a 1.0.0 → 1.1.0 migration that keeps existing tasks.
- Share-to-Koki pre-fills the editor from shared text.

### Reliable Done, Snooze, Dismiss, Edit and Delete
- A single `TaskActionCoordinator` now owns all task state changes from the app, task detail sheet/screen, notification actions, floating panel and widget.
- **Done:** atomic `WHERE status = 'PENDING'` update prevents duplicates; cancels all alarms and notifications; moves the task to History; updates statistics and widget; advances recurring tasks by creating the next occurrence.
- **Snooze:** choose a duration, cancels the old alarms and notification, updates the task's next reminder and schedules one replacement. No duplicate alarms or notifications.
- **Dismiss:** stops reminders; one-off tasks go to History as dismissed, recurring tasks skip to their next occurrence.
- **Edit:** cancels old alarms/notifications and reschedules the new plan.
- **Delete:** removes the task, alarms and notifications.

### Working floating companion
- The overlay service is now actually started and stopped by a controller that checks overlay permission, settings and Gaming mode. A visible On/Off pill is in the Home top bar, a switch is in Settings and the Quick Settings tile reflects the real active state.
- WindowManager attaches a real `TYPE_APPLICATION_OVERLAY` character window; the service posts a low-importance ongoing notification with a Hide action while visible.
- Tap opens a floating glass task panel with Done/Snooze for the next tasks and Open Koki.
- Dragging is implemented with tap-vs-drag detection; the character snaps to the left or right edge with animation, saves edge and vertical position, restores them, and repositions after rotation or display changes.
- Overlay permission revocation stops the service; when access is missing the UI explains it and notifications are used as the fallback.
- Reminders trigger ALERT/URGENT character animation for 8–12 seconds.
- Gaming mode hides the companion and floating panel.
- Optional automatic game detection uses Usage access only while the companion is visible.

### Gaming mode
- Manual Gaming mode hides the companion and switches pending reminders to the configured 5-step notification sequence: at due time, +2, +5, +10 and +20 minutes.
- Tapping a gaming notification opens the task; Done, Snooze and Dismiss actions stop remaining sequence notifications.
- Auto game detection is optional, clearly explained and requires Usage access. It pauses the overlay while a game is in front and uses the gaming sequence. Manual mode works without any permission.

### Reminder pipeline
- Pure, tested `ReminderPlanner` builds alarm plans for normal offsets, gaming sequence, quiet hours deferral and duplicate collapsing.
- AlarmManager uses exact alarms when allowed, otherwise inexact `setAndAllowWhileIdle`; no false guarantees are shown.
- Reminder scheduling is rebuilt after boot, timezone change, clock change, app update and exact-alarm permission change. A 12-hour WorkManager reconcile job is a safety net.
- Quiet hours defer reminders to the end of the window instead of dropping them.
- Notifications use a stable ID per task so repeated reminders replace instead of stacking, and actions for Done, Snooze and Dismiss all work.
- Reminder sound preference switches between a sound channel and a silent channel.

### Koki character
- Rebuilt Canvas renderer with richer body, leaf crest, arms, feet, cheeks, glossy eyes, brows, mouths, rim light and physics-like transitions.
- All ten states are distinct: idle, curious, happy, alert, urgent, sleeping, thinking, sad, greeting and dragging.
- Added blinking, breathing, anticipation, tap squash feedback, alert rings, exclamation badge, sleep Zs, thought dots, sparkles and sweat drop.
- Animation intensity setting controls motion in both the app and overlay.

### Functional settings and supporting features
- Quiet hours with working start/end time pickers, animation intensity, haptic feedback, companion position reset, gaming mode, auto game detection, reminder sound, default snooze, export/restore backup via the system file picker, history, permission centre, and About & privacy.
- Removed dead controls and mismatched settings keys from 1.0.0.
- Home-screen widget now shows the next task with real data and a working Done button.
- Backup export/import handles all task fields and rebuilds reminders; invalid files are rejected with clear messages.
- History screen shows active, completed and weekly statistics.

### Testing
- Added JUnit tests for reminder planning, recurrence (including DST and month-end), quiet hours, time formatting, backup codec, permission checks and notification behaviour.
- Added Robolectric tests for the real Room database and AlarmManager pipeline: add, edit, complete, snooze, dismiss, delete, recurrence, gaming sequence, duplicate completion, duplicate notifications and reboot recovery (`rescheduleAll`), plus Room persistence across close/reopen.
- Added instrumentation tests for Room DAO and a Compose UI smoke test (onboarding → create task). They compile in CI; an Android emulator was not available in the build environment, so emulator execution must be done on a device or CI emulator.

## Signing and installation
- No release keystore secrets were available. The APK is built as a release variant and signed with a debug key so it installs on real devices. It is not suitable for Play Store publishing until a private release keystore is added (see README).
- If you installed the CI-built 1.0.0 artifact, uninstall it first if Android reports a signature conflict.

## Known limits (need physical-device verification)
- Overlay drawing, drag/snap across rotation and OEM battery managers could not be run on an emulator here.
- Exact alarm, Do Not Disturb, post-reboot and timezone delivery need a real device with Android 13+ and Android 15 checks.
- Usage-access auto game detection relies on the front app reporting category GAME; some games do not set that category.
- Release build is not minified; APK is larger than a shrunk build.
