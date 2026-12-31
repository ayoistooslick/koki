# Architecture

Koki 1.1.0 is a single-activity native Android app written in Kotlin with Jetpack Compose. All state changes flow through one coordinator so the UI, alarms, notifications, floating panel, widget and history always agree.

## Modules

- **`:app`** — application: UI, data, domain logic, services, widget, backup.
- **`:core:character`** — original Koki character renderer (`KokiCharacter`, `KokiCharacterState`). The app depends only on these types, so the renderer can be replaced (for example by a Rive animation) without touching app code.

## Layers

### UI (`com.koki.ui`)
- `theme/KokiTheme.kt` — Liquid Glass palette (dark and light), typography, Material 3 colour scheme and system-bar icon appearance.
- `components/` — glass surfaces, animated aurora background, buttons, chips, fields, switches, top bar and the Koki brand mark.
- `screens/` — Onboarding, Home (hero, task list, task detail sheet, snooze sheet, dock), Task editor (date/time pickers, recurrence, reminders), Task detail, Settings, Permission centre, History, About.
- `viewmodel/` — Hilt view models: `TaskViewModel`, `TaskEditorViewModel`, `SettingsViewModel`, `OnboardingViewModel`, `PermissionViewModel`. They call the coordinator or repositories; they do not change task state directly.

### Data (`com.koki.data`)
- Room `Task` entity (v2), `TaskDao`, `AppDatabase` with `MIGRATION_1_2` adding `snoozeMinutes`.
- `TaskRepository` — flows and atomic transitions (`completeAtomic`, `dismissAtomic`, `snoozeAtomic`) using `WHERE status = 'PENDING'` so duplicate completions are impossible.
- `SettingsRepository` — DataStore preferences, exposed as flows plus `snapshot()`.
- Task fields: id, title, notes, category, dueAt, recurrence, recurrenceInterval, reminderMinutes (CSV offsets before due), snoozeMinutes, status, snoozedUntil, createdAt, updatedAt, completedAt.

### Domain (`com.koki.domain`)
- `ReminderPlanner` — pure alarm planning:
  - normal mode: every configured offset before due plus the due time, deduplicated and ordered;
  - gaming mode: fixed sequence at due time, +2, +5, +10 and +20 minutes;
  - quiet hours: triggers inside the window move to the quiet end; triggers that collapse merge;
  - past triggers are dropped; completed/dismissed tasks produce no plan.
- `RecurrenceCalculator` — next occurrence for DAILY/WEEKLY/MONTHLY with interval. Always advances at least one cycle from the completed occurrence, preserves local time (including across DST) and clamps month ends.
- `QuietHours` — pure minute-of-day window logic including windows that cross midnight and `endOfQuietOrSame`.
- `TaskActionCoordinator` — the single source of truth for mutations:
  - `addTask`, `updateTask`, `complete`, `snooze`, `dismiss`, `delete`;
  - cancels alarms and notifications before state changes;
  - recurring tasks: completion archives the occurrence and inserts the next pending occurrence; dismissal skips to the next occurrence;
  - notifies the floating companion, updates the widget.

### Reminders and notifications (`com.koki.service`)
- `ReminderScheduler` — AlarmManager integration. Uses `setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` (API 31+) or API < 31, otherwise `setAndAllowWhileIdle`. Catches `SecurityException` and falls back. PendingIntent request codes are derived from task id + slot; every slot 0..15 is cancelled before rescheduling.
- `ReminderReceiver` — handles reminder alarms and the Done, Snooze and Dismiss notification actions. On quiet hours it defers by rescheduling. Posts a notification through `ReminderNotifier` and signals the floating companion when overlay is allowed, floating is enabled and gaming is off.
- `BootReceiver` — rebuilds alarms and widget after boot, timezone change, clock change, package replace and exact-alarm permission change.
- `ReminderReconcileWorker` — 12-hour WorkManager safety net that rebuilds alarms.
- `NotificationHelper` — creates the sound, silent and companion channels; builds reminder notifications with a stable per-task ID so repeated reminders replace instead of stacking; builds the ongoing companion notification with a Hide action.

