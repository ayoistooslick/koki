# Architecture

Koki uses MVVM with a repository/data layer.

- UI: Jetpack Compose screens and navigation.
- Data: Room (tasks), DataStore (settings).
- Reminders: AlarmManager (exact when allowed, inexact fallback), WorkManager recovery, BootReceiver, timezone handling.
- Notifications: NotificationManager with channels and actions.
- Overlay: WindowManager TYPE_APPLICATION_OVERLAY via FloatingCompanionService.
- Quick Settings: KokiTileService.
- Character rendering: isolated behind [com.koki.character] module; Compose Canvas renderer with state machine. Can be swapped for Rive without touching app logic.

Packages:
- com.koki.data: Room entities, DAOs, repositories, prefs.
- com.koki.service: reminders, notifications, overlay, tile.
- com.koki.ui: screens, viewmodels, theme.
- com.koki.widget: home screen widget.
- com.koki.backup: export/import.
