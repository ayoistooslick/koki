# Privacy

Koki is local-only by design.

- **No account and no cloud.** Tasks, settings, companion position and history live in a local Room database and local DataStore preferences on the device.
- **No analytics or advertising SDKs.** None are included in the build.
- **No network permission.** The app manifest does not request `INTERNET`, so Koki cannot send data anywhere.
- **No backup to Google cloud.** `android:allowBackup` is `false`. Users can export and restore their own JSON backup through the system file picker.
- **Usage access (optional).** When enabled by the user, Koki reads the most recent foreground app from `UsageStatsManager` while the floating companion is visible, only to check whether its package category is GAME. Nothing is stored or transmitted. Turning the setting off stops the check.
- **Notifications.** Reminder content is stored locally and shown in notifications only when the user has allowed notifications.
- **Permissions.** Koki requests only notifications, display over other apps, exact alarms, usage access (optional), boot completed, vibrate and the foreground service permission needed while the companion is visible.

Deleting the app removes all local data.