### Floating companion (`com.koki.service`)
- `CompanionController` — singleton that owns the service lifecycle. Starts only when floating is enabled, gaming is off and overlay permission is granted; stops otherwise and when permission is revoked. Re-schedules alarms when gaming mode changes.
- `FloatingCompanionService` — foreground service (type `specialUse`) while the overlay is visible. Adds two real `TYPE_APPLICATION_OVERLAY` windows with WindowManager: a Compose character window and an optional glass task panel window. Features:
  - tap vs drag detection with touch slop;
  - free drag clamped to display bounds, animated snap to left or right edge;
  - saved edge + vertical fraction in DataStore, restored on start and after configuration/display changes;
  - reminder signals switch the character to ALERT/URGENT for 8–12 s;
  - panel lists active tasks from Room with Done/Snooze and an Open Koki button;
  - optional game watch with Usage access (12 s while visible): hides both windows and reschedules reminders to the gaming sequence while a game is in front; restores afterwards;
  - permission watchdog: if overlay permission is revoked, the service stops itself;
  - lifecycle: `onDestroy` removes windows, clears foreground state and marks the controller stopped.
- `KokiTileService` — Quick Settings tile. Shows real active/inactive state and subtitle (Companion on/off, Gaming mode, Needs overlay access). Clicking toggles the companion or opens the permission centre/app.

### Widget (`com.koki.widget`)
- `KokiWidgetReceiver` + `WidgetRenderer` — RemoteViews widget with the next pending task, count, relative due text and a Done button.
- `WidgetActionReceiver` (not exported) — handles Done through the coordinator.
- `WidgetUpdater` — updates all widget instances after any task change.

### Backup (`com.koki.backup`)
- `BackupCodec` — JSON serialisation and validated parsing of every task field. Invalid files throw `BackupException`; invalid field values are sanitised; invalid rows are skipped.
- `BackupManager` — export/import through the system file picker (Storage Access Framework), cancels old alarms/notifications and schedules restored pending tasks.

### Permissions and utilities (`com.koki.util`)
- `PermissionChecker` — real Android checks for notifications, overlay, exact alarms and usage access (AppOps). `PermissionRepository` exposes a refreshed `StateFlow`.
- `GameDetector` / `GameState` — optional front-app game detection using UsageStatsManager and `ApplicationInfo.CATEGORY_GAME`.
- `TimeFormat` — localized date/time/relative text helpers.

## Flows

### Reminder delivery
1. Task saved/edited/snoozed/completed → `TaskActionCoordinator` → `ReminderScheduler.schedule()`.
2. `ReminderScheduler` cancels all slots for the task, builds `ReminderPolicy` (gaming mode OR auto-detected game, quiet window) and plans alarms.
3. Alarm fires → `ReminderReceiver` checks task is still pending; if quiet hours are active it reschedules; otherwise posts a notification (stable ID per task) and signals the floating companion when allowed.
4. Notification actions → `ReminderReceiver` → `TaskActionCoordinator` (same path as in-app actions).

### Companion visibility
- `CompanionController` collects `floatingEnabled` and `gamingMode`; on every change (and on app resume / tile click / boot) it evaluates `floatingEnabled && !gamingMode && canDrawOverlays` and starts or stops the service.
- `FloatingCompanionService` posts its foreground notification with a Hide action; Hide sets `floatingEnabled = false` and stops.

### Boot recovery
- `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `TIME_SET`, `MY_PACKAGE_REPLACED`, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` → `BootReceiver` → `scheduler.rescheduleAll()` + widget update + permission refresh + companion sync.

## Testing architecture
- Pure JUnit tests for planners, recurrence, quiet hours and formatting.
- Robolectric tests for the real Android pieces: Room (in-memory and file reopen), AlarmManager shadow, NotificationManager shadow, AppOps/Settings/AlarmManager permission checks, backup codec, and the full coordinator pipeline.
- Instrumentation tests: Room DAO and a Compose UI smoke flow (onboarding → add task).
- See [TESTING.md](TESTING.md) for what was run and the physical-device checklist.
