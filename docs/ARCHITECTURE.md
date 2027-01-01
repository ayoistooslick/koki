# Architecture

Koki 1.3.0 is a single-activity native Android app written in Kotlin with Jetpack Compose. All state changes flow through one coordinator so the UI, alarms, notifications, floating panel and widget always agree.

## Modules

| Module | Responsibility |
| --- | --- |
| `:app` | UI, ViewModels, Room, DataStore, Hilt, reminders, notifications, floating overlay service, panel, widget, Quick Settings tile, backup |
| `:core:character` | 3D character rendering (Filament + gltfio), Canvas fallback, render policy, motion spec, shared `KokiStateController`, generated `koki.glb` |

## Data and actions

- Room stores tasks (`tasks` table: title, notes, category, due time, recurrence, reminder offsets, snooze length, status, snoozed time, timestamps).
- DataStore stores all preferences, including onboarding, companion visibility, anchor edge and fraction, tucked flag, size, tuck-at-edge, bell settings, gaming mode, quiet hours and haptics.
- `TaskActionCoordinator` is the single write path for create, edit, complete, snooze, dismiss and delete. It updates Room, reschedules reminders, updates the widget and history, and cancels notifications.
- `ReminderScheduler` plans exact alarms with inexact fallback. `ReminderReceiver` and `ReminderReconcileWorker` keep alarms correct after reboot, timezone or clock changes, and every 12 hours.

## Shared character state

`KokiStatePolicy.derive(tasks, now)` converts real task data into a base state and an optional alert state. `KokiStateCoordinator` (singleton) observes active tasks, ticks every 10 seconds, and drives `KokiStateController` (base → alert → transient). The in-app `KokiAvatar` and the overlay service both collect from that controller. Completing, deleting or rescheduling a task changes the task list, which immediately updates both surfaces.

## Floating companion

`FloatingCompanionService` is a foreground service with a single companion window and a single panel window:

- The companion window is `TYPE_APPLICATION_OVERLAY`, circular 1:1, laid out with `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN`.
- Geometry is pure code in `CompanionGeometry`: safe frame from system bars and display cutout insets, size fitting, drag clamping, edge snapping to Left/Right/Top, tuck and restore placement, and fraction-along-edge persistence.
- Window position is computed before the first attach, so Koki never appears in the middle of the screen. Anchors, fraction and tucked state persist in DataStore and are restored after rotation, display size changes and process restart.
- Touch handling lives on the window's `ComposeView` via `setOnTouchListener` using raw screen coordinates. All paths are guarded. Taps open the panel or restore a tucked Koki; drags move Koki, close the panel, show the dragging pose and snap on release.
- The service starts only when floating is enabled, gaming mode is off and overlay permission is granted (`CompanionController`). It hides the overlay window while a game is in front and stops cleanly if permission is revoked.
- `CompanionController` guards against duplicate services; the service guards against duplicate window attach.

## Floating task panel

`KokiOverlayPanel` is an opaque Compose panel hosted in a second overlay window, positioned next to the companion and clamped inside the safe frame. It reuses `TaskRepository` and `TaskActionCoordinator`:

- list of overdue and upcoming tasks with visible due state
- inline editor for new and existing tasks (title, notes, date presets and ±day, time ±15/60 minutes)
- complete, snooze, edit, delete with explicit confirmation, undo banner for delete (re-inserts the task), open in app, tuck companion and close
- focus and IME handling: the panel becomes focusable only while the editor is open, and returns to non-focusable when it closes.

## Bell and notifications

- `ReminderNotifier` / `NotificationHelper` post one notification per task with Done, Snooze and Dismiss actions, using the system notification channel and stream volume.
- `CompanionBell` plays a short sharp bell with `SoundPool` at the configured companion-bell volume, independent of the notification sound and not attenuated twice.
- `BellArbiter` collects due events, consolidates events inside a 1.2 second window into one ring, cancels if all pending tasks are handled before the window closes, and `BellPolicy` applies on/off, volume, once/every, Do Not Disturb, silent mode and gaming suppression.
- Due events arrive through `CompanionSignals`, emitted by notifications/receivers and observed by the overlay service.

## UI system

`ui/theme/KokiTheme.kt` defines:

- palettes: dark ink/forest and light paper/sage, with `accent` lime in dark and forest green in light
- opaque content surfaces (`surface`, `surfaceRaised`, `surfaceSunken`, `panelSurface`, `panelBorder`, `separator`, `accentSoft`)
- one glass material (`glassTop/Bottom`, borders, sheen) used only for controls and navigation
- `KokiTypography` with strong weight contrast and tight display tracking
- `KokiSpacing`, `KokiShapes` (concentric radii) and `KokiMotion` tokens

`GlassPanel` renders an opaque standard-material card by default and a glass control surface only when `glass = true` (home top bar status pill and bottom dock). `KokiBackground` paints a calm static gradient with light pools once and does not animate. Navigation transitions honour the system animation scale (`KokiMotion.reducedMotion()`). All interactive controls have at least a 48 dp touch target.

## Build and CI

- AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26, Compose BOM 2024.12.01, Hilt 2.52, Room 2.6.1, Filament 1.56.0.
- `.github/workflows/android.yml`: unit tests, debug and instrumentation APK builds, then emulator instrumentation across API 34 pixel_2, API 35 pixel_6 with tall cutout emulation and API 35 small-screen (720×1280 at 320 dpi) with overlay/notification/exact-alarm access granted and real APK installs.
- `.github/workflows/release.yml`: unit tests, signed release build, `apksigner` and `aapt` verification, SHA-256 file, emulator install/launch/onboarding smoke check, then GitHub Release publication for `v*` tags or `v*` release branches.
